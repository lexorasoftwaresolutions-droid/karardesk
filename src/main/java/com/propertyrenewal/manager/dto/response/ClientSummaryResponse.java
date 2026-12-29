package com.propertyrenewal.manager.dto.response;

/** Lighter client row for lists; deliberately leaves out Aadhaar and PAN. */
public record ClientSummaryResponse(
        Long id, String clientCode, String ownerName, String mobileWhatsapp, String emailId,
        String city, String clientType, Long propertyCount) {

    public static ClientSummaryResponse withPropertyCount(ClientSummaryResponse source, Long count) {
        return new ClientSummaryResponse(source.id(), source.clientCode(), source.ownerName(),
                source.mobileWhatsapp(), source.emailId(), source.city(), source.clientType(), count);
    }
}
