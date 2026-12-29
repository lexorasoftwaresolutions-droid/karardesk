package com.propertyrenewal.manager.service;

import com.propertyrenewal.manager.dto.request.CreateUserRequest;
import com.propertyrenewal.manager.dto.request.UpdateUserRequest;
import com.propertyrenewal.manager.dto.response.UserResponse;

import java.util.List;

public interface UserManagementService {

    /**
     * Admins always get their own organization's users. Super admins get the users of the given organization,
     * or of every organization when organizationId is null.
     */
    List<UserResponse> listUsers(Long organizationId);

    UserResponse createUser(CreateUserRequest request);

    UserResponse updateUser(Long userId, UpdateUserRequest request);
}
