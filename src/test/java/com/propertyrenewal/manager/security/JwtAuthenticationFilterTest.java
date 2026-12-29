package com.propertyrenewal.manager.security;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.service.TokenService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private TokenService tokenService;
    @Mock
    private UserDetailsService userDetailsService;
    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter filter;
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(tokenService, userDetailsService);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validTokenAuthenticatesTheUserLoadedFromTheDatabase() throws Exception {
        request.addHeader("Authorization", "Bearer good-token");
        when(tokenService.extractUsername("good-token")).thenReturn(Optional.of("admin"));
        when(userDetailsService.loadUserByUsername("admin")).thenReturn(TestData.adminUser());

        filter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isInstanceOf(AuthenticatedUser.class);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void requestWithoutHeaderStaysAnonymous() throws Exception {
        filter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(tokenService, userDetailsService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void invalidTokenStaysAnonymous() throws Exception {
        request.addHeader("Authorization", "Bearer broken");
        when(tokenService.extractUsername("broken")).thenReturn(Optional.empty());

        filter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void tokenOfDeletedUserStaysAnonymous() throws Exception {
        request.addHeader("Authorization", "Bearer old-token");
        when(tokenService.extractUsername("old-token")).thenReturn(Optional.of("ghost"));
        when(userDetailsService.loadUserByUsername("ghost")).thenThrow(new UsernameNotFoundException("gone"));

        filter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void disabledUserIsNotAuthenticated() throws Exception {
        request.addHeader("Authorization", "Bearer token");
        AuthenticatedUser disabled = new AuthenticatedUser(9L, 1L, "off", "hash", "Off", com.propertyrenewal.manager.enums.RoleType.VIEWER,
                false, java.util.Set.of());
        when(tokenService.extractUsername("token")).thenReturn(Optional.of("off"));
        when(userDetailsService.loadUserByUsername("off")).thenReturn(disabled);

        filter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
