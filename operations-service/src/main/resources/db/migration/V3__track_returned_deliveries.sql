ALTER TABLE deliveries
    DROP CONSTRAINT deliveries_status_check,
    ADD CONSTRAINT deliveries_status_check CHECK (status IN (
        'CREATED', 'ASSIGNED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED',
        'CANCELLED', 'PICKUP_FAILED', 'DELIVERY_FAILED', 'RETURNED'
    ));

CREATE INDEX ix_deliveries_route_plan ON deliveries(route_plan_id);

DROP INDEX ix_deliveries_courier;
CREATE INDEX ix_deliveries_courier_status ON deliveries(assigned_courier_id, status);
