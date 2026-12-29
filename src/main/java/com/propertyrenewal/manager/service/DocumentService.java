package com.propertyrenewal.manager.service;

import com.propertyrenewal.manager.dto.request.DocumentUploadRequest;
import com.propertyrenewal.manager.dto.response.ClientDocumentChecklistResponse;
import com.propertyrenewal.manager.dto.response.DocumentContentResponse;
import com.propertyrenewal.manager.dto.response.DocumentStatusResponse;
import com.propertyrenewal.manager.enums.DocumentType;

import java.util.List;

public interface DocumentService {

    /** Uploads a PDF for a client; an existing document of the same type is replaced. */
    DocumentStatusResponse uploadClientDocument(Long clientId, DocumentType documentType, DocumentUploadRequest upload);

    DocumentContentResponse downloadClientDocument(Long clientId, DocumentType documentType, Long organizationId);

    void deleteClientDocument(Long clientId, DocumentType documentType);

    /** Uploads a PDF for a property; an existing document of the same type is replaced. */
    DocumentStatusResponse uploadPropertyDocument(Long propertyId, DocumentType documentType, DocumentUploadRequest upload);

    DocumentContentResponse downloadPropertyDocument(Long propertyId, DocumentType documentType, Long organizationId);

    void deletePropertyDocument(Long propertyId, DocumentType documentType);

    /** Submitted / pending status of every document type that applies to one property. */
    List<DocumentStatusResponse> getPropertyChecklist(Long propertyId, Long organizationId);

    /** Submitted / pending status for a client and all of its properties. */
    ClientDocumentChecklistResponse getClientChecklist(Long clientId, Long organizationId);

    /** Checklist of every client in the resolved read scope (optionally filtered by name / id / mobile). */
    List<ClientDocumentChecklistResponse> getChecklists(String searchText, boolean pendingOnly, Long organizationId);
}
