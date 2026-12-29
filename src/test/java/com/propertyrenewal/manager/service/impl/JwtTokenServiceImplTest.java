package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.config.ApplicationProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenServiceImplTest {

    private ApplicationProperties propertiesWith(String secret, long minutes) {
        return new ApplicationProperties(new ApplicationProperties.Jwt(secret, minutes),
                new ApplicationProperties.Cors(List.of()), TestData.applicationProperties().reminders(),
                TestData.applicationProperties().bootstrap());
    }

    @Test
    void tokenRoundTripReturnsTheUsername() {
        JwtTokenServiceImpl service = new JwtTokenServiceImpl(TestData.applicationProperties());

        String token = service.generateToken("admin");

        assertThat(service.extractUsername(token)).contains("admin");
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtTokenServiceImpl service = new JwtTokenServiceImpl(TestData.applicationProperties());
        String token = service.generateToken("admin");

        assertThat(service.extractUsername(token + "x")).isEmpty();
        assertThat(service.extractUsername("not-a-token")).isEmpty();
        assertThat(service.extractUsername("")).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtTokenServiceImpl issuer = new JwtTokenServiceImpl(propertiesWith("another-secret-another-secret-123456", 60));
        JwtTokenServiceImpl verifier = new JwtTokenServiceImpl(TestData.applicationProperties());

        assertThat(verifier.extractUsername(issuer.generateToken("admin"))).isEmpty();
    }

    @Test
    void expiredTokenIsRejected() {
        JwtTokenServiceImpl service = new JwtTokenServiceImpl(propertiesWith("0123456789-0123456789-0123456789-ab", -5));

        assertThat(service.extractUsername(service.generateToken("admin"))).isEmpty();
    }

    @Test
    void shortSecretStopsTheApplicationFromStarting() {
        assertThatThrownBy(() -> new JwtTokenServiceImpl(propertiesWith("too-short", 60)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }
}
