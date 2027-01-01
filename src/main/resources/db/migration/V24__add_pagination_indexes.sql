-- Support paginated school membership listing.
CREATE INDEX idx_memberships_school_created
    ON school_memberships (school_id, created_at DESC, id DESC);

-- Support paginated guardian listing for a student within a school.
CREATE INDEX idx_guardians_student_school_created
    ON student_guardians (student_id, school_id, created_at ASC, id ASC);
