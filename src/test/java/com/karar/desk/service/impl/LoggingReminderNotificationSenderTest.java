package com.karar.desk.service.impl;

import com.karar.desk.enums.ReminderChannel;
import com.karar.desk.service.ReminderNotificationSender.ReminderNotification;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class LoggingReminderNotificationSenderTest {

    private final LoggingReminderNotificationSender sender = new LoggingReminderNotificationSender();

    @Test
    void sendingNeverThrows() {
        assertThatCode(() -> sender.send(ReminderNotification.plainText("Mr. ABC", "9876543210", ReminderChannel.WHATSAPP, "Hello")))
                .doesNotThrowAnyException();
    }

    @Test
    void mobileNumbersAreMaskedInLogs() {
        assertThat(LoggingReminderNotificationSender.maskMobile("9876543210")).isEqualTo("******3210");
        assertThat(LoggingReminderNotificationSender.maskMobile("123")).isEqualTo("****");
        assertThat(LoggingReminderNotificationSender.maskMobile(null)).isEqualTo("****");
    }
}
