package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.response.ReminderResponse;
import com.propertyrenewal.manager.entity.Agreement;
import com.propertyrenewal.manager.entity.Reminder;
import com.propertyrenewal.manager.enums.ReminderChannel;
import com.propertyrenewal.manager.enums.ReminderStatus;
import com.propertyrenewal.manager.mapper.ReminderMapper;
import com.propertyrenewal.manager.repository.ReminderRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import com.propertyrenewal.manager.service.ReminderProcessingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class ReminderServiceImplTest {

    @Mock
    private ReminderRepository reminderRepository;
    @Mock
    private ReminderProcessingService reminderProcessingService;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private ReminderServiceImpl service;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-10-01T06:00:00Z"), ZoneId.of("Asia/Kolkata"));
        service = new ReminderServiceImpl(reminderRepository, Mappers.getMapper(ReminderMapper.class),
                reminderProcessingService, currentUserProvider, fixedClock);
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        lenient().doCallRealMethod().when(currentUserProvider).getOrganizationIdForRead(any());
    }

    @Test
    void listReturnsTheOrganizationsReminders() {
        Agreement agreement = TestData.agreement(9L, TestData.property(5L, TestData.client(1L)),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 11, 30));
        Reminder reminder = new Reminder();
        TestData.stampAudit(reminder, 1L);
        reminder.setAgreement(agreement);
        reminder.setDaysBeforeExpiry(60);
        reminder.setScheduledFor(LocalDate.of(2026, 10, 1));
        reminder.setChannel(ReminderChannel.WHATSAPP);
        reminder.setStatus(ReminderStatus.SENT);
        when(reminderRepository.findAllOfOrganization(7L)).thenReturn(List.of(reminder));

        List<ReminderResponse> result = service.listReminders(null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).agreementNumber()).isEqualTo("AG-0009");
    }

    @Test
    void processNowRunsTheCheckForTheCurrentOrganizationAndTodaysDate() {
        when(currentUserProvider.getOrganizationId()).thenReturn(7L);
        when(reminderProcessingService.processOrganization(7L, LocalDate.of(2026, 10, 1))).thenReturn(3);

        assertThat(service.processRemindersNow()).isEqualTo(3);
    }
}
