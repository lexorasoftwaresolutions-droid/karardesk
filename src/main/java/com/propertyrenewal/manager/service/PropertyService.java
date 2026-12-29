package com.propertyrenewal.manager.service;

import com.propertyrenewal.manager.dto.request.PropertyRequest;
import com.propertyrenewal.manager.dto.response.PropertyResponse;

import java.util.List;

public interface PropertyService {

    /** @param clientId optional; when given, only that client's properties are returned */
    List<PropertyResponse> searchProperties(Long clientId, String searchText, Long organizationId);

    PropertyResponse getProperty(Long propertyId, Long organizationId);

    PropertyResponse createProperty(PropertyRequest request);

    /** Changes the details of a property. A property cannot be moved to a different client. */
    PropertyResponse updateProperty(Long propertyId, PropertyRequest request);

    /** Deletes a property; refused while it still has agreements, so rent history is never lost. */
    void deleteProperty(Long propertyId);
}
