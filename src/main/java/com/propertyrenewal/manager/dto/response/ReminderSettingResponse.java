package com.propertyrenewal.manager.dto.response;

import com.propertyrenewal.manager.enums.SchedulerFrequency;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

/** `deliveryProvider` is LOGGING (messages only written to the server log) or META_CLOUD (really sent). */
public record ReminderSettingResponse(
        Long id, boolean enabled, List<Integer> reminderDays, SchedulerFrequency schedulerFrequency, LocalTime runTime,
        List<ReminderDayScheduleResponse> reminderSchedules,
        DayOfWeek runDayOfWeek, Instant lastRunAt,
        boolean whatsappEnabled, String whatsappCountryCode, String whatsappTemplateName, String whatsappTemplateLanguage,
        String deliveryProvider,
        String createdBy, Instant createdAt, String modifiedBy, Instant modifiedAt, String whatsappSenderMobile) {

    public ReminderSettingResponse(Long id, boolean enabled, List<Integer> reminderDays,
                                   SchedulerFrequency schedulerFrequency, LocalTime runTime,
                                   List<ReminderDayScheduleResponse> reminderSchedules,
                                   DayOfWeek runDayOfWeek, Instant lastRunAt, boolean whatsappEnabled,
                                   String whatsappCountryCode, String whatsappTemplateName,
                                   String whatsappTemplateLanguage, String deliveryProvider,
                                   String createdBy, Instant createdAt, String modifiedBy, Instant modifiedAt) {
        this(id, enabled, reminderDays, schedulerFrequency, runTime, reminderSchedules, runDayOfWeek, lastRunAt,
                whatsappEnabled, whatsappCountryCode, whatsappTemplateName, whatsappTemplateLanguage,
                deliveryProvider, createdBy, createdAt, modifiedBy, modifiedAt, null);
    }

    /** Static copy helper (an instance "withX" would be mistaken for a fluent setter by MapStruct). */
    public static ReminderSettingResponse withDeliveryProvider(ReminderSettingResponse source, String deliveryProvider) {
        return new ReminderSettingResponse(source.id(), source.enabled(), source.reminderDays(), source.schedulerFrequency(),
                source.runTime(), source.reminderSchedules(), source.runDayOfWeek(), source.lastRunAt(), source.whatsappEnabled(),
                source.whatsappCountryCode(), source.whatsappTemplateName(), source.whatsappTemplateLanguage(),
                deliveryProvider, source.createdBy(), source.createdAt(), source.modifiedBy(), source.modifiedAt(),
                source.whatsappSenderMobile());
    }
}
