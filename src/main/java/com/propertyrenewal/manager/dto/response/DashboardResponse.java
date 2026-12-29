package com.propertyrenewal.manager.dto.response;

/**
 * activeAgreements: not yet ended. expiringIn30Days / expired: agreements nobody has renewed.
 * documentsPending: required documents (client Aadhaar and PAN, property Index II) not uploaded yet.
 */
public record DashboardResponse(long totalClients, long totalProperties, long activeAgreements,
                                long expiringIn30Days, long expired, long documentsPending) {
}
