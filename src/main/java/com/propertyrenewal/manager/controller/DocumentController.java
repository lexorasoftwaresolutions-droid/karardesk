package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.DocumentUploadRequest;
import com.propertyrenewal.manager.dto.response.ApiResponse;
import com.propertyrenewal.manager.dto.response.ClientDocumentChecklistResponse;
import com.propertyrenewal.manager.dto.response.DocumentContentResponse;
import com.propertyrenewal.manager.dto.response.DocumentStatusResponse;
import com.propertyrenewal.manager.enums.DocumentType;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.security.AccessRules;
import com.propertyrenewal.manager.service.DocumentService;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** PDF documents: client Aadhaar / PAN and property Index II, plus the submitted / pending checklists. */
@RestController
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/documents/checklist")
    @PreAuthorize(AccessRules.READ_CLIENTS)
    public ApiResponse<List<ClientDocumentChecklistResponse>> getChecklists(
            @RequestParam(name = "q", defaultValue = "") String searchText,
            @RequestParam(name = "pendingOnly", defaultValue = "false") boolean pendingOnly,
            @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(documentService.getChecklists(searchText, pendingOnly, organizationId));
    }

    // ---------- client documents ----------

    @GetMapping("/clients/{clientId}/documents")
    @PreAuthorize(AccessRules.READ_CLIENTS)
    public ApiResponse<ClientDocumentChecklistResponse> getClientChecklist(
            @PathVariable Long clientId, @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(documentService.getClientChecklist(clientId, organizationId));
    }

    @PutMapping("/clients/{clientId}/documents/{documentType}")
    @PreAuthorize(AccessRules.MODIFY_CLIENTS)
    public ApiResponse<DocumentStatusResponse> uploadClientDocument(@PathVariable Long clientId,
                                                                    @PathVariable DocumentType documentType,
                                                                    @RequestParam("file") MultipartFile file) {
        return ApiResponse.of(documentService.uploadClientDocument(clientId, documentType, toUploadRequest(file)),
                "Document uploaded successfully");
    }

    @GetMapping("/clients/{clientId}/documents/{documentType}/file")
    @PreAuthorize(AccessRules.READ_CLIENTS)
    public ResponseEntity<byte[]> downloadClientDocument(@PathVariable Long clientId, @PathVariable DocumentType documentType,
                                                         @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return toFileResponse(documentService.downloadClientDocument(clientId, documentType, organizationId));
    }

    @DeleteMapping("/clients/{clientId}/documents/{documentType}")
    @PreAuthorize(AccessRules.MODIFY_CLIENTS)
    public ApiResponse<Void> deleteClientDocument(@PathVariable Long clientId, @PathVariable DocumentType documentType) {
        documentService.deleteClientDocument(clientId, documentType);
        return ApiResponse.of(null, "Document removed");
    }

    // ---------- property documents ----------

    @GetMapping("/properties/{propertyId}/documents")
    @PreAuthorize(AccessRules.READ_PROPERTIES)
    public ApiResponse<List<DocumentStatusResponse>> getPropertyChecklist(
            @PathVariable Long propertyId, @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(documentService.getPropertyChecklist(propertyId, organizationId));
    }

    @PutMapping("/properties/{propertyId}/documents/{documentType}")
    @PreAuthorize(AccessRules.MODIFY_PROPERTIES)
    public ApiResponse<DocumentStatusResponse> uploadPropertyDocument(@PathVariable Long propertyId,
                                                                      @PathVariable DocumentType documentType,
                                                                      @RequestParam("file") MultipartFile file) {
        return ApiResponse.of(documentService.uploadPropertyDocument(propertyId, documentType, toUploadRequest(file)),
                "Document uploaded successfully");
    }

    @GetMapping("/properties/{propertyId}/documents/{documentType}/file")
    @PreAuthorize(AccessRules.READ_PROPERTIES)
    public ResponseEntity<byte[]> downloadPropertyDocument(@PathVariable Long propertyId, @PathVariable DocumentType documentType,
                                                           @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return toFileResponse(documentService.downloadPropertyDocument(propertyId, documentType, organizationId));
    }

    @DeleteMapping("/properties/{propertyId}/documents/{documentType}")
    @PreAuthorize(AccessRules.MODIFY_PROPERTIES)
    public ApiResponse<Void> deletePropertyDocument(@PathVariable Long propertyId, @PathVariable DocumentType documentType) {
        documentService.deletePropertyDocument(propertyId, documentType);
        return ApiResponse.of(null, "Document removed");
    }

    // ---------- helpers ----------

    private DocumentUploadRequest toUploadRequest(MultipartFile file) {
        try {
            return new DocumentUploadRequest(file.getOriginalFilename(), file.getContentType(), file.getBytes());
        } catch (IOException readFailure) {
            throw new BusinessRuleException("The file could not be read. Please try again.");
        }
    }

    /** Shown in the browser (inline) and never cached, because these are identity documents. */
    private ResponseEntity<byte[]> toFileResponse(DocumentContentResponse document) {
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(document.fileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF)
                .body(document.content());
    }
}
