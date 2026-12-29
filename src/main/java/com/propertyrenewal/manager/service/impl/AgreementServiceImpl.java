package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.dto.request.AgreementRequest;
import com.propertyrenewal.manager.dto.response.AgreementResponse;
import com.propertyrenewal.manager.dto.response.ExpiredAgreementResponse;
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
import com.propertyrenewal.manager.service.AgreementService;
import com.propertyrenewal.manager.service.CodeSequenceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class AgreementServiceImpl implements AgreementService {

    static final String AGREEMENT_SEQUENCE = "AGREEMENT";
    static final String AGREEMENT_CODE_PREFIX = "AG";
    static final int EXPIRING_WINDOW_DAYS = 30;

    private final AgreementRepository agreementRepository;
    private final PropertyRepository propertyRepository;
    private final CodeSequenceService codeSequenceService;
    private final AgreementMapper agreementMapper;
    private final CurrentUserProvider currentUserProvider;
    private final Clock clock;

    public AgreementServiceImpl(AgreementRepository agreementRepository, PropertyRepository propertyRepository,
                                CodeSequenceService codeSequenceService, AgreementMapper agreementMapper,
                                CurrentUserProvider currentUserProvider, Clock clock) {
        this.agreementRepository = agreementRepository;
        this.propertyRepository = propertyRepository;
        this.codeSequenceService = codeSequenceService;
        this.agreementMapper = agreementMapper;
        this.currentUserProvider = currentUserProvider;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgreementResponse> getAgreementHistory(Long clientId, Long propertyId, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        findPropertyOfClient(organizationId, clientId, propertyId);
        LocalDate today = LocalDate.now(clock);
        return agreementRepository.findHistoryOfProperty(organizationId, propertyId).stream()
                .map(agreement -> toResponse(agreement, today))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AgreementResponse getAgreement(Long agreementId, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        Agreement agreement = agreementRepository.findDetailedByIdAndOrganizationId(agreementId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Agreement not found"));
        return toResponse(agreement, LocalDate.now(clock));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpiredAgreementResponse> getExpiredAgreements(Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        return agreementRepository.findUnrenewedEndedBefore(organizationId, LocalDate.now(clock)).stream()
                .map(agreement -> toExpiredAgreementResponse(agreement, false))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpiredAgreementResponse> getExpiringAgreements(Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        LocalDate today = LocalDate.now(clock);
        return agreementRepository.findUnrenewedEndingBetween(
                        organizationId, today, today.plusDays(EXPIRING_WINDOW_DAYS)).stream()
                .map(agreement -> toExpiredAgreementResponse(agreement, true))
                .toList();
    }

    private ExpiredAgreementResponse toExpiredAgreementResponse(Agreement agreement, boolean expiring) {
        Property property = agreement.getProperty();
        LocalDate today = LocalDate.now(clock);
        long expiredInDays = expiring
                ? Math.max(0, ChronoUnit.DAYS.between(today, agreement.getEndDate()))
                : Math.max(0, ChronoUnit.DAYS.between(agreement.getEndDate(), today));
        return new ExpiredAgreementResponse(agreement.getId(), agreement.getAgreementNumber(),
                property.getClient().getOwnerName(), property.getClient().getMobileWhatsapp(),
                property.getPropertyType(), property.getBuildingName(), property.getUnitNumber(),
                property.getFloorNumber(), property.getRoadName(), property.getLocation(),
                property.getTaluka(), property.getAreaSqFt(), property.getSurveyNumber(),
                agreement.getEndDate(), expiredInDays, agreement.getTokenNo());
    }

    @Override
    @Transactional
    public AgreementResponse createAgreement(AgreementRequest request) {
        Long organizationId = currentUserProvider.getOrganizationId();
        Property property = findPropertyOfClient(organizationId, request.clientId(), request.propertyId());

        if (!request.endDate().isAfter(request.startDate())) {
            throw new BusinessRuleException("End date must be after the start date");
        }

        Agreement agreement = agreementMapper.toEntity(request);
        agreement.setOrganizationId(organizationId);
        agreement.setProperty(property);

        if (request.agreementType() == AgreementType.RENEWAL) {
            agreement.setRenewedFromAgreementId(validateRenewal(organizationId, property, request).getId());
        } else {
            agreement.setRenewedFromAgreementId(null);
        }

        agreement.setAgreementNumber(
                codeSequenceService.nextCode(organizationId, AGREEMENT_SEQUENCE, AGREEMENT_CODE_PREFIX));
        agreementRepository.deleteByPropertyId(request.propertyId());
        return toResponse(agreementRepository.save(agreement), LocalDate.now(clock));
    }

    @Override
    @Transactional
    public void deleteAgreement(Long agreementId) {
        Long organizationId = currentUserProvider.getOrganizationId();
        Agreement agreement = agreementRepository.findDetailedByIdAndOrganizationId(agreementId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found"));
        if (agreementRepository.existsByOrganizationIdAndPropertyId(organizationId, agreementId)) {
            throw new BusinessRuleException("This property has agreements. Agreement history is kept, so it cannot be deleted.");
        }
        agreementRepository.delete(agreement);
    }

    /**
     * Returns the agreement being renewed after checking that it can be renewed.
     */
    private Agreement validateRenewal(Long organizationId, Property property, AgreementRequest request) {
        if (request.renewedFromAgreementId() == null) {
            throw new BusinessRuleException("Select the agreement you want to renew");
        }
        Agreement previousAgreement = agreementRepository
                .findDetailedByIdAndOrganizationId(request.renewedFromAgreementId(), organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Agreement to renew was not found"));

        if (!previousAgreement.getProperty().getId().equals(property.getId())) {
            throw new BusinessRuleException("The agreement being renewed belongs to a different property");
        }
        if (agreementRepository.existsByOrganizationIdAndRenewedFromAgreementId(organizationId, previousAgreement.getId())) {
            throw new BusinessRuleException("This agreement has already been renewed");
        }
        if (!request.startDate().isAfter(previousAgreement.getStartDate())) {
            throw new BusinessRuleException("Renewal start date must be after the existing agreement start date");
        }
        return previousAgreement;
    }

    /**
     * Loads the property and makes sure it really belongs to the given client.
     */
    private Property findPropertyOfClient(Long organizationId, Long clientId, Long propertyId) {
        Property property = propertyRepository.findDetailedByIdAndOrganizationId(propertyId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found"));
        if (!property.getClient().getId().equals(clientId)) {
            throw new ResourceNotFoundException("Property not found for this client");
        }
        return property;
    }

    private AgreementResponse toResponse(Agreement agreement, LocalDate today) {
        AgreementStatus status = AgreementStatus.resolve(agreement.getEndDate(), today);
        return AgreementResponse.withStatus(agreementMapper.toResponse(agreement), status);
    }
}
