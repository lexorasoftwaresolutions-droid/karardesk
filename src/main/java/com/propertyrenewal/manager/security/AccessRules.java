package com.propertyrenewal.manager.security;

/**
 * SpEL expressions used in @PreAuthorize. Authorities come from the database (see DatabaseUserDetailsService):
 * ROLE_x for the role and PERM_x for each module the user may open. Admins hold every module permission.
 * Viewers may read; only admins and managers may create or change records.
 */
public final class AccessRules {

    private static final String CAN_CHANGE_RECORDS = "hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')";

    // Navigating from client -> property -> agreement needs to read the parent records too.
    public static final String READ_CLIENTS = "hasAnyAuthority('PERM_CLIENTS','PERM_PROPERTIES','PERM_AGREEMENTS')";
    public static final String MODIFY_CLIENTS = "hasAuthority('PERM_CLIENTS') and " + CAN_CHANGE_RECORDS;

    public static final String READ_PROPERTIES = "hasAnyAuthority('PERM_PROPERTIES','PERM_CLIENTS','PERM_AGREEMENTS')";
    public static final String MODIFY_PROPERTIES = "hasAuthority('PERM_PROPERTIES') and " + CAN_CHANGE_RECORDS;

    public static final String READ_AGREEMENTS = "hasAuthority('PERM_AGREEMENTS')";
    public static final String MODIFY_AGREEMENTS = "hasAuthority('PERM_AGREEMENTS') and " + CAN_CHANGE_RECORDS;

    public static final String READ_REMINDERS = "hasAuthority('PERM_REMINDERS')";
    public static final String MODIFY_REMINDERS = "hasAuthority('PERM_REMINDERS') and " + CAN_CHANGE_RECORDS;

    /** Admin panel of an organization: its admins, and the platform's super admins. */
    public static final String ADMIN_ONLY = "hasAnyRole('SUPER_ADMIN','ADMIN')";
    /** Creating organizations and users in other organizations. */
    public static final String SUPER_ADMIN_ONLY = "hasRole('SUPER_ADMIN')";
    public static final String ANY_LOGGED_IN_USER = "isAuthenticated()";

    private AccessRules() {
    }
}
