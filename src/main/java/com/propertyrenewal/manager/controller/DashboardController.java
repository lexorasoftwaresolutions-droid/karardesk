package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.response.ApiResponse;
import com.propertyrenewal.manager.dto.response.DashboardResponse;
import com.propertyrenewal.manager.security.AccessRules;
import com.propertyrenewal.manager.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    @PreAuthorize(AccessRules.ANY_LOGGED_IN_USER)
    public ApiResponse<DashboardResponse> getDashboard(
            @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(dashboardService.getSummary(organizationId));
    }
}
