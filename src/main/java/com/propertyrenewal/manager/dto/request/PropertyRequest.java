package com.propertyrenewal.manager.dto.request;

import com.propertyrenewal.manager.enums.JurisdictionType;
import com.propertyrenewal.manager.enums.PropertyType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PropertyRequest(
        @NotNull(message = "Client is required") Long clientId,
        @NotBlank(message = "Taluka is required") @Size(max = 100) String taluka,
        @NotNull(message = "Jurisdiction type is required") JurisdictionType jurisdictionType,
        @NotNull(message = "Property type is required") PropertyType propertyType,
        @Positive(message = "Area must be greater than 0") BigDecimal areaSqFt,
        @Size(max = 150) String buildingName,
        @Size(max = 50) String unitNumber,
        @Size(max = 50) String floorNumber,
        @Size(max = 150) String roadName,
        @Size(max = 150) String location,
        @Size(max = 80) String surveyNumber) {
}
