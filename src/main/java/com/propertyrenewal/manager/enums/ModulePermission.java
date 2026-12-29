package com.propertyrenewal.manager.enums;

public enum ModulePermission {
    CLIENTS, PROPERTIES, AGREEMENTS, REMINDERS;

    public static final String AUTHORITY_PREFIX = "PERM_";

    /** Spring Security authority, e.g. PERM_CLIENTS. */
    public String authority() {
        return AUTHORITY_PREFIX + name();
    }
}
