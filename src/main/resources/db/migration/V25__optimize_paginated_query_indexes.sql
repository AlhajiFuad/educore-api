-- Optimize unread notification pagination by recipient and creation date.
DROP INDEX IF EXISTS idx_school_notifications_unread;

CREATE INDEX idx_notifications_unread_created
    ON school_notifications (
        school_id,
        recipient_membership_id,
        is_read,
        created_at DESC
    );

-- Optimize timetable pagination by class, day, start time and ID.
DROP INDEX IF EXISTS idx_timetable_class_day;

CREATE INDEX idx_timetable_class_schedule
    ON timetable_entries (
        school_class_id,
        day_of_week,
        start_time,
        id
    );

-- Optimize school-wide fee payment pagination.
DROP INDEX IF EXISTS idx_fee_payments_student;

CREATE INDEX idx_fee_payments_school_page
    ON fee_payments (
        school_id,
        payment_date DESC,
        created_at DESC,
        id DESC
    );

-- Optimize fee-assignment payment pagination.
DROP INDEX IF EXISTS idx_fee_payments_assignment;

CREATE INDEX idx_fee_payments_assignment_page
    ON fee_payments (
        fee_assignment_id,
        school_id,
        payment_date DESC,
        created_at DESC,
        id DESC
    );
