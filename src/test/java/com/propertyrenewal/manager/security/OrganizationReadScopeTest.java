package com.propertyrenewal.manager.security;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.RoleType;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

class OrganizationReadScopeTest {

    @Test
    void nonSuperAdminRolesCannotWidenTheirOrganizationWithARequestParameter() {
        for (RoleType role : new RoleType[]{RoleType.ADMIN, RoleType.MANAGER, RoleType.VIEWER}) {
            AuthenticatedUser user = new AuthenticatedUser(1L, TestData.ORGANIZATION_ID, "user", "hash", "User",
                    role, true, EnumSet.allOf(ModulePermission.class));
            assertThat(provider(user).getOrganizationIdForRead(999L)).isEqualTo(TestData.ORGANIZATION_ID);
            assertThat(provider(user).getOrganizationIdForRead(null)).isEqualTo(TestData.ORGANIZATION_ID);
        }
    }

    @Test
    void superAdminCanReadAllOrganizationsOrSelectOne() {
        CurrentUserProvider provider = provider(TestData.superAdminUser());

        assertThat(provider.getOrganizationIdForRead(null)).isNull();
        assertThat(provider.getOrganizationIdForRead(999L)).isEqualTo(999L);
    }

    private CurrentUserProvider provider(AuthenticatedUser user) {
        return new CurrentUserProvider() {
            @Override
            public AuthenticatedUser getCurrentUser() {
                return user;
            }

            @Override
            public Long getOrganizationId() {
                return user.getOrganizationId();
            }
        };
    }
}
