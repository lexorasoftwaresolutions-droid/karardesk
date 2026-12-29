ALTER TABLE reminder_settings
    DROP CONSTRAINT IF EXISTS reminder_settings_organization_id_key;

CREATE UNIQUE INDEX uq_reminder_settings_org_template
    ON reminder_settings (organization_id, whatsapp_template_name)
    WHERE whatsapp_template_name IS NOT NULL;

ALTER TABLE reminders
    DROP CONSTRAINT IF EXISTS uq_reminders_agreement_threshold;

ALTER TABLE reminders
    ADD COLUMN whatsapp_template_name VARCHAR(100);

CREATE UNIQUE INDEX uq_reminders_agreement_threshold_template
    ON reminders (agreement_id, days_before_expiry, COALESCE(whatsapp_template_name, ''));
