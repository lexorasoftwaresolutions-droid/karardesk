package com.propertyrenewal.manager.security;

import com.propertyrenewal.manager.TestData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityContextCurrentUserProviderTest {

    private final SecurityContextCurrentUserProvider provider = new SecurityContextCurrentUserProvider();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsTheLoggedInUserAndOrganization() {
        AuthenticatedUser user = TestData.adminUser();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));

        assertThat(provider.getCurrentUser()).isSameAs(user);
        assertThat(provider.getOrganizationId()).isEqualTo(TestData.ORGANIZATION_ID);
    }

    @Test
    void failsWhenNobodyIsLoggedIn() {
        assertThatThrownBy(provider::getCurrentUser).isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    void failsWhenPrincipalIsNotAnApplicationUser() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("plain-string", null));

        assertThatThrownBy(provider::getOrganizationId).isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }
}
