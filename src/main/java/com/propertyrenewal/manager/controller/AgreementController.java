package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.AgreementRequest;
import com.propertyrenewal.manager.dto.response.AgreementResponse;
import com.propertyrenewal.manager.dto.response.ApiResponse;
import com.propertyrenewal.manager.dto.response.ExpiredAgreementResponse;
import com.propertyrenewal.manager.security.AccessRules;
import com.propertyrenewal.manager.service.AgreementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/agreements")
public class AgreementController {

    private final AgreementService agreementService;

    public AgreementController(AgreementService agreementService) {
        this.agreementService = agreementService;
    }

    @GetMapping("/expired")
    @PreAuthorize(AccessRules.READ_AGREEMENTS)
    public ApiResponse<List<ExpiredAgreementResponse>> getExpiredAgreements(
            @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(agreementService.getExpiredAgreements(organizationId));
    }

    @GetMapping("/expiring")
    @PreAuthorize(AccessRules.READ_AGREEMENTS)
    public ApiResponse<List<ExpiredAgreementResponse>> getExpiringAgreements(
            @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(agreementService.getExpiringAgreements(organizationId));
    }

    /** Both ids are required: the API never returns "all agreements", only those of the chosen client and property. */
    @GetMapping
    @PreAuthorize(AccessRules.READ_AGREEMENTS)
    public ApiResponse<List<AgreementResponse>> getAgreementHistory(@RequestParam Long clientId,
                                                                    @RequestParam Long propertyId,
                                                                    @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(agreementService.getAgreementHistory(clientId, propertyId, organizationId));
    }

    @GetMapping("/{agreementId}")
    @PreAuthorize(AccessRules.READ_AGREEMENTS)
    public ApiResponse<AgreementResponse> getAgreement(@PathVariable Long agreementId,
                                                       @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(agreementService.getAgreement(agreementId, organizationId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(AccessRules.MODIFY_AGREEMENTS)
    public ApiResponse<AgreementResponse> createAgreement(@Valid @RequestBody AgreementRequest request) {
        return ApiResponse.of(agreementService.createAgreement(request), "Agreement saved successfully");
    }

    @DeleteMapping("/{agreementId}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AccessRules.MODIFY_AGREEMENTS)
    public void deleteAgreementById(@PathVariable Long agreementId) {
        agreementService.deleteAgreement(agreementId);
    }
}
