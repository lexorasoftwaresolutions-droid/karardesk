CREATE TABLE reminder_setting_schedules (
    reminder_setting_id BIGINT NOT NULL REFERENCES reminder_settings (id) ON DELETE CASCADE,
    days_before_expiry  INTEGER NOT NULL,
    run_time            TIME NOT NULL,
    last_run_at         TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (reminder_setting_id, days_before_expiry)
);

INSERT INTO reminder_setting_schedules (reminder_setting_id, days_before_expiry, run_time, last_run_at)
SELECT days.reminder_setting_id, days.days_before_expiry, COALESCE(settings.run_time, TIME '09:00'), settings.last_run_at
FROM reminder_setting_days days
JOIN reminder_settings settings ON settings.id = days.reminder_setting_id;
