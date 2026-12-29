package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.dto.request.DocumentUploadRequest;
import com.propertyrenewal.manager.dto.response.ClientDocumentChecklistResponse;
import com.propertyrenewal.manager.dto.response.DocumentContentResponse;
import com.propertyrenewal.manager.dto.response.DocumentStatusResponse;
import com.propertyrenewal.manager.dto.response.PropertyDocumentChecklistResponse;
import com.propertyrenewal.manager.entity.Client;
import com.propertyrenewal.manager.entity.Document;
import com.propertyrenewal.manager.entity.DocumentFile;
import com.propertyrenewal.manager.entity.Property;
import com.propertyrenewal.manager.enums.DocumentOwner;
import com.propertyrenewal.manager.enums.DocumentType;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.exception.ResourceNotFoundException;
import com.propertyrenewal.manager.mapper.DocumentMapper;
import com.propertyrenewal.manager.repository.ClientRepository;
import com.propertyrenewal.manager.repository.DocumentFileRepository;
import com.propertyrenewal.manager.repository.DocumentRepository;
import com.propertyrenewal.manager.repository.PropertyRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import com.propertyrenewal.manager.service.DocumentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

@Service
public class DocumentServiceImpl implements DocumentService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final int MAX_FILE_NAME_LENGTH = 200;

    private final DocumentRepository documentRepository;
    private final DocumentFileRepository documentFileRepository;
    private final ClientRepository clientRepository;
    private final PropertyRepository propertyRepository;
    private final DocumentMapper documentMapper;
    private final CurrentUserProvider currentUserProvider;

    public DocumentServiceImpl(DocumentRepository documentRepository, DocumentFileRepository documentFileRepository,
                               ClientRepository clientRepository, PropertyRepository propertyRepository,
                               DocumentMapper documentMapper, CurrentUserProvider currentUserProvider) {
        this.documentRepository = documentRepository;
        this.documentFileRepository = documentFileRepository;
        this.clientRepository = clientRepository;
        this.propertyRepository = propertyRepository;
        this.documentMapper = documentMapper;
        this.currentUserProvider = currentUserProvider;
    }

    // ---------- client documents ----------

    @Override
    @Transactional
    public DocumentStatusResponse uploadClientDocument(Long clientId, DocumentType documentType, DocumentUploadRequest upload) {
        Long organizationId = currentUserProvider.getOrganizationId();
        requireOwner(documentType, DocumentOwner.CLIENT);
        Client client = findClient(clientId, organizationId);
        validateUpload(upload);
        Optional<Document> existing = documentRepository
                .findByOrganizationIdAndClientIdAndDocumentType(organizationId, clientId, documentType);
        return store(organizationId, existing, documentType, upload, document -> document.setClient(client));
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentContentResponse downloadClientDocument(Long clientId, DocumentType documentType, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        requireOwner(documentType, DocumentOwner.CLIENT);
        findClientForRead(clientId, organizationId);
        return readContent(documentRepository.findClientDocumentForRead(organizationId, clientId, documentType));
    }

    @Override
    @Transactional
    public void deleteClientDocument(Long clientId, DocumentType documentType) {
        Long organizationId = currentUserProvider.getOrganizationId();
        requireOwner(documentType, DocumentOwner.CLIENT);
        findClient(clientId, organizationId);
        remove(documentRepository.findByOrganizationIdAndClientIdAndDocumentType(organizationId, clientId, documentType));
    }

    // ---------- property documents ----------

    @Override
    @Transactional
    public DocumentStatusResponse uploadPropertyDocument(Long propertyId, DocumentType documentType, DocumentUploadRequest upload) {
        Long organizationId = currentUserProvider.getOrganizationId();
        requireOwner(documentType, DocumentOwner.PROPERTY);
        Property property = findProperty(propertyId, organizationId);
        validateUpload(upload);
        Optional<Document> existing = documentRepository
                .findByOrganizationIdAndPropertyIdAndDocumentType(organizationId, propertyId, documentType);
        return store(organizationId, existing, documentType, upload, document -> document.setProperty(property));
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentContentResponse downloadPropertyDocument(Long propertyId, DocumentType documentType, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        requireOwner(documentType, DocumentOwner.PROPERTY);
        findPropertyForRead(propertyId, organizationId);
        return readContent(documentRepository.findPropertyDocumentForRead(organizationId, propertyId, documentType));
    }

    @Override
    @Transactional
    public void deletePropertyDocument(Long propertyId, DocumentType documentType) {
        Long organizationId = currentUserProvider.getOrganizationId();
        requireOwner(documentType, DocumentOwner.PROPERTY);
        findProperty(propertyId, organizationId);
        remove(documentRepository.findByOrganizationIdAndPropertyIdAndDocumentType(organizationId, propertyId, documentType));
    }

    // ---------- checklists ----------

    @Override
    @Transactional(readOnly = true)
    public List<DocumentStatusResponse> getPropertyChecklist(Long propertyId, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        findPropertyForRead(propertyId, organizationId);
        return buildStatuses(DocumentOwner.PROPERTY, documentRepository.findPropertyDocumentsForRead(organizationId, propertyId));
    }

    @Override
    @Transactional(readOnly = true)
    public ClientDocumentChecklistResponse getClientChecklist(Long clientId, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        Client client = findClientForRead(clientId, organizationId);
        List<Document> clientDocuments = documentRepository.findClientDocumentsForRead(organizationId, clientId);
        List<PropertyDocumentChecklistResponse> propertyChecklists = new ArrayList<>();
        for (Property property : propertyRepository.searchPropertiesOfClient(organizationId, clientId, "")) {
            List<Document> propertyDocuments = documentRepository.findPropertyDocumentsForRead(organizationId, property.getId());
            propertyChecklists.add(new PropertyDocumentChecklistResponse(property.getId(), describeProperty(property),
                    buildStatuses(DocumentOwner.PROPERTY, propertyDocuments)));
        }
        return buildClientChecklist(client, buildStatuses(DocumentOwner.CLIENT, clientDocuments), propertyChecklists);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientDocumentChecklistResponse> getChecklists(String searchText, boolean pendingOnly, Long requestedOrganizationId) {
        Long organizationId = currentUserProvider.getOrganizationIdForRead(requestedOrganizationId);
        String cleanedText = searchText == null ? "" : searchText.trim();

        Map<Long, List<Document>> documentsByClient = new HashMap<>();
        Map<Long, List<Document>> documentsByProperty = new HashMap<>();
        for (Document document : documentRepository.findAllForOrganizationRead(organizationId)) {
            if (document.getClient() != null) {
                documentsByClient.computeIfAbsent(document.getClient().getId(), id -> new ArrayList<>()).add(document);
            } else if (document.getProperty() != null) {
                documentsByProperty.computeIfAbsent(document.getProperty().getId(), id -> new ArrayList<>()).add(document);
            }
        }
        Map<Long, List<Property>> propertiesByClient = new HashMap<>();
        for (Property property : propertyRepository.searchProperties(organizationId, "")) {
            propertiesByClient.computeIfAbsent(property.getClient().getId(), id -> new ArrayList<>()).add(property);
        }

        List<ClientDocumentChecklistResponse> checklists = new ArrayList<>();
        for (Client client : clientRepository.searchClients(organizationId, cleanedText)) {
            List<PropertyDocumentChecklistResponse> propertyChecklists = new ArrayList<>();
            for (Property property : propertiesByClient.getOrDefault(client.getId(), List.of())) {
                propertyChecklists.add(new PropertyDocumentChecklistResponse(property.getId(), describeProperty(property),
                        buildStatuses(DocumentOwner.PROPERTY, documentsByProperty.getOrDefault(property.getId(), List.of()))));
            }
            ClientDocumentChecklistResponse checklist = buildClientChecklist(client,
                    buildStatuses(DocumentOwner.CLIENT, documentsByClient.getOrDefault(client.getId(), List.of())), propertyChecklists);
            if (!pendingOnly || checklist.pendingCount() > 0) {
                checklists.add(checklist);
            }
        }
        return checklists;
    }

    // ---------- helpers ----------

    private ClientDocumentChecklistResponse buildClientChecklist(Client client, List<DocumentStatusResponse> clientStatuses,
                                                                 List<PropertyDocumentChecklistResponse> propertyChecklists) {
        int pendingCount = countPending(clientStatuses);
        for (PropertyDocumentChecklistResponse propertyChecklist : propertyChecklists) {
            pendingCount += countPending(propertyChecklist.documents());
        }
        return new ClientDocumentChecklistResponse(client.getId(), client.getClientCode(), client.getOwnerName(),
                clientStatuses, propertyChecklists, pendingCount);
    }

    private static int countPending(List<DocumentStatusResponse> statuses) {
        return (int) statuses.stream().filter(status -> !status.submitted()).count();
    }

    /** One line for every document type that applies to the owner, in a fixed order, submitted or not. */
    private List<DocumentStatusResponse> buildStatuses(DocumentOwner owner, List<Document> documents) {
        Map<DocumentType, Document> documentByType = new HashMap<>();
        for (Document document : documents) {
            documentByType.put(document.getDocumentType(), document);
        }
        List<DocumentStatusResponse> statuses = new ArrayList<>();
        for (DocumentType type : DocumentType.requiredFor(owner)) {
            Document uploaded = documentByType.get(type);
            statuses.add(uploaded == null ? DocumentStatusResponse.missing(type) : documentMapper.toStatusResponse(uploaded));
        }
        return statuses;
    }

    static String describeProperty(Property property) {
        String buildingAndUnit = String.join(" ",
                property.getBuildingName() == null ? "" : property.getBuildingName(),
                property.getUnitNumber() == null ? "" : property.getUnitNumber()).trim();
        return buildingAndUnit.isEmpty() ? property.getPropertyType().name().charAt(0)
                + property.getPropertyType().name().substring(1).toLowerCase() : buildingAndUnit;
    }

    private DocumentStatusResponse store(Long organizationId, Optional<Document> existing, DocumentType documentType,
                                         DocumentUploadRequest upload, Consumer<Document> assignOwner) {
        Document document = existing.orElseGet(() -> {
            Document created = new Document();
            created.setOrganizationId(organizationId);
            created.setDocumentType(documentType);
            assignOwner.accept(created);
            return created;
        });
        document.setFileName(cleanFileName(upload.fileName()));
        document.setContentType(PDF_CONTENT_TYPE);
        document.setSizeBytes(upload.content().length);
        Document savedDocument = documentRepository.save(document);
        documentFileRepository.save(new DocumentFile(savedDocument.getId(), upload.content()));
        return documentMapper.toStatusResponse(savedDocument);
    }

    private DocumentContentResponse readContent(Optional<Document> foundDocument) {
        Document document = foundDocument.orElseThrow(() -> new ResourceNotFoundException("Document has not been uploaded"));
        DocumentFile file = documentFileRepository.findById(document.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Document has not been uploaded"));
        return new DocumentContentResponse(document.getFileName(), document.getContentType(), file.getContent());
    }

    private void remove(Optional<Document> foundDocument) {
        Document document = foundDocument.orElseThrow(() -> new ResourceNotFoundException("Document has not been uploaded"));
        documentFileRepository.deleteById(document.getId());
        documentRepository.delete(document);
    }

    private void validateUpload(DocumentUploadRequest upload) {
        byte[] content = upload == null ? null : upload.content();
        if (content == null || content.length == 0) {
            throw new BusinessRuleException("Choose a PDF file to upload");
        }
        if (content.length > MAX_FILE_SIZE_BYTES) {
            throw new BusinessRuleException("File is too large. Maximum size is 5 MB.");
        }
        String fileName = upload.fileName() == null ? "" : upload.fileName().toLowerCase();
        if (!fileName.endsWith(".pdf") || !startsWithPdfSignature(content)) {
            throw new BusinessRuleException("Only PDF files are allowed");
        }
    }

    private static boolean startsWithPdfSignature(byte[] content) {
        if (content.length < PDF_SIGNATURE.length) {
            return false;
        }
        for (int index = 0; index < PDF_SIGNATURE.length; index++) {
            if (content[index] != PDF_SIGNATURE[index]) {
                return false;
            }
        }
        return true;
    }

    /** Keeps only the file name (no folders) and a sensible length; the name is shown back to users. */
    static String cleanFileName(String originalName) {
        String name = originalName == null ? "document.pdf" : originalName;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1).trim();
        if (name.isEmpty()) {
            name = "document.pdf";
        }
        return name.length() <= MAX_FILE_NAME_LENGTH ? name : name.substring(name.length() - MAX_FILE_NAME_LENGTH);
    }

    private static void requireOwner(DocumentType documentType, DocumentOwner expectedOwner) {
        if (documentType.getOwner() != expectedOwner) {
            throw new BusinessRuleException(documentType.getLabel() + " is not a "
                    + expectedOwner.name().toLowerCase() + " document");
        }
    }

    private Client findClient(Long clientId, Long organizationId) {
        return clientRepository.findDetailedByIdAndOrganizationId(clientId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found"));
    }

    private Property findProperty(Long propertyId, Long organizationId) {
        return propertyRepository.findDetailedByIdAndOrganizationId(propertyId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found"));
    }

    private Client findClientForRead(Long clientId, Long organizationId) {
        return clientRepository.findDetailedByIdAndOrganizationId(clientId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found"));
    }

    private Property findPropertyForRead(Long propertyId, Long organizationId) {
        return propertyRepository.findDetailedByIdAndOrganizationId(propertyId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found"));
    }
}
