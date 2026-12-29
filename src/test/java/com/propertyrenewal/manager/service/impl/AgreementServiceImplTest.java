package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.request.AgreementRequest;
import com.propertyrenewal.manager.dto.response.AgreementResponse;
import com.propertyrenewal.manager.entity.Agreement;
import com.propertyrenewal.manager.entity.Property;
import com.propertyrenewal.manager.enums.AgreementStatus;
import com.propertyrenewal.manager.enums.AgreementType;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.exception.ResourceNotFoundException;
import com.propertyrenewal.manager.mapper.AgreementMapper;
import com.propertyrenewal.manager.repository.AgreementRepository;
import com.propertyrenewal.manager.repository.PropertyRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import com.propertyrenewal.manager.service.CodeSequenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class AgreementServiceImplTest {

    private static final Long ORGANIZATION_ID = TestData.ORGANIZATION_ID;
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 1);

    @Mock
    private AgreementRepository agreementRepository;
    @Mock
    private PropertyRepository propertyRepository;
    @Mock
    private CodeSequenceService codeSequenceService;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private AgreementServiceImpl service;
    private Property property;
    private Agreement previousAgreement;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-10-01T06:00:00Z"), ZoneId.of("Asia/Kolkata"));
        service = new AgreementServiceImpl(agreementRepository, propertyRepository, codeSequenceService,
                Mappers.getMapper(AgreementMapper.class), currentUserProvider, fixedClock);
        lenient().when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        lenient().doCallRealMethod().when(currentUserProvider).getOrganizationIdForRead(any());
        property = TestData.property(5L, TestData.client(1L));
        previousAgreement = TestData.agreement(9L, property, LocalDate.of(2025, 11, 1), LocalDate.of(2026, 9, 30));
        previousAgreement.setTokenNo("TOK-9");
    }

    private void propertyExists() {
        when(propertyRepository.findDetailedByIdAndOrganizationId(5L, ORGANIZATION_ID)).thenReturn(Optional.of(property));
    }

    private AgreementRequest newAgreement(LocalDate start, LocalDate end) {
        return new AgreementRequest(1L, 5L, AgreementType.NEW, null, start, end,
                new BigDecimal("15000"), null, null, "TOK-NEW");
    }

    private AgreementRequest renewal(Long renewedFromId, LocalDate start) {
        return new AgreementRequest(1L, 5L, AgreementType.RENEWAL, renewedFromId, start, LocalDate.of(2027, 8, 31),
                new BigDecimal("16500"), null, "renewed", "TOK-RENEWAL");
    }

    // ---------- history ----------

    @Test
    void historyReturnsOnlyThisPropertysAgreementsWithComputedStatus() {
        propertyExists();
        Agreement active = TestData.agreement(10L, property, LocalDate.of(2026, 10, 1), LocalDate.of(2027, 8, 31));
        when(agreementRepository.findHistoryOfProperty(ORGANIZATION_ID, 5L)).thenReturn(List.of(active, previousAgreement));

        List<AgreementResponse> history = service.getAgreementHistory(1L, 5L, null);

        assertThat(history).extracting(AgreementResponse::status)
                .containsExactly(AgreementStatus.ACTIVE, AgreementStatus.EXPIRED);
        assertThat(history).extracting(AgreementResponse::propertyId).containsOnly(5L);
    }

    @Test
    void historyForAPropertyOfAnotherClientIsNotFound() {
        propertyExists();

        assertThatThrownBy(() -> service.getAgreementHistory(2L, 5L, null)).isInstanceOf(ResourceNotFoundException.class);
        verify(agreementRepository, never()).findHistoryOfProperty(any(), any());
    }

    @Test
    void historyForUnknownPropertyIsNotFound() {
        when(propertyRepository.findDetailedByIdAndOrganizationId(5L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAgreementHistory(1L, 5L, null)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getAgreementReturnsItOrNotFound() {
        when(agreementRepository.findDetailedByIdAndOrganizationId(9L, ORGANIZATION_ID)).thenReturn(Optional.of(previousAgreement));
        when(agreementRepository.findDetailedByIdAndOrganizationId(8L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThat(service.getAgreement(9L, null).status()).isEqualTo(AgreementStatus.EXPIRED);
        assertThatThrownBy(() -> service.getAgreement(8L, null)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void expiredAgreementsIncludeClientPropertyAndEndDateDetails() {
        when(agreementRepository.findUnrenewedEndedBefore(ORGANIZATION_ID, TODAY))
                .thenReturn(List.of(previousAgreement));

        var expired = service.getExpiredAgreements(null);

        assertThat(expired).hasSize(1);
        assertThat(expired.getFirst().agreementNumber()).isEqualTo("AG-0009");
        assertThat(expired.getFirst().clientName()).isEqualTo("Mr. ABC");
        assertThat(expired.getFirst().mobileWhatsapp()).isEqualTo("9876543210");
        assertThat(expired.getFirst().buildingName()).isEqualTo("Sunrise Heights");
        assertThat(expired.getFirst().unitNumber()).isEqualTo("B-12");
        assertThat(expired.getFirst().agreementEndDate()).isEqualTo(LocalDate.of(2026, 9, 30));
        assertThat(expired.getFirst().expiredInDays()).isEqualTo(1);
        assertThat(expired.getFirst().tokenNo()).isEqualTo("TOK-9");
    }

    @Test
    void expiringAgreementsIncludeDetailsForAgreementsEndingWithinThirtyDays() {
        Agreement expiring = TestData.agreement(10L, property, TODAY.minusMonths(10), TODAY.plusDays(12));
        expiring.setTokenNo("TOK-10");
        when(agreementRepository.findUnrenewedEndingBetween(ORGANIZATION_ID, TODAY, TODAY.plusDays(30)))
                .thenReturn(List.of(expiring));

        var result = service.getExpiringAgreements(null);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().clientName()).isEqualTo("Mr. ABC");
        assertThat(result.getFirst().mobileWhatsapp()).isEqualTo("9876543210");
        assertThat(result.getFirst().buildingName()).isEqualTo("Sunrise Heights");
        assertThat(result.getFirst().agreementEndDate()).isEqualTo(TODAY.plusDays(12));
        assertThat(result.getFirst().expiredInDays()).isEqualTo(12);
        assertThat(result.getFirst().tokenNo()).isEqualTo("TOK-10");
    }

    // ---------- new agreement ----------

    @Test
    void newAgreementGetsNumberOrganizationAndProperty() {
        propertyExists();
        when(codeSequenceService.nextCode(ORGANIZATION_ID, "AGREEMENT", "AG")).thenReturn("AG-0007");
        when(agreementRepository.save(any(Agreement.class))).thenAnswer(call -> call.getArgument(0));

        AgreementResponse response = service.createAgreement(newAgreement(TODAY, LocalDate.of(2027, 8, 31)));

        ArgumentCaptor<Agreement> captor = ArgumentCaptor.forClass(Agreement.class);
        verify(agreementRepository).save(captor.capture());
        assertThat(captor.getValue().getAgreementNumber()).isEqualTo("AG-0007");
        assertThat(captor.getValue().getOrganizationId()).isEqualTo(ORGANIZATION_ID);
        assertThat(captor.getValue().getProperty()).isSameAs(property);
        assertThat(captor.getValue().getRenewedFromAgreementId()).isNull();
        assertThat(captor.getValue().getTokenNo()).isEqualTo("TOK-NEW");
        assertThat(response.status()).isEqualTo(AgreementStatus.ACTIVE);
        assertThat(response.clientId()).isEqualTo(1L);
        assertThat(response.tokenNo()).isEqualTo("TOK-NEW");
    }

    @Test
    void endDateMustBeAfterStartDate() {
        propertyExists();

        assertThatThrownBy(() -> service.createAgreement(newAgreement(TODAY, TODAY)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("End date");
        verify(agreementRepository, never()).save(any());
    }

    @Test
    void agreementForAPropertyOfAnotherClientIsRejected() {
        propertyExists();
        AgreementRequest request = new AgreementRequest(2L, 5L, AgreementType.NEW, null, TODAY,
                LocalDate.of(2027, 8, 31), new BigDecimal("1000"), null, null, "TOK-OTHER");

        assertThatThrownBy(() -> service.createAgreement(request)).isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- renewal ----------

    @Test
    void renewalLinksToThePreviousAgreement() {
        propertyExists();
        when(agreementRepository.findDetailedByIdAndOrganizationId(9L, ORGANIZATION_ID)).thenReturn(Optional.of(previousAgreement));
        when(agreementRepository.existsByOrganizationIdAndRenewedFromAgreementId(ORGANIZATION_ID, 9L)).thenReturn(false);
        when(codeSequenceService.nextCode(ORGANIZATION_ID, "AGREEMENT", "AG")).thenReturn("AG-0008");
        when(agreementRepository.save(any(Agreement.class))).thenAnswer(call -> call.getArgument(0));

        AgreementResponse response = service.createAgreement(renewal(9L, LocalDate.of(2026, 10, 1)));

        assertThat(response.renewedFromAgreementId()).isEqualTo(9L);
        assertThat(response.agreementType()).isEqualTo(AgreementType.RENEWAL);
        assertThat(response.monthlyRent()).isEqualByComparingTo("16500");
        assertThat(response.tokenNo()).isEqualTo("TOK-RENEWAL");
    }

    @Test
    void renewalWithoutPreviousAgreementIdIsRejected() {
        propertyExists();

        assertThatThrownBy(() -> service.createAgreement(renewal(null, TODAY)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("renew");
    }

    @Test
    void renewalOfUnknownAgreementIsNotFound() {
        propertyExists();
        when(agreementRepository.findDetailedByIdAndOrganizationId(9L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createAgreement(renewal(9L, TODAY))).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void renewalOfAnotherPropertysAgreementIsRejected() {
        propertyExists();
        Property otherProperty = TestData.property(6L, TestData.client(1L));
        Agreement foreign = TestData.agreement(9L, otherProperty, LocalDate.of(2025, 11, 1), LocalDate.of(2026, 9, 30));
        when(agreementRepository.findDetailedByIdAndOrganizationId(9L, ORGANIZATION_ID)).thenReturn(Optional.of(foreign));

        assertThatThrownBy(() -> service.createAgreement(renewal(9L, TODAY)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("different property");
    }

    @Test
    void anAgreementCanOnlyBeRenewedOnce() {
        propertyExists();
        when(agreementRepository.findDetailedByIdAndOrganizationId(9L, ORGANIZATION_ID)).thenReturn(Optional.of(previousAgreement));
        when(agreementRepository.existsByOrganizationIdAndRenewedFromAgreementId(ORGANIZATION_ID, 9L)).thenReturn(true);

        assertThatThrownBy(() -> service.createAgreement(renewal(9L, TODAY)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already been renewed");
        verify(agreementRepository, never()).save(any());
    }

    @Test
    void renewalMustStartAfterThePreviousAgreementStarted() {
        propertyExists();
        when(agreementRepository.findDetailedByIdAndOrganizationId(9L, ORGANIZATION_ID)).thenReturn(Optional.of(previousAgreement));
        when(agreementRepository.existsByOrganizationIdAndRenewedFromAgreementId(ORGANIZATION_ID, 9L)).thenReturn(false);

        assertThatThrownBy(() -> service.createAgreement(renewal(9L, LocalDate.of(2025, 11, 1))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("start date");
    }
}
