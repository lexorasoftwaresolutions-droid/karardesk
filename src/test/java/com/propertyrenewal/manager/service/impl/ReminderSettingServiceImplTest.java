package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.config.WhatsappProperties;
import com.propertyrenewal.manager.dto.request.ReminderSettingRequest;
import com.propertyrenewal.manager.dto.request.ReminderDayScheduleRequest;
import com.propertyrenewal.manager.dto.response.ReminderSettingResponse;
import com.propertyrenewal.manager.entity.ReminderSetting;
import com.propertyrenewal.manager.enums.SchedulerFrequency;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.mapper.ReminderSettingMapper;
import com.propertyrenewal.manager.repository.ReminderSettingRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReminderSettingServiceImplTest {

    private static final Long ORGANIZATION_ID = TestData.ORGANIZATION_ID;

    @Mock
    private ReminderSettingRepository reminderSettingRepository;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private ReminderSettingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ReminderSettingServiceImpl(reminderSettingRepository,
                Mappers.getMapper(ReminderSettingMapper.class), currentUserProvider,
                new WhatsappProperties("META_CLOUD", "https://graph.facebook.com", "v21.0", "123", "secret", null));
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        lenient().doCallRealMethod().when(currentUserProvider).getOrganizationIdForSettingsRead(any());
    }

    @Test
    void getReturnsTheStoredSettings() {
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID))
                .thenReturn(List.of(ReminderSetting.createDefault(ORGANIZATION_ID)));

        List<ReminderSettingResponse> response = service.getSettings(null);

        assertThat(response.getFirst().reminderDays()).containsExactly(60, 30, 15);
        verify(reminderSettingRepository, never()).save(any());
    }

    @Test
    void getCreatesTheDefaultsOnFirstUse() {
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of());
        when(reminderSettingRepository.save(any(ReminderSetting.class))).thenAnswer(call -> call.getArgument(0));

        List<ReminderSettingResponse> response = service.getSettings(null);

        assertThat(response.getFirst().enabled()).isTrue();
        assertThat(response.getFirst().schedulerFrequency()).isEqualTo(SchedulerFrequency.DAILY);
    }

    @Test
    void superAdminCanReadSettingsForASelectedOrganization() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.superAdminUser());
        when(reminderSettingRepository.findByOrganizationId(88L))
                .thenReturn(List.of(ReminderSetting.createDefault(88L)));

        List<ReminderSettingResponse> response = service.getSettings(88L);

        assertThat(response).hasSize(1);
        verify(reminderSettingRepository).findByOrganizationId(88L);
    }

    @Test
    void nonSuperAdminCannotUseSettingsOrganizationFilterToCrossTenants() {
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID))
                .thenReturn(List.of(ReminderSetting.createDefault(ORGANIZATION_ID)));

        service.getSettings(88L);

        verify(reminderSettingRepository).findByOrganizationId(ORGANIZATION_ID);
        verify(reminderSettingRepository, never()).findByOrganizationId(88L);
    }

    @Test
    void superAdminWithoutAnOrganizationFilterSeesOwnOrganizationSettingsRatherThanAggregate() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.superAdminUser());
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID))
                .thenReturn(List.of(ReminderSetting.createDefault(ORGANIZATION_ID)));

        service.getSettings(null);

        verify(reminderSettingRepository).findByOrganizationId(ORGANIZATION_ID);
    }

    @Test
    void updateChangesFrequencyDaysAndResetsLastRun() {
        ReminderSetting existing = ReminderSetting.createDefault(ORGANIZATION_ID);
        existing.setLastRunAt(Instant.parse("2026-10-01T00:00:00Z"));
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(existing));
        when(reminderSettingRepository.save(any(ReminderSetting.class))).thenAnswer(call -> call.getArgument(0));

        ReminderSettingResponse response = service.updateSettings(new ReminderSettingRequest(
                true, Set.of(30, 15), SchedulerFrequency.WEEKLY, LocalTime.of(8, 30), DayOfWeek.FRIDAY));

        assertThat(response.schedulerFrequency()).isEqualTo(SchedulerFrequency.WEEKLY);
        assertThat(response.runTime()).isEqualTo(LocalTime.of(8, 30));
        assertThat(response.runDayOfWeek()).isEqualTo(DayOfWeek.FRIDAY);
        assertThat(response.reminderDays()).containsExactly(30, 15);
        assertThat(response.reminderSchedules()).extracting("runTime")
                .containsOnly(LocalTime.of(8, 30));
        assertThat(existing.getLastRunAt()).isNull();
    }

    @Test
    void updateStoresDifferentTimeForEachConfiguredReminderDay() {
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of());
        when(reminderSettingRepository.save(any(ReminderSetting.class))).thenAnswer(call -> call.getArgument(0));

        ReminderSettingResponse response = service.updateSettings(new ReminderSettingRequest(
                true, Set.of(60, 30), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null,
                true, "91", "renewal_reminder", "en", null,
                List.of(new ReminderDayScheduleRequest(60, LocalTime.of(9, 0)),
                        new ReminderDayScheduleRequest(30, LocalTime.of(18, 30)))));

        assertThat(response.reminderSchedules()).extracting("daysBeforeExpiry").containsExactly(60, 30);
        assertThat(response.reminderSchedules()).extracting("runTime")
                .containsExactly(LocalTime.of(9, 0), LocalTime.of(18, 30));
    }

    @Test
    void hourlyScheduleDropsTheRunTime() {
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of());
        when(reminderSettingRepository.save(any(ReminderSetting.class))).thenAnswer(call -> call.getArgument(0));

        ReminderSettingResponse response = service.updateSettings(
                new ReminderSettingRequest(true, Set.of(60), SchedulerFrequency.HOURLY, LocalTime.of(9, 0), null));

        assertThat(response.runTime()).isNull();
        ArgumentCaptor<ReminderSetting> captor = ArgumentCaptor.forClass(ReminderSetting.class);
        verify(reminderSettingRepository).save(captor.capture());
        assertThat(captor.getValue().getOrganizationId()).isEqualTo(ORGANIZATION_ID);
    }

    @Test
    void enabledSettingsNeedAtLeastOneDay() {
        assertThatThrownBy(() -> service.updateSettings(
                new ReminderSettingRequest(true, Set.of(), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("at least one");
        assertThatThrownBy(() -> service.updateSettings(
                new ReminderSettingRequest(true, null, SchedulerFrequency.DAILY, LocalTime.of(9, 0), null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void daysOutsideTheAllowedRangeAreRejected() {
        assertThatThrownBy(() -> service.updateSettings(
                new ReminderSettingRequest(true, Set.of(0), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("between 1 and 365");
        assertThatThrownBy(() -> service.updateSettings(
                new ReminderSettingRequest(true, Set.of(400), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void dailyAndWeeklyNeedARunTimeAndWeeklyNeedsADay() {
        assertThatThrownBy(() -> service.updateSettings(
                new ReminderSettingRequest(true, Set.of(60), SchedulerFrequency.DAILY, null, null)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("time of day");
        assertThatThrownBy(() -> service.updateSettings(
                new ReminderSettingRequest(true, Set.of(60), SchedulerFrequency.WEEKLY, LocalTime.of(9, 0), null)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("day of the week");
    }

    @Test
    void disabledSettingsMayHaveNoDays() {
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of());
        when(reminderSettingRepository.save(any(ReminderSetting.class))).thenAnswer(call -> call.getArgument(0));

        ReminderSettingResponse response = service.updateSettings(
                new ReminderSettingRequest(false, null, SchedulerFrequency.DAILY, LocalTime.of(9, 0), null));

        assertThat(response.enabled()).isFalse();
        assertThat(response.reminderDays()).isEmpty();
    }


    @Test
    void whatsappSettingsAreStoredAndTheDeliveryProviderIsReported() {
        ReminderSetting existing = ReminderSetting.createDefault(ORGANIZATION_ID);
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(existing));
        when(reminderSettingRepository.save(any(ReminderSetting.class))).thenAnswer(call -> call.getArgument(0));

        ReminderSettingResponse response = service.updateSettings(new ReminderSettingRequest(
                true, Set.of(60), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null,
                false, " 44 ", " renewal_reminder ", "en_US"));

        assertThat(response.whatsappEnabled()).isFalse();
        assertThat(response.whatsappCountryCode()).isEqualTo("44");
        assertThat(response.whatsappTemplateName()).isEqualTo("renewal_reminder");
        assertThat(response.whatsappTemplateLanguage()).isEqualTo("en_US");
        assertThat(response.deliveryProvider()).isEqualTo("META_CLOUD");
    }

    @Test
    void senderMobileIsNormalizedAndPersistedWithTheReminderSetting() {
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of());
        when(reminderSettingRepository.save(any(ReminderSetting.class))).thenAnswer(call -> call.getArgument(0));

        ReminderSettingResponse response = service.updateSettings(new ReminderSettingRequest(
                true, Set.of(30), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null,
                true, "91", "renewal_reminder", "en", null, null, "+44 (7700) 900123"));

        assertThat(response.whatsappSenderMobile()).isEqualTo("447700900123");
        ArgumentCaptor<ReminderSetting> captor = ArgumentCaptor.forClass(ReminderSetting.class);
        verify(reminderSettingRepository).save(captor.capture());
        assertThat(captor.getValue().getWhatsappSenderMobile()).isEqualTo("447700900123");
    }

    @Test
    void senderMobileMustContainAnInternationalNumber() {
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> service.updateSettings(new ReminderSettingRequest(
                true, Set.of(30), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null,
                true, "91", "renewal_reminder", "en", null, null, "1234")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("country code");
    }

    @Test
    void whatsappFieldsLeftOutKeepTheirStoredValues() {
        ReminderSetting existing = ReminderSetting.createDefault(ORGANIZATION_ID);
        existing.setWhatsappCountryCode("44");
        existing.setWhatsappTemplateName("renewal_reminder");
        existing.setWhatsappSenderMobile("447700900123");
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(existing));
        when(reminderSettingRepository.save(any(ReminderSetting.class))).thenAnswer(call -> call.getArgument(0));

        ReminderSettingResponse response = service.updateSettings(
                new ReminderSettingRequest(true, Set.of(60), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null));

        assertThat(response.whatsappEnabled()).isTrue();
        assertThat(response.whatsappCountryCode()).isEqualTo("44");
        assertThat(response.whatsappTemplateName()).isEqualTo("renewal_reminder");
        assertThat(response.whatsappSenderMobile()).isEqualTo("447700900123");
    }

    @Test
    void blankTemplateNameClearsTheTemplateSoPlainTextIsSent() {
        ReminderSetting existing = ReminderSetting.createDefault(ORGANIZATION_ID);
        existing.setWhatsappTemplateName("renewal_reminder");
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(existing));
        when(reminderSettingRepository.save(any(ReminderSetting.class))).thenAnswer(call -> call.getArgument(0));

        ReminderSettingResponse response = service.updateSettings(new ReminderSettingRequest(
                true, Set.of(60), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null, null, null, "  ", null));

        assertThat(response.whatsappTemplateName()).isNull();
    }

    @Test
    void duplicateTemplateNamesCannotBeConfiguredTwice() {
        ReminderSetting existing = ReminderSetting.createDefault(ORGANIZATION_ID);
        existing.setId(10L);
        existing.setWhatsappTemplateName("renewal_reminder");
        ReminderSetting anotherSetting = ReminderSetting.createDefault(ORGANIZATION_ID);
        anotherSetting.setId(11L);
        anotherSetting.setWhatsappTemplateName("other_template");
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID))
                .thenReturn(List.of(existing, anotherSetting));

        assertThatThrownBy(() -> service.updateSettings(new ReminderSettingRequest(
                true, Set.of(30), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null,
                true, "91", "renewal_reminder", "en", 11L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already configured");
    }

    @Test
    void settingIdUpdatesOnlyTheOwnedSetting() {
        ReminderSetting existing = ReminderSetting.createDefault(ORGANIZATION_ID);
        existing.setId(10L);
        when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        when(reminderSettingRepository.findByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of(existing));
        when(reminderSettingRepository.findByIdAndOrganizationId(10L, ORGANIZATION_ID))
                .thenReturn(java.util.Optional.of(existing));
        when(reminderSettingRepository.save(any(ReminderSetting.class))).thenAnswer(call -> call.getArgument(0));

        ReminderSettingResponse response = service.updateSettings(new ReminderSettingRequest(
                true, Set.of(30), SchedulerFrequency.DAILY, LocalTime.of(9, 0), null,
                true, "44", "renewal_notice", "en_US", 10L));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.whatsappTemplateName()).isEqualTo("renewal_notice");
        assertThat(existing.getWhatsappCountryCode()).isEqualTo("44");
    }
}
