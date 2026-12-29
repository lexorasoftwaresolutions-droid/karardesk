package com.propertyrenewal.manager.dto.response;

import java.time.Instant;
import java.util.List;

public record UserResponse(
        Long id, String username, String fullName, String emailId, String role, List<String> permissions,
        boolean active, Long organizationId, String organizationName,
        String createdBy, Instant createdAt, String modifiedBy, Instant modifiedAt) {

    /** Static copy helper (an instance "withX" would be mistaken for a fluent setter by MapStruct). */
    public static UserResponse withOrganizationName(UserResponse source, String organizationName) {
        return new UserResponse(source.id(), source.username(), source.fullName(), source.emailId(), source.role(),
                source.permissions(), source.active(), source.organizationId(), organizationName,
                source.createdBy(), source.createdAt(), source.modifiedBy(), source.modifiedAt());
    }
}
