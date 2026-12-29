package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.CreateUserRequest;
import com.propertyrenewal.manager.dto.request.UpdateUserRequest;
import com.propertyrenewal.manager.dto.response.UserResponse;
import com.propertyrenewal.manager.exception.DuplicateResourceException;
import com.propertyrenewal.manager.service.UserManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserManagementControllerTest {

    private static final String CREATE_JSON = """
            {"username":"newuser","fullName":"New User","emailId":"n@example.com","password":"password1",
             "role":"MANAGER","permissions":["CLIENTS","PROPERTIES"],"active":true}
            """;

    @Mock
    private UserManagementService userManagementService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvcFor(new UserManagementController(userManagementService));
    }

    private UserResponse userResponse() {
        return new UserResponse(4L, "newuser", "New User", "n@example.com", "MANAGER", List.of("CLIENTS", "PROPERTIES"),
                true, 7L, "Acme Estates", "admin", Instant.parse("2026-01-01T00:00:00Z"), "admin", Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void listReturnsUsersWithoutPasswords() throws Exception {
        when(userManagementService.listUsers(null)).thenReturn(List.of(userResponse()));

        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].username").value("newuser"))
                .andExpect(jsonPath("$.data[0].permissions[1]").value("PROPERTIES"))
                .andExpect(jsonPath("$.data[0].organizationName").value("Acme Estates"))
                .andExpect(jsonPath("$.data[0].password").doesNotExist())
                .andExpect(jsonPath("$.data[0].passwordHash").doesNotExist());
    }

    @Test
    void createReturns201() throws Exception {
        when(userManagementService.createUser(any(CreateUserRequest.class))).thenReturn(userResponse());

        mockMvc.perform(post("/admin/users").contentType(MediaType.APPLICATION_JSON).content(CREATE_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("User created successfully"));
    }

    @Test
    void createWithShortPasswordReturns400() throws Exception {
        mockMvc.perform(post("/admin/users").contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_JSON.replace("password1", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Password must be 8 to 72 characters"));
    }

    @Test
    void duplicateUsernameReturns409() throws Exception {
        when(userManagementService.createUser(any(CreateUserRequest.class))).thenThrow(new DuplicateResourceException("Username already exists"));

        mockMvc.perform(post("/admin/users").contentType(MediaType.APPLICATION_JSON).content(CREATE_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Username already exists"));
    }

    @Test
    void updateReturnsTheChangedUser() throws Exception {
        when(userManagementService.updateUser(eq(4L), any(UpdateUserRequest.class))).thenReturn(userResponse());

        mockMvc.perform(put("/admin/users/4").contentType(MediaType.APPLICATION_JSON).content("""
                        {"fullName":"New User","emailId":"n@example.com","role":"VIEWER","permissions":["CLIENTS"],"active":false}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User updated successfully"));
    }


    @Test
    void listCanBeFilteredByOrganization() throws Exception {
        when(userManagementService.listUsers(3L)).thenReturn(List.of());

        mockMvc.perform(get("/admin/users").param("organizationId", "3")).andExpect(status().isOk());
        verify(userManagementService).listUsers(3L);
    }

    @Test
    void createCanNameTheOrganization() throws Exception {
        when(userManagementService.createUser(any(CreateUserRequest.class))).thenReturn(userResponse());

        mockMvc.perform(post("/admin/users").contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_JSON.replace("\"active\":true", "\"active\":true,\"organizationId\":3")))
                .andExpect(status().isCreated());
        org.mockito.ArgumentCaptor<CreateUserRequest> captor = org.mockito.ArgumentCaptor.forClass(CreateUserRequest.class);
        verify(userManagementService).createUser(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().organizationId()).isEqualTo(3L);
    }

    @Test
    void otherOrganizationIsForbidden() throws Exception {
        when(userManagementService.createUser(any(CreateUserRequest.class)))
                .thenThrow(new org.springframework.security.access.AccessDeniedException("no"));

        mockMvc.perform(post("/admin/users").contentType(MediaType.APPLICATION_JSON).content(CREATE_JSON))
                .andExpect(status().isForbidden());
    }
}
