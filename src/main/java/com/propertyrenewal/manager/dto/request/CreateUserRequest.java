package com.propertyrenewal.manager.dto.request;

import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.RoleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** `organizationId` is optional: left out, the user joins the creator's own organization. Only super admins may name another. */
public record CreateUserRequest(
        @NotBlank(message = "Username is required") @Size(min = 4, max = 100, message = "Username must be 4 to 100 characters") String username,
        @NotBlank(message = "Full name is required") @Size(max = 150) String fullName,
        @NotBlank(message = "Email id is required") @Email(message = "Enter a valid email address") String emailId,
        @NotBlank(message = "Password is required") @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters") String password,
        @NotNull(message = "Role is required") RoleType role,
        Set<ModulePermission> permissions,
        boolean active,
        Long organizationId) {

    /** A user for the creator's own organization. */
    public CreateUserRequest(String username, String fullName, String emailId, String password, RoleType role,
                             Set<ModulePermission> permissions, boolean active) {
        this(username, fullName, emailId, password, role, permissions, active, null);
    }
}
