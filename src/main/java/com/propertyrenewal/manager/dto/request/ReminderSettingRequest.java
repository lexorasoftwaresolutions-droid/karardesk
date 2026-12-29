package com.propertyrenewal.manager.dto.request;

import com.propertyrenewal.manager.enums.SchedulerFrequency;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

/**
 * The WhatsApp fields are optional: when one is left out (null) the stored value is kept,
 * so older screens that only send the schedule keep working.
 */
public record ReminderSettingRequest(
        boolean enabled,
        Set<Integer> reminderDays,
        @NotNull(message = "Scheduler frequency is required") SchedulerFrequency schedulerFrequency,
        LocalTime runTime,
        DayOfWeek runDayOfWeek,
        Boolean whatsappEnabled,
        @Pattern(regexp = "^\\d{1,3}$", message = "Country code must be 1 to 3 digits, without a plus sign")
        String whatsappCountryCode,
        @Pattern(regexp = "^[a-z0-9_]{0,100}$", message = "Template name may only use lowercase letters, digits and underscores")
        String whatsappTemplateName,
        @Pattern(regexp = "^[a-z]{2,3}(_[A-Z]{2})?$", message = "Template language looks like en or en_US")
        String whatsappTemplateLanguage,
        Long id,
        List<ReminderDayScheduleRequest> reminderSchedules,
        @Pattern(regexp = "^[+0-9() -]{0,20}$", message = "Sender mobile must contain only a phone number")
        String whatsappSenderMobile) {

    /** Schedule-only request: WhatsApp settings stay as they are. */
    public ReminderSettingRequest(boolean enabled, Set<Integer> reminderDays, SchedulerFrequency schedulerFrequency,
                                  LocalTime runTime, DayOfWeek runDayOfWeek) {
        this(enabled, reminderDays, schedulerFrequency, runTime, runDayOfWeek, null, null, null, null, null, null, null);
    }

    public ReminderSettingRequest(boolean enabled, Set<Integer> reminderDays, SchedulerFrequency schedulerFrequency,
                                  LocalTime runTime, DayOfWeek runDayOfWeek, Boolean whatsappEnabled,
                                  String whatsappCountryCode, String whatsappTemplateName,
                                  String whatsappTemplateLanguage) {
        this(enabled, reminderDays, schedulerFrequency, runTime, runDayOfWeek, whatsappEnabled,
                whatsappCountryCode, whatsappTemplateName, whatsappTemplateLanguage, null, null, null);
    }

    public ReminderSettingRequest(boolean enabled, Set<Integer> reminderDays, SchedulerFrequency schedulerFrequency,
                                  LocalTime runTime, DayOfWeek runDayOfWeek, Boolean whatsappEnabled,
                                  String whatsappCountryCode, String whatsappTemplateName,
                                  String whatsappTemplateLanguage, Long id) {
        this(enabled, reminderDays, schedulerFrequency, runTime, runDayOfWeek, whatsappEnabled,
                whatsappCountryCode, whatsappTemplateName, whatsappTemplateLanguage, id, null, null);
    }

    public ReminderSettingRequest(boolean enabled, Set<Integer> reminderDays, SchedulerFrequency schedulerFrequency,
                                  LocalTime runTime, DayOfWeek runDayOfWeek, Boolean whatsappEnabled,
                                  String whatsappCountryCode, String whatsappTemplateName,
                                  String whatsappTemplateLanguage, Long id,
                                  List<ReminderDayScheduleRequest> reminderSchedules) {
        this(enabled, reminderDays, schedulerFrequency, runTime, runDayOfWeek, whatsappEnabled,
                whatsappCountryCode, whatsappTemplateName, whatsappTemplateLanguage, id, reminderSchedules, null);
    }
}
