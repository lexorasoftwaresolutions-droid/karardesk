package com.karar.desk.service.impl;

import com.karar.desk.dto.response.DashboardResponse;
import com.karar.desk.enums.DocumentOwner;
import com.karar.desk.enums.DocumentType;
import com.karar.desk.repository.AgreementRepository;
import com.karar.desk.repository.ClientRepository;
import com.karar.desk.repository.DocumentRepository;
import com.karar.desk.repository.PropertyRepository;
import com.karar.desk.security.CurrentUserProvider;
import com.karar.desk.service.DashboardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Service
public class DashboardServiceImpl implements DashboardService {

    static final int EXPIRING_WINDOW_DAYS = 30;

    private final ClientRepository clientRepository;
    private final PropertyRepository propertyRepository;
    private final AgreementRepository agreementRepository;
    private final DocumentRepository documentRepository;
    private final CurrentUserProvider currentUserProvider;
    private final Clock clock;

    public DashboardServiceImpl(ClientRepository clientRepository, PropertyRepository propertyRepository,
                                AgreementRepository agreementRepository, DocumentRepository documentRepository,
                                CurrentUserProvider currentUserProvider, Clock clock) {
        this.clientRepository = clientRepository;
        this.propertyRepository = propertyRepository;
        this.agreementRepository = agreementRepository;
        this.documentRepository = documentRepository;
        this.currentUserProvider = currentUserProvider;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse getSummary(Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        LocalDate today = LocalDate.now(clock);

        long totalClients = clientRepository.countForOrganization(organizationId);
        long totalProperties = propertyRepository.countForOrganization(organizationId);
        // Each client needs its client documents, each property its property documents; one upload per type.
        long requiredDocuments = totalClients * DocumentType.requiredFor(DocumentOwner.CLIENT).size()
                + totalProperties * DocumentType.requiredFor(DocumentOwner.PROPERTY).size();
        long documentsPending = Math.max(0, requiredDocuments - documentRepository.countForOrganization(organizationId));

        return new DashboardResponse(
                totalClients,
                totalProperties,
                agreementRepository.countActiveForOrganization(organizationId, today),
                agreementRepository.countUnrenewedEndingBetween(organizationId, today, today.plusDays(EXPIRING_WINDOW_DAYS)),
                agreementRepository.countUnrenewedEndedBefore(organizationId, today),
                documentsPending);
    }
}
