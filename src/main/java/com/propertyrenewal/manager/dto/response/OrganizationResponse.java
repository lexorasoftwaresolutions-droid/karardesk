package com.propertyrenewal.manager.dto.response;

import java.time.Instant;

public record OrganizationResponse(Long id, String name, long userCount,
                                   String createdBy, Instant createdAt, String modifiedBy, Instant modifiedAt) {

    /** Static copy helper (an instance "withX" would be mistaken for a fluent setter by MapStruct). */
    public static OrganizationResponse withUserCount(OrganizationResponse source, long userCount) {
        return new OrganizationResponse(source.id(), source.name(), userCount,
                source.createdBy(), source.createdAt(), source.modifiedBy(), source.modifiedAt());
    }
}
