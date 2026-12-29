package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.request.ClientRequest;
import com.propertyrenewal.manager.dto.response.ClientResponse;
import com.propertyrenewal.manager.dto.response.ClientSummaryResponse;
import com.propertyrenewal.manager.entity.Client;
import com.propertyrenewal.manager.entity.ClientType;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.exception.DuplicateResourceException;
import com.propertyrenewal.manager.exception.ResourceNotFoundException;
import com.propertyrenewal.manager.mapper.ClientMapper;
import com.propertyrenewal.manager.repository.ClientPropertyCount;
import com.propertyrenewal.manager.repository.ClientRepository;
import com.propertyrenewal.manager.repository.ClientTypeRepository;
import com.propertyrenewal.manager.repository.PropertyRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import com.propertyrenewal.manager.service.CodeSequenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
class ClientServiceImplTest {

    private static final Long ORGANIZATION_ID = TestData.ORGANIZATION_ID;

    @Mock
    private ClientRepository clientRepository;
    @Mock
    private ClientTypeRepository clientTypeRepository;
    @Mock
    private PropertyRepository propertyRepository;
    @Mock
    private CodeSequenceService codeSequenceService;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private ClientServiceImpl service;

    @BeforeEach
    void setUp() {
        ClientMapper mapper = Mappers.getMapper(ClientMapper.class);
        service = new ClientServiceImpl(clientRepository, clientTypeRepository, propertyRepository,
                codeSequenceService, mapper, currentUserProvider);
        lenient().when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        lenient().doCallRealMethod().when(currentUserProvider).getOrganizationIdForRead(any());
    }

    private ClientRequest requestWithType(String clientType) {
        return new ClientRequest("Mr. ABC", "9876543210", "abc@example.com", "123412341234", "ABCDE1234F",
                "12 Main Road", null, "Pune", "Maharashtra", "411001", clientType, null);
    }

    private ClientPropertyCount propertyCount(Long clientId, Long total) {
        return new ClientPropertyCount() {
            @Override
            public Long getClientId() {
                return clientId;
            }

            @Override
            public Long getTotal() {
                return total;
            }
        };
    }

    @Test
    void searchAddsThePropertyCountOfEachClient() {
        when(clientRepository.searchClients(ORGANIZATION_ID, "abc")).thenReturn(List.of(TestData.client(1L), TestData.client(2L)));
        when(propertyRepository.countPropertiesPerClient(ORGANIZATION_ID)).thenReturn(List.of(propertyCount(1L, 4L)));

        List<ClientSummaryResponse> result = service.searchClients("  abc ", null);

        assertThat(result).extracting(ClientSummaryResponse::propertyCount).containsExactly(4L, 0L);
    }

    @Test
    void searchWithoutTextListsEveryClient() {
        when(clientRepository.searchClients(ORGANIZATION_ID, "")).thenReturn(List.of());
        when(propertyRepository.countPropertiesPerClient(ORGANIZATION_ID)).thenReturn(List.of());

        assertThat(service.searchClients(null, null)).isEmpty();
    }

    @Test
    void superAdminCanSelectOneOrganizationForARead() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.superAdminUser());
        when(clientRepository.searchClients(88L, "")).thenReturn(List.of());
        when(propertyRepository.countPropertiesPerClient(88L)).thenReturn(List.of());

        assertThat(service.searchClients("", 88L)).isEmpty();

        verify(clientRepository).searchClients(88L, "");
    }

    @Test
    void managerCannotSelectAnotherOrganizationsClients() {
        when(currentUserProvider.getCurrentUser()).thenReturn(TestData.managerUser(
                com.propertyrenewal.manager.enums.ModulePermission.CLIENTS));
        when(clientRepository.searchClients(ORGANIZATION_ID, "")).thenReturn(List.of());
        when(propertyRepository.countPropertiesPerClient(ORGANIZATION_ID)).thenReturn(List.of());

        assertThat(service.searchClients(null, 999L)).isEmpty();

        verify(clientRepository).searchClients(ORGANIZATION_ID, "");
    }

    @Test
    void getClientReturnsDetailsWithPropertyCount() {
        when(clientRepository.findDetailedByIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(Optional.of(TestData.client(1L)));
        when(propertyRepository.countByClientIdAndOptionalOrganizationId(1L, ORGANIZATION_ID)).thenReturn(3L);

        ClientResponse response = service.getClient(1L, null);

        assertThat(response.ownerName()).isEqualTo("Mr. ABC");
        assertThat(response.propertyCount()).isEqualTo(3L);
    }

    @Test
    void getClientOfAnotherOrganizationLooksLikeNotFound() {
        when(clientRepository.findDetailedByIdAndOrganizationId(99L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getClient(99L, null)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createClientGeneratesCodeScopesToOrganizationAndCreatesTheClientType() {
        when(clientRepository.existsByOrganizationIdAndPanNumber(ORGANIZATION_ID, "ABCDE1234F")).thenReturn(false);
        when(codeSequenceService.nextCode(ORGANIZATION_ID, "CLIENT", "CL")).thenReturn("CL-0042");
        when(clientTypeRepository.findByOrganizationIdAndNameIgnoreCase(ORGANIZATION_ID, "Individual")).thenReturn(Optional.empty());
        when(clientTypeRepository.save(any(ClientType.class))).thenAnswer(call -> call.getArgument(0));
        when(clientRepository.save(any(Client.class))).thenAnswer(call -> call.getArgument(0));

        ClientResponse response = service.createClient(requestWithType(" Individual "));

        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);
        verify(clientRepository).save(captor.capture());
        assertThat(captor.getValue().getOrganizationId()).isEqualTo(ORGANIZATION_ID);
        assertThat(captor.getValue().getClientCode()).isEqualTo("CL-0042");
        assertThat(captor.getValue().getClientType().getName()).isEqualTo("Individual");
        assertThat(captor.getValue().getClientType().getOrganizationId()).isEqualTo(ORGANIZATION_ID);
        assertThat(response.clientCode()).isEqualTo("CL-0042");
        assertThat(response.addressLine1()).isEqualTo("12 Main Road");
        assertThat(response.propertyCount()).isZero();
    }

    @Test
    void createClientReusesAnExistingClientType() {
        ClientType existing = new ClientType();
        existing.setName("Company");
        when(clientRepository.existsByOrganizationIdAndPanNumber(ORGANIZATION_ID, "ABCDE1234F")).thenReturn(false);
        when(codeSequenceService.nextCode(ORGANIZATION_ID, "CLIENT", "CL")).thenReturn("CL-0001");
        when(clientTypeRepository.findByOrganizationIdAndNameIgnoreCase(ORGANIZATION_ID, "company")).thenReturn(Optional.of(existing));
        when(clientRepository.save(any(Client.class))).thenAnswer(call -> call.getArgument(0));

        ClientResponse response = service.createClient(requestWithType("company"));

        assertThat(response.clientType()).isEqualTo("Company");
        verify(clientTypeRepository, never()).save(any());
    }

    @Test
    void createClientWithoutTypeLeavesItEmpty() {
        when(clientRepository.existsByOrganizationIdAndPanNumber(ORGANIZATION_ID, "ABCDE1234F")).thenReturn(false);
        when(codeSequenceService.nextCode(ORGANIZATION_ID, "CLIENT", "CL")).thenReturn("CL-0001");
        when(clientRepository.save(any(Client.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(service.createClient(requestWithType("  ")).clientType()).isNull();
    }

    @Test
    void duplicatePanInTheSameOrganizationIsRejected() {
        when(clientRepository.existsByOrganizationIdAndPanNumber(ORGANIZATION_ID, "ABCDE1234F")).thenReturn(true);

        assertThatThrownBy(() -> service.createClient(requestWithType("Individual")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("PAN");
        verify(clientRepository, never()).save(any());
    }


    @Test
    void updateClientChangesDetailsAndAddressButKeepsTheClientCode() {
        Client existing = TestData.client(1L);
        when(clientRepository.findDetailedByIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(Optional.of(existing));
        when(clientRepository.existsByOrganizationIdAndPanNumberAndIdNot(ORGANIZATION_ID, "ABCDE1234F", 1L)).thenReturn(false);
        when(clientTypeRepository.findByOrganizationIdAndNameIgnoreCase(ORGANIZATION_ID, "Company")).thenReturn(Optional.empty());
        when(clientTypeRepository.save(any(ClientType.class))).thenAnswer(call -> call.getArgument(0));
        when(clientRepository.save(any(Client.class))).thenAnswer(call -> call.getArgument(0));
        when(propertyRepository.countByClientIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(2L);
        ClientRequest request = new ClientRequest("Mr. XYZ", "9123456780", "xyz@example.com", "999988887777", "ABCDE1234F",
                "7 New Street", null, "Mumbai", "Maharashtra", "400001", "Company", "updated");

        ClientResponse response = service.updateClient(1L, request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.clientCode()).isEqualTo("CL-0001");
        assertThat(response.ownerName()).isEqualTo("Mr. XYZ");
        assertThat(response.addressLine1()).isEqualTo("7 New Street");
        assertThat(response.city()).isEqualTo("Mumbai");
        assertThat(response.clientType()).isEqualTo("Company");
        assertThat(response.propertyCount()).isEqualTo(2L);
        verify(codeSequenceService, never()).nextCode(any(), any(), any());
    }

    @Test
    void updateClientRejectsAPanNumberUsedByAnotherClient() {
        when(clientRepository.findDetailedByIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(Optional.of(TestData.client(1L)));
        when(clientRepository.existsByOrganizationIdAndPanNumberAndIdNot(ORGANIZATION_ID, "ABCDE1234F", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.updateClient(1L, requestWithType("Individual")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("PAN");
        verify(clientRepository, never()).save(any());
    }

    @Test
    void updateClientOfAnotherOrganizationLooksLikeNotFound() {
        when(clientRepository.findDetailedByIdAndOrganizationId(99L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateClient(99L, requestWithType("Individual")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteClientWithoutPropertiesRemovesIt() {
        Client existing = TestData.client(1L);
        when(clientRepository.findDetailedByIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(Optional.of(existing));
        when(propertyRepository.countByClientIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(0L);

        service.deleteClient(1L);

        verify(clientRepository).delete(existing);
    }

    @Test
    void deleteClientThatStillHasPropertiesIsRefused() {
        when(clientRepository.findDetailedByIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(Optional.of(TestData.client(1L)));
        when(propertyRepository.countByClientIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteClient(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("1 property");
        verify(clientRepository, never()).delete(any(Client.class));
    }

    @Test
    void deleteUnknownClientIsNotFound() {
        when(clientRepository.findDetailedByIdAndOrganizationId(99L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteClient(99L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
