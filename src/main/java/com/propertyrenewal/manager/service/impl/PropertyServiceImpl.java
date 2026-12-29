package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.dto.request.PropertyRequest;
import com.propertyrenewal.manager.dto.response.PropertyResponse;
import com.propertyrenewal.manager.entity.Client;
import com.propertyrenewal.manager.entity.Property;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.exception.ResourceNotFoundException;
import com.propertyrenewal.manager.mapper.PropertyMapper;
import com.propertyrenewal.manager.repository.AgreementRepository;
import com.propertyrenewal.manager.repository.ClientRepository;
import com.propertyrenewal.manager.repository.PropertyRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import com.propertyrenewal.manager.service.PropertyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PropertyServiceImpl implements PropertyService {

    private final PropertyRepository propertyRepository;
    private final ClientRepository clientRepository;
    private final AgreementRepository agreementRepository;
    private final PropertyMapper propertyMapper;
    private final CurrentUserProvider currentUserProvider;

    public PropertyServiceImpl(PropertyRepository propertyRepository, ClientRepository clientRepository,
                               AgreementRepository agreementRepository, PropertyMapper propertyMapper, CurrentUserProvider currentUserProvider) {
        this.propertyRepository = propertyRepository;
        this.clientRepository = clientRepository;
        this.agreementRepository = agreementRepository;
        this.propertyMapper = propertyMapper;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PropertyResponse> searchProperties(Long clientId, String searchText, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        String cleanedText = searchText == null ? "" : searchText.trim();
        List<Property> properties = clientId == null
                ? propertyRepository.searchProperties(organizationId, cleanedText)
                : propertyRepository.searchPropertiesOfClient(organizationId, clientId, cleanedText);
        return properties.stream().map(propertyMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PropertyResponse getProperty(Long propertyId, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        Property property = propertyRepository.findDetailedByIdAndOrganizationId(propertyId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found"));
        return propertyMapper.toResponse(property);
    }

    @Override
    @Transactional
    public PropertyResponse createProperty(PropertyRequest request) {
        Long organizationId = currentUserProvider.getOrganizationId();
        Client client = clientRepository.findDetailedByIdAndOrganizationId(request.clientId(), organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found"));

        Property property = propertyMapper.toEntity(request);
        property.setOrganizationId(organizationId);
        property.setClient(client);
        return propertyMapper.toResponse(propertyRepository.save(property));
    }

    @Override
    @Transactional
    public PropertyResponse updateProperty(Long propertyId, PropertyRequest request) {
        Long organizationId = currentUserProvider.getOrganizationId();
        Property property = propertyRepository.findDetailedByIdAndOrganizationId(propertyId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found"));
        if (!property.getClient().getId().equals(request.clientId())) {
            throw new BusinessRuleException("A property cannot be moved to a different client");
        }

        propertyMapper.updateEntity(request, property);
        return propertyMapper.toResponse(propertyRepository.save(property));
    }

    @Override
    @Transactional
    public void deleteProperty(Long propertyId) {
        Long organizationId = currentUserProvider.getOrganizationId();
        Property property = propertyRepository.findDetailedByIdAndOrganizationId(propertyId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found"));
        if (agreementRepository.existsByOrganizationIdAndPropertyId(organizationId, propertyId)) {
            throw new BusinessRuleException("This property has agreements. Agreement history is kept, so it cannot be deleted.");
        }
        propertyRepository.delete(property);
    }
}
