package com.propertyrenewal.manager.security;

/** Gives services the logged-in user without them touching Spring Security classes directly. */
public interface CurrentUserProvider {

    AuthenticatedUser getCurrentUser();

    Long getOrganizationId();

    /**
     * Resolves a read filter without allowing a caller-supplied organization id to widen tenant access.
     * A null result means all organizations and is only possible for a super admin.
     */
    default Long getOrganizationIdForRead(Long requestedOrganizationId) {
        AuthenticatedUser user = getCurrentUser();
        return user.isSuperAdmin() ? requestedOrganizationId : user.getOrganizationId();
    }

    /**
     * Organization settings are organization-specific and cannot be aggregated. An unfiltered read
     * therefore remains on the current organization, including for a super admin.
     */
    default Long getOrganizationIdForSettingsRead(Long requestedOrganizationId) {
        AuthenticatedUser user = getCurrentUser();
        return user.isSuperAdmin() && requestedOrganizationId != null
                ? requestedOrganizationId : user.getOrganizationId();
    }
}
