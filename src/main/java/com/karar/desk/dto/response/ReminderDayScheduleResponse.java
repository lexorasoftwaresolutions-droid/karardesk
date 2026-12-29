package com.karar.desk.dto.response;

import java.time.LocalTime;

public record ReminderDayScheduleResponse(int daysBeforeExpiry, LocalTime runTime) {
}
