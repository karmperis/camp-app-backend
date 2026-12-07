-- V6__support_multiple_user_roles_and_google_identities.sql
-- Supports multiple roles per user and external Google identities.
-- All DATETIME(6) values are written and read in UTC by the application.

/*
============================================================================
User-role assignments
============================================================================
Replaces users.role_id with a many-to-many relationship.
*/

CREATE TABLE users_roles
(
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,

    CONSTRAINT pk_users_roles PRIMARY KEY (user_id, role_id),

    CONSTRAINT fk_users_roles_user
        FOREIGN KEY (user_id) REFERENCES users (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_users_roles_role
        FOREIGN KEY (role_id) REFERENCES roles (id)
            ON DELETE RESTRICT,

    INDEX ix_users_roles_role_id (role_id)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- Preserve existing assignments, including those of inactive
-- and soft-deleted users.
INSERT INTO users_roles (user_id, role_id)
SELECT id, role_id
FROM users;

/*
============================================================================
External identities
============================================================================
Local passwords remain in users.password.
This table stores external identities only.

For Google, provider_subject contains the verified OIDC sub claim.
It must never be populated from an email address or unverified client input.

One external identity belongs to exactly one application user.
Each user may link at most one identity per provider.
*/

CREATE TABLE user_identities
(
    id               BIGINT                                NOT NULL AUTO_INCREMENT,
    user_id          BIGINT                                NOT NULL,
    provider         VARCHAR(30) COLLATE utf8mb4_0900_bin  NOT NULL,
    provider_subject VARCHAR(255) COLLATE utf8mb4_0900_bin NOT NULL,
    created_at       DATETIME(6)                           NOT NULL,
    updated_at       DATETIME(6)                           NOT NULL,

    CONSTRAINT pk_user_identities PRIMARY KEY (id),

    CONSTRAINT uk_user_identities_provider_subject
        UNIQUE (provider, provider_subject),

    CONSTRAINT uk_user_identities_user_provider
        UNIQUE (user_id, provider),

    CONSTRAINT fk_user_identities_user
        FOREIGN KEY (user_id) REFERENCES users (id)
            ON DELETE RESTRICT,

    CONSTRAINT chk_user_identities_provider
        CHECK (provider IN ('GOOGLE')),

    CONSTRAINT chk_user_identities_subject_not_blank
        CHECK (CHAR_LENGTH(TRIM(provider_subject)) > 0)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

/*
============================================================================
User account changes
============================================================================
Remove the single-role column after copying its values.
Allow accounts that authenticate exclusively through Google.
Existing password hashes are preserved.
*/

ALTER TABLE users
    DROP FOREIGN KEY fk_users_role,
    DROP INDEX ix_users_role_id,
    DROP COLUMN role_id,
    MODIFY COLUMN password VARCHAR(255) NULL;