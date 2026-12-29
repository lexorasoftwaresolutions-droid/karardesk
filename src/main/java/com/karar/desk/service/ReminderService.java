package com.karar.desk.service;

import com.karar.desk.dto.response.ReminderResponse;

import java.util.List;

public interface ReminderService {

    List<ReminderResponse> listReminders(Long organizationId);

    /** Runs the reminder check for the current organization right now; returns how many reminders were created. */
    int processRemindersNow();
}
