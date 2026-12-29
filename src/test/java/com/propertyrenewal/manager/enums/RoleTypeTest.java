package com.propertyrenewal.manager.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RoleTypeTest {

    @Test
    void authorityHasRolePrefix() {
        assertThat(RoleType.ADMIN.authority()).isEqualTo("ROLE_ADMIN");
        assertThat(RoleType.VIEWER.authority()).isEqualTo("ROLE_VIEWER");
    }

    @Test
    void superAdminAndAdminHaveAdminRights() {
        assertThat(RoleType.SUPER_ADMIN.authority()).isEqualTo("ROLE_SUPER_ADMIN");
        assertThat(RoleType.SUPER_ADMIN.hasAdminRights()).isTrue();
        assertThat(RoleType.ADMIN.hasAdminRights()).isTrue();
        assertThat(RoleType.MANAGER.hasAdminRights()).isFalse();
        assertThat(RoleType.VIEWER.hasAdminRights()).isFalse();
    }

    @Test
    void everyoneExceptViewersCanModifyRecords() {
        assertThat(RoleType.SUPER_ADMIN.canModifyRecords()).isTrue();
        assertThat(RoleType.ADMIN.canModifyRecords()).isTrue();
        assertThat(RoleType.MANAGER.canModifyRecords()).isTrue();
        assertThat(RoleType.VIEWER.canModifyRecords()).isFalse();
    }
}
