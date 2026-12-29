package com.propertyrenewal.manager.service.impl;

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
import com.propertyrenewal.manager.security.AuthenticatedUser;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import com.propertyrenewal.manager.service.UserManagementService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserManagementServiceImpl implements UserManagementService {

    private final AppUserRepository appUserRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final OrganizationRepository organizationRepository;

    public UserManagementServiceImpl(AppUserRepository appUserRepository, RoleRepository roleRepository,
                                     PermissionRepository permissionRepository, UserMapper userMapper,
                                     PasswordEncoder passwordEncoder, CurrentUserProvider currentUserProvider,
                                     OrganizationRepository organizationRepository) {
        this.organizationRepository = organizationRepository;
        this.appUserRepository = appUserRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(Long organizationId) {
        AuthenticatedUser currentUser = currentUserProvider.getCurrentUser();
        List<AppUser> users;
        if (currentUser.isSuperAdmin()) {
            users = organizationId == null
                    ? appUserRepository.findAllByOrderByOrganizationIdAscFullNameAsc()
                    : appUserRepository.findByOrganizationIdOrderByFullName(organizationId);
        } else {
            // Organization admins may view the platform user directory, but can still manage only their own org.
            Long selectedOrganizationId = organizationId == null ? currentUser.getOrganizationId() : organizationId;
            users = appUserRepository.findByOrganizationIdOrderByFullName(selectedOrganizationId);
        }
        return toResponses(users);
    }

    @Override
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        AuthenticatedUser currentUser = currentUserProvider.getCurrentUser();
        String username = request.username().trim();
        if (appUserRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username already exists");
        }
        Long targetOrganizationId = request.organizationId() == null
                ? currentUser.getOrganizationId() : request.organizationId();
        if (!currentUser.isSuperAdmin()) {
            if (!targetOrganizationId.equals(currentUser.getOrganizationId())) {
                throw new AccessDeniedException("Users can only be created in your own organization");
            }
            requireNotSuperAdminRole(request.role());
        }
        Organization organization = organizationRepository.findById(targetOrganizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));

        AppUser user = new AppUser();
        user.setOrganizationId(organization.getId());
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setEmailId(request.emailId().trim());
        user.setActive(request.active());
        user.setRole(findRole(request.role()));
        user.setPermissions(resolvePermissions(request.role(), request.permissions()));
        return UserResponse.withOrganizationName(userMapper.toResponse(appUserRepository.save(user)), organization.getName());
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long userId, UpdateUserRequest request) {
        AuthenticatedUser currentUser = currentUserProvider.getCurrentUser();
        Optional<AppUser> foundUser = currentUser.isSuperAdmin()
                ? appUserRepository.findWithRoleAndPermissionsById(userId)
                : appUserRepository.findByIdAndOrganizationId(userId, currentUser.getOrganizationId());
        AppUser user = foundUser.orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!currentUser.isSuperAdmin()) {
            // Organization admins neither edit super admins nor hand out the super admin role.
            if (user.getRole().getName() == RoleType.SUPER_ADMIN) {
                throw new ResourceNotFoundException("User not found");
            }
            requireNotSuperAdminRole(request.role());
        }

        boolean isEditingSelf = user.getId().equals(currentUser.getUserId());
        if (isEditingSelf && (request.role() != user.getRole().getName() || !request.active())) {
            throw new BusinessRuleException("You cannot change your own role or deactivate your own account");
        }

        user.setFullName(request.fullName().trim());
        user.setEmailId(request.emailId().trim());
        user.setActive(request.active());
        user.setRole(findRole(request.role()));
        user.setPermissions(resolvePermissions(request.role(), request.permissions()));
        return toResponses(List.of(appUserRepository.save(user))).get(0);
    }

    private List<UserResponse> toResponses(List<AppUser> users) {
        Map<Long, String> organizationNames = new HashMap<>();
        organizationRepository.findAllById(users.stream().map(AppUser::getOrganizationId).collect(Collectors.toSet()))
                .forEach(organization -> organizationNames.put(organization.getId(), organization.getName()));
        return users.stream()
                .map(user -> UserResponse.withOrganizationName(userMapper.toResponse(user),
                        organizationNames.get(user.getOrganizationId())))
                .toList();
    }

    private static void requireNotSuperAdminRole(RoleType requestedRole) {
        if (requestedRole == RoleType.SUPER_ADMIN) {
            throw new AccessDeniedException("Only a super admin can assign the super admin role");
        }
    }

    private Role findRole(RoleType roleType) {
        return roleRepository.findByName(roleType)
                .orElseThrow(() -> new IllegalStateException("Role is missing from the database: " + roleType));
    }

    /** Admins always get every module; other roles get exactly the modules ticked by the admin. */
    private Set<Permission> resolvePermissions(RoleType roleType, Set<ModulePermission> requestedPermissions) {
        if (roleType.hasAdminRights()) {
            return new HashSet<>(permissionRepository.findAll());
        }
        if (requestedPermissions == null || requestedPermissions.isEmpty()) {
            throw new BusinessRuleException("Give the user access to at least one module");
        }
        return new HashSet<>(permissionRepository.findByCodeIn(requestedPermissions));
    }
}
