package com.propertyrenewal.manager.security;

import com.propertyrenewal.manager.entity.AppUser;
import com.propertyrenewal.manager.entity.Permission;
import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.RoleType;
import com.propertyrenewal.manager.repository.AppUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Loads role and module permissions from the database on EVERY request (the JWT only names the user),
 * so removing someone's access or deactivating them takes effect immediately.
 */
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final AppUserRepository appUserRepository;

    public DatabaseUserDetailsService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = appUserRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        RoleType roleType = user.getRole().getName();
        Set<ModulePermission> permissions = roleType.hasAdminRights()
                ? EnumSet.allOf(ModulePermission.class)
                : user.getPermissions().stream().map(Permission::getCode).collect(Collectors.toCollection(() -> EnumSet.noneOf(ModulePermission.class)));

        return new AuthenticatedUser(user.getId(), user.getOrganizationId(), user.getUsername(),
                user.getPasswordHash(), user.getFullName(), roleType, user.isActive(), permissions);
    }
}
