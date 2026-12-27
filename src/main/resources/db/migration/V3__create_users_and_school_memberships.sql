-- ============================================
-- V3: Users and School Memberships
-- ============================================

-- 1. Users
CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    full_name VARCHAR(150) NOT NULL,

    email VARCHAR(150) NOT NULL,

    password_hash VARCHAR(255) NOT NULL,

    platform_role VARCHAR(30),

    enabled BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT users_full_name_not_blank
        CHECK (LENGTH(TRIM(full_name)) > 0),

    CONSTRAINT users_email_not_blank
        CHECK (LENGTH(TRIM(email)) > 0),

    CONSTRAINT users_platform_role_check
        CHECK (
            platform_role IS NULL
            OR platform_role = 'PLATFORM_ADMIN'
        )
);

-- Email addresses must be unique regardless of capitalization.
CREATE UNIQUE INDEX users_email_lower_unique_idx
ON users (LOWER(email));


-- 2. School memberships
CREATE TABLE school_memberships (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    school_id BIGINT NOT NULL,

    role VARCHAR(30) NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT school_memberships_user_fk
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT school_memberships_school_fk
        FOREIGN KEY (school_id)
        REFERENCES schools(id)
        ON DELETE RESTRICT,

    CONSTRAINT school_memberships_role_check
        CHECK (
            role IN (
                'SCHOOL_ADMIN',
                'TEACHER',
                'STUDENT',
                'PARENT'
            )
        ),

    CONSTRAINT school_memberships_status_check
        CHECK (
            status IN (
                'INVITED',
                'ACTIVE',
                'SUSPENDED'
            )
        ),

    CONSTRAINT school_memberships_unique_user_school
        UNIQUE (user_id, school_id)
);


-- 3. Indexes for common membership lookups
CREATE INDEX school_memberships_user_id_idx
ON school_memberships(user_id);

CREATE INDEX school_memberships_school_id_idx
ON school_memberships(school_id);

CREATE INDEX school_memberships_school_role_idx
ON school_memberships(school_id, role);