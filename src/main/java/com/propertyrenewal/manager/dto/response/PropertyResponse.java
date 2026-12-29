package com.propertyrenewal.manager.dto.response;

import com.propertyrenewal.manager.enums.JurisdictionType;
import com.propertyrenewal.manager.enums.PropertyType;

import java.math.BigDecimal;
import java.time.Instant;

public record PropertyResponse(
        Long id, Long clientId, String clientCode, String ownerName,
        PropertyType propertyType, JurisdictionType jurisdictionType, String taluka, BigDecimal areaSqFt,
        String buildingName, String unitNumber, String floorNumber, String roadName, String location,
        String surveyNumber,
        String createdBy, Instant createdAt, String modifiedBy, Instant modifiedAt) {
}
