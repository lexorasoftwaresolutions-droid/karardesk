package com.propertyrenewal.manager.config;

import com.propertyrenewal.manager.PropertyRenewalManagerApplication;
import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.service.InitialSetupService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.time.Clock;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ConfigurationClassesTest {

    @Test
    void applicationClockUsesTheBusinessTimeZone() {
        Clock clock = new ClockConfiguration().applicationClock(TestData.applicationProperties());

        assertThat(clock.getZone()).isEqualTo(ZoneId.of("Asia/Kolkata"));
    }

    @Test
    void passwordsAreStoredWithBcrypt() {
        PasswordEncoder encoder = new SecurityConfiguration().passwordEncoder();

        String hash = encoder.encode("Secret@123");

        assertThat(hash).startsWith("$2").isNotEqualTo("Secret@123");
        assertThat(encoder.matches("Secret@123", hash)).isTrue();
        assertThat(encoder.matches("wrong", hash)).isFalse();
    }

    @Test
    void corsAllowsOnlyTheConfiguredOrigins() {
        CorsConfigurationSource source = new SecurityConfiguration().corsConfigurationSource(TestData.applicationProperties());

        CorsConfiguration configuration = source.getCorsConfiguration(new MockHttpServletRequest("GET", "/clients"));

        assertThat(configuration).isNotNull();
        assertThat(configuration.getAllowedOrigins()).containsExactly("http://localhost:5173");
        assertThat(configuration.getAllowedHeaders()).contains("Authorization", "Content-Type");
    }

    @Test
    void startupRunnerCreatesTheFirstAdminThroughTheService() {
        InitialSetupService initialSetupService = mock(InitialSetupService.class);

        new InitialSetupRunner(initialSetupService).run(mock(ApplicationArguments.class));

        verify(initialSetupService).createInitialAdminIfAbsent();
    }

    @Test
    void applicationAndAuditingAreSwitchedOn() {
        assertThat(PropertyRenewalManagerApplication.class.isAnnotationPresent(SpringBootApplication.class)).isTrue();
        assertThat(JpaAuditingConfiguration.class.getAnnotation(EnableJpaAuditing.class).auditorAwareRef())
                .isEqualTo("securityAuditorAware");
    }

    @Test
    void propertiesRecordExposesNestedSettings() {
        ApplicationProperties properties = TestData.applicationProperties();

        assertThat(properties.jwt().expirationMinutes()).isEqualTo(60);
        assertThat(properties.reminders().expiringSoonDays()).isEqualTo(60);
        assertThat(properties.bootstrap().adminUsername()).isEqualTo("admin");
        assertThat(properties.cors().allowedOrigins()).hasSize(1);
    }
}
