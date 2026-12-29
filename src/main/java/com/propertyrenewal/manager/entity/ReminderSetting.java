package com.propertyrenewal.manager.entity;

import com.propertyrenewal.manager.enums.SchedulerFrequency;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One reminder schedule per organization and WhatsApp template.
 */
@Entity
@Table(name = "reminder_settings")
public class ReminderSetting extends TenantAuditedEntity {

    @Column(nullable = false)
    private boolean enabled;

    @Enumerated(EnumType.STRING)
    @Column(name = "scheduler_frequency", nullable = false, length = 10)
    private SchedulerFrequency schedulerFrequency;

    @Column(name = "run_time")
    private LocalTime runTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "run_day_of_week", length = 10)
    private DayOfWeek runDayOfWeek;

    @Column(name = "last_run_at")
    private Instant lastRunAt;

    @Column(name = "whatsapp_enabled", nullable = false)
    private boolean whatsappEnabled;

    /**
     * Digits only, no plus sign. Added in front of the client's 10-digit mobile number.
     */
    @Column(name = "whatsapp_country_code", nullable = false, length = 5)
    private String whatsappCountryCode;

    @Column(name = "whatsapp_sender_mobile", length = 20)
    private String whatsappSenderMobile;

    /**
     * Name of the WhatsApp-approved message template; blank means send a plain text message instead.
     */
    @Column(name = "whatsapp_template_name", length = 100)
    private String whatsappTemplateName;

    @Column(name = "whatsapp_template_language", nullable = false, length = 10)
    private String whatsappTemplateLanguage;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "reminder_setting_days", joinColumns = @JoinColumn(name = "reminder_setting_id"))
    @Column(name = "days_before_expiry", nullable = false)
    private Set<Integer> reminderDays = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "reminder_setting_schedules",
            joinColumns = @JoinColumn(name = "reminder_setting_id"))
    @OrderBy("daysBeforeExpiry DESC")
    private List<ReminderDaySchedule> reminderSchedules = new ArrayList<>();

    /**
     * Out-of-the-box schedule: remind 60, 30 and 15 days before expiry, checked once a day at 09:00.
     */
    public static ReminderSetting createDefault(Long organizationId) {
        ReminderSetting setting = new ReminderSetting();
        setting.setOrganizationId(organizationId);
        setting.setEnabled(true);
        setting.setSchedulerFrequency(SchedulerFrequency.DAILY);
        setting.setRunTime(LocalTime.of(9, 0));
        setting.setRunDayOfWeek(DayOfWeek.MONDAY);
        setting.setReminderDays(new HashSet<>(Set.of(60, 30, 15)));
        setting.setReminderSchedules(List.of(new ReminderDaySchedule(60, LocalTime.of(9, 0), null),
                new ReminderDaySchedule(30, LocalTime.of(9, 0), null),
                new ReminderDaySchedule(15, LocalTime.of(9, 0), null)));
        setting.setWhatsappEnabled(true);
        setting.setWhatsappCountryCode("91");
        setting.setWhatsappTemplateLanguage("en");
        return setting;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public SchedulerFrequency getSchedulerFrequency() {
        return schedulerFrequency;
    }

    public void setSchedulerFrequency(SchedulerFrequency schedulerFrequency) {
        this.schedulerFrequency = schedulerFrequency;
    }

    public LocalTime getRunTime() {
        return runTime;
    }

    public void setRunTime(LocalTime runTime) {
        this.runTime = runTime;
    }

    public DayOfWeek getRunDayOfWeek() {
        return runDayOfWeek;
    }

    public void setRunDayOfWeek(DayOfWeek runDayOfWeek) {
        this.runDayOfWeek = runDayOfWeek;
    }

    public Instant getLastRunAt() {
        return lastRunAt;
    }

    public void setLastRunAt(Instant lastRunAt) {
        this.lastRunAt = lastRunAt;
    }

    public boolean isWhatsappEnabled() {
        return whatsappEnabled;
    }

    public void setWhatsappEnabled(boolean whatsappEnabled) {
        this.whatsappEnabled = whatsappEnabled;
    }

    public String getWhatsappCountryCode() {
        return whatsappCountryCode;
    }

    public void setWhatsappCountryCode(String whatsappCountryCode) {
        this.whatsappCountryCode = whatsappCountryCode;
    }

    public String getWhatsappSenderMobile() {
        return whatsappSenderMobile;
    }

    public void setWhatsappSenderMobile(String whatsappSenderMobile) {
        this.whatsappSenderMobile = whatsappSenderMobile;
    }

    public String getWhatsappTemplateName() {
        return whatsappTemplateName;
    }

    public void setWhatsappTemplateName(String whatsappTemplateName) {
        this.whatsappTemplateName = whatsappTemplateName;
    }

    public String getWhatsappTemplateLanguage() {
        return whatsappTemplateLanguage;
    }

    public void setWhatsappTemplateLanguage(String whatsappTemplateLanguage) {
        this.whatsappTemplateLanguage = whatsappTemplateLanguage;
    }

    public Set<Integer> getReminderDays() {
        return reminderDays;
    }

    public void setReminderDays(Set<Integer> reminderDays) {
        this.reminderDays = reminderDays;
    }

    public List<ReminderDaySchedule> getReminderSchedules() {
        return reminderSchedules;
    }

    public void setReminderSchedules(List<ReminderDaySchedule> reminderSchedules) {
        this.reminderSchedules.clear();
        if (reminderSchedules != null) {
            this.reminderSchedules.addAll(reminderSchedules);
        }
    }
}
