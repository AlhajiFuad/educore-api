
CREATE TABLE assessments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    class_subject_id BIGINT NOT NULL
        REFERENCES class_subjects(id) ON DELETE CASCADE,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    assessment_type VARCHAR(30) NOT NULL,
    assessment_date DATE NOT NULL,
    max_score NUMERIC(8,2) NOT NULL,
    created_by BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_assessment_type CHECK (
        assessment_type IN (
            'QUIZ', 'CLASS_TEST', 'ASSIGNMENT',
            'PROJECT', 'EXAM'
        )
    ),
    CONSTRAINT chk_assessment_max_score CHECK (max_score > 0)
);

CREATE INDEX idx_assessments_class_subject
    ON assessments(class_subject_id);

CREATE INDEX idx_assessments_date
    ON assessments(assessment_date);


CREATE TABLE assessment_scores (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_id BIGINT NOT NULL
        REFERENCES assessments(id) ON DELETE CASCADE,
    student_enrollment_id BIGINT NOT NULL
        REFERENCES student_enrollments(id) ON DELETE CASCADE,
    score NUMERIC(8,2) NOT NULL,
    recorded_by BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_assessment_student
        UNIQUE (assessment_id, student_enrollment_id),
    CONSTRAINT chk_assessment_score CHECK (score >= 0)
);

CREATE INDEX idx_assessment_scores_enrollment
    ON assessment_scores(student_enrollment_id);


CREATE TABLE grading_bands (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL
        REFERENCES schools(id) ON DELETE CASCADE,
    grade VARCHAR(10) NOT NULL,
    minimum_percentage NUMERIC(5,2) NOT NULL,
    maximum_percentage NUMERIC(5,2) NOT NULL,
    remark VARCHAR(150) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_grading_band_school_grade
        UNIQUE (school_id, grade),
    CONSTRAINT chk_grading_band_range CHECK (
        minimum_percentage >= 0
        AND maximum_percentage <= 100
        AND minimum_percentage <= maximum_percentage
    )
);

CREATE INDEX idx_grading_bands_school
    ON grading_bands(school_id);
