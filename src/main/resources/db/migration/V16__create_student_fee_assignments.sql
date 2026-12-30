
CREATE TABLE student_fee_assignments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    enrollment_id BIGINT NOT NULL REFERENCES student_enrollments(id) ON DELETE CASCADE,
    fee_structure_id BIGINT NOT NULL REFERENCES fee_structures(id),
    fee_amount NUMERIC(12,2) NOT NULL,
    discount_type VARCHAR(20) NOT NULL DEFAULT 'NONE',
    discount_value NUMERIC(12,2) NOT NULL DEFAULT 0,
    discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0,
    amount_due NUMERIC(12,2) NOT NULL,
    waived BOOLEAN NOT NULL DEFAULT FALSE,
    waiver_reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_student_fee_assignment
        UNIQUE (enrollment_id, fee_structure_id),

    CONSTRAINT chk_student_fee_discount_type
        CHECK (discount_type IN ('NONE', 'FIXED', 'PERCENTAGE')),

    CONSTRAINT chk_student_fee_amounts
        CHECK (
            fee_amount > 0
            AND discount_value >= 0
            AND discount_amount >= 0
            AND amount_due >= 0
            AND discount_amount <= fee_amount
            AND amount_due = fee_amount - discount_amount
        ),

    CONSTRAINT chk_student_fee_waiver
        CHECK (
            (waived = FALSE)
            OR (waived = TRUE AND amount_due = 0 AND waiver_reason IS NOT NULL)
        )
);

CREATE INDEX idx_student_fee_assignments_enrollment
    ON student_fee_assignments(enrollment_id);

CREATE INDEX idx_student_fee_assignments_fee_structure
    ON student_fee_assignments(fee_structure_id);
