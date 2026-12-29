package com.propertyrenewal.manager.dto.response;

import java.util.List;

/**
 * Which documents of one client (and of each of its properties) are submitted and which are still pending.
 * `pendingCount` adds up the missing documents of the client and all its properties.
 */
public record ClientDocumentChecklistResponse(Long clientId, String clientCode, String ownerName,
                                              List<DocumentStatusResponse> clientDocuments,
                                              List<PropertyDocumentChecklistResponse> properties,
                                              int pendingCount) {
}
