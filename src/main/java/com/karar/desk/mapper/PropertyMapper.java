package com.karar.desk.mapper;

import com.karar.desk.dto.request.PropertyRequest;
import com.karar.desk.dto.response.PropertyResponse;
import com.karar.desk.entity.Property;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(config = MapStructConfiguration.class)
public interface PropertyMapper {

    @Mapping(source = "client.id", target = "clientId")
    @Mapping(source = "client.clientCode", target = "clientCode")
    @Mapping(source = "client.ownerName", target = "ownerName")
    PropertyResponse toResponse(Property property);

    @Mapping(target = "client", ignore = true)
    Property toEntity(PropertyRequest request);

    @Mapping(target = "client", ignore = true)
    void updateEntity(PropertyRequest request, @MappingTarget Property property);
}
