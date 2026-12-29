package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.dto.request.OrganizationRequest;
import com.propertyrenewal.manager.dto.response.OrganizationResponse;
import com.propertyrenewal.manager.entity.Organization;
import com.propertyrenewal.manager.entity.ReminderSetting;
import com.propertyrenewal.manager.exception.DuplicateResourceException;
import com.propertyrenewal.manager.mapper.OrganizationMapper;
import com.propertyrenewal.manager.repository.AppUserRepository;
import com.propertyrenewal.manager.repository.OrganizationRepository;
import com.propertyrenewal.manager.repository.OrganizationUserCount;
import com.propertyrenewal.manager.repository.ReminderSettingRepository;
import com.propertyrenewal.manager.service.OrganizationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrganizationServiceImpl implements OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final AppUserRepository appUserRepository;
    private final ReminderSettingRepository reminderSettingRepository;
    private final OrganizationMapper organizationMapper;

    public OrganizationServiceImpl(OrganizationRepository organizationRepository, AppUserRepository appUserRepository,
                                   ReminderSettingRepository reminderSettingRepository,
                                   OrganizationMapper organizationMapper) {
        this.organizationRepository = organizationRepository;
        this.appUserRepository = appUserRepository;
        this.reminderSettingRepository = reminderSettingRepository;
        this.organizationMapper = organizationMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrganizationResponse> listOrganizations() {
        Map<Long, Long> userCountByOrganization = new HashMap<>();
        for (OrganizationUserCount count : appUserRepository.countUsersPerOrganization()) {
            userCountByOrganization.put(count.getOrganizationId(), count.getTotal());
        }
        return organizationRepository.findAllByOrderByName().stream()
                .map(organization -> OrganizationResponse.withUserCount(organizationMapper.toResponse(organization),
                        userCountByOrganization.getOrDefault(organization.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional
    public OrganizationResponse createOrganization(OrganizationRequest request) {
        String name = request.name().trim();
        if (organizationRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("An organization with this name already exists");
        }
        Organization organization = new Organization();
        organization.setName(name);
        Organization saved = organizationRepository.save(organization);
        reminderSettingRepository.save(ReminderSetting.createDefault(saved.getId()));
        return OrganizationResponse.withUserCount(organizationMapper.toResponse(saved), 0L);
    }
}
