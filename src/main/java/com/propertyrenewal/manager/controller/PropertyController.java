package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.PropertyRequest;
import com.propertyrenewal.manager.dto.response.ApiResponse;
import com.propertyrenewal.manager.dto.response.PropertyResponse;
import com.propertyrenewal.manager.security.AccessRules;
import com.propertyrenewal.manager.service.PropertyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/properties")
public class PropertyController {

    private final PropertyService propertyService;

    public PropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @GetMapping
    @PreAuthorize(AccessRules.READ_PROPERTIES)
    public ApiResponse<List<PropertyResponse>> searchProperties(
            @RequestParam(name = "clientId", required = false) Long clientId,
            @RequestParam(name = "q", defaultValue = "") String searchText,
            @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(propertyService.searchProperties(clientId, searchText, organizationId));
    }

    @GetMapping("/{propertyId}")
    @PreAuthorize(AccessRules.READ_PROPERTIES)
    public ApiResponse<PropertyResponse> getProperty(@PathVariable Long propertyId,
                                                     @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(propertyService.getProperty(propertyId, organizationId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(AccessRules.MODIFY_PROPERTIES)
    public ApiResponse<PropertyResponse> createProperty(@Valid @RequestBody PropertyRequest request) {
        return ApiResponse.of(propertyService.createProperty(request), "Property saved successfully");
    }

    @PutMapping("/{propertyId}")
    @PreAuthorize(AccessRules.MODIFY_PROPERTIES)
    public ApiResponse<PropertyResponse> updateProperty(@PathVariable Long propertyId, @Valid @RequestBody PropertyRequest request) {
        return ApiResponse.of(propertyService.updateProperty(propertyId, request), "Property updated successfully");
    }

    @DeleteMapping("/{propertyId}")
    @PreAuthorize(AccessRules.MODIFY_PROPERTIES)
    public ApiResponse<Void> deleteProperty(@PathVariable Long propertyId) {
        propertyService.deleteProperty(propertyId);
        return ApiResponse.of(null, "Property deleted successfully");
    }
}
