package com.propertyrenewal.manager.enums;

/**
 * SUPER_ADMIN runs the platform: creates organizations and creates users for any organization.
 * ADMIN runs one organization. MANAGER edits records. VIEWER only reads.
 * SUPER_ADMIN may read business data across organizations; ordinary organization roles remain tenant-scoped.
 */
public enum RoleType {
    SUPER_ADMIN, ADMIN, MANAGER, VIEWER;

    /** Spring Security role authority, e.g. ROLE_ADMIN. */
    public String authority() {
        return "ROLE_" + name();
    }

    /** Super admins, admins and managers may create and change records; viewers are read-only. */
    public boolean canModifyRecords() {
        return this != VIEWER;
    }

    /** Admin rights inside an organization: every module plus the admin panel. */
    public boolean hasAdminRights() {
        return this == SUPER_ADMIN || this == ADMIN;
    }
}
