package com.propertyrenewal.manager.dto.request;

import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.RoleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateUserRequest(
        @NotBlank(message = "Full name is required") @Size(max = 150) String fullName,
        @NotBlank(message = "Email id is required") @Email(message = "Enter a valid email address") String emailId,
        @NotNull(message = "Role is required") RoleType role,
        Set<ModulePermission> permissions,
        boolean active) {
}
