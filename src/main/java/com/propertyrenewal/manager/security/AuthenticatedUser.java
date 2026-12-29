package com.propertyrenewal.manager.security;

import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.RoleType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/** The logged-in user as seen by Spring Security. Carries the organization so every query can be scoped to it. */
public class AuthenticatedUser implements UserDetails {

    private final Long userId;
    private final Long organizationId;
    private final String username;
    private final String passwordHash;
    private final String fullName;
    private final RoleType roleType;
    private final boolean active;
    private final Set<ModulePermission> permissions;

    public AuthenticatedUser(Long userId, Long organizationId, String username, String passwordHash, String fullName,
                             RoleType roleType, boolean active, Set<ModulePermission> permissions) {
        this.userId = userId;
        this.organizationId = organizationId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.roleType = roleType;
        this.active = active;
        this.permissions = permissions;
    }

    public Long getUserId() { return userId; }
    public Long getOrganizationId() { return organizationId; }
    public String getFullName() { return fullName; }
    public RoleType getRoleType() { return roleType; }
    public boolean isSuperAdmin() { return roleType == RoleType.SUPER_ADMIN; }
    public Set<ModulePermission> getPermissions() { return permissions; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(roleType.authority()));
        permissions.forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission.authority())));
        return authorities;
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return username; }

    @Override
    public boolean isEnabled() { return active; }
}
