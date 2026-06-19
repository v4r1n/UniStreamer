CREATE TABLE IF NOT EXISTS creator_account (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    minecraft_uuid CHAR(36) NOT NULL,
    platform VARCHAR(32) NOT NULL,
    platform_account_id VARCHAR(128) NOT NULL,
    platform_login VARCHAR(128) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    access_token_cipher TEXT NOT NULL,
    refresh_token_cipher TEXT NOT NULL,
    token_expires_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_creator_platform_account (platform, platform_account_id),
    UNIQUE KEY uq_creator_uuid_platform (minecraft_uuid, platform)
);

CREATE TABLE IF NOT EXISTS live_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    creator_account_id BIGINT NOT NULL,
    platform VARCHAR(32) NOT NULL,
    platform_session_id VARCHAR(160) NOT NULL,
    started_at TIMESTAMP NOT NULL,
    ended_at TIMESTAMP NULL,
    status VARCHAR(32) NOT NULL,
    last_seen_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_live_platform_session (platform, platform_session_id),
    INDEX ix_live_creator_status (creator_account_id, status),
    CONSTRAINT fk_live_creator FOREIGN KEY (creator_account_id) REFERENCES creator_account(id)
);

CREATE TABLE IF NOT EXISTS reward_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    rule_key VARCHAR(128) NOT NULL,
    platform VARCHAR(32) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    minimum_live_seconds BIGINT NOT NULL DEFAULT 7200,
    cooldown_policy VARCHAR(32) NOT NULL DEFAULT 'DAILY',
    command_template TEXT NOT NULL,
    auto_approve BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_reward_rule_key (rule_key)
);

CREATE TABLE IF NOT EXISTS creator_reward (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    creator_account_id BIGINT NOT NULL,
    live_session_id BIGINT NOT NULL,
    reward_rule_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    period_key VARCHAR(64) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_reward_session_rule (live_session_id, reward_rule_id),
    UNIQUE KEY uq_reward_period (creator_account_id, reward_rule_id, period_key),
    CONSTRAINT fk_reward_creator FOREIGN KEY (creator_account_id) REFERENCES creator_account(id),
    CONSTRAINT fk_reward_session FOREIGN KEY (live_session_id) REFERENCES live_session(id),
    CONSTRAINT fk_reward_rule FOREIGN KEY (reward_rule_id) REFERENCES reward_rule(id)
);

CREATE TABLE IF NOT EXISTS reward_delivery (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    creator_reward_id BIGINT NOT NULL,
    minecraft_uuid CHAR(36) NOT NULL,
    status VARCHAR(32) NOT NULL,
    command_template TEXT NOT NULL,
    claimed_by_server VARCHAR(128) NULL,
    claimed_at TIMESTAMP NULL,
    delivered_at TIMESTAMP NULL,
    failure_reason TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_delivery_reward (creator_reward_id),
    INDEX ix_delivery_claim (minecraft_uuid, status),
    CONSTRAINT fk_delivery_reward FOREIGN KEY (creator_reward_id) REFERENCES creator_reward(id)
);

CREATE TABLE IF NOT EXISTS audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_type VARCHAR(96) NOT NULL,
    actor VARCHAR(128) NULL,
    subject VARCHAR(160) NULL,
    result VARCHAR(64) NOT NULL,
    metadata TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX ix_audit_created (created_at)
);
