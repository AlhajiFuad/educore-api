CREATE TABLE teacher_profiles (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    membership_id BIGINT NOT NULL UNIQUE,

    employee_number VARCHAR(50),
    qualification VARCHAR(150),
    specialization VARCHAR(150),
    employment_date DATE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_teacher_profiles_membership
        FOREIGN KEY (membership_id)
        REFERENCES school_memberships(id)
        ON DELETE CASCADE
);