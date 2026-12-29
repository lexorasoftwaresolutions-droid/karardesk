package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.dto.response.DashboardResponse;
import com.propertyrenewal.manager.repository.AgreementRepository;
import com.propertyrenewal.manager.repository.ClientRepository;
import com.propertyrenewal.manager.repository.DocumentRepository;
import com.propertyrenewal.manager.repository.PropertyRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import static org.mockito.ArgumentMatchers.any;
import com.propertyrenewal.manager.TestData;

@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 10, 1);

    @Mock
    private ClientRepository clientRepository;
    @Mock
    private PropertyRepository propertyRepository;
    @Mock
    private AgreementRepository agreementRepository;
    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private DashboardServiceImpl service;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-10-01T06:00:00Z"), ZoneId.of("Asia/Kolkata"));
        service = new DashboardServiceImpl(clientRepository, propertyRepository, agreementRepository,
                documentRepository, currentUserProvider, fixedClock);
        lenient().when(currentUserProvider.getOrganizationId()).thenReturn(7L);
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        lenient().doCallRealMethod().when(currentUserProvider).getOrganizationIdForRead(any());
    }

    @Test
    void summaryCountsOnlyTheCurrentOrganization() {
        when(clientRepository.countForOrganization(7L)).thenReturn(250L);
        when(propertyRepository.countForOrganization(7L)).thenReturn(420L);
        when(agreementRepository.countActiveForOrganization(7L, TODAY)).thenReturn(315L);
        when(agreementRepository.countUnrenewedEndingBetween(7L, TODAY, TODAY.plusDays(30))).thenReturn(18L);
        when(agreementRepository.countUnrenewedEndedBefore(7L, TODAY)).thenReturn(7L);
        when(documentRepository.countForOrganization(7L)).thenReturn(250L * 2 + 420 - 23);

        DashboardResponse response = service.getSummary(null);

        assertThat(response).isEqualTo(new DashboardResponse(250, 420, 315, 18, 7, 23));
    }

    @Test
    void everyClientNeedsAadhaarAndPanAndEveryPropertyNeedsIndexII() {
        when(clientRepository.countForOrganization(7L)).thenReturn(2L);
        when(propertyRepository.countForOrganization(7L)).thenReturn(3L);
        when(documentRepository.countForOrganization(7L)).thenReturn(0L);

        assertThat(service.getSummary(null).documentsPending()).isEqualTo(2 * 2 + 3);
    }

    @Test
    void pendingDocumentsNeverGoBelowZero() {
        when(clientRepository.countForOrganization(7L)).thenReturn(1L);
        when(propertyRepository.countForOrganization(7L)).thenReturn(0L);
        when(documentRepository.countForOrganization(7L)).thenReturn(5L);

        assertThat(service.getSummary(null).documentsPending()).isZero();
    }
}
