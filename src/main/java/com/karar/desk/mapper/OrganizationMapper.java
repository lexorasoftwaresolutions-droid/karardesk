package com.karar.desk.mapper;

import com.karar.desk.dto.response.OrganizationResponse;
import com.karar.desk.entity.Organization;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfiguration.class)
public interface OrganizationMapper {

    @Mapping(target = "userCount", ignore = true)
    OrganizationResponse toResponse(Organization organization);
}
