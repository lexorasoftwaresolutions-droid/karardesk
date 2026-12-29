package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.dto.response.OrganizationResponse;
import com.propertyrenewal.manager.entity.Organization;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfiguration.class)
public interface OrganizationMapper {

    @Mapping(target = "userCount", ignore = true)
    OrganizationResponse toResponse(Organization organization);
}
