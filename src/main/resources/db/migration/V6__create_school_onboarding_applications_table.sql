CREATE TABLE school_onboarding_applications (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    school_id BIGINT NOT NULL,

    admin_full_name VARCHAR(150) NOT NULL,
    admin_email VARCHAR(150) NOT NULL,

    submitted_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    reviewed_at TIMESTAMP WITH TIME ZONE,

    reviewed_by BIGINT,

    rejection_reason TEXT,

    CONSTRAINT school_onboarding_applications_school_fk
        FOREIGN KEY (school_id)
        REFERENCES schools(id)
        ON DELETE CASCADE,

    CONSTRAINT school_onboarding_applications_school_unique
        UNIQUE (school_id),

    CONSTRAINT school_onboarding_applications_reviewer_fk
        FOREIGN KEY (reviewed_by)
        REFERENCES users(id)
        ON DELETE SET NULL,

    CONSTRAINT school_onboarding_admin_name_not_blank
        CHECK (LENGTH(TRIM(admin_full_name)) > 0),

    CONSTRAINT school_onboarding_admin_email_not_blank
        CHECK (LENGTH(TRIM(admin_email)) > 0)
);

CREATE INDEX school_onboarding_applications_admin_email_idx
ON school_onboarding_applications (LOWER(admin_email));

CREATE INDEX school_onboarding_applications_submitted_at_idx
ON school_onboarding_applications (submitted_at);
