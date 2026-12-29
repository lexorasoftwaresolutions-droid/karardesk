package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.request.AgreementRequest;
import com.propertyrenewal.manager.dto.response.AgreementResponse;
import com.propertyrenewal.manager.entity.Agreement;
import com.propertyrenewal.manager.enums.AgreementType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class AgreementMapperTest {

    private final AgreementMapper mapper = Mappers.getMapper(AgreementMapper.class);

    @Test
    void responseHasPropertyAndClientIdsButNoStatusYet() {
        Agreement agreement = TestData.agreement(9L, TestData.property(5L, TestData.client(1L)),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 11, 30));
        agreement.setTokenNo("TOK-9");

        AgreementResponse response = mapper.toResponse(agreement);

        assertThat(response.id()).isEqualTo(9L);
        assertThat(response.propertyId()).isEqualTo(5L);
        assertThat(response.clientId()).isEqualTo(1L);
        assertThat(response.agreementNumber()).isEqualTo("AG-0009");
        assertThat(response.tokenNo()).isEqualTo("TOK-9");
        assertThat(response.monthlyRent()).isEqualByComparingTo("15000");
        assertThat(response.status()).isNull();
        assertThat(response.createdBy()).isEqualTo("creator");
    }

    @Test
    void requestBecomesEntityWithoutPropertyOrNumber() {
        AgreementRequest request = new AgreementRequest(1L, 5L, AgreementType.RENEWAL, 9L, LocalDate.of(2026, 12, 1),
                LocalDate.of(2027, 10, 31), new BigDecimal("16000"), new BigDecimal("48000"), "renewed", "TOK-9");

        Agreement agreement = mapper.toEntity(request);

        assertThat(agreement.getAgreementType()).isEqualTo(AgreementType.RENEWAL);
        assertThat(agreement.getRenewedFromAgreementId()).isEqualTo(9L);
        assertThat(agreement.getStartDate()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(agreement.getMonthlyRent()).isEqualByComparingTo("16000");
        assertThat(agreement.getTokenNo()).isEqualTo("TOK-9");
        assertThat(agreement.getProperty()).isNull();
        assertThat(agreement.getAgreementNumber()).isNull();
    }
}
