"""Populate a local RouteMine instance through its public API. Run once per demo database."""

import json
import os
import uuid
from getpass import getpass
from urllib.error import HTTPError
from urllib.request import Request, urlopen

BASE = f"http://127.0.0.1:{int(os.getenv('HTTP_PORT', '8080'))}/api/v1"
POINTS = [
    {"latitude": 55.7305, "longitude": 37.6385},
    {"latitude": 55.7651, "longitude": 37.6056},
    {"latitude": 55.7495, "longitude": 37.5861},
]
COURIERS = [
    ("demo.anna", "Анна Орлова", 5000),
    ("demo.ilya", "Илья Соколов", 10000),
    ("demo.vera", "Вера Миронова", 15000),
    ("demo.max", "Максим Лебедев", 8000),
]
# Title, recipient, grams, pickup, dropoff, initial demo state.
ORDERS = [
    ("Каталог тканей", "Алёна", 500, 2, 1, "delivered"),
    ("Подарочный набор", "Степан", 1500, 0, 2, "delivered"),
    ("Образцы керамики", "Виктория", 2500, 1, 0, "returned"),
    ("Букет пионов", "Кристина", 1200, 2, 0, "in_transit"),
    ("Авторская открытка", "Антон", 100, 2, 1, "new"),
    ("Спортивная сумка", "Павел", 3000, 0, 2, "new"),
    ("Альбом для эскизов", "Алиса", 750, 1, 2, "new"),
    ("Кофе в зёрнах", "Полина", 1000, 0, 1, "new"),
    ("Настольная лампа", "Лев", 2000, 2, 0, "new"),
    ("Книги по архитектуре", "Мария", 1400, 2, 1, "new"),
    ("Коробка макарон", "Михаил", 500, 0, 2, "new"),
    ("Документы для офиса", "Софья", 250, 1, 0, "new"),
]


def request(path, token=None, data=None, *, get=False, key=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if key:
        headers["Idempotency-Key"] = str(uuid.uuid5(uuid.NAMESPACE_URL, f"routemine/demo/{path}/{key}"))
    body = json.dumps(data).encode() if data is not None else None
    req = Request(BASE + path, body, headers, method="GET" if get else "POST")
    try:
        with urlopen(req, timeout=15) as response:
            return json.load(response)
    except HTTPError as exc:
        error = json.loads(exc.read()).get("code", "")
        if key and error == "REQUEST_ALREADY_SAVED":
            return None
        raise SystemExit(f"{path}: HTTP {exc.code} {error}") from None


def login(username, password):
    return request("/auth/login", data={"username": username, "password": password})["accessToken"]


def seed():
    dispatcher = login(os.getenv("BOOTSTRAP_DISPATCHER_USERNAME", "dispatcher"),
                       os.getenv("BOOTSTRAP_DISPATCHER_PASSWORD") or getpass("Пароль диспетчера: "))
    request("/me/stats", dispatcher, get=True)
    password = os.getenv("DEMO_COURIER_PASSWORD") or getpass("Отдельный пароль для демокурьеров: ")
    couriers = []
    for username, name, capacity in COURIERS:
        request("/couriers", dispatcher, dict(name=name, username=username, password=password,
                                              maxWeightGrams=capacity), key=username)
        token = login(username, password)
        profile = request("/me", token, get=True)
        if not profile["shiftOpen"]:
            request("/couriers/me/shifts/open", token)
        couriers.append((profile["courierId"], token))

    for i, (title, name, grams, start, end, state) in enumerate(ORDERS):
        order = request("/deliveries", dispatcher, dict(
            description=title, recipientName=name, recipientPhone=f"+7000555{i + 1:04d}",
            weightGrams=grams, confirmationCode="0248", pickup=POINTS[start], dropoff=POINTS[end],
        ), key=title)
        if not order or state == "new":
            continue
        courier_id, token = couriers[i % len(couriers)]
        plan = request("/route-plans", dispatcher, dict(courierId=courier_id, deliveryIds=[order["id"]],
                                                       start=POINTS[start]), key=order["id"])
        route = plan["id"]
        request(f"/route-plans/{route}/confirm", dispatcher)
        request(f"/courier/routes/{route}/start", token)
        path = f"/courier/deliveries/{order['id']}"
        request(path + "/pickup", token)
        request(path + "/in-transit", token)
        if state == "in_transit":
            continue
        if state == "delivered":
            request(path + "/deliver", token, {"confirmationCode": "0248"})
        else:
            request(path + "/delivery-failed", token)
            request(path + "/return", token)
        request(f"/courier/routes/{route}/complete", token)

    stats = request("/me/stats", dispatcher, get=True)
    available = sum(c["availableForRoute"] for c in request("/couriers", dispatcher, get=True))
    print(f"Создано: {stats['created']}, назначено: {stats['assigned']}, свободных курьеров: {available}")


if __name__ == "__main__":
    seed()
