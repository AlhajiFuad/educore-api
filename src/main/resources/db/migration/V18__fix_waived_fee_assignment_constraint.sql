
ALTER TABLE student_fee_assignments
DROP CONSTRAINT chk_student_fee_amounts;

ALTER TABLE student_fee_assignments
ADD CONSTRAINT chk_student_fee_amounts CHECK (
    fee_amount > 0
    AND discount_value >= 0
    AND discount_amount >= 0
    AND amount_due >= 0
    AND discount_amount <= fee_amount
    AND (
        (waived = FALSE AND amount_due = fee_amount - discount_amount)
        OR
        (waived = TRUE AND amount_due = 0)
    )
);
