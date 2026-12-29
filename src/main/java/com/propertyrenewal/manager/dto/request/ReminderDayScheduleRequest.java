package com.propertyrenewal.manager.dto.request;

import java.time.LocalTime;

public record ReminderDayScheduleRequest(int daysBeforeExpiry, LocalTime runTime) {
}
