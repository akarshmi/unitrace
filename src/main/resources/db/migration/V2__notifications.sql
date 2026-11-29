CREATE TABLE notifications (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient_id   UUID NOT NULL REFERENCES users(id),
    type           VARCHAR(30) NOT NULL,
    title          VARCHAR(150) NOT NULL,
    message        VARCHAR(1000) NOT NULL,
    reference_id   UUID,
    link           VARCHAR(255) NOT NULL,
    event_key      VARCHAR(255) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    read_at        TIMESTAMPTZ,
    CONSTRAINT uk_notification_event_recipient UNIQUE (event_key, recipient_id)
);

CREATE INDEX idx_notifications_recipient_created
    ON notifications (recipient_id, created_at DESC);
