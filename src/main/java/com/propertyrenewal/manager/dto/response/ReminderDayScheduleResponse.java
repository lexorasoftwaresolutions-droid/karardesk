package com.propertyrenewal.manager.dto.response;

import java.time.LocalTime;

public record ReminderDayScheduleResponse(int daysBeforeExpiry, LocalTime runTime) {
}
