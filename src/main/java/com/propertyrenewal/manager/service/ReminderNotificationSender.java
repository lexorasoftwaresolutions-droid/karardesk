package com.propertyrenewal.manager.service;

import com.propertyrenewal.manager.enums.ReminderChannel;

import java.util.List;

/** Delivers a reminder message. The default implementation only logs; see MetaWhatsappReminderNotificationSender. */
public interface ReminderNotificationSender {

    void send(ReminderNotification notification);

    /**
     * @param recipientMobile    digits only, country code included (for example 919876543210)
     * @param messageText        plain text, used when no template is configured
     * @param templateName       approved WhatsApp template; null or blank means "send messageText"
     * @param templateParameters values for the template body placeholders, in order
     * @param senderMobile       optional international WhatsApp sender number selected for this reminder
     */
    record ReminderNotification(String recipientName, String recipientMobile, ReminderChannel channel,
                                String messageText, String templateName, String templateLanguage,
                                List<String> templateParameters, String senderMobile) {

        public ReminderNotification(String recipientName, String recipientMobile, ReminderChannel channel,
                                    String messageText, String templateName, String templateLanguage,
                                    List<String> templateParameters) {
            this(recipientName, recipientMobile, channel, messageText, templateName, templateLanguage,
                    templateParameters, null);
        }

        public boolean usesTemplate() {
            return templateName != null && !templateName.isBlank();
        }

        /** Plain-text notification without a template. */
        public static ReminderNotification plainText(String recipientName, String recipientMobile,
                                                     ReminderChannel channel, String messageText) {
            return new ReminderNotification(recipientName, recipientMobile, channel, messageText, null, null,
                    List.of(), null);
        }
    }
}
