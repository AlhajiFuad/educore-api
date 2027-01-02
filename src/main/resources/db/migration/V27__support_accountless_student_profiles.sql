ALTER TABLE student_profiles ADD COLUMN full_name VARCHAR(150);

UPDATE student_profiles sp
SET full_name = u.full_name
FROM school_memberships sm
JOIN users u ON u.id = sm.user_id
WHERE sp.membership_id = sm.id;

ALTER TABLE student_profiles ALTER COLUMN full_name SET NOT NULL;

ALTER TABLE student_profiles
    DROP CONSTRAINT student_profiles_membership_id_fkey;

ALTER TABLE student_profiles ALTER COLUMN membership_id DROP NOT NULL;

ALTER TABLE student_profiles
    ADD CONSTRAINT student_profiles_membership_id_fkey
    FOREIGN KEY (membership_id)
    REFERENCES school_memberships(id)
    ON DELETE SET NULL;

CREATE OR REPLACE FUNCTION populate_student_profile_full_name()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.full_name IS NULL AND NEW.membership_id IS NOT NULL THEN
        SELECT u.full_name INTO NEW.full_name
        FROM school_memberships sm
        JOIN users u ON u.id = sm.user_id
        WHERE sm.id = NEW.membership_id;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_populate_student_profile_full_name
BEFORE INSERT OR UPDATE OF membership_id, full_name
ON student_profiles
FOR EACH ROW
EXECUTE FUNCTION populate_student_profile_full_name();
