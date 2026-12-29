package com.karar.desk.dto.request;

import java.time.LocalTime;

public record ReminderDayScheduleRequest(int daysBeforeExpiry, LocalTime runTime) {
}
