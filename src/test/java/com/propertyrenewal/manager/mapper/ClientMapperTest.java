package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.request.ClientRequest;
import com.propertyrenewal.manager.dto.response.ClientResponse;
import com.propertyrenewal.manager.dto.response.ClientSummaryResponse;
import com.propertyrenewal.manager.entity.Client;
import com.propertyrenewal.manager.entity.ClientAddress;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class ClientMapperTest {

    private final ClientMapper mapper = Mappers.getMapper(ClientMapper.class);

    @Test
    void mapsClientWithAddressTypeAndAuditToResponse() {
        ClientResponse response = mapper.toResponse(TestData.client(10L));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.clientCode()).isEqualTo("CL-0001");
        assertThat(response.ownerName()).isEqualTo("Mr. ABC");
        assertThat(response.addressLine1()).isEqualTo("12 Main Road");
        assertThat(response.city()).isEqualTo("Pune");
        assertThat(response.pinCode()).isEqualTo("411001");
        assertThat(response.clientType()).isEqualTo("Individual");
        assertThat(response.createdBy()).isEqualTo("creator");
        assertThat(response.modifiedAt()).isEqualTo(TestData.AUDIT_TIME);
        assertThat(response.propertyCount()).isNull();
    }

    @Test
    void summaryLeavesOutAadhaarAndPan() {
        ClientSummaryResponse summary = mapper.toSummaryResponse(TestData.client(10L));

        assertThat(summary.ownerName()).isEqualTo("Mr. ABC");
        assertThat(summary.city()).isEqualTo("Pune");
        assertThat(summary.clientType()).isEqualTo("Individual");
        assertThat(ClientSummaryResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .doesNotContain("aadhaarNumber", "panNumber");
    }

    @Test
    void mapsRequestToEntityIncludingNestedAddress() {
        ClientRequest request = new ClientRequest("Mr. ABC", "9876543210", "abc@example.com", "123412341234",
                "ABCDE1234F", "12 Main Road", "Near Temple", "Pune", "Maharashtra", "411001", "Individual", "note");

        Client client = mapper.toEntity(request);

        assertThat(client.getOwnerName()).isEqualTo("Mr. ABC");
        assertThat(client.getAadhaarNumber()).isEqualTo("123412341234");
        assertThat(client.getAddress().getAddressLine1()).isEqualTo("12 Main Road");
        assertThat(client.getAddress().getPinCode()).isEqualTo("411001");
        assertThat(client.getAddress().getClient()).isSameAs(client);
        assertThat(client.getClientType()).isNull();
        assertThat(client.getId()).isNull();
    }


    @Test
    void updateCopiesRequestFieldsOntoTheExistingClientWithoutTouchingIdentity() {
        Client existing = TestData.client(10L);
        ClientRequest request = new ClientRequest("Mr. XYZ", "9123456780", "xyz@example.com", "999988887777",
                "PQRST5678U", "7 New Street", null, "Mumbai", "Maharashtra", "400001", "Company", "updated");

        mapper.updateClientFields(request, existing);
        mapper.updateAddressFields(request, existing.getAddress());

        assertThat(existing.getId()).isEqualTo(10L);
        assertThat(existing.getClientCode()).isEqualTo("CL-0001");
        assertThat(existing.getOrganizationId()).isEqualTo(TestData.ORGANIZATION_ID);
        assertThat(existing.getOwnerName()).isEqualTo("Mr. XYZ");
        assertThat(existing.getPanNumber()).isEqualTo("PQRST5678U");
        assertThat(existing.getRemarks()).isEqualTo("updated");
        assertThat(existing.getClientType().getName()).isEqualTo("Individual");
        ClientAddress address = existing.getAddress();
        assertThat(address.getAddressLine1()).isEqualTo("7 New Street");
        assertThat(address.getCity()).isEqualTo("Mumbai");
        assertThat(address.getPinCode()).isEqualTo("400001");
    }
}
