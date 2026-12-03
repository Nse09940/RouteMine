CREATE TABLE tracking_events (
    event_id BIGINT PRIMARY KEY,
    delivery_id UUID NOT NULL,
    from_status TEXT,
    to_status TEXT NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX ix_tracking_events_delivery ON tracking_events(delivery_id, event_id);
