package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.LoginRequest;
import com.propertyrenewal.manager.dto.response.LoginResponse;
import com.propertyrenewal.manager.service.AuthenticationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthenticationControllerTest {

    @Mock
    private AuthenticationService authenticationService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvcFor(new AuthenticationController(authenticationService));
    }

    @Test
    void validLoginReturnsTokenInsideTheDataEnvelope() throws Exception {
        when(authenticationService.login(new LoginRequest("admin", "secret")))
                .thenReturn(new LoginResponse("jwt", "admin", "Admin User", "ADMIN", List.of("CLIENTS"), 7L, "Acme Estates"));

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"secret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").value("jwt"))
                .andExpect(jsonPath("$.data.role").value("ADMIN"))
                .andExpect(jsonPath("$.data.organizationName").value("Acme Estates"))
                .andExpect(jsonPath("$.data.permissions[0]").value("CLIENTS"));
    }

    @Test
    void missingPasswordIsRejectedBeforeReachingTheService() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"admin\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Password is required"));
    }

    @Test
    void wrongCredentialsReturn401() throws Exception {
        when(authenticationService.login(new LoginRequest("admin", "wrong"))).thenThrow(new BadCredentialsException("bad"));

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }
}
