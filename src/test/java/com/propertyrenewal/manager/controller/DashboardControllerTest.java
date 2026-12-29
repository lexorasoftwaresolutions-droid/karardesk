package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.response.DashboardResponse;
import com.propertyrenewal.manager.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private DashboardService dashboardService;

    @Test
    void returnsTheDashboardSummary() throws Exception {
        when(dashboardService.getSummary(42L)).thenReturn(new DashboardResponse(12, 30, 45, 6, 3, 7));

        ControllerTestSupport.mockMvcFor(new DashboardController(dashboardService))
                .perform(get("/dashboard").param("organizationId", "42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalClients").value(12))
                .andExpect(jsonPath("$.data.totalProperties").value(30))
                .andExpect(jsonPath("$.data.activeAgreements").value(45))
                .andExpect(jsonPath("$.data.expiringIn30Days").value(6))
                .andExpect(jsonPath("$.data.expired").value(3))
                .andExpect(jsonPath("$.data.documentsPending").value(7));
    }
}
