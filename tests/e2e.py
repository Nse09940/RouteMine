#!/usr/bin/env python3
"""Exercise the REST API, both gRPC services and the real Kafka event pipeline."""

import json
import os
from pathlib import Path
import secrets
import subprocess
import time
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
PROJECT = f"routemine-e2e-{os.getpid()}"
ENV = {
    **os.environ,
    "DB_PASSWORD": secrets.token_hex(18),
    "TRACKING_DB_PASSWORD": secrets.token_hex(18),
    "JWT_SECRET": secrets.token_hex(32),
    "BOOTSTRAP_DISPATCHER_USERNAME": "dispatcher",
    "BOOTSTRAP_DISPATCHER_PASSWORD": secrets.token_hex(18),
    "HTTP_BIND": "127.0.0.1",
    "HTTP_PORT": "0",
    "GRPC_TIMEOUT_MS": "1500",
}


def compose(*args, capture=False, check=True, stdin=None):
    return subprocess.run(
        ["docker", "compose", "--project-name", PROJECT, *args],
        cwd=ROOT, env=ENV, check=check, text=True, input=stdin, capture_output=capture, timeout=900,
    )


class Api:
    def __init__(self, base):
        self.base = base

    def request(self, method, path, *, token=None, data=None, expected=200):
        headers = {"Authorization": f"Bearer {token}"} if token else {}
        body = json.dumps(data).encode() if data is not None else None
        if body is not None:
            headers["Content-Type"] = "application/json"
        request = Request(self.base + path, data=body, headers=headers, method=method)
        try:
            response = urlopen(request, timeout=12)
        except HTTPError as error:
            response = error
        with response:
            raw = response.read()
            allowed = (expected,) if isinstance(expected, int) else expected
            assert response.status in allowed, f"{method} {path}: expected {expected}, got {response.status}: {raw[:250]!r}"
            return json.loads(raw) if raw else None

    def login(self, username, password):
        return self.request("POST", "/auth/login", data={"username": username, "password": password})["accessToken"]


def wait_for(predicate, description, timeout=45):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            if predicate():
                return
        except (URLError, TimeoutError):
            pass
        time.sleep(0.35)
    raise AssertionError(f"Timed out waiting for {description}")


def check_dependency_error(error):
    assert (error["status"], error["code"]) in {(503, "DEPENDENCY_UNAVAILABLE"), (504, "DEPENDENCY_TIMEOUT")}


def run():
    compose("up", "--build", "--wait", "--wait-timeout", "180")
    port = compose("port", "operations", "8080", capture=True).stdout.strip().split(":")[-1]
    wait_for(lambda: urlopen(f"http://127.0.0.1:{port}/v3/api-docs", timeout=2).close() is None, "OpenAPI")
    api = Api(f"http://127.0.0.1:{port}/api/v1")
    dispatcher = api.login("dispatcher", ENV["BOOTSTRAP_DISPATCHER_PASSWORD"])
    courier_id = api.request(
        "POST", "/couriers", token=dispatcher, expected=201,
        data={"name": "E2E Courier", "maxWeightGrams": 10_000, "username": "e2e-courier", "password": "courier-test-pass"},
    )["id"]
    courier = api.login("e2e-courier", "courier-test-pass")
    api.request("POST", "/couriers/me/shifts/open", token=courier, expected=201)

    start = {"latitude": 55.75, "longitude": 37.61}
    end = {"latitude": 55.76, "longitude": 37.62}

    def create(weight=7_000):
        return api.request(
            "POST", "/deliveries", token=dispatcher, expected=201,
            data={"description": "Test parcel", "weightGrams": weight, "recipientName": "Test Recipient",
                  "recipientPhone": "+70000000000", "confirmationCode": "1234", "pickup": start, "dropoff": end},
        )["id"]

    def plan(delivery_id, expected=201):
        return api.request(
            "POST", "/route-plans", token=dispatcher, expected=expected,
            data={"courierId": courier_id, "deliveryIds": [delivery_id], "start": start},
        )

    def tracking(delivery_id):
        return [event["toStatus"] for event in api.request("GET", f"/deliveries/{delivery_id}/tracking", token=dispatcher)]

    delivery_id = create()
    # Use the same key so the next delivery event must pass these records in the same partition.
    compose(
        "exec", "-T", "kafka", "/opt/kafka/bin/kafka-console-producer.sh", "--sync",
        "--bootstrap-server", "localhost:9092", "--topic", "routemine.delivery-status.v1",
        "--property", "parse.key=true", "--property", "key.separator=|", "--property", "null.marker=NULL",
        stdin=f"{delivery_id}|NULL\n{delivery_id}|invalid-protobuf\n",
    )
    draft = plan(delivery_id)
    route_id = draft["id"]
    assert draft["status"] == "DRAFT"
    assert [stop["type"] for stop in draft["stops"]] == ["PICKUP", "DROPOFF"]
    assert api.request("POST", f"/route-plans/{route_id}/confirm", token=dispatcher)["status"] == "CONFIRMED"
    assert api.request("POST", f"/courier/routes/{route_id}/start", token=courier)["status"] == "IN_PROGRESS"
    shipment = f"/courier/deliveries/{delivery_id}"
    assert api.request("POST", f"{shipment}/pickup", token=courier)["status"] == "PICKED_UP"
    assert api.request("POST", f"{shipment}/in-transit", token=courier)["status"] == "IN_TRANSIT"
    assert api.request(
        "POST", f"{shipment}/deliver", token=courier, data={"confirmationCode": "0000"}, expected=409,
    )["code"] == "INVALID_CONFIRMATION_CODE"
    assert api.request("POST", f"{shipment}/deliver", token=courier, data={"confirmationCode": "1234"})["status"] == "DELIVERED"
    assert api.request("POST", f"/courier/routes/{route_id}/complete", token=courier)["status"] == "COMPLETED"
    expected_statuses = ["CREATED", "ASSIGNED", "PICKED_UP", "IN_TRANSIT", "DELIVERED"]
    wait_for(lambda: tracking(delivery_id) == expected_statuses, "Kafka tracking projection")
    print("PASS REST → gRPC routing → delivery → Kafka → tracking after null and malformed records", flush=True)

    assert plan(create(11_000), 422)["code"] == "CAPACITY_EXCEEDED"
    order = create()
    compose("pause", "routing")
    try:
        assert plan(order, 504)["code"] == "DEPENDENCY_TIMEOUT"
    finally:
        compose("unpause", "routing")

    compose("stop", "routing")
    check_dependency_error(plan(order, (503, 504)))
    stored = api.request("GET", f"/deliveries/{order}", token=dispatcher)
    assert stored["status"] == "CREATED" and stored["routePlanId"] is None
    compose("start", "routing")
    print("PASS business rejection, gRPC timeout and unavailable service without partial assignment", flush=True)

    compose("stop", "kafka")
    queued = create()
    assert api.request("GET", f"/deliveries/{queued}/history", token=dispatcher)[-1]["toStatus"] == "CREATED"
    compose("start", "kafka")
    wait_for(lambda: tracking(queued) == ["CREATED"], "outbox replay after Kafka restart", timeout=60)
    print("PASS delivery writes survive Kafka outage and are projected after restart", flush=True)

    compose("stop", "tracking")
    error = api.request("GET", f"/deliveries/{delivery_id}/tracking", token=dispatcher, expected=(503, 504))
    check_dependency_error(error)
    assert api.request("GET", f"/deliveries/{delivery_id}", token=dispatcher)["status"] == "DELIVERED"
    print("PASS tracking outage does not block the order API", flush=True)


if __name__ == "__main__":
    try:
        run()
    except Exception:
        compose("logs", "--tail", "50", "operations", "routing", "tracking", "kafka", check=False)
        raise
    finally:
        compose("down", "--volumes", "--rmi", "local", check=False)
