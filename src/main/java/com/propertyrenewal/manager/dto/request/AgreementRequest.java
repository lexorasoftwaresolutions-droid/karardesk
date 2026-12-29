package com.propertyrenewal.manager.dto.request;

import com.propertyrenewal.manager.enums.AgreementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AgreementRequest(@NotNull(message = "Client is required")
                               Long clientId,
                               @NotNull(message = "Property is required")
                               Long propertyId,
                               @NotNull(message = "Agreement type is required")
                               AgreementType agreementType,
                               Long renewedFromAgreementId,
                               @NotNull(message = "Start date is required")
                               LocalDate startDate,
                               @NotNull(message = "End date is required")
                               LocalDate endDate,
                               @NotNull(message = "Monthly rent is required")
                               @Positive(message = "Monthly rent must be greater than 0")
                               BigDecimal monthlyRent,
                               @Positive(message = "Security deposit must be greater than 0")
                               BigDecimal securityDeposit,
                               @Size(max = 500)
                               String remarks,
                               @NotNull(message = "Token no is required")
                               String tokenNo) {

}
