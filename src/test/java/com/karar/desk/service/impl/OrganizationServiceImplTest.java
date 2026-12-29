package com.karar.desk.service.impl;

import com.karar.desk.TestData;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationServiceImplTest {

    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private AppUserRepository appUserRepository;
    @Mock
    private ReminderSettingRepository reminderSettingRepository;

    private OrganizationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrganizationServiceImpl(organizationRepository, appUserRepository, reminderSettingRepository,
                Mappers.getMapper(OrganizationMapper.class));
    }

    private Organization organization(Long id, String name) {
        Organization organization = new Organization();
        TestData.stampAudit(organization, id);
        organization.setName(name);
        return organization;
    }

    private OrganizationUserCount userCount(Long organizationId, Long total) {
        return new OrganizationUserCount() {
            @Override
            public Long getOrganizationId() {
                return organizationId;
            }

            @Override
            public Long getTotal() {
                return total;
            }
        };
    }

    @Test
    void listShowsEveryOrganizationWithItsUserCount() {
        when(organizationRepository.findAllByOrderByName()).thenReturn(List.of(organization(1L, "Acme"), organization(2L, "Beta")));
        when(appUserRepository.countUsersPerOrganization()).thenReturn(List.of(userCount(1L, 4L)));

        List<OrganizationResponse> organizations = service.listOrganizations();

        assertThat(organizations).extracting(OrganizationResponse::name).containsExactly("Acme", "Beta");
        assertThat(organizations).extracting(OrganizationResponse::userCount).containsExactly(4L, 0L);
    }

    @Test
    void createStoresTheOrganizationWithDefaultReminderSettings() {
        when(organizationRepository.existsByNameIgnoreCase("New Org")).thenReturn(false);
        when(organizationRepository.save(any(Organization.class))).thenAnswer(call -> {
            Organization saved = call.getArgument(0);
            saved.setId(11L);
            return saved;
        });

        OrganizationResponse response = service.createOrganization(new OrganizationRequest("  New Org "));

        assertThat(response.id()).isEqualTo(11L);
        assertThat(response.name()).isEqualTo("New Org");
        assertThat(response.userCount()).isZero();
        ArgumentCaptor<ReminderSetting> captor = ArgumentCaptor.forClass(ReminderSetting.class);
        verify(reminderSettingRepository).save(captor.capture());
        assertThat(captor.getValue().getOrganizationId()).isEqualTo(11L);
    }

    @Test
    void duplicateNameIsRejected() {
        when(organizationRepository.existsByNameIgnoreCase("Acme")).thenReturn(true);

        assertThatThrownBy(() -> service.createOrganization(new OrganizationRequest("Acme")))
                .isInstanceOf(DuplicateResourceException.class);
        verify(organizationRepository, never()).save(any());
    }
}
