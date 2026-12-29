package com.karar.desk.service.impl;

import com.karar.desk.dto.request.OrganizationRequest;
import com.karar.desk.dto.response.OrganizationResponse;
import com.karar.desk.entity.Organization;
import com.karar.desk.entity.ReminderSetting;
import com.karar.desk.exception.DuplicateResourceException;
import com.karar.desk.mapper.OrganizationMapper;
import com.karar.desk.repository.AppUserRepository;
import com.karar.desk.repository.OrganizationRepository;
import com.karar.desk.repository.OrganizationUserCount;
import com.karar.desk.repository.ReminderSettingRepository;
import com.karar.desk.service.OrganizationService;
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
