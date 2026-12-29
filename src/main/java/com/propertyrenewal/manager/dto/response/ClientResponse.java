package com.propertyrenewal.manager.dto.response;

import java.time.Instant;

public record ClientResponse(
        Long id, String clientCode, String ownerName, String mobileWhatsapp, String emailId,
        String aadhaarNumber, String panNumber,
        String addressLine1, String addressLine2, String city, String state, String pinCode,
        String clientType, String remarks, Long propertyCount,
        String createdBy, Instant createdAt, String modifiedBy, Instant modifiedAt) {

    /** Static (not an instance "with" method) so MapStruct never mistakes it for a fluent setter. */
    public static ClientResponse withPropertyCount(ClientResponse source, Long count) {
        return new ClientResponse(source.id(), source.clientCode(), source.ownerName(), source.mobileWhatsapp(),
                source.emailId(), source.aadhaarNumber(), source.panNumber(), source.addressLine1(),
                source.addressLine2(), source.city(), source.state(), source.pinCode(), source.clientType(),
                source.remarks(), count, source.createdBy(), source.createdAt(), source.modifiedBy(),
                source.modifiedAt());
    }
}
