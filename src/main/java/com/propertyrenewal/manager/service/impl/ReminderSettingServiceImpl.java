package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.config.WhatsappProperties;
import com.propertyrenewal.manager.dto.request.ReminderDayScheduleRequest;
import com.propertyrenewal.manager.dto.request.ReminderSettingRequest;
import com.propertyrenewal.manager.dto.response.ReminderSettingResponse;
import com.propertyrenewal.manager.entity.ReminderSetting;
import com.propertyrenewal.manager.entity.ReminderDaySchedule;
import com.propertyrenewal.manager.enums.SchedulerFrequency;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.exception.ResourceNotFoundException;
import com.propertyrenewal.manager.mapper.ReminderSettingMapper;
import com.propertyrenewal.manager.repository.ReminderSettingRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import com.propertyrenewal.manager.service.ReminderSettingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class ReminderSettingServiceImpl implements ReminderSettingService {

    static final int LONGEST_REMINDER_LEAD_DAYS = 365;

    private final ReminderSettingRepository reminderSettingRepository;
    private final ReminderSettingMapper reminderSettingMapper;
    private final CurrentUserProvider currentUserProvider;
    private final WhatsappProperties whatsappProperties;

    public ReminderSettingServiceImpl(ReminderSettingRepository reminderSettingRepository,
                                      ReminderSettingMapper reminderSettingMapper,
                                      CurrentUserProvider currentUserProvider,
                                      WhatsappProperties whatsappProperties) {
        this.whatsappProperties = whatsappProperties;
        this.reminderSettingRepository = reminderSettingRepository;
        this.reminderSettingMapper = reminderSettingMapper;
        this.currentUserProvider = currentUserProvider;
    }

    /** Creates the default schedule the first time an organization asks for it. */
    @Override
    @Transactional
    public List<ReminderSettingResponse> getSettings(Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForSettingsRead(requestedOrganizationId);
        List<ReminderSetting> setting = new ArrayList<>(reminderSettingRepository.findByOrganizationId(organizationId));
        if (setting.isEmpty()) {
            ReminderSetting reminderSetting = reminderSettingRepository.save(ReminderSetting.createDefault(organizationId));
            setting.add(reminderSetting);
        }
        return toResponseList(setting);
    }

    @Override
    @Transactional
    public ReminderSettingResponse updateSettings(ReminderSettingRequest request) {
        validate(request);
        Long organizationId = currentUserProvider.getOrganizationId();
        List<ReminderSetting> organizationSettings = reminderSettingRepository.findByOrganizationId(organizationId);
        ReminderSetting matchingTemplate = organizationSettings.stream()
                .filter(existing -> Objects.equals(existing.getWhatsappTemplateName(),
                        normalizedTemplateName(request.whatsappTemplateName())))
                .findFirst().orElse(null);
        if (request.id() == null && request.whatsappTemplateName() == null && organizationSettings.size() == 1) {
            matchingTemplate = organizationSettings.getFirst();
        }
        Long settingId = request.id() == null && matchingTemplate != null ? matchingTemplate.getId() : request.id();
        validateUniqueTemplate(organizationSettings, request, settingId);
        ReminderSetting setting;
        if (request.id() != null) {
            setting = reminderSettingRepository.findByIdAndOrganizationId(request.id(), organizationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Reminder setting not found"));
        } else {
            setting = matchingTemplate == null ? ReminderSetting.createDefault(organizationId) : matchingTemplate;
        }

        setting.setEnabled(request.enabled());
        setting.setSchedulerFrequency(request.schedulerFrequency());
        setting.setRunTime(request.schedulerFrequency() == SchedulerFrequency.HOURLY ? null : request.runTime());
        setting.setRunDayOfWeek(request.schedulerFrequency() == SchedulerFrequency.WEEKLY
                ? request.runDayOfWeek() : DayOfWeek.MONDAY);
        List<ReminderDayScheduleRequest> schedules = request.reminderSchedules();
        if (schedules != null) {
            setting.setReminderSchedules(schedules.stream()
                    .map(schedule -> new ReminderDaySchedule(schedule.daysBeforeExpiry(), schedule.runTime(), null))
                    .toList());
            setting.setReminderDays(schedules.stream().map(ReminderDayScheduleRequest::daysBeforeExpiry)
                    .collect(java.util.stream.Collectors.toCollection(HashSet::new)));
        } else {
            Set<Integer> reminderDays = request.reminderDays() == null ? new HashSet<>() : new HashSet<>(request.reminderDays());
            setting.setReminderDays(reminderDays);
            setting.setReminderSchedules(reminderDays.stream().sorted(Comparator.reverseOrder())
                    .map(day -> new ReminderDaySchedule(day, request.runTime(), null)).toList());
        }
        applyWhatsappSettings(setting, request);
        // A changed schedule should be evaluated fresh instead of waiting for the old "last run" time.
        setting.setLastRunAt(null);

        return toResponse(reminderSettingRepository.save(setting));
    }

    private void validateUniqueTemplate(List<ReminderSetting> organizationSettings, ReminderSettingRequest request,
                                        Long settingId) {
        String templateName = normalizedTemplateName(request.whatsappTemplateName());
        if (templateName == null) {
            return;
        }
        boolean duplicate = organizationSettings.stream()
                .anyMatch(existing -> !Objects.equals(existing.getId(), settingId)
                        && templateName.equals(existing.getWhatsappTemplateName()));
        if (duplicate) {
            throw new BusinessRuleException("This WhatsApp message template is already configured");
        }
    }

    private String normalizedTemplateName(String templateName) {
        if (templateName == null || templateName.isBlank()) {
            return null;
        }
        return templateName.trim();
    }

    private ReminderSettingResponse toResponse(ReminderSetting setting) {
        return ReminderSettingResponse.withDeliveryProvider(reminderSettingMapper.toResponse(setting),
                whatsappProperties.providerOrDefault());
    }

    private List<ReminderSettingResponse> toResponseList(List<ReminderSetting> setting) {
        return setting.stream().map(this::toResponse).toList();
    }

    /** Fields the request leaves out (null) keep their stored value. */
    private void applyWhatsappSettings(ReminderSetting setting, ReminderSettingRequest request) {
        if (request.whatsappEnabled() != null) {
            setting.setWhatsappEnabled(request.whatsappEnabled());
        }
        if (request.whatsappCountryCode() != null && !request.whatsappCountryCode().isBlank()) {
            setting.setWhatsappCountryCode(request.whatsappCountryCode().trim());
        }
        if (request.whatsappSenderMobile() != null) {
            setting.setWhatsappSenderMobile(normalizeSenderMobile(request.whatsappSenderMobile()));
        }
        if (request.whatsappTemplateName() != null) {
            String templateName = request.whatsappTemplateName().trim();
            setting.setWhatsappTemplateName(templateName.isEmpty() ? null : templateName);
        }
        if (request.whatsappTemplateLanguage() != null && !request.whatsappTemplateLanguage().isBlank()) {
            setting.setWhatsappTemplateLanguage(request.whatsappTemplateLanguage().trim());
        }
    }

    private String normalizeSenderMobile(String senderMobile) {
        String trimmed = senderMobile.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (!trimmed.matches("^[+0-9() -]+$")) {
            throw new BusinessRuleException("Enter a valid WhatsApp sender mobile number");
        }
        String digits = trimmed.replaceAll("\\D", "");
        if (digits.length() < 8 || digits.length() > 15) {
            throw new BusinessRuleException("WhatsApp sender number must include its country code and contain 8 to 15 digits");
        }
        return digits;
    }

    private void validate(ReminderSettingRequest request) {
        List<ReminderDayScheduleRequest> schedules = request.reminderSchedules();
        Set<Integer> reminderDays = schedules == null
                ? request.reminderDays()
                : schedules.stream().map(ReminderDayScheduleRequest::daysBeforeExpiry)
                        .collect(java.util.stream.Collectors.toSet());
        boolean hasNoDays = reminderDays == null || reminderDays.isEmpty();
        if (request.enabled() && hasNoDays) {
            throw new BusinessRuleException("Select at least one reminder day");
        }
        if (!hasNoDays && reminderDays.stream().anyMatch(day -> day == null || day < 1 || day > LONGEST_REMINDER_LEAD_DAYS)) {
            throw new BusinessRuleException("Reminder days must be between 1 and " + LONGEST_REMINDER_LEAD_DAYS);
        }
        if (schedules != null && (schedules.stream().anyMatch(schedule -> schedule.runTime() == null)
                || schedules.size() != reminderDays.size())) {
            throw new BusinessRuleException("Each reminder day must be unique and have a scheduled time");
        }
        if (request.schedulerFrequency() != SchedulerFrequency.HOURLY && request.runTime() == null) {
            throw new BusinessRuleException("Choose the time of day the scheduler should run");
        }
        if (request.schedulerFrequency() == SchedulerFrequency.WEEKLY && request.runDayOfWeek() == null) {
            throw new BusinessRuleException("Choose the day of the week the scheduler should run");
        }
    }
}
