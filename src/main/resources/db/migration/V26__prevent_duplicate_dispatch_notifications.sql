-- Prevent concurrent announcement and fee-reminder dispatches
-- from creating duplicate notifications for the same recipient and entity.

DROP INDEX IF EXISTS idx_school_notifications_fee_reminder;

CREATE UNIQUE INDEX idx_school_notifications_dispatch_unique
    ON school_notifications (
        school_id,
        recipient_membership_id,
        type,
        related_entity_id
    )
    WHERE type IN ('ANNOUNCEMENT', 'FEE_REMINDER')
      AND related_entity_id IS NOT NULL;
