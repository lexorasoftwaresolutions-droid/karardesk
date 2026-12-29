package com.propertyrenewal.manager.service;

import com.propertyrenewal.manager.dto.request.OrganizationRequest;
import com.propertyrenewal.manager.dto.response.OrganizationResponse;

import java.util.List;

/** Organizations are the tenants: each one has its own users, clients, properties, agreements and settings. */
public interface OrganizationService {

    List<OrganizationResponse> listOrganizations();

    /** Creates the organization together with its default reminder settings. */
    OrganizationResponse createOrganization(OrganizationRequest request);
}
