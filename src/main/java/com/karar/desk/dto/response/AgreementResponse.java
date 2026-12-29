package com.karar.desk.dto.response;

import com.karar.desk.enums.AgreementStatus;
import com.karar.desk.enums.AgreementType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AgreementResponse(
        Long id, String agreementNumber, AgreementType agreementType, Long clientId, Long propertyId,
        Long renewedFromAgreementId, LocalDate startDate, LocalDate endDate, BigDecimal monthlyRent,
        BigDecimal securityDeposit, String remarks, AgreementStatus status,
        String createdBy, Instant createdAt, String modifiedBy, Instant modifiedAt, String tokenNo) {

    public static AgreementResponse withStatus(AgreementResponse source, AgreementStatus newStatus) {
        return new AgreementResponse(source.id(), source.agreementNumber(), source.agreementType(),
                source.clientId(), source.propertyId(), source.renewedFromAgreementId(), source.startDate(),
                source.endDate(), source.monthlyRent(), source.securityDeposit(), source.remarks(), newStatus,
                source.createdBy(), source.createdAt(), source.modifiedBy(), source.modifiedAt(), source.tokenNo());
    }
}
