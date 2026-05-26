-- model_metadata: curated model display info
CREATE TABLE model_metadata (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(100) NOT NULL UNIQUE COMMENT 'model identifier, e.g. gpt-4o',
    display_name     VARCHAR(200) NOT NULL COMMENT 'display name, e.g. GPT-4o',
    icon             VARCHAR(500) COMMENT 'icon URL or emoji',
    description      TEXT COMMENT 'model description',
    type             VARCHAR(20)  NOT NULL DEFAULT 'text' COMMENT 'text, image, audio, video',
    prompt_price     DOUBLE       NOT NULL DEFAULT 1.0 COMMENT 'price per 1000 prompt tokens',
    completion_price DOUBLE       NOT NULL DEFAULT 1.0 COMMENT 'price per 1000 completion tokens',
    enabled          INT          NOT NULL DEFAULT 1,
    sort_order       INT          NOT NULL DEFAULT 0,
    created_at       BIGINT       NOT NULL
);

CREATE INDEX idx_model_meta_enabled ON model_metadata(enabled);
CREATE INDEX idx_model_meta_type ON model_metadata(type);

-- Pre-populate common models
INSERT INTO model_metadata (name, display_name, icon, description, type, prompt_price, completion_price, enabled, sort_order, created_at) VALUES
('gpt-4o', 'GPT-4o', '🧠', 'OpenAI flagship multimodal model, ideal for complex reasoning and creative tasks.', 'text', 2.5, 10, 1, 10, 0),
('gpt-4o-mini', 'GPT-4o Mini', '⚡', 'Fast and affordable small model for everyday tasks.', 'text', 0.15, 0.6, 1, 9, 0),
('gpt-4-turbo', 'GPT-4 Turbo', '🚀', 'High-intelligence model with large context window.', 'text', 10, 30, 1, 8, 0),
('gpt-4', 'GPT-4', '💎', 'Standard GPT-4 model, strong reasoning capabilities.', 'text', 30, 60, 1, 7, 0),
('gpt-3.5-turbo', 'GPT-3.5 Turbo', '💨', 'Cost-effective model for simple tasks and high throughput.', 'text', 0.5, 1.5, 1, 6, 0),
('claude-3-5-sonnet', 'Claude 3.5 Sonnet', '🎭', 'Anthropic''s balanced model with excellent coding and analysis.', 'text', 3, 15, 1, 5, 0),
('claude-3-haiku', 'Claude 3 Haiku', '🌿', 'Anthropic''s fastest model for quick responses.', 'text', 0.25, 1.25, 1, 4, 0),
('gemini-1.5-pro', 'Gemini 1.5 Pro', '🌌', 'Google''s mid-tier model with strong multimodal abilities.', 'text', 1.25, 5, 1, 3, 0),
('gemini-1.5-flash', 'Gemini 1.5 Flash', '💡', 'Google''s fast and affordable model.', 'text', 0.075, 0.3, 1, 2, 0),
('deepseek-chat', 'DeepSeek V3', '🐋', 'Cost-optimized model with strong Chinese language support.', 'text', 0.14, 0.28, 1, 1, 0),
('deepseek-reasoner', 'DeepSeek R1', '🔮', 'DeepSeek reasoning model with chain-of-thought.', 'text', 0.55, 2.19, 1, 0, 0);
