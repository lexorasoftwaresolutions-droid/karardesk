package com.propertyrenewal.manager.service;

import com.propertyrenewal.manager.dto.request.AgreementRequest;
import com.propertyrenewal.manager.dto.response.AgreementResponse;
import com.propertyrenewal.manager.dto.response.ExpiredAgreementResponse;

import java.util.List;

public interface AgreementService {

    /** Agreements of ONE property that belongs to ONE client, newest first. */
    List<AgreementResponse> getAgreementHistory(Long clientId, Long propertyId, Long organizationId);

    AgreementResponse getAgreement(Long agreementId, Long organizationId);

    List<ExpiredAgreementResponse> getExpiredAgreements(Long organizationId);

    List<ExpiredAgreementResponse> getExpiringAgreements(Long organizationId);

    /** Creates a new agreement or a renewal, depending on the request's agreement type. */
    AgreementResponse createAgreement(AgreementRequest request);

    /**
     *
     * @param agreementId
     */
    void deleteAgreement(Long agreementId);
}
