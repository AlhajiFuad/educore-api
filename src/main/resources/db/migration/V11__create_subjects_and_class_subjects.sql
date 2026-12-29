CREATE TABLE subjects (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools(id) ON DELETE CASCADE,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uq_subject_code_per_school
    ON subjects (school_id, LOWER(code));

CREATE UNIQUE INDEX uq_subject_name_per_school
    ON subjects (school_id, LOWER(name));

CREATE INDEX idx_subjects_school
    ON subjects(school_id);


CREATE TABLE class_subjects (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_class_id BIGINT NOT NULL
        REFERENCES school_classes(id) ON DELETE CASCADE,
    subject_id BIGINT NOT NULL
        REFERENCES subjects(id) ON DELETE CASCADE,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_class_subject
        UNIQUE (school_class_id, subject_id)
);

CREATE INDEX idx_class_subjects_class
    ON class_subjects(school_class_id);

CREATE INDEX idx_class_subjects_subject
    ON class_subjects(subject_id);