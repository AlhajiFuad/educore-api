CREATE TABLE student_report_cards (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools(id),
    academic_term_id BIGINT NOT NULL REFERENCES academic_terms(id),
    student_enrollment_id BIGINT NOT NULL REFERENCES student_enrollments(id),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    total_score NUMERIC(10,2) NOT NULL DEFAULT 0,
    total_max_score NUMERIC(10,2) NOT NULL DEFAULT 0,
    overall_percentage NUMERIC(5,2) NOT NULL DEFAULT 0,
    overall_grade VARCHAR(20),
    overall_remark VARCHAR(255),
    teacher_remark TEXT,
    headteacher_remark TEXT,
    generated_by BIGINT NOT NULL REFERENCES users(id),
    published_by BIGINT REFERENCES users(id),
    generated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_report_card_status
        CHECK (status IN ('DRAFT', 'PUBLISHED')),
    CONSTRAINT uq_report_card_enrollment_term
        UNIQUE (student_enrollment_id, academic_term_id),
    CONSTRAINT chk_report_card_scores
        CHECK (total_score >= 0 AND total_max_score >= 0)
);

CREATE INDEX idx_report_cards_school_term
    ON student_report_cards(school_id, academic_term_id);

CREATE INDEX idx_report_cards_enrollment
    ON student_report_cards(student_enrollment_id);

CREATE TABLE student_report_card_subjects (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    report_card_id BIGINT NOT NULL
        REFERENCES student_report_cards(id) ON DELETE CASCADE,
    subject_id BIGINT NOT NULL REFERENCES subjects(id),
    subject_name_snapshot VARCHAR(150) NOT NULL,
    subject_code_snapshot VARCHAR(50),
    assessment_count INTEGER NOT NULL DEFAULT 0,
    total_score NUMERIC(10,2) NOT NULL,
    total_max_score NUMERIC(10,2) NOT NULL,
    percentage NUMERIC(5,2) NOT NULL,
    grade VARCHAR(20),
    remark VARCHAR(255),
    CONSTRAINT uq_report_card_subject
        UNIQUE (report_card_id, subject_id),
    CONSTRAINT chk_report_card_subject_scores
        CHECK (
            assessment_count >= 0
            AND total_score >= 0
            AND total_max_score > 0
        )
);

CREATE INDEX idx_report_card_subjects_report
    ON student_report_card_subjects(report_card_id);
