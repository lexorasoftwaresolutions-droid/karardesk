package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.dto.request.ClientRequest;
import com.propertyrenewal.manager.dto.response.ClientResponse;
import com.propertyrenewal.manager.dto.response.ClientSummaryResponse;
import com.propertyrenewal.manager.entity.Client;
import com.propertyrenewal.manager.entity.ClientAddress;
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
import com.propertyrenewal.manager.service.ClientService;
import com.propertyrenewal.manager.service.CodeSequenceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ClientServiceImpl implements ClientService {

    static final String CLIENT_SEQUENCE = "CLIENT";
    static final String CLIENT_CODE_PREFIX = "CL";

    private final ClientRepository clientRepository;
    private final ClientTypeRepository clientTypeRepository;
    private final PropertyRepository propertyRepository;
    private final CodeSequenceService codeSequenceService;
    private final ClientMapper clientMapper;
    private final CurrentUserProvider currentUserProvider;

    public ClientServiceImpl(ClientRepository clientRepository, ClientTypeRepository clientTypeRepository,
                             PropertyRepository propertyRepository, CodeSequenceService codeSequenceService,
                             ClientMapper clientMapper, CurrentUserProvider currentUserProvider) {
        this.clientRepository = clientRepository;
        this.clientTypeRepository = clientTypeRepository;
        this.propertyRepository = propertyRepository;
        this.codeSequenceService = codeSequenceService;
        this.clientMapper = clientMapper;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientSummaryResponse> searchClients(String searchText, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        String cleanedText = searchText == null ? "" : searchText.trim();

        Map<Long, Long> propertyCountByClient = new HashMap<>();
        for (ClientPropertyCount count : propertyRepository.countPropertiesPerClient(organizationId)) {
            propertyCountByClient.put(count.getClientId(), count.getTotal());
        }

        return clientRepository.searchClients(organizationId, cleanedText).stream()
                .map(client -> ClientSummaryResponse.withPropertyCount(
                        clientMapper.toSummaryResponse(client), propertyCountByClient.getOrDefault(client.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClientResponse getClient(Long clientId, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        Client client = clientRepository.findDetailedByIdAndOrganizationId(clientId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found"));
        long propertyCount = propertyRepository.countByClientIdAndOptionalOrganizationId(clientId, organizationId);
        return ClientResponse.withPropertyCount(clientMapper.toResponse(client), propertyCount);
    }

    @Override
    @Transactional
    public ClientResponse createClient(ClientRequest request) {
        Long organizationId = currentUserProvider.getOrganizationId();
        if (clientRepository.existsByOrganizationIdAndPanNumber(organizationId, request.panNumber())) {
            throw new DuplicateResourceException("A client with this PAN number already exists");
        }

        Client client = clientMapper.toEntity(request);
        client.setOrganizationId(organizationId);
        client.setClientCode(codeSequenceService.nextCode(organizationId, CLIENT_SEQUENCE, CLIENT_CODE_PREFIX));
        client.setClientType(findOrCreateClientType(organizationId, request.clientType()));

        Client savedClient = clientRepository.save(client);
        return ClientResponse.withPropertyCount(clientMapper.toResponse(savedClient), 0L);
    }

    @Override
    @Transactional
    public ClientResponse updateClient(Long clientId, ClientRequest request) {
        Long organizationId = currentUserProvider.getOrganizationId();
        Client client = clientRepository.findDetailedByIdAndOrganizationId(clientId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found"));
        if (clientRepository.existsByOrganizationIdAndPanNumberAndIdNot(organizationId, request.panNumber(), clientId)) {
            throw new DuplicateResourceException("A client with this PAN number already exists");
        }

        clientMapper.updateClientFields(request, client);
        if (client.getAddress() == null) {
            client.setAddress(new ClientAddress());
        }
        clientMapper.updateAddressFields(request, client.getAddress());
        client.setClientType(findOrCreateClientType(organizationId, request.clientType()));

        Client savedClient = clientRepository.save(client);
        long propertyCount = propertyRepository.countByClientIdAndOrganizationId(clientId, organizationId);
        return ClientResponse.withPropertyCount(clientMapper.toResponse(savedClient), propertyCount);
    }

    @Override
    @Transactional
    public void deleteClient(Long clientId) {
        Long organizationId = currentUserProvider.getOrganizationId();
        Client client = clientRepository.findDetailedByIdAndOrganizationId(clientId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found"));
        long propertyCount = propertyRepository.countByClientIdAndOrganizationId(clientId, organizationId);
        if (propertyCount > 0) {
            throw new BusinessRuleException("This client still has " + propertyCount
                    + " propert" + (propertyCount == 1 ? "y" : "ies") + ". Delete the properties first.");
        }
        clientRepository.delete(client);
    }

    private ClientType findOrCreateClientType(Long organizationId, String clientTypeName) {
        if (clientTypeName == null || clientTypeName.isBlank()) {
            return null;
        }
        String cleanedName = clientTypeName.trim();
        return clientTypeRepository.findByOrganizationIdAndNameIgnoreCase(organizationId, cleanedName)
                .orElseGet(() -> {
                    ClientType newType = new ClientType();
                    newType.setOrganizationId(organizationId);
                    newType.setName(cleanedName);
                    return clientTypeRepository.save(newType);
                });
    }
}
