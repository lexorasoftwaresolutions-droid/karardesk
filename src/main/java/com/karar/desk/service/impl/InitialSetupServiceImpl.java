package com.karar.desk.service.impl;

import com.karar.desk.config.ApplicationProperties;
import com.karar.desk.entity.AppUser;
import com.karar.desk.entity.Organization;
import com.karar.desk.entity.ReminderSetting;
import com.karar.desk.enums.RoleType;
import com.karar.desk.repository.AppUserRepository;
import com.karar.desk.repository.OrganizationRepository;
import com.karar.desk.repository.PermissionRepository;
import com.karar.desk.repository.ReminderSettingRepository;
import com.karar.desk.repository.RoleRepository;
import com.karar.desk.service.InitialSetupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;

@Service
public class InitialSetupServiceImpl implements InitialSetupService {

    private static final Logger LOGGER = LoggerFactory.getLogger(InitialSetupServiceImpl.class);

    private final AppUserRepository appUserRepository;
    private final OrganizationRepository organizationRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final ReminderSettingRepository reminderSettingRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationProperties properties;

    public InitialSetupServiceImpl(AppUserRepository appUserRepository, OrganizationRepository organizationRepository,
                                   RoleRepository roleRepository, PermissionRepository permissionRepository,
                                   ReminderSettingRepository reminderSettingRepository,
                                   PasswordEncoder passwordEncoder, ApplicationProperties properties) {
        this.appUserRepository = appUserRepository;
        this.organizationRepository = organizationRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.reminderSettingRepository = reminderSettingRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public boolean createInitialAdminIfAbsent() {
        if (appUserRepository.count() > 0) {
            return false;
        }
        ApplicationProperties.Bootstrap bootstrap = properties.bootstrap();
        if (bootstrap.adminPassword() == null || bootstrap.adminPassword().isBlank()) {
            LOGGER.warn("No users exist and BOOTSTRAP_ADMIN_PASSWORD is not set: the first admin was NOT created.");
            return false;
        }

        Organization organization = new Organization();
        organization.setName(bootstrap.organizationName());
        organization = organizationRepository.save(organization);

        AppUser admin = new AppUser();
        admin.setOrganizationId(organization.getId());
        admin.setUsername(bootstrap.adminUsername());
        admin.setPasswordHash(passwordEncoder.encode(bootstrap.adminPassword()));
        admin.setFullName(bootstrap.adminFullName());
        admin.setEmailId(bootstrap.adminEmail());
        admin.setActive(true);
        admin.setRole(roleRepository.findByName(RoleType.SUPER_ADMIN)
                .orElseThrow(() -> new IllegalStateException("SUPER_ADMIN role is missing from the database")));
        admin.setPermissions(new HashSet<>(permissionRepository.findAll()));
        appUserRepository.save(admin);

        reminderSettingRepository.save(ReminderSetting.createDefault(organization.getId()));
        LOGGER.info("Created the first organization '{}' and super admin user '{}'", organization.getName(), admin.getUsername());
        return true;
    }
}
