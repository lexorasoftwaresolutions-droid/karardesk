package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.request.PropertyRequest;
import com.propertyrenewal.manager.dto.response.PropertyResponse;
import com.propertyrenewal.manager.entity.Property;
import com.propertyrenewal.manager.enums.JurisdictionType;
import com.propertyrenewal.manager.enums.PropertyType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PropertyMapperTest {

    private final PropertyMapper mapper = Mappers.getMapper(PropertyMapper.class);

    @Test
    void responseCarriesTheOwningClientsDetails() {
        PropertyResponse response = mapper.toResponse(TestData.property(5L, TestData.client(1L)));

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.clientId()).isEqualTo(1L);
        assertThat(response.clientCode()).isEqualTo("CL-0001");
        assertThat(response.ownerName()).isEqualTo("Mr. ABC");
        assertThat(response.propertyType()).isEqualTo(PropertyType.FLAT);
        assertThat(response.buildingName()).isEqualTo("Sunrise Heights");
        assertThat(response.createdBy()).isEqualTo("creator");
    }

    @Test
    void requestBecomesEntityWithoutClient() {
        PropertyRequest request = new PropertyRequest(1L, "Haveli", JurisdictionType.NON_CORPORATION, PropertyType.SHOP,
                new BigDecimal("300"), "Plaza", "S-1", "0", "Station Road", "City", "S-9");

        Property property = mapper.toEntity(request);

        assertThat(property.getTaluka()).isEqualTo("Haveli");
        assertThat(property.getJurisdictionType()).isEqualTo(JurisdictionType.NON_CORPORATION);
        assertThat(property.getAreaSqFt()).isEqualByComparingTo("300");
        assertThat(property.getSurveyNumber()).isEqualTo("S-9");
        assertThat(property.getClient()).isNull();
    }


    @Test
    void updateCopiesRequestFieldsAndKeepsTheClient() {
        Property existing = TestData.property(5L, TestData.client(1L));
        PropertyRequest request = new PropertyRequest(1L, "Mulshi", JurisdictionType.NON_CORPORATION, PropertyType.SHOP,
                new BigDecimal("400"), "Plaza", "S-2", "1", "Station Road", "City", "S-10");

        mapper.updateEntity(request, existing);

        assertThat(existing.getId()).isEqualTo(5L);
        assertThat(existing.getClient().getId()).isEqualTo(1L);
        assertThat(existing.getTaluka()).isEqualTo("Mulshi");
        assertThat(existing.getPropertyType()).isEqualTo(PropertyType.SHOP);
        assertThat(existing.getSurveyNumber()).isEqualTo("S-10");
    }
}
