package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.dto.request.LoginRequest;
import com.propertyrenewal.manager.dto.response.LoginResponse;
import com.propertyrenewal.manager.entity.Organization;
import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.repository.OrganizationRepository;
import com.propertyrenewal.manager.security.AuthenticatedUser;
import com.propertyrenewal.manager.service.AuthenticationService;
import com.propertyrenewal.manager.service.TokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuthenticationServiceImpl implements AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final OrganizationRepository organizationRepository;

    public AuthenticationServiceImpl(AuthenticationManager authenticationManager, TokenService tokenService,
                                     OrganizationRepository organizationRepository) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.organizationRepository = organizationRepository;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username().trim(), request.password()));
        AuthenticatedUser user = (AuthenticatedUser) authentication.getPrincipal();

        List<String> permissions = user.getPermissions().stream().map(ModulePermission::name).sorted().toList();
        String organizationName = organizationRepository.findById(user.getOrganizationId())
                .map(Organization::getName).orElse("");
        return new LoginResponse(tokenService.generateToken(user.getUsername()), user.getUsername(),
                user.getFullName(), user.getRoleType().name(), permissions, user.getOrganizationId(), organizationName);
    }
}
