package com.karar.desk.service.impl;

import com.karar.desk.TestData;
import com.karar.desk.dto.request.LoginRequest;
import com.karar.desk.dto.response.LoginResponse;
import com.karar.desk.security.AuthenticatedUser;
import com.karar.desk.service.TokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.karar.desk.entity.Organization;
import com.karar.desk.repository.OrganizationRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private TokenService tokenService;
    @Mock
    private OrganizationRepository organizationRepository;
    @InjectMocks
    private AuthenticationServiceImpl service;

    @Test
    void successfulLoginReturnsTokenRoleAndSortedPermissions() {
        AuthenticatedUser user = TestData.adminUser();
        Authentication authenticated = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        when(authenticationManager.authenticate(any())).thenReturn(authenticated);
        when(tokenService.generateToken("admin")).thenReturn("jwt-token");
        Organization organization = new Organization();
        organization.setName("Acme Estates");
        when(organizationRepository.findById(TestData.ORGANIZATION_ID)).thenReturn(Optional.of(organization));

        LoginResponse response = service.login(new LoginRequest("  admin  ", "secret"));

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.username()).isEqualTo("admin");
        assertThat(response.fullName()).isEqualTo("Admin User");
        assertThat(response.role()).isEqualTo("ADMIN");
        assertThat(response.organizationId()).isEqualTo(TestData.ORGANIZATION_ID);
        assertThat(response.organizationName()).isEqualTo("Acme Estates");
        assertThat(response.permissions()).containsExactly("AGREEMENTS", "CLIENTS", "PROPERTIES", "REMINDERS");

        ArgumentCaptor<Authentication> captor = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue().getPrincipal()).isEqualTo("admin");
    }

    @Test
    void wrongPasswordPropagatesBadCredentials() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> service.login(new LoginRequest("admin", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
    }
}
