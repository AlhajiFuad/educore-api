-- Remove the existing case-sensitive unique constraint.
ALTER TABLE schools
DROP CONSTRAINT schools_email_key;

-- Enforce uniqueness without considering letter case.
CREATE UNIQUE INDEX schools_email_lower_unique_idx
ON schools (LOWER(email));
