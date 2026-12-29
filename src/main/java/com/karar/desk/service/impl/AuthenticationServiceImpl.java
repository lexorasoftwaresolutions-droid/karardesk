package com.karar.desk.service.impl;

import com.karar.desk.dto.request.LoginRequest;
import com.karar.desk.dto.response.LoginResponse;
import com.karar.desk.entity.Organization;
import com.karar.desk.enums.ModulePermission;
import com.karar.desk.repository.OrganizationRepository;
import com.karar.desk.security.AuthenticatedUser;
import com.karar.desk.service.AuthenticationService;
import com.karar.desk.service.TokenService;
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
