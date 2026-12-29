package com.propertyrenewal.manager.security;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.RoleType;
import com.propertyrenewal.manager.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseUserDetailsServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @InjectMocks
    private DatabaseUserDetailsService service;

    @Test
    void managerGetsOnlyThePermissionsStoredInTheDatabase() {
        when(appUserRepository.findByUsernameIgnoreCase("user2"))
                .thenReturn(Optional.of(TestData.appUser(2L, RoleType.MANAGER, ModulePermission.CLIENTS)));

        UserDetails details = service.loadUserByUsername("user2");

        assertThat(details.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_MANAGER", "PERM_CLIENTS");
        assertThat(((AuthenticatedUser) details).getOrganizationId()).isEqualTo(TestData.ORGANIZATION_ID);
    }

    @Test
    void adminAlwaysGetsEveryModule() {
        when(appUserRepository.findByUsernameIgnoreCase("user1"))
                .thenReturn(Optional.of(TestData.appUser(1L, RoleType.ADMIN)));

        UserDetails details = service.loadUserByUsername("user1");

        assertThat(details.getAuthorities()).hasSize(1 + ModulePermission.values().length);
    }

    @Test
    void inactiveUserIsReportedAsDisabled() {
        var inactiveUser = TestData.appUser(3L, RoleType.VIEWER, ModulePermission.CLIENTS);
        inactiveUser.setActive(false);
        when(appUserRepository.findByUsernameIgnoreCase("user3")).thenReturn(Optional.of(inactiveUser));

        assertThat(service.loadUserByUsername("user3").isEnabled()).isFalse();
    }

    @Test
    void unknownUserIsRejected() {
        when(appUserRepository.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("ghost")).isInstanceOf(UsernameNotFoundException.class);
    }


    @Test
    void superAdminAlsoGetsEveryModuleAndItsOwnRole() {
        when(appUserRepository.findByUsernameIgnoreCase("user9"))
                .thenReturn(Optional.of(TestData.appUser(9L, RoleType.SUPER_ADMIN)));

        UserDetails details = service.loadUserByUsername("user9");

        assertThat(details.getAuthorities()).extracting(GrantedAuthority::getAuthority).contains("ROLE_SUPER_ADMIN");
        assertThat(details.getAuthorities()).hasSize(1 + ModulePermission.values().length);
        assertThat(((AuthenticatedUser) details).isSuperAdmin()).isTrue();
    }
}
