package com.karar.desk.dto.response;

import com.karar.desk.enums.JurisdictionType;
import com.karar.desk.enums.PropertyType;

import java.math.BigDecimal;
import java.time.Instant;

public record PropertyResponse(
        Long id, Long clientId, String clientCode, String ownerName,
        PropertyType propertyType, JurisdictionType jurisdictionType, String taluka, BigDecimal areaSqFt,
        String buildingName, String unitNumber, String floorNumber, String roadName, String location,
        String surveyNumber,
        String createdBy, Instant createdAt, String modifiedBy, Instant modifiedAt) {
}
