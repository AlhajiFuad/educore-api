CREATE TABLE fee_structures (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools(id) ON DELETE CASCADE,
    school_class_id BIGINT NOT NULL REFERENCES school_classes(id) ON DELETE CASCADE,
    academic_year_id BIGINT NOT NULL REFERENCES academic_years(id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL,
    category VARCHAR(30) NOT NULL,
    description TEXT,
    amount NUMERIC(12,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'GHS',
    due_date DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_fee_structure_amount CHECK (amount > 0),
    CONSTRAINT chk_fee_structure_category CHECK (
        category IN (
            'TUITION', 'FEEDING', 'TRANSPORT',
            'BOOKS', 'UNIFORM', 'EXAMINATION', 'OTHER'
        )
    ),
    CONSTRAINT uq_fee_structure_name
        UNIQUE (school_class_id, academic_year_id, name)
);

CREATE INDEX idx_fee_structures_school
    ON fee_structures(school_id);

CREATE INDEX idx_fee_structures_class_year
    ON fee_structures(school_class_id, academic_year_id);