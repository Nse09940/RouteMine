ALTER TABLE delivery_events ADD COLUMN published_at TIMESTAMPTZ;

CREATE INDEX ix_delivery_events_pending ON delivery_events(id) WHERE published_at IS NULL;
