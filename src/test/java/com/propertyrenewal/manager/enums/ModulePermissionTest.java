package com.propertyrenewal.manager.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ModulePermissionTest {

    @Test
    void authorityHasPermissionPrefix() {
        assertThat(ModulePermission.CLIENTS.authority()).isEqualTo("PERM_CLIENTS");
        assertThat(ModulePermission.REMINDERS.authority()).isEqualTo("PERM_REMINDERS");
    }

    @Test
    void everyModuleHasAnAuthorityStartingWithThePrefix() {
        for (ModulePermission permission : ModulePermission.values()) {
            assertThat(permission.authority()).startsWith(ModulePermission.AUTHORITY_PREFIX);
        }
    }
}
