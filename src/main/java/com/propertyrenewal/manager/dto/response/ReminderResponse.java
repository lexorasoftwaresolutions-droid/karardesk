package com.propertyrenewal.manager.dto.response;

import com.propertyrenewal.manager.enums.ReminderChannel;
import com.propertyrenewal.manager.enums.ReminderStatus;

import java.time.LocalDate;

public record ReminderResponse(Long id, Long agreementId, String agreementNumber, int daysBeforeExpiry,
                               LocalDate scheduledFor, ReminderChannel channel, ReminderStatus status) {
}
