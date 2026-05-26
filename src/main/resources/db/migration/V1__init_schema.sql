-- V1: Initialize core schema for AI API Gateway
-- Compatible with: MySQL 8.0+, H2 (MySQL mode)

-- ============================================
-- users: multi-tenant user system
-- ============================================
CREATE TABLE users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password      VARCHAR(255) NOT NULL,
    display_name  VARCHAR(100),
    email         VARCHAR(100) UNIQUE,
    role          INT      NOT NULL DEFAULT 2 COMMENT '0=root, 1=admin, 2=user',
    status        INT      NOT NULL DEFAULT 1 COMMENT '0=disabled, 1=enabled',
    quota         BIGINT       NOT NULL DEFAULT 0 COMMENT 'remaining quota',
    used_quota    BIGINT       NOT NULL DEFAULT 0 COMMENT 'total consumed',
    request_count BIGINT       NOT NULL DEFAULT 0 COMMENT 'total API calls',
    user_group    VARCHAR(64)  NOT NULL DEFAULT 'default' COMMENT 'channel routing group',
    access_token  CHAR(32)     UNIQUE COMMENT 'system management token',
    -- OAuth bindings
    github_id     VARCHAR(64),
    wechat_id     VARCHAR(128),
    -- Affiliate
    aff_code      VARCHAR(32)  UNIQUE,
    aff_count     INT          NOT NULL DEFAULT 0,
    aff_quota     INT          NOT NULL DEFAULT 0,
    inviter_id    BIGINT,
    -- Preferences
    setting       TEXT COMMENT 'JSON: sidebar config, preferences',
    remark        VARCHAR(255),
    created_at    BIGINT       NOT NULL DEFAULT 0 COMMENT 'unix millis',
    last_login_at BIGINT       NOT NULL DEFAULT 0,
    deleted_at    DATETIME     NULL DEFAULT NULL
);

CREATE INDEX idx_users_inviter ON users(inviter_id);
CREATE INDEX idx_users_deleted ON users(deleted_at);

-- ============================================
-- tokens: API access keys (sk-xxx)
-- ============================================
CREATE TABLE tokens (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT       NOT NULL,
    token_key           VARCHAR(128) NOT NULL UNIQUE COMMENT 'sk-xxx key',
    name                VARCHAR(100) COMMENT 'human-readable label',
    status              INT      NOT NULL DEFAULT 1 COMMENT '1=enabled, 2=exhausted, 3=expired',
    accessed_at         BIGINT       NOT NULL DEFAULT 0,
    expired_at          BIGINT       NOT NULL DEFAULT -1 COMMENT '-1 = never expires',
    remain_quota        BIGINT       NOT NULL DEFAULT 0,
    unlimited_quota     BOOLEAN      NOT NULL DEFAULT FALSE,
    model_limits_enabled BOOLEAN     NOT NULL DEFAULT FALSE,
    model_limits        TEXT,
    allow_ips           VARCHAR(1024),
    used_quota          BIGINT       NOT NULL DEFAULT 0,
    token_group         VARCHAR(64)  NOT NULL DEFAULT '',
    cross_group_retry   BOOLEAN      NOT NULL DEFAULT FALSE,
    deleted_at          DATETIME     NULL DEFAULT NULL,
    CONSTRAINT fk_tokens_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_tokens_user ON tokens(user_id);
CREATE INDEX idx_tokens_key ON tokens(token_key);
CREATE INDEX idx_tokens_deleted ON tokens(deleted_at);

-- ============================================
-- channels: upstream AI provider connections
-- ============================================
CREATE TABLE channels (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    type             INT          NOT NULL COMMENT '1=OpenAI, 14=Claude, 24=Gemini, 43=DeepSeek, etc.',
    channel_key      TEXT         NOT NULL COMMENT 'API key(s), JSON for multi-key',
    name             VARCHAR(100),
    status           INT      NOT NULL DEFAULT 1 COMMENT '1=enabled, 2=disabled',
    weight           INT          NOT NULL DEFAULT 0 COMMENT 'load-balancing weight',
    base_url         VARCHAR(255) COMMENT 'custom endpoint override',
    models           TEXT         COMMENT 'comma-separated model list',
    model_mapping    TEXT         COMMENT 'JSON model name mapping',
    channel_group    VARCHAR(64)  NOT NULL DEFAULT 'default',
    priority         BIGINT       NOT NULL DEFAULT 0 COMMENT 'higher = preferred',
    auto_ban         INT      NOT NULL DEFAULT 1 COMMENT 'auto-disable on failure',
    balance          DECIMAL(10,4) COMMENT 'account balance (USD)',
    balance_updated_at BIGINT,
    used_quota       BIGINT       NOT NULL DEFAULT 0,
    response_time    INT          NOT NULL DEFAULT 0 COMMENT 'avg response ms',
    tested_at        BIGINT,
    test_model       VARCHAR(100),
    tag              VARCHAR(64),
    setting          TEXT         COMMENT 'JSON extra settings',
    header_override  TEXT         COMMENT 'JSON header overrides',
    status_code_mapping VARCHAR(1024),
    other_info       TEXT         COMMENT 'JSON metadata',
    remark           VARCHAR(255),
    created_at       BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX idx_channels_type ON channels(type);
CREATE INDEX idx_channels_status ON channels(status);
CREATE INDEX idx_channels_group ON channels(channel_group);
CREATE INDEX idx_channels_tag ON channels(tag);

-- ============================================
-- channel_abilities: channel-model binding
-- ============================================
CREATE TABLE channel_abilities (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    channel_id BIGINT       NOT NULL,
    ability_group  VARCHAR(64)  NOT NULL DEFAULT '',
    model      VARCHAR(100) NOT NULL,
    enabled    BOOLEAN      NOT NULL DEFAULT TRUE,
    FOREIGN KEY (channel_id) REFERENCES channels(id) ON DELETE CASCADE
);

CREATE INDEX idx_abilities_channel ON channel_abilities(channel_id);

-- ============================================
-- logs: request/consumption audit trail
-- ============================================
CREATE TABLE logs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT,
    created_at      BIGINT       NOT NULL DEFAULT 0,
    type            INT      NOT NULL DEFAULT 0 COMMENT '0=unknown, 1=topup, 2=consume, 3=manage, 4=system, 5=error, 6=refund',
    content         TEXT,
    username        VARCHAR(50),
    token_name      VARCHAR(100),
    model_name      VARCHAR(100),
    quota           INT          NOT NULL DEFAULT 0 COMMENT 'tokens consumed/refunded',
    prompt_tokens   INT          NOT NULL DEFAULT 0,
    completion_tokens INT        NOT NULL DEFAULT 0,
    use_time        INT          NOT NULL DEFAULT 0 COMMENT 'request duration ms',
    is_stream       BOOLEAN      NOT NULL DEFAULT FALSE,
    channel_id      BIGINT,
    channel_name    VARCHAR(100),
    token_id        BIGINT,
    log_group       VARCHAR(64),
    ip              VARCHAR(45),
    request_id      VARCHAR(64),
    other           TEXT
);

CREATE INDEX idx_logs_user ON logs(user_id);
CREATE INDEX idx_logs_created ON logs(created_at);
CREATE INDEX idx_logs_type ON logs(type);
CREATE INDEX idx_logs_model ON logs(model_name);
CREATE INDEX idx_logs_token_id ON logs(token_id);
CREATE INDEX idx_logs_channel ON logs(channel_id);

-- ============================================
-- options: key-value system configuration
-- ============================================
CREATE TABLE options (
    option_key   VARCHAR(128) PRIMARY KEY,
    option_value TEXT
);

-- ============================================
-- redemptions: redeemable codes
-- ============================================
CREATE TABLE redemptions (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT       NOT NULL COMMENT 'creator',
    redeem_key    CHAR(32)     NOT NULL UNIQUE,
    status        INT      NOT NULL DEFAULT 1 COMMENT '1=active, 2=used, 3=expired',
    name          VARCHAR(100),
    quota         INT          NOT NULL DEFAULT 100,
    created_at    BIGINT       NOT NULL DEFAULT 0,
    redeemed_at   BIGINT,
    used_user_id  BIGINT,
    expired_at    BIGINT       NOT NULL DEFAULT 0 COMMENT '0 = never',
    deleted_at    DATETIME     NULL DEFAULT NULL,
    FOREIGN KEY (used_user_id) REFERENCES users(id)
);

CREATE INDEX idx_redemptions_key ON redemptions(redeem_key);
CREATE INDEX idx_redemptions_deleted ON redemptions(deleted_at);

-- ============================================
-- top_ups: payment records
-- ============================================
CREATE TABLE top_ups (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT       NOT NULL,
    amount        BIGINT       NOT NULL COMMENT 'tokens purchased',
    money         DECIMAL(10,2) NOT NULL COMMENT 'amount paid',
    trade_no      VARCHAR(255) NOT NULL UNIQUE,
    payment_method VARCHAR(50),
    create_at     BIGINT       NOT NULL DEFAULT 0,
    complete_at   BIGINT,
    status        VARCHAR(20)  NOT NULL DEFAULT 'pending',
    FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_topups_user ON top_ups(user_id);
CREATE INDEX idx_topups_trade ON top_ups(trade_no);

-- ============================================
-- setup: system initialization tracker
-- ============================================
CREATE TABLE setup (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    version         VARCHAR(32) NOT NULL,
    initialized_at  BIGINT      NOT NULL DEFAULT 0
);

-- ============================================
-- checkins: daily check-in records
-- ============================================
CREATE TABLE checkins (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT NOT NULL,
    checkin_at BIGINT NOT NULL COMMENT 'unix millis of check-in',
    quota      INT    NOT NULL DEFAULT 0,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_checkins_user ON checkins(user_id);

-- ============================================
-- subscription_plans
-- ============================================
CREATE TABLE subscription_plans (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100)  NOT NULL,
    description   TEXT,
    price         DECIMAL(10,2) NOT NULL,
    quota         BIGINT        NOT NULL COMMENT 'tokens per reset period',
    duration      VARCHAR(20)   NOT NULL DEFAULT 'month' COMMENT 'year, month, day',
    reset_period  VARCHAR(20)   NOT NULL DEFAULT 'monthly' COMMENT 'never, daily, weekly, monthly',
    status        INT       NOT NULL DEFAULT 1 COMMENT '1=active, 0=inactive',
    created_at    BIGINT        NOT NULL DEFAULT 0,
    updated_at    BIGINT        NOT NULL DEFAULT 0
);

-- ============================================
-- user_subscriptions
-- ============================================
CREATE TABLE user_subscriptions (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    plan_id     BIGINT       NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'active',
    start_at    BIGINT       NOT NULL DEFAULT 0,
    expired_at  BIGINT       NOT NULL DEFAULT 0,
    quota_used  BIGINT       NOT NULL DEFAULT 0,
    trade_no    VARCHAR(255),
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (plan_id) REFERENCES subscription_plans(id)
);

CREATE INDEX idx_user_subs_user ON user_subscriptions(user_id);

-- ============================================
-- tasks: async job tracking (Midjourney/Suno/Video)
-- ============================================
CREATE TABLE tasks (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    task_type   VARCHAR(32)  NOT NULL DEFAULT 'mj' COMMENT 'mj, suno, video',
    platform    VARCHAR(32)  COMMENT 'suno, kling, jimeng, etc.',
    task_id     VARCHAR(128) COMMENT 'upstream task id',
    status      VARCHAR(32)  NOT NULL DEFAULT 'pending',
    action      VARCHAR(32),
    submit_data TEXT,
    result_data TEXT,
    quota       INT          NOT NULL DEFAULT 0,
    channel_id  BIGINT,
    created_at  BIGINT       NOT NULL DEFAULT 0,
    updated_at  BIGINT       NOT NULL DEFAULT 0,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_tasks_user ON tasks(user_id);
CREATE INDEX idx_tasks_task_id ON tasks(task_id);
