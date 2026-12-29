package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.config.ApplicationProperties;
import com.propertyrenewal.manager.entity.Agreement;
import com.propertyrenewal.manager.entity.Client;
import com.propertyrenewal.manager.entity.Property;
import com.propertyrenewal.manager.entity.Reminder;
import com.propertyrenewal.manager.entity.ReminderDaySchedule;
import com.propertyrenewal.manager.entity.ReminderSetting;
import com.propertyrenewal.manager.enums.ReminderChannel;
import com.propertyrenewal.manager.enums.ReminderStatus;
import com.propertyrenewal.manager.repository.AgreementRepository;
import com.propertyrenewal.manager.repository.ReminderRepository;
import com.propertyrenewal.manager.repository.ReminderSettingRepository;
import com.propertyrenewal.manager.scheduler.ReminderScheduleEvaluator;
import com.propertyrenewal.manager.service.ReminderNotificationSender;
import com.propertyrenewal.manager.service.ReminderNotificationSender.ReminderNotification;
import com.propertyrenewal.manager.service.ReminderProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ReminderProcessingServiceImpl implements ReminderProcessingService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReminderProcessingServiceImpl.class);

    private final ReminderSettingRepository reminderSettingRepository;
    private final ReminderRepository reminderRepository;
    private final AgreementRepository agreementRepository;
    private final ReminderNotificationSender notificationSender;
    private final ReminderScheduleEvaluator scheduleEvaluator;
    private final TransactionOperations transactionOperations;
    private final ApplicationProperties properties;
    private final Clock clock;

    public ReminderProcessingServiceImpl(ReminderSettingRepository reminderSettingRepository,
                                         ReminderRepository reminderRepository,
                                         AgreementRepository agreementRepository,
                                         ReminderNotificationSender notificationSender,
                                         ReminderScheduleEvaluator scheduleEvaluator,
                                         TransactionOperations transactionOperations,
                                         ApplicationProperties properties, Clock clock) {
        this.reminderSettingRepository = reminderSettingRepository;
        this.reminderRepository = reminderRepository;
        this.agreementRepository = agreementRepository;
        this.notificationSender = notificationSender;
        this.scheduleEvaluator = scheduleEvaluator;
        this.transactionOperations = transactionOperations;
        this.properties = properties;
        this.clock = clock;
    }

    /** Each enabled setting sends once per agreement, lead time and message template. */
    @Override
    @Transactional
    public int processOrganization(Long organizationId, LocalDate today) {
        List<ReminderSetting> foundSetting = reminderSettingRepository.findByOrganizationId(organizationId);
        int createdCount = 0;
        for (ReminderSetting setting : foundSetting) {
            createdCount += processSetting(setting, today);
        }
        return createdCount;
    }

    @Override
    public int runScheduledProcessing(Instant now) {
        ZoneId zone = ZoneId.of(properties.reminders().timeZone());
        LocalDate today = LocalDate.ofInstant(now, zone);
        int settingsProcessed = 0;

        for (ReminderSetting setting : reminderSettingRepository.findByEnabledTrue()) {
            List<ReminderDaySchedule> dueSchedules = setting.getReminderSchedules().stream()
                    .filter(schedule -> scheduleEvaluator.isDue(schedule, now, zone)).toList();
            if (dueSchedules.isEmpty()) {
                continue;
            }
            try {
                transactionOperations.executeWithoutResult(status -> {
                    int created = 0;
                    for (ReminderDaySchedule schedule : dueSchedules) {
                        created += processSchedule(setting, schedule, today);
                        schedule.setLastRunAt(now);
                    }
                    setting.setLastRunAt(now);
                    reminderSettingRepository.save(setting);
                    LOGGER.info("Reminder run for organization {} using template {} created {} reminder(s)",
                            setting.getOrganizationId(), setting.getWhatsappTemplateName(), created);
                });
                settingsProcessed++;
            } catch (RuntimeException failure) {
                // One setting failing (e.g. a duplicate caused by two instances) must not stop the others.
                LOGGER.error("Reminder run failed for setting {} in organization {}",
                        setting.getId(), setting.getOrganizationId(), failure);
            }
        }
        return settingsProcessed;
    }

    private int processSetting(ReminderSetting setting, LocalDate today) {
        if (!setting.isEnabled() || !setting.isWhatsappEnabled()) {
            return 0;
        }
        int createdCount = 0;
        if (!setting.getReminderSchedules().isEmpty()) {
            for (ReminderDaySchedule schedule : setting.getReminderSchedules()) {
                createdCount += processSchedule(setting, schedule, today);
            }
            return createdCount;
        }
        for (Integer leadTime : setting.getReminderDays()) {
            ReminderDaySchedule schedule = new ReminderDaySchedule(leadTime, setting.getRunTime(), null);
            createdCount += processSchedule(setting, schedule, today);
        }
        return createdCount;
    }

    private int processSchedule(ReminderSetting setting, ReminderDaySchedule schedule, LocalDate today) {
        List<Agreement> candidates = agreementRepository.findUnrenewedEndingBetween(
                setting.getOrganizationId(), today, today.plusDays(schedule.getDaysBeforeExpiry()));
        int createdCount = 0;
        for (Agreement agreement : candidates) {
            long daysLeft = ChronoUnit.DAYS.between(today, agreement.getEndDate());
            if (daysLeft != schedule.getDaysBeforeExpiry()) {
                continue;
            }
            if (reminderRepository
                    .existsByAgreementIdAndDaysBeforeExpiryAndWhatsappTemplateName(
                            agreement.getId(), schedule.getDaysBeforeExpiry(), setting.getWhatsappTemplateName())) {
                continue;
            }
            createAndSendReminder(agreement, schedule.getDaysBeforeExpiry(), daysLeft, today, setting);
            createdCount++;
        }
        return createdCount;
    }

    private void createAndSendReminder(Agreement agreement, int leadTime, long daysLeft, LocalDate today,
                                       ReminderSetting setting) {
        Reminder reminder = new Reminder();
        reminder.setOrganizationId(agreement.getOrganizationId());
        reminder.setAgreement(agreement);
        reminder.setDaysBeforeExpiry(leadTime);
        reminder.setWhatsappTemplateName(setting.getWhatsappTemplateName());
        reminder.setScheduledFor(today);
        reminder.setChannel(ReminderChannel.WHATSAPP);
        reminder.setStatus(ReminderStatus.PENDING);

        // Reserve the agreement/lead-time/template key before sending so concurrent schedulers cannot both deliver it.
        reminderRepository.saveAndFlush(reminder);
        try {
            notificationSender.send(buildNotification(agreement, daysLeft, setting));
            reminder.setStatus(ReminderStatus.SENT);
            reminder.setSentAt(Instant.now(clock));
        } catch (RuntimeException deliveryFailure) {
            reminder.setStatus(ReminderStatus.FAILED);
            reminder.setFailureReason(truncate(deliveryFailure.getMessage()));
        }
        reminderRepository.save(reminder);
    }

    private ReminderNotification buildNotification(Agreement agreement, long daysLeft, ReminderSetting setting) {
        Property property = agreement.getProperty();
        Client client = property.getClient();
        String propertyDescription = String.join(" ", nullToEmpty(property.getBuildingName()), nullToEmpty(property.getUnitNumber())).trim();
        String message = "Dear %s, your agreement %s for %s expires on %s (%d days from today). Please contact us to renew it."
                .formatted(client.getOwnerName(), agreement.getAgreementNumber(),
                        propertyDescription.isEmpty() ? "your property" : propertyDescription,
                        agreement.getEndDate(), daysLeft);
        String propertyName = propertyDescription.isEmpty() ? "your property" : propertyDescription;
        // Template placeholders {{1}}..{{5}}: client, agreement, property, days left, end date.
        List<String> templateParameters = List.of(client.getOwnerName(), agreement.getAgreementNumber(), propertyName,
                Long.toString(daysLeft), agreement.getEndDate().toString());
        String recipientMobile = nullToEmpty(setting.getWhatsappCountryCode()) + client.getMobileWhatsapp();
        return new ReminderNotification(client.getOwnerName(), recipientMobile, ReminderChannel.WHATSAPP, message,
                setting.getWhatsappTemplateName(), setting.getWhatsappTemplateLanguage(), templateParameters,
                setting.getWhatsappSenderMobile());
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String truncate(String message) {
        if (message == null) {
            return "Delivery failed";
        }
        return message.length() <= 300 ? message : message.substring(0, 300);
    }
}
