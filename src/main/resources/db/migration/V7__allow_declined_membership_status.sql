ALTER TABLE school_memberships
DROP CONSTRAINT school_memberships_status_check;

ALTER TABLE school_memberships
ADD CONSTRAINT school_memberships_status_check
CHECK (
    status IN (
        'INVITED',
        'ACTIVE',
        'SUSPENDED',
        'DECLINED'
    )
);