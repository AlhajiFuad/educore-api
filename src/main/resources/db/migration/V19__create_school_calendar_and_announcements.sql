CREATE TABLE school_calendar_events (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools(id) ON DELETE CASCADE,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    event_type VARCHAR(30) NOT NULL,
    start_at TIMESTAMP NOT NULL,
    end_at TIMESTAMP NOT NULL,
    all_day BOOLEAN NOT NULL DEFAULT FALSE,
    location VARCHAR(255),
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_by BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_calendar_event_dates CHECK (end_at >= start_at),
    CONSTRAINT chk_calendar_event_type CHECK (
        event_type IN (
            'HOLIDAY', 'EXAMINATION', 'SPORTS', 'MEETING',
            'CULTURAL', 'SCHOOL_CLOSED', 'OTHER'
        )
    )
);

CREATE INDEX idx_calendar_events_school_dates
    ON school_calendar_events(school_id, start_at, end_at);

CREATE INDEX idx_calendar_events_published
    ON school_calendar_events(school_id, published);


CREATE TABLE school_announcements (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools(id) ON DELETE CASCADE,
    title VARCHAR(150) NOT NULL,
    content TEXT NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    publish_at TIMESTAMP,
    expires_at TIMESTAMP,
    created_by BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_announcement_dates CHECK (
        expires_at IS NULL
        OR publish_at IS NULL
        OR expires_at > publish_at
    )
);

CREATE INDEX idx_announcements_school
    ON school_announcements(school_id, created_at DESC);

CREATE INDEX idx_announcements_publication
    ON school_announcements(school_id, published, publish_at, expires_at);