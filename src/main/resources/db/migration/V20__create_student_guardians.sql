CREATE TABLE student_guardians (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    parent_membership_id BIGINT NOT NULL
        REFERENCES school_memberships(id) ON DELETE CASCADE,

    relationship VARCHAR(30) NOT NULL
        CHECK (relationship IN (
            'MOTHER', 'FATHER', 'GUARDIAN',
            'GRANDPARENT', 'AUNT', 'UNCLE', 'OTHER'
        )),

    is_primary_contact BOOLEAN NOT NULL DEFAULT FALSE,
    is_emergency_contact BOOLEAN NOT NULL DEFAULT FALSE,
    can_access_portal BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_student_guardian
        UNIQUE (student_id, parent_membership_id)
);

CREATE INDEX idx_student_guardians_school
    ON student_guardians(school_id);

CREATE INDEX idx_student_guardians_student
    ON student_guardians(student_id);

CREATE INDEX idx_student_guardians_parent
    ON student_guardians(parent_membership_id);