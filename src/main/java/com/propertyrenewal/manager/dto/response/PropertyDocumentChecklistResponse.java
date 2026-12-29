package com.propertyrenewal.manager.dto.response;

import java.util.List;

public record PropertyDocumentChecklistResponse(Long propertyId, String propertyLabel,
                                                List<DocumentStatusResponse> documents) {
}
