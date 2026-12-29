package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.request.PropertyRequest;
import com.propertyrenewal.manager.dto.response.PropertyResponse;
import com.propertyrenewal.manager.entity.Client;
import com.propertyrenewal.manager.entity.Property;
import com.propertyrenewal.manager.enums.JurisdictionType;
import com.propertyrenewal.manager.enums.PropertyType;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.exception.ResourceNotFoundException;
import com.propertyrenewal.manager.mapper.PropertyMapper;
import com.propertyrenewal.manager.repository.AgreementRepository;
import com.propertyrenewal.manager.repository.ClientRepository;
import com.propertyrenewal.manager.repository.PropertyRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PropertyServiceImplTest {

    private static final Long ORGANIZATION_ID = TestData.ORGANIZATION_ID;

    @Mock
    private PropertyRepository propertyRepository;
    @Mock
    private ClientRepository clientRepository;
    @Mock
    private AgreementRepository agreementRepository;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private PropertyServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PropertyServiceImpl(propertyRepository, clientRepository, agreementRepository,
                Mappers.getMapper(PropertyMapper.class), currentUserProvider);
        lenient().when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        lenient().doCallRealMethod().when(currentUserProvider).getOrganizationIdForRead(any());
    }

    @Test
    void searchWithoutClientSearchesTheWholeOrganization() {
        when(propertyRepository.searchProperties(ORGANIZATION_ID, "sunrise"))
                .thenReturn(List.of(TestData.property(5L, TestData.client(1L))));

        List<PropertyResponse> result = service.searchProperties(null, " sunrise ", null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).buildingName()).isEqualTo("Sunrise Heights");
    }

    @Test
    void searchWithClientOnlySearchesThatClientsProperties() {
        when(propertyRepository.searchPropertiesOfClient(ORGANIZATION_ID, 1L, ""))
                .thenReturn(List.of(TestData.property(5L, TestData.client(1L)), TestData.property(6L, TestData.client(1L))));

        assertThat(service.searchProperties(1L, null, null)).hasSize(2);
        verify(propertyRepository, never()).searchProperties(any(), any());
    }

    @Test
    void getPropertyReturnsItOrNotFound() {
        when(propertyRepository.findDetailedByIdAndOrganizationId(5L, ORGANIZATION_ID))
                .thenReturn(Optional.of(TestData.property(5L, TestData.client(1L))));
        when(propertyRepository.findDetailedByIdAndOrganizationId(6L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThat(service.getProperty(5L, null).clientId()).isEqualTo(1L);
        assertThatThrownBy(() -> service.getProperty(6L, null)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createPropertyAttachesItToTheClientAndOrganization() {
        Client client = TestData.client(1L);
        when(clientRepository.findDetailedByIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(Optional.of(client));
        when(propertyRepository.save(any(Property.class))).thenAnswer(call -> call.getArgument(0));
        PropertyRequest request = new PropertyRequest(1L, "Haveli", JurisdictionType.CORPORATION, PropertyType.SHOP,
                new BigDecimal("250"), "Plaza", "S-1", "0", "Station Road", "City", "S-9");

        PropertyResponse response = service.createProperty(request);

        ArgumentCaptor<Property> captor = ArgumentCaptor.forClass(Property.class);
        verify(propertyRepository).save(captor.capture());
        assertThat(captor.getValue().getOrganizationId()).isEqualTo(ORGANIZATION_ID);
        assertThat(captor.getValue().getClient()).isSameAs(client);
        assertThat(response.clientId()).isEqualTo(1L);
        assertThat(response.propertyType()).isEqualTo(PropertyType.SHOP);
    }

    @Test
    void createPropertyForAnotherOrganizationsClientIsRejected() {
        when(clientRepository.findDetailedByIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(Optional.empty());
        PropertyRequest request = new PropertyRequest(1L, "Haveli", JurisdictionType.CORPORATION, PropertyType.FLAT,
                null, null, null, null, null, null, null);

        assertThatThrownBy(() -> service.createProperty(request)).isInstanceOf(ResourceNotFoundException.class);
        verify(propertyRepository, never()).save(any());
    }


    @Test
    void updatePropertyChangesItsDetailsAndKeepsTheClient() {
        Client client = TestData.client(1L);
        Property existing = TestData.property(5L, client);
        when(propertyRepository.findDetailedByIdAndOrganizationId(5L, ORGANIZATION_ID)).thenReturn(Optional.of(existing));
        when(propertyRepository.save(any(Property.class))).thenAnswer(call -> call.getArgument(0));
        PropertyRequest request = new PropertyRequest(1L, "Mulshi", JurisdictionType.NON_CORPORATION, PropertyType.SHOP,
                new BigDecimal("400"), "Plaza", "S-2", "1", "Station Road", "City", "S-10");

        PropertyResponse response = service.updateProperty(5L, request);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.clientId()).isEqualTo(1L);
        assertThat(response.taluka()).isEqualTo("Mulshi");
        assertThat(response.propertyType()).isEqualTo(PropertyType.SHOP);
        assertThat(existing.getClient()).isSameAs(client);
    }

    @Test
    void updatePropertyCannotMoveItToAnotherClient() {
        when(propertyRepository.findDetailedByIdAndOrganizationId(5L, ORGANIZATION_ID))
                .thenReturn(Optional.of(TestData.property(5L, TestData.client(1L))));
        PropertyRequest request = new PropertyRequest(2L, "Haveli", JurisdictionType.CORPORATION, PropertyType.FLAT,
                null, null, null, null, null, null, null);

        assertThatThrownBy(() -> service.updateProperty(5L, request)).isInstanceOf(BusinessRuleException.class);
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void updateUnknownPropertyIsNotFound() {
        when(propertyRepository.findDetailedByIdAndOrganizationId(6L, ORGANIZATION_ID)).thenReturn(Optional.empty());
        PropertyRequest request = new PropertyRequest(1L, "Haveli", JurisdictionType.CORPORATION, PropertyType.FLAT,
                null, null, null, null, null, null, null);

        assertThatThrownBy(() -> service.updateProperty(6L, request)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deletePropertyWithoutAgreementsRemovesIt() {
        Property existing = TestData.property(5L, TestData.client(1L));
        when(propertyRepository.findDetailedByIdAndOrganizationId(5L, ORGANIZATION_ID)).thenReturn(Optional.of(existing));
        when(agreementRepository.existsByOrganizationIdAndPropertyId(ORGANIZATION_ID, 5L)).thenReturn(false);

        service.deleteProperty(5L);

        verify(propertyRepository).delete(existing);
    }

    @Test
    void deletePropertyThatHasAgreementsIsRefused() {
        when(propertyRepository.findDetailedByIdAndOrganizationId(5L, ORGANIZATION_ID))
                .thenReturn(Optional.of(TestData.property(5L, TestData.client(1L))));
        when(agreementRepository.existsByOrganizationIdAndPropertyId(ORGANIZATION_ID, 5L)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteProperty(5L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("agreements");
        verify(propertyRepository, never()).delete(any(Property.class));
    }

    @Test
    void deleteUnknownPropertyIsNotFound() {
        when(propertyRepository.findDetailedByIdAndOrganizationId(6L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteProperty(6L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
