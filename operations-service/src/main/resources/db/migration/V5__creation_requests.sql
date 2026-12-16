CREATE TABLE creation_requests (
    actor_id UUID NOT NULL REFERENCES users(id),
    request_id UUID NOT NULL,
    resource_id UUID NOT NULL,
    PRIMARY KEY (actor_id, request_id)
);
