-- users table, mapped 1:1 to the User @Entity so that
-- spring.jpa.hibernate.ddl-auto=validate passes against it.
-- Column names follow the entity's @Column(name=...) values; where none is
-- given, Spring's snake_case naming strategy applies (username, role).

CREATE TABLE users (
    id                     varchar(36)  NOT NULL,
    email                  varchar(255) NOT NULL,
    password               varchar(255) NOT NULL,
    username               varchar(30),
    first_name             varchar(50)  NOT NULL,
    last_name              varchar(50)  NOT NULL,
    phone_number           varchar(20),
    face_enrolled          boolean      NOT NULL,
    face_id                varchar(255),
    enabled                boolean      NOT NULL,
    locked                 boolean      NOT NULL,
    email_verified         boolean      NOT NULL,
    two_factor_enabled     boolean      NOT NULL,
    created_at             timestamp    NOT NULL,
    updated_at             timestamp,
    deactivated_at         timestamp,
    last_login             timestamp,
    locked_at              timestamp,
    last_login_at          timestamp,
    failed_login_attempts  integer,
    locked_until           timestamp,
    password_changed_at    timestamp,
    email_verified_at      timestamp,
    biometric_enabled      boolean,
    mfa_enabled            boolean,
    status                 varchar(255) NOT NULL,
    role                   varchar(255),
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email    UNIQUE (email),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_face_id  UNIQUE (face_id)
);

CREATE INDEX idx_user_created_at ON users (created_at);

-- @ElementCollection Set<String> roles -> user_roles (user_id, role)
CREATE TABLE user_roles (
    user_id varchar(36) NOT NULL,
    role    varchar(255),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id)
);