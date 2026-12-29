package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.response.UserResponse;
import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.RoleType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class UserMapperTest {

    private final UserMapper mapper = Mappers.getMapper(UserMapper.class);

    @Test
    void mapsRoleNameAndSortedPermissionCodes() {
        UserResponse response = mapper.toResponse(
                TestData.appUser(4L, RoleType.MANAGER, ModulePermission.PROPERTIES, ModulePermission.CLIENTS));

        assertThat(response.id()).isEqualTo(4L);
        assertThat(response.username()).isEqualTo("user4");
        assertThat(response.role()).isEqualTo("MANAGER");
        assertThat(response.permissions()).containsExactly("CLIENTS", "PROPERTIES");
        assertThat(response.active()).isTrue();
        assertThat(response.createdBy()).isEqualTo("creator");
    }

    @Test
    void neverExposesThePasswordHash() {
        assertThat(UserResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .noneMatch(name -> name.toLowerCase().contains("password"));
    }

    @Test
    void nullPermissionsBecomeEmptyList() {
        assertThat(mapper.toPermissionCodes(null)).isEmpty();
    }


    @Test
    void organizationIdIsMappedAndTheNameIsFilledInByTheService() {
        UserResponse response = mapper.toResponse(TestData.appUser(4L, RoleType.VIEWER, ModulePermission.CLIENTS));

        assertThat(response.organizationId()).isEqualTo(TestData.ORGANIZATION_ID);
        assertThat(response.organizationName()).isNull();
        assertThat(UserResponse.withOrganizationName(response, "Acme").organizationName()).isEqualTo("Acme");
    }
}
