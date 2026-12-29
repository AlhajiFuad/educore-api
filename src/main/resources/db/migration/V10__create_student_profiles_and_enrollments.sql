CREATE TABLE student_profiles (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    membership_id BIGINT NOT NULL UNIQUE REFERENCES school_memberships(id) ON DELETE CASCADE,
    school_id BIGINT NOT NULL REFERENCES schools(id) ON DELETE CASCADE,
    admission_number VARCHAR(50) NOT NULL,
    date_of_birth DATE,
    gender VARCHAR(20),
    guardian_name VARCHAR(150),
    guardian_phone VARCHAR(30),
    guardian_email VARCHAR(150),
    address TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_student_admission_number UNIQUE (school_id, admission_number)
);

CREATE INDEX idx_student_profiles_school
    ON student_profiles(school_id);

CREATE TABLE student_enrollments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    school_class_id BIGINT NOT NULL REFERENCES school_classes(id),
    academic_year_id BIGINT NOT NULL REFERENCES academic_years(id),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    enrolled_at DATE NOT NULL DEFAULT CURRENT_DATE,
    left_at DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_student_enrollment_status
        CHECK (status IN ('ACTIVE', 'COMPLETED', 'WITHDRAWN')),
    CONSTRAINT chk_student_enrollment_dates
        CHECK (left_at IS NULL OR left_at >= enrolled_at)
);

CREATE UNIQUE INDEX uq_student_active_enrollment_per_year
    ON student_enrollments(student_id, academic_year_id)
    WHERE status = 'ACTIVE';

CREATE INDEX idx_student_enrollments_student
    ON student_enrollments(student_id);

CREATE INDEX idx_student_enrollments_class
    ON student_enrollments(school_class_id);

CREATE INDEX idx_student_enrollments_year
    ON student_enrollments(academic_year_id);
