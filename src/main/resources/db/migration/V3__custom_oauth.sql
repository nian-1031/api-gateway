CREATE TABLE IF NOT EXISTS custom_oauth_providers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    slug VARCHAR(50) NOT NULL UNIQUE,
    icon TEXT,
    enabled BOOLEAN DEFAULT FALSE,
    client_id VARCHAR(255) NOT NULL,
    client_secret VARCHAR(255) NOT NULL,
    authorization_endpoint VARCHAR(512) NOT NULL,
    token_endpoint VARCHAR(512) NOT NULL,
    user_info_endpoint VARCHAR(512) NOT NULL,
    scopes VARCHAR(255),
    user_id_field VARCHAR(64) DEFAULT 'id',
    username_field VARCHAR(64) DEFAULT 'username',
    display_name_field VARCHAR(64) DEFAULT 'name',
    email_field VARCHAR(64) DEFAULT 'email',
    well_known VARCHAR(512),
    auth_style INT DEFAULT 1,
    access_policy TEXT,
    access_denied_message TEXT,
    created_at BIGINT,
    updated_at BIGINT
);

CREATE TABLE IF NOT EXISTS user_oauth_bindings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    provider_id BIGINT NOT NULL,
    provider_user_id VARCHAR(255) NOT NULL,
    created_at BIGINT,
    UNIQUE (user_id, provider_id)
);
