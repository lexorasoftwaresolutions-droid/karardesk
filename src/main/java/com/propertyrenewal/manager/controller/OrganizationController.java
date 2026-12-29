package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.OrganizationRequest;
import com.propertyrenewal.manager.dto.response.ApiResponse;
import com.propertyrenewal.manager.dto.response.OrganizationResponse;
import com.propertyrenewal.manager.security.AccessRules;
import com.propertyrenewal.manager.service.OrganizationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Organization selection is available to organization admins; only super admins may create organizations. */
@RestController
@RequestMapping("/admin/organizations")
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping
    @PreAuthorize(AccessRules.ADMIN_ONLY)
    public ApiResponse<List<OrganizationResponse>> listOrganizations() {
        return ApiResponse.of(organizationService.listOrganizations());
    }

    @PostMapping
    @PreAuthorize(AccessRules.SUPER_ADMIN_ONLY)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrganizationResponse> createOrganization(@Valid @RequestBody OrganizationRequest request) {
        return ApiResponse.of(organizationService.createOrganization(request), "Organization created successfully");
    }
}
