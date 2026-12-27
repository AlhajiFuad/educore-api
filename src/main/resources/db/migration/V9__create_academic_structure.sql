CREATE TABLE academic_years (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools(id) ON DELETE CASCADE,
    name VARCHAR(50) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_academic_year_dates
        CHECK (end_date > start_date),

    CONSTRAINT uq_academic_year_name
        UNIQUE (school_id, name)
);

CREATE UNIQUE INDEX uq_one_active_academic_year_per_school
ON academic_years(school_id)
WHERE is_active = TRUE;


CREATE TABLE academic_terms (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    academic_year_id BIGINT NOT NULL
        REFERENCES academic_years(id) ON DELETE CASCADE,
    name VARCHAR(50) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_academic_term_dates
        CHECK (end_date > start_date),

    CONSTRAINT uq_academic_term_name
        UNIQUE (academic_year_id, name)
);


CREATE TABLE school_classes (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools(id) ON DELETE CASCADE,
    academic_year_id BIGINT NOT NULL
        REFERENCES academic_years(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    level VARCHAR(50) NOT NULL,
    stream VARCHAR(50),
    class_teacher_id BIGINT
        REFERENCES teacher_profiles(id) ON DELETE SET NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_school_class
        UNIQUE (academic_year_id, name, stream)
);

CREATE INDEX idx_academic_years_school
ON academic_years(school_id);

CREATE INDEX idx_academic_terms_year
ON academic_terms(academic_year_id);

CREATE INDEX idx_school_classes_school
ON school_classes(school_id);

CREATE INDEX idx_school_classes_year
ON school_classes(academic_year_id);