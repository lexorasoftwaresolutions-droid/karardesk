package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.OrganizationRequest;
import com.propertyrenewal.manager.dto.response.OrganizationResponse;
import com.propertyrenewal.manager.exception.DuplicateResourceException;
import com.propertyrenewal.manager.security.AccessRules;
import com.propertyrenewal.manager.service.OrganizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class OrganizationControllerTest {

    @Mock
    private OrganizationService organizationService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvcFor(new OrganizationController(organizationService));
    }

    private OrganizationResponse response() {
        return new OrganizationResponse(3L, "Acme Estates", 2L, "root", Instant.parse("2026-01-01T00:00:00Z"),
                "root", Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void listReturnsOrganizationsWithUserCounts() throws Exception {
        when(organizationService.listOrganizations()).thenReturn(List.of(response()));

        mockMvc.perform(get("/admin/organizations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Acme Estates"))
                .andExpect(jsonPath("$.data[0].userCount").value(2));
    }

    @Test
    void organizationListIsAvailableToAdminsButCreationIsSuperAdminOnly() throws Exception {
        assertThat(OrganizationController.class.getMethod("listOrganizations")
                .getAnnotation(PreAuthorize.class).value()).isEqualTo(AccessRules.ADMIN_ONLY);
        assertThat(OrganizationController.class.getMethod("createOrganization", OrganizationRequest.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo(AccessRules.SUPER_ADMIN_ONLY);
    }

    @Test
    void createReturns201() throws Exception {
        when(organizationService.createOrganization(any(OrganizationRequest.class))).thenReturn(response());

        mockMvc.perform(post("/admin/organizations").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Acme Estates\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(3))
                .andExpect(jsonPath("$.message").value("Organization created successfully"));
    }

    @Test
    void blankNameReturns400() throws Exception {
        mockMvc.perform(post("/admin/organizations").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateNameReturns409() throws Exception {
        when(organizationService.createOrganization(any(OrganizationRequest.class)))
                .thenThrow(new DuplicateResourceException("An organization with this name already exists"));

        mockMvc.perform(post("/admin/organizations").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Acme\"}"))
                .andExpect(status().isConflict());
    }
}
