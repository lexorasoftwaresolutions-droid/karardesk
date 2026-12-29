package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.config.ApplicationProperties;
import com.propertyrenewal.manager.entity.AppUser;
import com.propertyrenewal.manager.entity.Organization;
import com.propertyrenewal.manager.entity.Permission;
import com.propertyrenewal.manager.entity.ReminderSetting;
import com.propertyrenewal.manager.entity.Role;
import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.RoleType;
import com.propertyrenewal.manager.repository.AppUserRepository;
import com.propertyrenewal.manager.repository.OrganizationRepository;
import com.propertyrenewal.manager.repository.PermissionRepository;
import com.propertyrenewal.manager.repository.ReminderSettingRepository;
import com.propertyrenewal.manager.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InitialSetupServiceImplTest {

    @Mock
    private AppUserRepository appUserRepository;
    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PermissionRepository permissionRepository;
    @Mock
    private ReminderSettingRepository reminderSettingRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private InitialSetupServiceImpl serviceWith(ApplicationProperties properties) {
        return new InitialSetupServiceImpl(appUserRepository, organizationRepository, roleRepository,
                permissionRepository, reminderSettingRepository, passwordEncoder, properties);
    }

    private ApplicationProperties propertiesWithAdminPassword(String password) {
        ApplicationProperties base = TestData.applicationProperties();
        return new ApplicationProperties(base.jwt(), base.cors(), base.reminders(),
                new ApplicationProperties.Bootstrap("Test Organization", "admin", password, "System Admin", "admin@example.com"));
    }

    @Test
    void doesNothingWhenUsersAlreadyExist() {
        when(appUserRepository.count()).thenReturn(3L);

        assertThat(serviceWith(TestData.applicationProperties()).createInitialAdminIfAbsent()).isFalse();
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void doesNotCreateAnAdminWithoutAConfiguredPassword() {
        when(appUserRepository.count()).thenReturn(0L);

        assertThat(serviceWith(propertiesWithAdminPassword("  ")).createInitialAdminIfAbsent()).isFalse();
        verify(appUserRepository, never()).save(any());
    }

    @Test
    void createsOrganizationAdminAndDefaultReminderSettings() {
        Role adminRole = new Role();
        adminRole.setName(RoleType.SUPER_ADMIN);
        Permission permission = new Permission();
        permission.setCode(ModulePermission.CLIENTS);
        when(appUserRepository.count()).thenReturn(0L);
        when(organizationRepository.save(any(Organization.class))).thenAnswer(call -> {
            Organization organization = call.getArgument(0);
            organization.setId(42L);
            return organization;
        });
        when(passwordEncoder.encode("Secret@123")).thenReturn("encoded");
        when(roleRepository.findByName(RoleType.SUPER_ADMIN)).thenReturn(Optional.of(adminRole));
        when(permissionRepository.findAll()).thenReturn(List.of(permission));

        boolean created = serviceWith(propertiesWithAdminPassword("Secret@123")).createInitialAdminIfAbsent();

        assertThat(created).isTrue();
        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getOrganizationId()).isEqualTo(42L);
        assertThat(userCaptor.getValue().getUsername()).isEqualTo("admin");
        assertThat(userCaptor.getValue().getRole().getName()).isEqualTo(RoleType.SUPER_ADMIN);
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("encoded");
        assertThat(userCaptor.getValue().getPermissions()).containsExactly(permission);

        ArgumentCaptor<ReminderSetting> settingCaptor = ArgumentCaptor.forClass(ReminderSetting.class);
        verify(reminderSettingRepository).save(settingCaptor.capture());
        assertThat(settingCaptor.getValue().getOrganizationId()).isEqualTo(42L);
    }
}
