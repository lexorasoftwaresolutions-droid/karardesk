package com.karar.desk.dto.response;

import java.util.List;

public record PropertyDocumentChecklistResponse(Long propertyId, String propertyLabel,
                                                List<DocumentStatusResponse> documents) {
}
