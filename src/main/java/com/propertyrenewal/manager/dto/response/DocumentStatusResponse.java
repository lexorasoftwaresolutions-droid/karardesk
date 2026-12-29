package com.propertyrenewal.manager.dto.response;

import com.propertyrenewal.manager.enums.DocumentType;

import java.time.Instant;

/** One line of a checklist: a document type and whether a PDF has been uploaded for it. */
public record DocumentStatusResponse(DocumentType documentType, String label, boolean submitted, Long documentId,
                                     String fileName, Long sizeBytes, String uploadedBy, Instant uploadedAt) {

    /** Checklist line for a document nobody has uploaded yet. */
    public static DocumentStatusResponse missing(DocumentType documentType) {
        return new DocumentStatusResponse(documentType, documentType.getLabel(), false, null, null, null, null, null);
    }
}
