package com.karar.desk.dto.response;

import com.karar.desk.enums.ReminderChannel;
import com.karar.desk.enums.ReminderStatus;

import java.time.LocalDate;

public record ReminderResponse(Long id, Long agreementId, String agreementNumber, int daysBeforeExpiry,
                               LocalDate scheduledFor, ReminderChannel channel, ReminderStatus status) {
}
