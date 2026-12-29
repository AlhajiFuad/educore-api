
CREATE TABLE timetable_entries (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_class_id BIGINT NOT NULL
        REFERENCES school_classes(id) ON DELETE CASCADE,
    class_subject_id BIGINT NOT NULL
        REFERENCES class_subjects(id) ON DELETE CASCADE,
    teacher_profile_id BIGINT
        REFERENCES teacher_profiles(id) ON DELETE SET NULL,
    day_of_week VARCHAR(15) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    room VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_timetable_time CHECK (start_time < end_time)
);

CREATE INDEX idx_timetable_class_day
    ON timetable_entries(school_class_id, day_of_week);

CREATE INDEX idx_timetable_teacher_day
    ON timetable_entries(teacher_profile_id, day_of_week);

CREATE INDEX idx_timetable_class_subject
    ON timetable_entries(class_subject_id);
