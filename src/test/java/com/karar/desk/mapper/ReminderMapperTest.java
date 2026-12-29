package com.karar.desk.mapper;

import com.karar.desk.TestData;
import com.karar.desk.dto.response.ReminderResponse;
import com.karar.desk.entity.Agreement;
import com.karar.desk.entity.Reminder;
import com.karar.desk.enums.ReminderChannel;
import com.karar.desk.enums.ReminderStatus;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderMapperTest {

    private final ReminderMapper mapper = Mappers.getMapper(ReminderMapper.class);

    @Test
    void mapsReminderWithAgreementNumber() {
        Agreement agreement = TestData.agreement(9L, TestData.property(5L, TestData.client(1L)),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 11, 30));
        Reminder reminder = new Reminder();
        TestData.stampAudit(reminder, 3L);
        reminder.setAgreement(agreement);
        reminder.setDaysBeforeExpiry(30);
        reminder.setScheduledFor(LocalDate.of(2026, 10, 31));
        reminder.setChannel(ReminderChannel.WHATSAPP);
        reminder.setStatus(ReminderStatus.SENT);

        ReminderResponse response = mapper.toResponse(reminder);

        assertThat(response.id()).isEqualTo(3L);
        assertThat(response.agreementId()).isEqualTo(9L);
        assertThat(response.agreementNumber()).isEqualTo("AG-0009");
        assertThat(response.daysBeforeExpiry()).isEqualTo(30);
        assertThat(response.scheduledFor()).isEqualTo(LocalDate.of(2026, 10, 31));
        assertThat(response.status()).isEqualTo(ReminderStatus.SENT);
    }
}
