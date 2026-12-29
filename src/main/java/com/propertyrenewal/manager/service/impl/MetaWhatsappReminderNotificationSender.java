package com.propertyrenewal.manager.service.impl;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.propertyrenewal.manager.config.WhatsappProperties;
import com.propertyrenewal.manager.service.ReminderNotificationSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sends reminders through the WhatsApp Business Cloud API (Meta).
 * Business-initiated messages must use an approved template, so configure the template name in the admin panel;
 * without a template a plain text message is sent, which WhatsApp only delivers inside a 24-hour customer window.
 * Any HTTP error is thrown as an exception; the caller records the reminder as FAILED.
 */
@Component
@ConditionalOnProperty(name = "app.whatsapp.provider", havingValue = "META_CLOUD")
public class MetaWhatsappReminderNotificationSender implements ReminderNotificationSender {

    private static final Logger log = LoggerFactory.getLogger(MetaWhatsappReminderNotificationSender.class);
    private final WhatsappProperties whatsappProperties;
    private final RestClient restClient;
    private final Map<String, String> senderPhoneNumberIds = new ConcurrentHashMap<>();

    public MetaWhatsappReminderNotificationSender(WhatsappProperties whatsappProperties, RestClient.Builder restClientBuilder) {
        this.whatsappProperties = whatsappProperties;
        this.restClient = restClientBuilder.build();
    }

    @Override
    public void send(ReminderNotification notification) {
        if (isBlank(whatsappProperties.accessToken())) {
            throw new IllegalStateException("WhatsApp is not configured: set WHATSAPP_ACCESS_TOKEN");
        }
        String phoneNumberId = resolvePhoneNumberId(notification.senderMobile());
        if (isBlank(phoneNumberId)) {
            throw new IllegalStateException("WhatsApp is not configured: set WHATSAPP_PHONE_NUMBER_ID or select a sender mobile number");
        }

        restClient.post()
                .uri(messagesUrl(phoneNumberId))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + whatsappProperties.accessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(buildRequestBody(notification))
                .retrieve()
                .toBodilessEntity();
    }

    String messagesUrl() {
        return messagesUrl(whatsappProperties.phoneNumberId());
    }

    String messagesUrl(String phoneNumberId) {
        String baseUrl = whatsappProperties.apiBaseUrl().replaceAll("/+$", "");
        String finalUrl = baseUrl + "/" + whatsappProperties.apiVersion() + "/" + phoneNumberId + "/messages";
        log.info("message base URL = {}", finalUrl);
        return finalUrl;
    }

    String phoneNumbersUrl() {
        String baseUrl = whatsappProperties.apiBaseUrl().replaceAll("/+$", "");
        return UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment(whatsappProperties.apiVersion(), whatsappProperties.businessAccountId(), "phone_numbers")
                .queryParam("fields", "id,display_phone_number")
                .queryParam("limit", 100)
                .build()
                .encode()
                .toUriString();
    }

    private String resolvePhoneNumberId(String senderMobile) {
        if (isBlank(senderMobile)) {
            return whatsappProperties.phoneNumberId();
        }
        if (isBlank(whatsappProperties.businessAccountId())) {
            throw new IllegalStateException(
                    "WhatsApp sender selection requires WHATSAPP_BUSINESS_ACCOUNT_ID to be configured");
        }

        String normalizedNumber = digitsOnly(senderMobile);
        return senderPhoneNumberIds.computeIfAbsent(normalizedNumber, this::lookupPhoneNumberId);
    }

    private String lookupPhoneNumberId(String selectedNumber) {
        PhoneNumberList phoneNumbers = restClient.get()
                .uri(phoneNumbersUrl())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + whatsappProperties.accessToken())
                .retrieve()
                .body(PhoneNumberList.class);
        if (phoneNumbers == null || phoneNumbers.data() == null) {
            throw new IllegalStateException("Unable to read WhatsApp Business phone numbers");
        }

        return phoneNumbers.data().stream()
                .filter(phoneNumber -> selectedNumber.equals(digitsOnly(phoneNumber.displayPhoneNumber())))
                .map(PhoneNumber::id)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "The selected WhatsApp sender number is not connected to the configured business account"));
    }

    private static String digitsOnly(String phoneNumber) {
        return phoneNumber == null ? "" : phoneNumber.replaceAll("\\D", "");
    }

    Map<String, Object> buildRequestBody(ReminderNotification notification) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messaging_product", "whatsapp");
        body.put("to", notification.recipientMobile());

        if (!notification.usesTemplate()) {
            body.put("type", "text");
            body.put("text", Map.of("body", notification.messageText()));
            log.info("build Request Body = {}", body);
            return body;
        }

        List<Map<String, String>> bodyParameters = new ArrayList<>();
        for (String parameterValue : notification.templateParameters()) {
            bodyParameters.add(Map.of("type", "text", "text", parameterValue));
        }
        Map<String, Object> template = new LinkedHashMap<>();
        template.put("name", notification.templateName());
        template.put("language", Map.of("code", notification.templateLanguage()));
        if (!bodyParameters.isEmpty()) {
            template.put("components", List.of(Map.of("type", "body", "parameters", bodyParameters)));
        }
        body.put("type", "template");
        body.put("template", template);
        log.info("build Request Body = {}", body);
        return body;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private record PhoneNumberList(List<PhoneNumber> data) {
    }

    private record PhoneNumber(String id, @JsonProperty("display_phone_number") String displayPhoneNumber) {
    }
}
