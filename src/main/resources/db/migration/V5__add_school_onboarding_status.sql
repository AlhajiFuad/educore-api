ALTER TABLE schools
ADD COLUMN onboarding_status VARCHAR(20)
NOT NULL DEFAULT 'ACTIVE';

ALTER TABLE schools
ADD COLUMN approved_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE schools
ADD COLUMN approved_by BIGINT;

ALTER TABLE schools
ADD CONSTRAINT schools_onboarding_status_check
CHECK (
    onboarding_status IN ('PENDING', 'ACTIVE', 'REJECTED')
);

ALTER TABLE schools
ADD CONSTRAINT schools_approved_by_fk
FOREIGN KEY (approved_by)
REFERENCES users(id)
ON DELETE SET NULL;

CREATE INDEX schools_onboarding_status_idx
ON schools(onboarding_status);