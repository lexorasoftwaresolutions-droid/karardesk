package com.propertyrenewal.manager.service;

import java.time.Instant;
import java.time.LocalDate;

public interface ReminderProcessingService {

    /** Creates and sends the reminders that are due for one organization; returns how many were created. */
    int processOrganization(Long organizationId, LocalDate today);

    /** Called every minute by the scheduler: runs every organization whose configured schedule is due. */
    int runScheduledProcessing(Instant now);
}
