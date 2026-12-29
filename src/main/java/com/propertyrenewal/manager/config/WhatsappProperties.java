package com.propertyrenewal.manager.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Deployment-level WhatsApp settings (secrets live in environment variables, never in the database).
 * provider: LOGGING writes messages to the log only; META_CLOUD sends through the WhatsApp Business Cloud API.
 */
@ConfigurationProperties(prefix = "app.whatsapp")
public record WhatsappProperties(String provider, String apiBaseUrl, String apiVersion,
                                 String phoneNumberId, String accessToken, String businessAccountId) {

    public static final String PROVIDER_LOGGING = "LOGGING";
    public static final String PROVIDER_META_CLOUD = "META_CLOUD";

    public String providerOrDefault() {
        return provider == null || provider.isBlank() ? PROVIDER_LOGGING : provider.trim().toUpperCase();
    }
}
