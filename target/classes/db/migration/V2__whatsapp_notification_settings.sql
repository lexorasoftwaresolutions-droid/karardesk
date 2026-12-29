-- Per-organization WhatsApp notification settings. Provider secrets (API token, phone number id)
-- are deliberately NOT stored here; they come from environment variables (see application.yml).
ALTER TABLE reminder_settings
    ADD COLUMN whatsapp_enabled           BOOLEAN     NOT NULL DEFAULT TRUE,
    ADD COLUMN whatsapp_country_code      VARCHAR(5)  NOT NULL DEFAULT '91',
    ADD COLUMN whatsapp_template_name     VARCHAR(100),
    ADD COLUMN whatsapp_template_language VARCHAR(10) NOT NULL DEFAULT 'en';
