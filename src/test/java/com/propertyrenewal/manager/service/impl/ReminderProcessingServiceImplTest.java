package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.entity.Agreement;
import com.propertyrenewal.manager.entity.Property;
import com.propertyrenewal.manager.entity.Reminder;
import com.propertyrenewal.manager.entity.ReminderDaySchedule;
import com.propertyrenewal.manager.entity.ReminderSetting;
import com.propertyrenewal.manager.enums.ReminderStatus;
import com.propertyrenewal.manager.repository.AgreementRepository;
import com.propertyrenewal.manager.repository.ReminderRepository;
import com.propertyrenewal.manager.repository.ReminderSettingRepository;
import com.propertyrenewal.manager.scheduler.ReminderScheduleEvaluator;
import com.propertyrenewal.manager.service.ReminderNotificationSender;
import com.propertyrenewal.manager.service.ReminderNotificationSender.ReminderNotification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReminderProcessingServiceImplTest {

    private static final Long ORGANIZATION_ID = TestData.ORGANIZATION_ID;
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 1);

    @Mock
    private ReminderSettingRepository reminderSettingRepository;
    @Mock
    private ReminderRepository reminderRepository;
    @Mock
    private AgreementRepository agreementRepository;
    @Mock
    private ReminderNotificationSender notificationSender;
    @Mock
    private ReminderScheduleEvaluator scheduleEvaluator;

    private ReminderProcessingServiceImpl service;
    private Property property;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-10-01T04:00:00Z"), ZoneId.of("Asia/Kolkata"));
        service = new ReminderProcessingServiceImpl(reminderSettingRepository, reminderRepository, agreementRepository,
                notificationSender, scheduleEvaluator, TransactionOperations.withoutTransaction(),
                TestData.applicationProperties(), fixedClock);
        property = TestData.property(5L, TestData.client(1L));
    }

    private ReminderSetting settingWithDays(Integer... days) {
        ReminderSetting setting = ReminderSetting.createDefault(ORGANIZATION_ID);
        setting.setReminderDays(Set.of(days));
        setting.setReminderSchedules(java.util.Arrays.stream(days)
                .map(day -> new ReminderDaySchedule(day, java.time.LocalTime.of(9, 0), null)).toList());
        return setting;
    }

    private Agreement agreementEndingInDays(Long id, int days) {
        return TestData.agreement(id, property, TODAY.minusMonths(10), TODAY.plusDays(days));
    }

    private void stubCandidates(int longestLeadTime, Agreement... agreements) {
        when(agreementRepository.findUnrenewedEndingBetween(anyLong(), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(agreements));
    }

    // ---------- processOrganization ----------

    @Test
    void organizationWithoutSettingsGetsNothing() {
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of());

        assertThat(service.processOrganization(ORGANIZATION_ID, TODAY)).isZero();
        verifyNoInteractions(agreementRepository, notificationSender);
    }

    @Test
    void disabledSettingsGetNothing() {
        ReminderSetting setting = settingWithDays(60, 30, 15);
        setting.setEnabled(false);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(setting));

        assertThat(service.processOrganization(ORGANIZATION_ID, TODAY)).isZero();
        verifyNoInteractions(agreementRepository);
    }

    @Test
    void configuredLeadDaysSendAtTheirExactDaysBeforeExpiry() {
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(settingWithDays(60, 30, 15)));
        stubCandidates(60, agreementEndingInDays(1L, 60), agreementEndingInDays(2L, 30), agreementEndingInDays(3L, 15));
        when(reminderRepository.existsByAgreementIdAndDaysBeforeExpiryAndWhatsappTemplateName(anyLong(), anyInt(), org.mockito.ArgumentMatchers.nullable(String.class))).thenReturn(false);

        int created = service.processOrganization(ORGANIZATION_ID, TODAY);

        ArgumentCaptor<Reminder> captor = ArgumentCaptor.forClass(Reminder.class);
        verify(reminderRepository, times(3)).save(captor.capture());
        verify(reminderRepository, times(3)).saveAndFlush(any(Reminder.class));
        assertThat(created).isEqualTo(3);
        assertThat(captor.getAllValues()).extracting(reminder -> reminder.getAgreement().getId()).containsExactly(1L, 2L, 3L);
        assertThat(captor.getAllValues()).extracting(Reminder::getDaysBeforeExpiry).containsExactly(60, 30, 15);
        assertThat(captor.getAllValues()).extracting(Reminder::getStatus).containsOnly(ReminderStatus.SENT);
        assertThat(captor.getAllValues()).extracting(Reminder::getOrganizationId).containsOnly(ORGANIZATION_ID);
    }

    @Test
    void reminderAlreadyRecordedForThatLeadTimeIsNotSentAgain() {
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(settingWithDays(60, 30, 15)));
        stubCandidates(60, agreementEndingInDays(2L, 30));
        when(reminderRepository.existsByAgreementIdAndDaysBeforeExpiryAndWhatsappTemplateName(2L, 30, null)).thenReturn(true);

        assertThat(service.processOrganization(ORGANIZATION_ID, TODAY)).isZero();
        verify(notificationSender, never()).send(any());
        verify(reminderRepository, never()).save(any());
        verify(reminderRepository, never()).saveAndFlush(any());
    }

    @Test
    void messageNamesTheClientAgreementPropertyAndDate() {
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(settingWithDays(15)));
        stubCandidates(15, agreementEndingInDays(2L, 15));
        when(reminderRepository.existsByAgreementIdAndDaysBeforeExpiryAndWhatsappTemplateName(2L, 15, null)).thenReturn(false);

        service.processOrganization(ORGANIZATION_ID, TODAY);

        ArgumentCaptor<ReminderNotification> captor = ArgumentCaptor.forClass(ReminderNotification.class);
        verify(notificationSender).send(captor.capture());
        assertThat(captor.getValue().recipientMobile()).isEqualTo("919876543210");
        assertThat(captor.getValue().messageText())
                .contains("Mr. ABC").contains("AG-0002").contains("Sunrise Heights B-12")
                .contains(TODAY.plusDays(15).toString()).contains("15 days");
    }

    @Test
    void failedDeliveryIsRecordedAsFailedWithTheReason() {
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(settingWithDays(30)));
        stubCandidates(30, agreementEndingInDays(2L, 30));
        when(reminderRepository.existsByAgreementIdAndDaysBeforeExpiryAndWhatsappTemplateName(2L, 30, null)).thenReturn(false);
        doThrow(new IllegalStateException("gateway down")).when(notificationSender).send(any());

        int created = service.processOrganization(ORGANIZATION_ID, TODAY);

        ArgumentCaptor<Reminder> captor = ArgumentCaptor.forClass(Reminder.class);
        verify(reminderRepository).save(captor.capture());
        assertThat(created).isEqualTo(1);
        assertThat(captor.getValue().getStatus()).isEqualTo(ReminderStatus.FAILED);
        assertThat(captor.getValue().getFailureReason()).isEqualTo("gateway down");
        assertThat(captor.getValue().getSentAt()).isNull();
    }

    // ---------- runScheduledProcessing ----------

    @Test
    void dueOrganizationIsProcessedAndItsLastRunIsRecorded() {
        Instant now = Instant.parse("2026-10-01T04:00:00Z");
        ReminderSetting setting = settingWithDays(60, 30, 15);
        when(reminderSettingRepository.findByEnabledTrue()).thenReturn(List.of(setting));
        when(scheduleEvaluator.isDue(setting.getReminderSchedules().getFirst(), now, ZoneId.of("Asia/Kolkata")))
                .thenReturn(true);
        stubCandidates(60);

        int processed = service.runScheduledProcessing(now);

        assertThat(processed).isEqualTo(1);
        assertThat(setting.getLastRunAt()).isEqualTo(now);
        verify(reminderSettingRepository).save(setting);
    }

    @Test
    void scheduledSettingsAreEvaluatedIndependently() {
        Instant now = Instant.parse("2026-10-01T04:00:00Z");
        ReminderSetting due = settingWithDays(30);
        due.setWhatsappTemplateName("due_template");
        ReminderSetting notDue = settingWithDays(15);
        notDue.setWhatsappTemplateName("later_template");
        notDue.getReminderSchedules().getFirst().setRunTime(java.time.LocalTime.of(11, 0));
        when(reminderSettingRepository.findByEnabledTrue()).thenReturn(List.of(due, notDue));
        when(scheduleEvaluator.isDue(due.getReminderSchedules().getFirst(), now, ZoneId.of("Asia/Kolkata")))
                .thenReturn(true);
        when(scheduleEvaluator.isDue(notDue.getReminderSchedules().getFirst(), now, ZoneId.of("Asia/Kolkata")))
                .thenReturn(false);
        stubCandidates(30, agreementEndingInDays(2L, 30));
        when(reminderRepository.existsByAgreementIdAndDaysBeforeExpiryAndWhatsappTemplateName(
                2L, 30, "due_template")).thenReturn(false);

        assertThat(service.runScheduledProcessing(now)).isEqualTo(1);
        verify(notificationSender).send(any());
        verify(agreementRepository).findUnrenewedEndingBetween(ORGANIZATION_ID, TODAY, TODAY.plusDays(30));
        assertThat(due.getLastRunAt()).isEqualTo(now);
        assertThat(notDue.getLastRunAt()).isNull();
    }

    @Test
    void organizationNotYetDueIsSkipped() {
        Instant now = Instant.parse("2026-10-01T04:00:00Z");
        ReminderSetting setting = settingWithDays(60);
        when(reminderSettingRepository.findByEnabledTrue()).thenReturn(List.of(setting));
        when(scheduleEvaluator.isDue(setting.getReminderSchedules().getFirst(), now, ZoneId.of("Asia/Kolkata")))
                .thenReturn(false);

        assertThat(service.runScheduledProcessing(now)).isZero();
        verify(reminderSettingRepository, never()).save(any());
        assertThat(setting.getLastRunAt()).isNull();
    }

    @Test
    void oneSettingFailingDoesNotStopTheOthers() {
        Instant now = Instant.parse("2026-10-01T04:00:00Z");
        ReminderSetting failing = settingWithDays(60);
        failing.setOrganizationId(100L);
        ReminderSetting healthy = settingWithDays(60);
        healthy.setOrganizationId(200L);
        when(reminderSettingRepository.findByEnabledTrue()).thenReturn(List.of(failing, healthy));
        when(scheduleEvaluator.isDue(any(ReminderDaySchedule.class), any(Instant.class), any(ZoneId.class)))
                .thenReturn(true);
        when(agreementRepository.findUnrenewedEndingBetween(100L, TODAY, TODAY.plusDays(60)))
                .thenThrow(new IllegalStateException("database hiccup"));
        when(agreementRepository.findUnrenewedEndingBetween(200L, TODAY, TODAY.plusDays(60))).thenReturn(List.of());

        int processed = service.runScheduledProcessing(now);

        assertThat(processed).isEqualTo(1);
        assertThat(failing.getLastRunAt()).isNull();
        assertThat(healthy.getLastRunAt()).isEqualTo(now);
    }


    @Test
    void whatsappSwitchedOffGetsNothing() {
        ReminderSetting setting = settingWithDays(60, 30, 15);
        setting.setWhatsappEnabled(false);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(setting));

        assertThat(service.processOrganization(ORGANIZATION_ID, TODAY)).isZero();
        verifyNoInteractions(agreementRepository, notificationSender);
    }

    @Test
    void configuredCountryCodeAndTemplateAreUsedForTheNotification() {
        ReminderSetting setting = settingWithDays(15);
        setting.setWhatsappCountryCode("44");
        setting.setWhatsappSenderMobile("447700900123");
        setting.setWhatsappTemplateName("renewal_reminder");
        setting.setWhatsappTemplateLanguage("en_US");
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(setting));
        stubCandidates(15, agreementEndingInDays(2L, 15));
        when(reminderRepository.existsByAgreementIdAndDaysBeforeExpiryAndWhatsappTemplateName(2L, 15, "renewal_reminder")).thenReturn(false);

        service.processOrganization(ORGANIZATION_ID, TODAY);

        ArgumentCaptor<ReminderNotification> captor = ArgumentCaptor.forClass(ReminderNotification.class);
        verify(notificationSender).send(captor.capture());
        ReminderNotification notification = captor.getValue();
        assertThat(notification.recipientMobile()).isEqualTo("449876543210");
        assertThat(notification.senderMobile()).isEqualTo("447700900123");
        assertThat(notification.usesTemplate()).isTrue();
        assertThat(notification.templateName()).isEqualTo("renewal_reminder");
        assertThat(notification.templateLanguage()).isEqualTo("en_US");
        assertThat(notification.templateParameters())
                .containsExactly("Mr. ABC", "AG-0002", "Sunrise Heights B-12", "15", TODAY.plusDays(15).toString());
    }

    @Test
    void distinctTemplatesMaySendForTheSameAgreementAndLeadTime() {
        ReminderSetting first = settingWithDays(30);
        first.setWhatsappTemplateName("renewal_first");
        ReminderSetting second = settingWithDays(30);
        second.setWhatsappTemplateName("renewal_second");
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(first, second));
        stubCandidates(30, agreementEndingInDays(2L, 30));
        when(reminderRepository.existsByAgreementIdAndDaysBeforeExpiryAndWhatsappTemplateName(
                2L, 30, "renewal_first")).thenReturn(false);
        when(reminderRepository.existsByAgreementIdAndDaysBeforeExpiryAndWhatsappTemplateName(
                2L, 30, "renewal_second")).thenReturn(false);

        assertThat(service.processOrganization(ORGANIZATION_ID, TODAY)).isEqualTo(2);
        ArgumentCaptor<Reminder> captor = ArgumentCaptor.forClass(Reminder.class);
        verify(reminderRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues()).extracting(Reminder::getWhatsappTemplateName)
                .containsExactly("renewal_first", "renewal_second");
    }
}
