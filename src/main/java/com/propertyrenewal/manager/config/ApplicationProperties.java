package com.propertyrenewal.manager.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Typed view of the "app.*" settings in application.yml (all overridable through environment variables). */
@ConfigurationProperties(prefix = "app")
public record ApplicationProperties(Jwt jwt, Cors cors, Reminders reminders, Bootstrap bootstrap) {

    public record Jwt(String secret, long expirationMinutes) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record Reminders(String timeZone, int expiringSoonDays) {
    }

    public record Bootstrap(String organizationName, String adminUsername, String adminPassword,
                            String adminFullName, String adminEmail) {
    }
}
