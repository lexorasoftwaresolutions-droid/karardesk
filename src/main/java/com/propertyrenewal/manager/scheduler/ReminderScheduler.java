package com.propertyrenewal.manager.scheduler;

import com.propertyrenewal.manager.service.ReminderProcessingService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Wakes up every minute and lets the service run whichever organizations are due according to their own
 * admin-configured frequency. Changing the frequency in the admin panel therefore needs no restart.
 */
@Component
public class ReminderScheduler {

    private final ReminderProcessingService reminderProcessingService;
    private final Clock clock;

    public ReminderScheduler(ReminderProcessingService reminderProcessingService, Clock clock) {
        this.reminderProcessingService = reminderProcessingService;
        this.clock = clock;
    }

    @Scheduled(cron = "0 * * * * *")
    public void checkForDueReminderRuns() {
        reminderProcessingService.runScheduledProcessing(clock.instant());
    }
}
