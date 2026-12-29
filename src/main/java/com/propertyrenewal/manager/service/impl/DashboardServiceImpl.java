package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.dto.response.DashboardResponse;
import com.propertyrenewal.manager.enums.DocumentOwner;
import com.propertyrenewal.manager.enums.DocumentType;
import com.propertyrenewal.manager.repository.AgreementRepository;
import com.propertyrenewal.manager.repository.ClientRepository;
import com.propertyrenewal.manager.repository.DocumentRepository;
import com.propertyrenewal.manager.repository.PropertyRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import com.propertyrenewal.manager.service.DashboardService;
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
