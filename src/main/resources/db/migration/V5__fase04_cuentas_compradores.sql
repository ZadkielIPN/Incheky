ALTER TABLE usuarios
    ADD COLUMN email_verificado boolean NOT NULL DEFAULT true,
    ADD COLUMN credential_version int NOT NULL DEFAULT 0;

CREATE TABLE account_action_tokens (
    id bigint NOT NULL AUTO_INCREMENT,
    token_hash varchar(64) NOT NULL,
    purpose varchar(32) NOT NULL,
    usuario_id bigint NOT NULL,
    expires_at datetime(6) NOT NULL,
    created_at datetime(6) NOT NULL,
    consumed_at datetime(6) NULL,
    revoked_at datetime(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_account_action_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_account_action_tokens_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB;

CREATE INDEX idx_account_action_tokens_usuario_purpose
    ON account_action_tokens (usuario_id, purpose, consumed_at, revoked_at);
CREATE INDEX idx_account_action_tokens_expiration
    ON account_action_tokens (expires_at);

CREATE TABLE auth_rate_limit_windows (
    bucket_hash char(64) NOT NULL,
    window_start datetime(6) NOT NULL,
    request_count int NOT NULL,
    PRIMARY KEY (bucket_hash, window_start)
) ENGINE=InnoDB;

CREATE INDEX idx_auth_rate_limit_window_start
    ON auth_rate_limit_windows (window_start);
