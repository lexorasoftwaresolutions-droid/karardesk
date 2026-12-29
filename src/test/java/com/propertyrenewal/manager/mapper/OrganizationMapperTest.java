package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.response.OrganizationResponse;
import com.propertyrenewal.manager.entity.Organization;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class OrganizationMapperTest {

    private final OrganizationMapper mapper = Mappers.getMapper(OrganizationMapper.class);

    @Test
    void mapsNameAndAuditFieldsAndLeavesTheUserCountForTheService() {
        Organization organization = new Organization();
        TestData.stampAudit(organization, 3L);
        organization.setName("Acme Estates");

        OrganizationResponse response = mapper.toResponse(organization);

        assertThat(response.id()).isEqualTo(3L);
        assertThat(response.name()).isEqualTo("Acme Estates");
        assertThat(response.createdBy()).isEqualTo("creator");
        assertThat(response.userCount()).isZero();
        assertThat(OrganizationResponse.withUserCount(response, 5).userCount()).isEqualTo(5L);
    }
}
