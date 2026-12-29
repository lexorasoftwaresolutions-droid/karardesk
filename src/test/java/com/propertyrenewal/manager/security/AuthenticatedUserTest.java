package com.propertyrenewal.manager.security;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.enums.ModulePermission;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticatedUserTest {

    @Test
    void authoritiesContainTheRoleAndEveryPermission() {
        AuthenticatedUser user = TestData.managerUser(ModulePermission.CLIENTS, ModulePermission.AGREEMENTS);

        assertThat(user.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_MANAGER", "PERM_CLIENTS", "PERM_AGREEMENTS");
    }

    @Test
    void exposesIdentityAndOrganization() {
        AuthenticatedUser user = TestData.adminUser();

        assertThat(user.getUserId()).isEqualTo(1L);
        assertThat(user.getOrganizationId()).isEqualTo(TestData.ORGANIZATION_ID);
        assertThat(user.getUsername()).isEqualTo("admin");
        assertThat(user.getPassword()).isEqualTo("hash");
        assertThat(user.getFullName()).isEqualTo("Admin User");
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.getPermissions()).hasSize(ModulePermission.values().length);
    }
}
