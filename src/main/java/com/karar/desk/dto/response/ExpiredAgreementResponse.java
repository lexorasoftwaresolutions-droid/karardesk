package com.karar.desk.dto.response;

import com.karar.desk.enums.PropertyType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpiredAgreementResponse(
        Long agreementId, String agreementNumber, String clientName, String mobileWhatsapp,
        PropertyType propertyType, String buildingName, String unitNumber, String floorNumber,
        String roadName, String location, String taluka, BigDecimal areaSqFt, String surveyNumber,
        LocalDate agreementEndDate, long expiredInDays, String tokenNo) {
}
