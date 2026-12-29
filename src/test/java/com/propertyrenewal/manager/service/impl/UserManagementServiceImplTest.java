package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.request.CreateUserRequest;
import com.propertyrenewal.manager.dto.request.UpdateUserRequest;
import com.propertyrenewal.manager.dto.response.UserResponse;
import com.propertyrenewal.manager.entity.AppUser;
import com.propertyrenewal.manager.entity.Organization;
import com.propertyrenewal.manager.entity.Permission;
import com.propertyrenewal.manager.entity.Role;
import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.RoleType;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.exception.DuplicateResourceException;
import com.propertyrenewal.manager.exception.ResourceNotFoundException;
import com.propertyrenewal.manager.mapper.UserMapper;
import com.propertyrenewal.manager.repository.AppUserRepository;
import com.propertyrenewal.manager.repository.OrganizationRepository;
import com.propertyrenewal.manager.repository.PermissionRepository;
import com.propertyrenewal.manager.repository.RoleRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserManagementServiceImplTest {

    private static final Long ORGANIZATION_ID = TestData.ORGANIZATION_ID;

    @Mock
    private AppUserRepository appUserRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PermissionRepository permissionRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private CurrentUserProvider currentUserProvider;
    @Mock
    private OrganizationRepository organizationRepository;

    private UserManagementServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserManagementServiceImpl(appUserRepository, roleRepository, permissionRepository,
                Mappers.getMapper(UserMapper.class), passwordEncoder, currentUserProvider, organizationRepository);
    }

    private Role roleOf(RoleType type) {
        Role role = new Role();
        role.setName(type);
        return role;
    }

    private Permission permissionOf(ModulePermission code) {
        Permission permission = new Permission();
        permission.setCode(code);
        return permission;
    }

    private Organization organization(Long id, String name) {
        Organization organization = new Organization();
        organization.setId(id);
        organization.setName(name);
        return organization;
    }

    private void organizationExists(Long id, String name) {
        when(organizationRepository.findById(id)).thenReturn(Optional.of(organization(id, name)));
    }

    @Test
    void listReturnsOnlyTheCurrentOrganizationsUsersWithTheOrganizationName() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        when(appUserRepository.findByOrganizationIdOrderByFullName(ORGANIZATION_ID))
                .thenReturn(List.of(TestData.appUser(1L, RoleType.ADMIN), TestData.appUser(2L, RoleType.VIEWER, ModulePermission.CLIENTS)));
        when(organizationRepository.findAllById(Set.of(ORGANIZATION_ID))).thenReturn(List.of(organization(ORGANIZATION_ID, "Acme")));

        List<UserResponse> users = service.listUsers(null);

        assertThat(users).extracting(UserResponse::username).containsExactly("user1", "user2");
        assertThat(users).extracting(UserResponse::organizationName).containsOnly("Acme");
    }

    @Test
    void adminCanViewAnotherOrganizationsUsers() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        AppUser foreignUser = TestData.appUser(99L, RoleType.VIEWER, ModulePermission.CLIENTS);
        foreignUser.setOrganizationId(99L);
        when(appUserRepository.findByOrganizationIdOrderByFullName(99L)).thenReturn(List.of(foreignUser));
        when(organizationRepository.findAllById(Set.of(99L))).thenReturn(List.of(organization(99L, "Beta")));

        List<UserResponse> users = service.listUsers(99L);

        assertThat(users).hasSize(1);
        assertThat(users.getFirst().organizationName()).isEqualTo("Beta");
        assertThat(users.getFirst().username()).isEqualTo("user99");
    }

    @Test
    void adminCannotEditUsersFromAnotherOrganization() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        when(appUserRepository.findByIdAndOrganizationId(99L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateUser(99L, new UpdateUserRequest(
                "Updated", "updated@example.com", RoleType.VIEWER, Set.of(ModulePermission.CLIENTS), true)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(appUserRepository, never()).save(any());
    }

    @Test
    void adminMayNameTheirOwnOrganizationInTheFilter() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        when(appUserRepository.findByOrganizationIdOrderByFullName(ORGANIZATION_ID)).thenReturn(List.of());
        when(organizationRepository.findAllById(Set.of())).thenReturn(List.of());

        assertThat(service.listUsers(ORGANIZATION_ID)).isEmpty();
    }

    @Test
    void superAdminSeesEveryOrganizationOrOneChosenOrganization() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.superAdminUser());
        when(appUserRepository.findAllByOrderByOrganizationIdAscFullNameAsc()).thenReturn(List.of(TestData.appUser(1L, RoleType.ADMIN)));
        when(appUserRepository.findByOrganizationIdOrderByFullName(99L)).thenReturn(List.of());
        when(organizationRepository.findAllById(Set.of(ORGANIZATION_ID))).thenReturn(List.of(organization(ORGANIZATION_ID, "Acme")));
        when(organizationRepository.findAllById(Set.of())).thenReturn(List.of());

        assertThat(service.listUsers(null)).hasSize(1);
        assertThat(service.listUsers(99L)).isEmpty();
    }

    @Test
    void createUserHashesThePasswordAndStoresTheTickedModules() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        organizationExists(ORGANIZATION_ID, "Acme");
        when(appUserRepository.existsByUsernameIgnoreCase("newuser")).thenReturn(false);
        when(passwordEncoder.encode("password1")).thenReturn("encoded-hash");
        when(roleRepository.findByName(RoleType.MANAGER)).thenReturn(Optional.of(roleOf(RoleType.MANAGER)));
        when(permissionRepository.findByCodeIn(Set.of(ModulePermission.CLIENTS)))
                .thenReturn(List.of(permissionOf(ModulePermission.CLIENTS)));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));

        UserResponse response = service.createUser(new CreateUserRequest(" newuser ", " New User ", "n@example.com",
                "password1", RoleType.MANAGER, Set.of(ModulePermission.CLIENTS), true));

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("encoded-hash");
        assertThat(captor.getValue().getOrganizationId()).isEqualTo(ORGANIZATION_ID);
        assertThat(captor.getValue().getUsername()).isEqualTo("newuser");
        assertThat(response.role()).isEqualTo("MANAGER");
        assertThat(response.permissions()).containsExactly("CLIENTS");
        assertThat(response.organizationName()).isEqualTo("Acme");
    }

    @Test
    void adminAlwaysReceivesEveryModuleRegardlessOfTheRequest() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        organizationExists(ORGANIZATION_ID, "Acme");
        when(appUserRepository.existsByUsernameIgnoreCase("boss")).thenReturn(false);
        when(passwordEncoder.encode("password1")).thenReturn("hash");
        when(roleRepository.findByName(RoleType.ADMIN)).thenReturn(Optional.of(roleOf(RoleType.ADMIN)));
        when(permissionRepository.findAll()).thenReturn(EnumSet.allOf(ModulePermission.class).stream().map(this::permissionOf).toList());
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));

        UserResponse response = service.createUser(new CreateUserRequest("boss", "Boss", "b@example.com", "password1",
                RoleType.ADMIN, null, true));

        assertThat(response.permissions()).containsExactly("AGREEMENTS", "CLIENTS", "PROPERTIES", "REMINDERS");
    }

    @Test
    void duplicateUsernameIsRejected() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        when(appUserRepository.existsByUsernameIgnoreCase("taken")).thenReturn(true);

        assertThatThrownBy(() -> service.createUser(new CreateUserRequest("taken", "A", "a@b.com", "password1",
                RoleType.VIEWER, Set.of(ModulePermission.CLIENTS), true)))
                .isInstanceOf(DuplicateResourceException.class);
        verify(appUserRepository, never()).save(any());
    }

    @Test
    void nonAdminWithoutAnyModuleIsRejected() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        organizationExists(ORGANIZATION_ID, "Acme");
        when(appUserRepository.existsByUsernameIgnoreCase("empty")).thenReturn(false);
        when(passwordEncoder.encode("password1")).thenReturn("hash");
        when(roleRepository.findByName(RoleType.VIEWER)).thenReturn(Optional.of(roleOf(RoleType.VIEWER)));

        assertThatThrownBy(() -> service.createUser(new CreateUserRequest("empty", "E", "e@b.com", "password1",
                RoleType.VIEWER, Set.of(), true)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("at least one module");
    }

    @Test
    void updateChangesRoleModulesAndActiveFlag() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        AppUser existing = TestData.appUser(5L, RoleType.VIEWER, ModulePermission.CLIENTS);
        when(appUserRepository.findByIdAndOrganizationId(5L, ORGANIZATION_ID)).thenReturn(Optional.of(existing));
        when(roleRepository.findByName(RoleType.MANAGER)).thenReturn(Optional.of(roleOf(RoleType.MANAGER)));
        when(permissionRepository.findByCodeIn(Set.of(ModulePermission.PROPERTIES)))
                .thenReturn(List.of(permissionOf(ModulePermission.PROPERTIES)));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));

        UserResponse response = service.updateUser(5L, new UpdateUserRequest("New Name", "new@example.com",
                RoleType.MANAGER, Set.of(ModulePermission.PROPERTIES), false));

        assertThat(response.fullName()).isEqualTo("New Name");
        assertThat(response.role()).isEqualTo("MANAGER");
        assertThat(response.permissions()).containsExactly("PROPERTIES");
        assertThat(response.active()).isFalse();
    }

    @Test
    void updateOfUnknownUserIsNotFound() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        when(appUserRepository.findByIdAndOrganizationId(99L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateUser(99L, new UpdateUserRequest("N", "n@b.com", RoleType.VIEWER, Set.of(), true)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void adminCannotDemoteOrDeactivateThemselves() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        when(appUserRepository.findByIdAndOrganizationId(1L, ORGANIZATION_ID))
                .thenReturn(Optional.of(TestData.appUser(1L, RoleType.ADMIN)));

        assertThatThrownBy(() -> service.updateUser(1L, new UpdateUserRequest("Admin", "a@b.com", RoleType.VIEWER,
                Set.of(ModulePermission.CLIENTS), true)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.updateUser(1L, new UpdateUserRequest("Admin", "a@b.com", RoleType.ADMIN, null, false)))
                .isInstanceOf(BusinessRuleException.class);
        verify(appUserRepository, never()).save(any());
    }


    @Test
    void superAdminCanCreateAUserInAnotherOrganization() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.superAdminUser());
        organizationExists(55L, "Beta Realty");
        when(appUserRepository.existsByUsernameIgnoreCase("betaadmin")).thenReturn(false);
        when(passwordEncoder.encode("password1")).thenReturn("hash");
        when(roleRepository.findByName(RoleType.ADMIN)).thenReturn(Optional.of(roleOf(RoleType.ADMIN)));
        when(permissionRepository.findAll()).thenReturn(List.of(permissionOf(ModulePermission.CLIENTS)));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));

        UserResponse response = service.createUser(new CreateUserRequest("betaadmin", "Beta Admin", "b@example.com",
                "password1", RoleType.ADMIN, null, true, 55L));

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(captor.capture());
        assertThat(captor.getValue().getOrganizationId()).isEqualTo(55L);
        assertThat(response.organizationName()).isEqualTo("Beta Realty");
    }

    @Test
    void adminCannotCreateAUserInAnotherOrganization() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        when(appUserRepository.existsByUsernameIgnoreCase("sneaky")).thenReturn(false);

        assertThatThrownBy(() -> service.createUser(new CreateUserRequest("sneaky", "S", "s@b.com", "password1",
                RoleType.VIEWER, Set.of(ModulePermission.CLIENTS), true, 55L)))
                .isInstanceOf(AccessDeniedException.class);
        verify(appUserRepository, never()).save(any());
    }

    @Test
    void adminMayNameTheirOwnOrganizationExplicitly() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        organizationExists(ORGANIZATION_ID, "Acme");
        when(appUserRepository.existsByUsernameIgnoreCase("mine")).thenReturn(false);
        when(passwordEncoder.encode("password1")).thenReturn("hash");
        when(roleRepository.findByName(RoleType.VIEWER)).thenReturn(Optional.of(roleOf(RoleType.VIEWER)));
        when(permissionRepository.findByCodeIn(Set.of(ModulePermission.CLIENTS))).thenReturn(List.of(permissionOf(ModulePermission.CLIENTS)));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));

        service.createUser(new CreateUserRequest("mine", "M", "m@b.com", "password1", RoleType.VIEWER,
                Set.of(ModulePermission.CLIENTS), true, ORGANIZATION_ID));

        verify(appUserRepository).save(any(AppUser.class));
    }

    @Test
    void adminCannotCreateASuperAdmin() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        when(appUserRepository.existsByUsernameIgnoreCase("rootish")).thenReturn(false);

        assertThatThrownBy(() -> service.createUser(new CreateUserRequest("rootish", "R", "r@b.com", "password1",
                RoleType.SUPER_ADMIN, null, true)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void creatingAUserInAnOrganizationThatDoesNotExistIsNotFound() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.superAdminUser());
        when(appUserRepository.existsByUsernameIgnoreCase("ghosted")).thenReturn(false);
        when(organizationRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createUser(new CreateUserRequest("ghosted", "G", "g@b.com", "password1",
                RoleType.VIEWER, Set.of(ModulePermission.CLIENTS), true, 404L)))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Organization");
    }

    @Test
    void superAdminCanEditAUserOfAnotherOrganization() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.superAdminUser());
        AppUser foreignUser = TestData.appUser(70L, RoleType.VIEWER, ModulePermission.CLIENTS);
        foreignUser.setOrganizationId(55L);
        when(appUserRepository.findWithRoleAndPermissionsById(70L)).thenReturn(Optional.of(foreignUser));
        when(roleRepository.findByName(RoleType.MANAGER)).thenReturn(Optional.of(roleOf(RoleType.MANAGER)));
        when(permissionRepository.findByCodeIn(Set.of(ModulePermission.CLIENTS))).thenReturn(List.of(permissionOf(ModulePermission.CLIENTS)));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));
        when(organizationRepository.findAllById(Set.of(55L))).thenReturn(List.of(organization(55L, "Beta Realty")));

        UserResponse response = service.updateUser(70L, new UpdateUserRequest("Renamed", "r@b.com", RoleType.MANAGER,
                Set.of(ModulePermission.CLIENTS), true));

        assertThat(response.role()).isEqualTo("MANAGER");
        assertThat(response.organizationName()).isEqualTo("Beta Realty");
    }

    @Test
    void adminCannotEditASuperAdminOrHandOutTheSuperAdminRole() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        when(appUserRepository.findByIdAndOrganizationId(9L, ORGANIZATION_ID))
                .thenReturn(Optional.of(TestData.appUser(9L, RoleType.SUPER_ADMIN)));
        when(appUserRepository.findByIdAndOrganizationId(5L, ORGANIZATION_ID))
                .thenReturn(Optional.of(TestData.appUser(5L, RoleType.VIEWER, ModulePermission.CLIENTS)));

        assertThatThrownBy(() -> service.updateUser(9L, new UpdateUserRequest("X", "x@b.com", RoleType.VIEWER,
                Set.of(ModulePermission.CLIENTS), true))).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.updateUser(5L, new UpdateUserRequest("X", "x@b.com", RoleType.SUPER_ADMIN, null, true)))
                .isInstanceOf(AccessDeniedException.class);
        verify(appUserRepository, never()).save(any());
    }
}
