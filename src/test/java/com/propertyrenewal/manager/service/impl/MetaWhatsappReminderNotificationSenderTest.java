package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.config.WhatsappProperties;
import com.propertyrenewal.manager.enums.ReminderChannel;
import com.propertyrenewal.manager.service.ReminderNotificationSender.ReminderNotification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MetaWhatsappReminderNotificationSenderTest {

    private static final String MESSAGES_URL = "https://graph.facebook.com/v21.0/555/messages";
    private static final String PHONE_NUMBERS_URL =
            "https://graph.facebook.com/v21.0/123/phone_numbers?fields=id%2Cdisplay_phone_number&limit=100";

    private MockRestServiceServer server;
    private MetaWhatsappReminderNotificationSender sender;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        sender = new MetaWhatsappReminderNotificationSender(
                new WhatsappProperties("META_CLOUD", "https://graph.facebook.com/", "v21.0", "555", "token-123", "123"), builder);
    }

    private ReminderNotification templateNotification() {
        return new ReminderNotification("Mr. ABC", "919876543210", ReminderChannel.WHATSAPP, "plain text",
                "renewal_reminder", "en", List.of("Mr. ABC", "AG-0001", "Plaza S-1", "30", "2026-12-01"));
    }

    @Test
    void templateMessageIsPostedWithTheBearerTokenAndOrderedParameters() {
        server.expect(requestTo(MESSAGES_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer token-123"))
                .andExpect(jsonPath("$.messaging_product").value("whatsapp"))
                .andExpect(jsonPath("$.to").value("919876543210"))
                .andExpect(jsonPath("$.type").value("template"))
                .andExpect(jsonPath("$.template.name").value("renewal_reminder"))
                .andExpect(jsonPath("$.template.language.code").value("en"))
                .andExpect(jsonPath("$.template.components[0].parameters[0].text").value("Mr. ABC"))
                .andExpect(jsonPath("$.template.components[0].parameters[4].text").value("2026-12-01"))
                .andRespond(withSuccess("{}", org.springframework.http.MediaType.APPLICATION_JSON));

        sender.send(templateNotification());

        server.verify();
    }

    @Test
    void withoutATemplateAPlainTextMessageIsSent() {
        server.expect(requestTo(MESSAGES_URL))
                .andExpect(jsonPath("$.type").value("text"))
                .andExpect(jsonPath("$.text.body").value("plain text"))
                .andRespond(withSuccess("{}", org.springframework.http.MediaType.APPLICATION_JSON));

        sender.send(ReminderNotification.plainText("Mr. ABC", "919876543210", ReminderChannel.WHATSAPP, "plain text"));

        server.verify();
    }

    @Test
    void selectedSenderMobileResolvesToItsMetaPhoneNumberId() {
        server.expect(requestTo(PHONE_NUMBERS_URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer token-123"))
                .andRespond(withSuccess("""
                        {"data":[{"id":"666","display_phone_number":"+44 7700 900123"}]}
                        """, org.springframework.http.MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://graph.facebook.com/v21.0/666/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.to").value("919876543210"))
                .andRespond(withSuccess("{}", org.springframework.http.MediaType.APPLICATION_JSON));

        sender.send(new ReminderNotification("Mr. ABC", "919876543210", ReminderChannel.WHATSAPP, "plain text",
                null, null, List.of(), "+44 (7700) 900123"));

        server.verify();
    }

    @Test
    void providerErrorIsThrownSoTheReminderCanBeMarkedFailed() {
        server.expect(requestTo(MESSAGES_URL)).andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> sender.send(templateNotification())).isInstanceOf(RestClientResponseException.class);
    }

    @Test
    void missingCredentialsFailBeforeAnyRequestIsMade() {
        MetaWhatsappReminderNotificationSender unconfigured = new MetaWhatsappReminderNotificationSender(
                new WhatsappProperties("META_CLOUD", "https://graph.facebook.com", "v21.0", "", "", null), RestClient.builder());

        assertThatThrownBy(() -> unconfigured.send(templateNotification()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("WHATSAPP_ACCESS_TOKEN");
    }

    @Test
    void urlIgnoresATrailingSlashOnTheBaseAddress() {
        assertThat(sender.messagesUrl()).isEqualTo(MESSAGES_URL);
    }
}
