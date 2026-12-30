CREATE TABLE fee_payments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools(id) ON DELETE CASCADE,
    fee_assignment_id BIGINT NOT NULL
        REFERENCES student_fee_assignments(id),
    receipt_number VARCHAR(50) NOT NULL UNIQUE,
    amount NUMERIC(12,2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    reference_number VARCHAR(150),
    notes TEXT,
    payment_date DATE NOT NULL DEFAULT CURRENT_DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    recorded_by_user_id BIGINT NOT NULL REFERENCES users(id),
    voided_by_user_id BIGINT REFERENCES users(id),
    void_reason TEXT,
    voided_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_fee_payment_amount CHECK (amount > 0),
    CONSTRAINT chk_fee_payment_method CHECK (
        payment_method IN (
            'CASH', 'MOBILE_MONEY', 'BANK_TRANSFER',
            'CARD', 'CHEQUE', 'OTHER'
        )
    ),
    CONSTRAINT chk_fee_payment_status CHECK (
        status IN ('COMPLETED', 'VOIDED')
    ),
    CONSTRAINT chk_fee_payment_void CHECK (
        (status = 'COMPLETED'
            AND voided_by_user_id IS NULL
            AND void_reason IS NULL
            AND voided_at IS NULL)
        OR
        (status = 'VOIDED'
            AND voided_by_user_id IS NOT NULL
            AND void_reason IS NOT NULL
            AND voided_at IS NOT NULL)
    )
);

CREATE INDEX idx_fee_payments_school
    ON fee_payments(school_id);

CREATE INDEX idx_fee_payments_assignment
    ON fee_payments(fee_assignment_id);

CREATE INDEX idx_fee_payments_student
    ON fee_payments(school_id, payment_date DESC);

CREATE INDEX idx_fee_payments_status
    ON fee_payments(fee_assignment_id, status);