package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.service.ReminderNotificationSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default sender: writes the message to the log instead of calling a messaging provider.
 * Provide another ReminderNotificationSender bean (WhatsApp Business API, SMS, e-mail) to really deliver reminders.
 */
@Component
@ConditionalOnProperty(name = "app.whatsapp.provider", havingValue = "LOGGING", matchIfMissing = true)
public class LoggingReminderNotificationSender implements ReminderNotificationSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingReminderNotificationSender.class);

    @Override
    public void send(ReminderNotification notification) {
        LOGGER.info("[{}] reminder to {} ({}): {}", notification.channel(), notification.recipientName(),
                maskMobile(notification.recipientMobile()), notification.messageText());
    }

    static String maskMobile(String mobile) {
        if (mobile == null || mobile.length() <= 4) {
            return "****";
        }
        return "******" + mobile.substring(mobile.length() - 4);
    }
}
