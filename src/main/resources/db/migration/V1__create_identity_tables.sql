CREATE TABLE IDENTITY_APP.users (
    id RAW(16) PRIMARY KEY,
    email VARCHAR2(255 CHAR) UNIQUE NOT NULL,
    password VARCHAR2(255 CHAR) NOT NULL,
    name VARCHAR2(255 CHAR) NOT NULL,
    roles VARCHAR2(255 CHAR) NOT NULL,
    failed_attempts NUMBER(10) DEFAULT 0 NOT NULL,
    lock_expired_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IDENTITY_APP.refresh_tokens (
    id RAW(16) PRIMARY KEY,
    token_hash VARCHAR2(64 CHAR) UNIQUE NOT NULL,
    user_id RAW(16) NOT NULL,
    expiry_date TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked BOOLEAN DEFAULT FALSE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_refresh_tokens_user
        FOREIGN KEY (user_id)
        REFERENCES IDENTITY_APP.users(id)
        ON DELETE CASCADE
);

CREATE TABLE IDENTITY_APP.jwt_signing_key (
    id NUMBER(10) PRIMARY KEY,
    key_id RAW(16),
    public_key VARCHAR2(1024 CHAR),
    private_key VARCHAR2(4000 CHAR),
    rotated_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE
        DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE
        DEFAULT CURRENT_TIMESTAMP NOT NULL,

    CONSTRAINT chk_jwt_signing_key_id
        CHECK (id = 1),

    CONSTRAINT jwt_signing_key_complete
        CHECK (
            (
                key_id IS NULL
                AND public_key IS NULL
                AND private_key IS NULL
                AND rotated_at IS NULL
            )
            OR
            (
                key_id IS NOT NULL
                AND public_key IS NOT NULL
                AND private_key IS NOT NULL
                AND rotated_at IS NOT NULL
            )
        )
);

INSERT INTO IDENTITY_APP.jwt_signing_key (id)
VALUES (1);
