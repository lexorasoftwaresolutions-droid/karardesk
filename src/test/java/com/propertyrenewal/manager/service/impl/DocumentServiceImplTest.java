package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.request.DocumentUploadRequest;
import com.propertyrenewal.manager.dto.response.ClientDocumentChecklistResponse;
import com.propertyrenewal.manager.dto.response.DocumentContentResponse;
import com.propertyrenewal.manager.dto.response.DocumentStatusResponse;
import com.propertyrenewal.manager.entity.Client;
import com.propertyrenewal.manager.entity.Document;
import com.propertyrenewal.manager.entity.DocumentFile;
import com.propertyrenewal.manager.entity.Property;
import com.propertyrenewal.manager.enums.DocumentType;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.exception.ResourceNotFoundException;
import com.propertyrenewal.manager.mapper.DocumentMapper;
import com.propertyrenewal.manager.repository.ClientRepository;
import com.propertyrenewal.manager.repository.DocumentFileRepository;
import com.propertyrenewal.manager.repository.DocumentRepository;
import com.propertyrenewal.manager.repository.PropertyRepository;
import com.propertyrenewal.manager.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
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
class DocumentServiceImplTest {

    private static final Long ORGANIZATION_ID = TestData.ORGANIZATION_ID;
    private static final byte[] PDF_BYTES = "%PDF-1.7 sample".getBytes(StandardCharsets.US_ASCII);

    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private DocumentFileRepository documentFileRepository;
    @Mock
    private ClientRepository clientRepository;
    @Mock
    private PropertyRepository propertyRepository;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private DocumentServiceImpl service;
    private Client client;
    private Property property;

    @BeforeEach
    void setUp() {
        service = new DocumentServiceImpl(documentRepository, documentFileRepository, clientRepository,
                propertyRepository, Mappers.getMapper(DocumentMapper.class), currentUserProvider);
        lenient().when(currentUserProvider.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(TestData.adminUser());
        lenient().doCallRealMethod().when(currentUserProvider).getOrganizationIdForRead(any());
        client = TestData.client(1L);
        property = TestData.property(5L, client);
    }

    private DocumentUploadRequest pdf(String fileName) {
        return new DocumentUploadRequest(fileName, "application/pdf", PDF_BYTES);
    }

    private void clientExists() {
        when(clientRepository.findDetailedByIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(Optional.of(client));
    }

    private void propertyExists() {
        when(propertyRepository.findDetailedByIdAndOrganizationId(5L, ORGANIZATION_ID)).thenReturn(Optional.of(property));
    }

    // ---------- upload ----------

    @Test
    void uploadingAClientDocumentStoresMetadataAndBytes() {
        clientExists();
        when(documentRepository.findByOrganizationIdAndClientIdAndDocumentType(ORGANIZATION_ID, 1L, DocumentType.OWNER_AADHAAR))
                .thenReturn(Optional.empty());
        when(documentRepository.save(any(Document.class))).thenAnswer(call -> {
            Document saved = call.getArgument(0);
            saved.setId(11L);
            return saved;
        });

        DocumentStatusResponse response = service.uploadClientDocument(1L, DocumentType.OWNER_AADHAAR, pdf("C:\\scans\\aadhaar.PDF"));

        ArgumentCaptor<Document> documentCaptor = ArgumentCaptor.forClass(Document.class);
        verify(documentRepository).save(documentCaptor.capture());
        Document stored = documentCaptor.getValue();
        assertThat(stored.getOrganizationId()).isEqualTo(ORGANIZATION_ID);
        assertThat(stored.getClient()).isSameAs(client);
        assertThat(stored.getProperty()).isNull();
        assertThat(stored.getFileName()).isEqualTo("aadhaar.PDF");
        assertThat(stored.getContentType()).isEqualTo("application/pdf");
        assertThat(stored.getSizeBytes()).isEqualTo(PDF_BYTES.length);

        ArgumentCaptor<DocumentFile> fileCaptor = ArgumentCaptor.forClass(DocumentFile.class);
        verify(documentFileRepository).save(fileCaptor.capture());
        assertThat(fileCaptor.getValue().getDocumentId()).isEqualTo(11L);
        assertThat(fileCaptor.getValue().getContent()).isEqualTo(PDF_BYTES);
        assertThat(response.submitted()).isTrue();
        assertThat(response.label()).isEqualTo("Owner Aadhaar");
    }

    @Test
    void uploadingAgainReplacesTheExistingDocumentInsteadOfAddingAnother() {
        clientExists();
        Document existing = TestData.clientDocument(11L, client, DocumentType.OWNER_PAN);
        when(documentRepository.findByOrganizationIdAndClientIdAndDocumentType(ORGANIZATION_ID, 1L, DocumentType.OWNER_PAN))
                .thenReturn(Optional.of(existing));
        when(documentRepository.save(any(Document.class))).thenAnswer(call -> call.getArgument(0));

        service.uploadClientDocument(1L, DocumentType.OWNER_PAN, pdf("new-pan.pdf"));

        verify(documentRepository).save(existing);
        assertThat(existing.getFileName()).isEqualTo("new-pan.pdf");
    }

    @Test
    void uploadingAPropertyDocumentAttachesItToTheProperty() {
        propertyExists();
        when(documentRepository.findByOrganizationIdAndPropertyIdAndDocumentType(ORGANIZATION_ID, 5L, DocumentType.INDEX_II))
                .thenReturn(Optional.empty());
        when(documentRepository.save(any(Document.class))).thenAnswer(call -> call.getArgument(0));

        service.uploadPropertyDocument(5L, DocumentType.INDEX_II, pdf("index2.pdf"));

        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
        verify(documentRepository).save(captor.capture());
        assertThat(captor.getValue().getProperty()).isSameAs(property);
        assertThat(captor.getValue().getClient()).isNull();
    }

    @Test
    void aDocumentTypeThatBelongsToTheOtherOwnerIsRejected() {
        assertThatThrownBy(() -> service.uploadClientDocument(1L, DocumentType.INDEX_II, pdf("x.pdf")))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("Index II");
        assertThatThrownBy(() -> service.uploadPropertyDocument(5L, DocumentType.OWNER_PAN, pdf("x.pdf")))
                .isInstanceOf(BusinessRuleException.class);
        verify(documentRepository, never()).save(any());
    }

    @Test
    void onlyRealPdfFilesAreAccepted() {
        clientExists();
        DocumentUploadRequest notAPdfByName = new DocumentUploadRequest("scan.png", "image/png", PDF_BYTES);
        DocumentUploadRequest notAPdfByContent = new DocumentUploadRequest("scan.pdf", "application/pdf",
                "<html>not a pdf</html>".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.uploadClientDocument(1L, DocumentType.OWNER_PAN, notAPdfByName))
                .isInstanceOf(BusinessRuleException.class).hasMessage("Only PDF files are allowed");
        assertThatThrownBy(() -> service.uploadClientDocument(1L, DocumentType.OWNER_PAN, notAPdfByContent))
                .isInstanceOf(BusinessRuleException.class).hasMessage("Only PDF files are allowed");
        verify(documentRepository, never()).save(any());
    }

    @Test
    void emptyAndOversizedFilesAreRejected() {
        clientExists();
        byte[] tooBig = new byte[(int) DocumentServiceImpl.MAX_FILE_SIZE_BYTES + 1];
        System.arraycopy(PDF_BYTES, 0, tooBig, 0, PDF_BYTES.length);

        assertThatThrownBy(() -> service.uploadClientDocument(1L, DocumentType.OWNER_PAN,
                new DocumentUploadRequest("a.pdf", "application/pdf", new byte[0])))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("Choose a PDF");
        assertThatThrownBy(() -> service.uploadClientDocument(1L, DocumentType.OWNER_PAN,
                new DocumentUploadRequest("a.pdf", "application/pdf", tooBig)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("5 MB");
    }

    @Test
    void uploadForAnotherOrganizationsClientIsNotFound() {
        when(clientRepository.findDetailedByIdAndOrganizationId(1L, ORGANIZATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.uploadClientDocument(1L, DocumentType.OWNER_PAN, pdf("a.pdf")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void fileNamesLoseFoldersAndAreShortened() {
        assertThat(DocumentServiceImpl.cleanFileName("/tmp/x/aadhaar.pdf")).isEqualTo("aadhaar.pdf");
        assertThat(DocumentServiceImpl.cleanFileName(null)).isEqualTo("document.pdf");
        assertThat(DocumentServiceImpl.cleanFileName("  ")).isEqualTo("document.pdf");
        assertThat(DocumentServiceImpl.cleanFileName("a".repeat(300) + ".pdf")).hasSize(200).endsWith(".pdf");
    }

    // ---------- download / delete ----------

    @Test
    void downloadReturnsTheStoredBytes() {
        clientExists();
        Document existing = TestData.clientDocument(11L, client, DocumentType.OWNER_AADHAAR);
        when(documentRepository.findClientDocumentForRead(ORGANIZATION_ID, 1L, DocumentType.OWNER_AADHAAR))
                .thenReturn(Optional.of(existing));
        when(documentFileRepository.findById(11L)).thenReturn(Optional.of(new DocumentFile(11L, PDF_BYTES)));

        DocumentContentResponse content = service.downloadClientDocument(1L, DocumentType.OWNER_AADHAAR, null);

        assertThat(content.content()).isEqualTo(PDF_BYTES);
        assertThat(content.fileName()).isEqualTo("owner_aadhaar.pdf");
        assertThat(content.contentType()).isEqualTo("application/pdf");
    }

    @Test
    void downloadingADocumentThatWasNeverUploadedIsNotFound() {
        propertyExists();
        when(documentRepository.findPropertyDocumentForRead(ORGANIZATION_ID, 5L, DocumentType.INDEX_II))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.downloadPropertyDocument(5L, DocumentType.INDEX_II, null))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("not been uploaded");
    }

    @Test
    void deleteRemovesTheFileAndItsMetadata() {
        propertyExists();
        Document existing = TestData.propertyDocument(12L, property, DocumentType.INDEX_II);
        when(documentRepository.findByOrganizationIdAndPropertyIdAndDocumentType(ORGANIZATION_ID, 5L, DocumentType.INDEX_II))
                .thenReturn(Optional.of(existing));

        service.deletePropertyDocument(5L, DocumentType.INDEX_II);

        verify(documentFileRepository).deleteById(12L);
        verify(documentRepository).delete(existing);
    }

    @Test
    void deleteClientDocumentThatDoesNotExistIsNotFound() {
        clientExists();
        when(documentRepository.findByOrganizationIdAndClientIdAndDocumentType(ORGANIZATION_ID, 1L, DocumentType.OWNER_PAN))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteClientDocument(1L, DocumentType.OWNER_PAN))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- checklists ----------

    @Test
    void propertyChecklistShowsIndexIIAsPendingUntilUploaded() {
        propertyExists();
        when(documentRepository.findPropertyDocumentsForRead(ORGANIZATION_ID, 5L)).thenReturn(List.of());

        List<DocumentStatusResponse> checklist = service.getPropertyChecklist(5L, null);

        assertThat(checklist).hasSize(1);
        assertThat(checklist.get(0).documentType()).isEqualTo(DocumentType.INDEX_II);
        assertThat(checklist.get(0).submitted()).isFalse();
    }

    @Test
    void clientChecklistListsClientDocumentsThenEachPropertyWithPendingCount() {
        clientExists();
        Property secondProperty = TestData.property(6L, client);
        secondProperty.setBuildingName(null);
        secondProperty.setUnitNumber(null);
        when(documentRepository.findClientDocumentsForRead(ORGANIZATION_ID, 1L))
                .thenReturn(List.of(TestData.clientDocument(1L, client, DocumentType.OWNER_AADHAAR)));
        when(propertyRepository.searchPropertiesOfClient(ORGANIZATION_ID, 1L, "")).thenReturn(List.of(property, secondProperty));
        when(documentRepository.findPropertyDocumentsForRead(ORGANIZATION_ID, 5L))
                .thenReturn(List.of(TestData.propertyDocument(2L, property, DocumentType.INDEX_II)));
        when(documentRepository.findPropertyDocumentsForRead(ORGANIZATION_ID, 6L)).thenReturn(List.of());

        ClientDocumentChecklistResponse checklist = service.getClientChecklist(1L, null);

        assertThat(checklist.ownerName()).isEqualTo("Mr. ABC");
        assertThat(checklist.clientDocuments()).extracting(DocumentStatusResponse::submitted).containsExactly(true, false);
        assertThat(checklist.properties()).hasSize(2);
        assertThat(checklist.properties().get(0).propertyLabel()).isEqualTo("Sunrise Heights B-12");
        assertThat(checklist.properties().get(0).documents().get(0).submitted()).isTrue();
        assertThat(checklist.properties().get(1).propertyLabel()).isEqualTo("Flat");
        assertThat(checklist.properties().get(1).documents().get(0).submitted()).isFalse();
        assertThat(checklist.pendingCount()).isEqualTo(2);
    }

    @Test
    void overviewChecklistCanBeLimitedToClientsWithPendingDocuments() {
        Client complete = TestData.client(1L);
        Client incomplete = TestData.client(2L);
        Property completeProperty = TestData.property(5L, complete);
        when(clientRepository.searchClients(ORGANIZATION_ID, "")).thenReturn(List.of(complete, incomplete));
        when(propertyRepository.searchProperties(ORGANIZATION_ID, "")).thenReturn(List.of(completeProperty));
        when(documentRepository.findAllForOrganizationRead(ORGANIZATION_ID)).thenReturn(List.of(
                TestData.clientDocument(1L, complete, DocumentType.OWNER_AADHAAR),
                TestData.clientDocument(2L, complete, DocumentType.OWNER_PAN),
                TestData.propertyDocument(3L, completeProperty, DocumentType.INDEX_II)));

        List<ClientDocumentChecklistResponse> everyone = service.getChecklists(null, false, null);
        List<ClientDocumentChecklistResponse> pendingOnly = service.getChecklists("  ", true, null);

        assertThat(everyone).extracting(ClientDocumentChecklistResponse::pendingCount).containsExactly(0, 2);
        assertThat(pendingOnly).extracting(ClientDocumentChecklistResponse::clientId).containsExactly(2L);
    }
}
