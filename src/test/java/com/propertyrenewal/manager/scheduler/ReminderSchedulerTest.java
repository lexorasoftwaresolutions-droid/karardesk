package com.propertyrenewal.manager.scheduler;

import com.propertyrenewal.manager.service.ReminderProcessingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ReminderSchedulerTest {

    @Mock
    private ReminderProcessingService reminderProcessingService;

    @Test
    void everyTickHandsTheCurrentInstantToTheService() {
        Instant now = Instant.parse("2026-10-01T04:00:00Z");
        ReminderScheduler scheduler = new ReminderScheduler(reminderProcessingService, Clock.fixed(now, ZoneId.of("UTC")));

        scheduler.checkForDueReminderRuns();

        verify(reminderProcessingService).runScheduledProcessing(now);
    }

    @Test
    void runsEveryMinuteSoAdminChangesApplyWithoutARestart() throws Exception {
        Scheduled scheduled = ReminderScheduler.class.getMethod("checkForDueReminderRuns").getAnnotation(Scheduled.class);

        assertThat(scheduled.cron()).isEqualTo("0 * * * * *");
    }
}
