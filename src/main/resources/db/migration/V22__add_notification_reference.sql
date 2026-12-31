ALTER TABLE school_notifications
ADD COLUMN related_entity_id BIGINT;

CREATE INDEX idx_school_notifications_fee_reminder
ON school_notifications (
    school_id,
    recipient_membership_id,
    type,
    related_entity_id
);
