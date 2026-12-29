package com.propertyrenewal.manager.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccessRulesTest {

    @Test
    void modifyRulesRequireTheModulePermissionAndANonViewerRole() {
        assertThat(AccessRules.MODIFY_CLIENTS).contains("PERM_CLIENTS").contains("'ADMIN','MANAGER'");
        assertThat(AccessRules.MODIFY_PROPERTIES).contains("PERM_PROPERTIES").contains("'ADMIN','MANAGER'");
        assertThat(AccessRules.MODIFY_AGREEMENTS).contains("PERM_AGREEMENTS").contains("'ADMIN','MANAGER'");
        assertThat(AccessRules.MODIFY_REMINDERS).contains("PERM_REMINDERS").contains("'ADMIN','MANAGER'");
    }

    @Test
    void readRulesDoNotRequireWriteRoles() {
        assertThat(AccessRules.READ_CLIENTS).doesNotContain("ROLE_").doesNotContain("hasAnyRole");
        assertThat(AccessRules.READ_AGREEMENTS).isEqualTo("hasAuthority('PERM_AGREEMENTS')");
        assertThat(AccessRules.READ_REMINDERS).isEqualTo("hasAuthority('PERM_REMINDERS')");
    }

    @Test
    void adminOnlyRuleChecksTheAdminRole() {
        assertThat(AccessRules.ADMIN_ONLY).isEqualTo("hasAnyRole('SUPER_ADMIN','ADMIN')");
        assertThat(AccessRules.SUPER_ADMIN_ONLY).isEqualTo("hasRole('SUPER_ADMIN')");
        assertThat(AccessRules.ANY_LOGGED_IN_USER).isEqualTo("isAuthenticated()");
    }
}
