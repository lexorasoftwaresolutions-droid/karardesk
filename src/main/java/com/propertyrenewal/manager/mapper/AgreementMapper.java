package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.dto.request.AgreementRequest;
import com.propertyrenewal.manager.dto.response.AgreementResponse;
import com.propertyrenewal.manager.entity.Agreement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfiguration.class)
public interface AgreementMapper {

    /** The status is not mapped here; the service adds it using the application's clock. */
    @Mapping(source = "property.id", target = "propertyId")
    @Mapping(source = "property.client.id", target = "clientId")
    @Mapping(target = "status", ignore = true)
    AgreementResponse toResponse(Agreement agreement);

    @Mapping(target = "property", ignore = true)
    Agreement toEntity(AgreementRequest request);
}
