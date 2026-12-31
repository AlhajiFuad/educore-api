CREATE TABLE school_notifications (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools(id) ON DELETE CASCADE,
    recipient_membership_id BIGINT NOT NULL
        REFERENCES school_memberships(id) ON DELETE CASCADE,
    student_id BIGINT REFERENCES student_profiles(id) ON DELETE SET NULL,
    type VARCHAR(40) NOT NULL
        CHECK (type IN (
            'ANNOUNCEMENT',
            'ATTENDANCE',
            'ASSESSMENT_RESULT',
            'FEE_PAYMENT',
            'FEE_REMINDER'
        )),
    title VARCHAR(180) NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_school_notifications_recipient
    ON school_notifications(school_id, recipient_membership_id, created_at DESC);

CREATE INDEX idx_school_notifications_unread
    ON school_notifications(school_id, recipient_membership_id, is_read);
