package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.dto.request.ClientRequest;
import com.propertyrenewal.manager.dto.response.ClientResponse;
import com.propertyrenewal.manager.dto.response.ClientSummaryResponse;
import com.propertyrenewal.manager.entity.Client;
import com.propertyrenewal.manager.entity.ClientAddress;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(config = MapStructConfiguration.class)
public interface ClientMapper {

    @Mapping(source = "address.addressLine1", target = "addressLine1")
    @Mapping(source = "address.addressLine2", target = "addressLine2")
    @Mapping(source = "address.city", target = "city")
    @Mapping(source = "address.state", target = "state")
    @Mapping(source = "address.pinCode", target = "pinCode")
    @Mapping(source = "clientType.name", target = "clientType")
    @Mapping(target = "propertyCount", ignore = true)
    ClientResponse toResponse(Client client);

    @Mapping(source = "address.city", target = "city")
    @Mapping(source = "clientType.name", target = "clientType")
    @Mapping(target = "propertyCount", ignore = true)
    ClientSummaryResponse toSummaryResponse(Client client);

    @Mapping(source = "addressLine1", target = "address.addressLine1")
    @Mapping(source = "addressLine2", target = "address.addressLine2")
    @Mapping(source = "city", target = "address.city")
    @Mapping(source = "state", target = "address.state")
    @Mapping(source = "pinCode", target = "address.pinCode")
    @Mapping(target = "clientType", ignore = true)
    Client toEntity(ClientRequest request);

    @Mapping(target = "clientType", ignore = true)
    @Mapping(target = "address", ignore = true)
    void updateClientFields(ClientRequest request, @MappingTarget Client client);

    void updateAddressFields(ClientRequest request, @MappingTarget ClientAddress address);
}
