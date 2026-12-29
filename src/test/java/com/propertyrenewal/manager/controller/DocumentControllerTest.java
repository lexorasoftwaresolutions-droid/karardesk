package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.DocumentUploadRequest;
import com.propertyrenewal.manager.dto.response.ClientDocumentChecklistResponse;
import com.propertyrenewal.manager.dto.response.DocumentContentResponse;
import com.propertyrenewal.manager.dto.response.DocumentStatusResponse;
import com.propertyrenewal.manager.dto.response.PropertyDocumentChecklistResponse;
import com.propertyrenewal.manager.enums.DocumentType;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.exception.ResourceNotFoundException;
import com.propertyrenewal.manager.service.DocumentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DocumentControllerTest {

    private static final byte[] PDF_BYTES = "%PDF-1.7 sample".getBytes(StandardCharsets.US_ASCII);

    @Mock
    private DocumentService documentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvcFor(new DocumentController(documentService));
    }

    private DocumentStatusResponse submitted(DocumentType type) {
        return new DocumentStatusResponse(type, type.getLabel(), true, 11L, "file.pdf", 15L, "editor",
                Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void clientUploadReturnsTheNewStatus() throws Exception {
        when(documentService.uploadClientDocument(eq(1L), eq(DocumentType.OWNER_AADHAAR), any(DocumentUploadRequest.class)))
                .thenReturn(submitted(DocumentType.OWNER_AADHAAR));
        MockMultipartFile file = new MockMultipartFile("file", "aadhaar.pdf", "application/pdf", PDF_BYTES);

        mockMvc.perform(multipart(HttpMethod.PUT, "/clients/1/documents/OWNER_AADHAAR").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.submitted").value(true))
                .andExpect(jsonPath("$.data.label").value("Owner Aadhaar"))
                .andExpect(jsonPath("$.message").value("Document uploaded successfully"));

        ArgumentCaptor<DocumentUploadRequest> captor = ArgumentCaptor.forClass(DocumentUploadRequest.class);
        verify(documentService).uploadClientDocument(eq(1L), eq(DocumentType.OWNER_AADHAAR), captor.capture());
        assertThat(captor.getValue().fileName()).isEqualTo("aadhaar.pdf");
        assertThat(captor.getValue().content()).isEqualTo(PDF_BYTES);
    }

    @Test
    void propertyUploadReturnsTheNewStatus() throws Exception {
        when(documentService.uploadPropertyDocument(eq(5L), eq(DocumentType.INDEX_II), any(DocumentUploadRequest.class)))
                .thenReturn(submitted(DocumentType.INDEX_II));
        MockMultipartFile file = new MockMultipartFile("file", "index2.pdf", "application/pdf", PDF_BYTES);

        mockMvc.perform(multipart(HttpMethod.PUT, "/properties/5/documents/INDEX_II").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("Index II"));
    }

    @Test
    void uploadWithoutAFilePartReturns400() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PUT, "/clients/1/documents/OWNER_PAN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Choose a PDF file to upload"));
    }

    @Test
    void unknownDocumentTypeReturns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "x.pdf", "application/pdf", PDF_BYTES);

        mockMvc.perform(multipart(HttpMethod.PUT, "/clients/1/documents/PASSPORT").file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectedUploadShowsTheReason() throws Exception {
        when(documentService.uploadClientDocument(eq(1L), eq(DocumentType.OWNER_PAN), any(DocumentUploadRequest.class)))
                .thenThrow(new BusinessRuleException("Only PDF files are allowed"));
        MockMultipartFile file = new MockMultipartFile("file", "x.png", "image/png", PDF_BYTES);

        mockMvc.perform(multipart(HttpMethod.PUT, "/clients/1/documents/OWNER_PAN").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only PDF files are allowed"));
    }

    @Test
    void downloadStreamsThePdfInlineAndIsNeverCached() throws Exception {
        when(documentService.downloadClientDocument(1L, DocumentType.OWNER_PAN, null))
                .thenReturn(new DocumentContentResponse("pan card.pdf", "application/pdf", PDF_BYTES));

        mockMvc.perform(get("/clients/1/documents/OWNER_PAN/file"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(content().bytes(PDF_BYTES))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("inline")))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
    }

    @Test
    void downloadOfAMissingDocumentReturns404() throws Exception {
        when(documentService.downloadPropertyDocument(5L, DocumentType.INDEX_II, null))
                .thenThrow(new ResourceNotFoundException("Document has not been uploaded"));

        mockMvc.perform(get("/properties/5/documents/INDEX_II/file")).andExpect(status().isNotFound());
    }

    @Test
    void deleteConfirmsRemoval() throws Exception {
        mockMvc.perform(delete("/clients/1/documents/OWNER_PAN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Document removed"));
        verify(documentService).deleteClientDocument(1L, DocumentType.OWNER_PAN);

        mockMvc.perform(delete("/properties/5/documents/INDEX_II")).andExpect(status().isOk());
        verify(documentService).deletePropertyDocument(5L, DocumentType.INDEX_II);
    }

    @Test
    void clientChecklistShowsSubmittedAndPendingLines() throws Exception {
        when(documentService.getClientChecklist(1L, null)).thenReturn(new ClientDocumentChecklistResponse(1L, "CL-0001", "Mr. ABC",
                List.of(submitted(DocumentType.OWNER_AADHAAR), DocumentStatusResponse.missing(DocumentType.OWNER_PAN)),
                List.of(new PropertyDocumentChecklistResponse(5L, "Plaza S-1", List.of(DocumentStatusResponse.missing(DocumentType.INDEX_II)))),
                2));

        mockMvc.perform(get("/clients/1/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.clientDocuments[0].submitted").value(true))
                .andExpect(jsonPath("$.data.clientDocuments[1].submitted").value(false))
                .andExpect(jsonPath("$.data.properties[0].propertyLabel").value("Plaza S-1"))
                .andExpect(jsonPath("$.data.pendingCount").value(2));
    }

    @Test
    void propertyChecklistListsIndexII() throws Exception {
        when(documentService.getPropertyChecklist(5L, null)).thenReturn(List.of(DocumentStatusResponse.missing(DocumentType.INDEX_II)));

        mockMvc.perform(get("/properties/5/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].label").value("Index II"));
    }

    @Test
    void overviewPassesSearchTextAndPendingFilter() throws Exception {
        when(documentService.getChecklists("abc", true, null)).thenReturn(List.of());

        mockMvc.perform(get("/documents/checklist").param("q", "abc").param("pendingOnly", "true"))
                .andExpect(status().isOk());
        verify(documentService).getChecklists("abc", true, null);
    }

    @Test
    void overviewDefaultsToEveryoneWithoutFilter() throws Exception {
        when(documentService.getChecklists("", false, null)).thenReturn(List.of());

        mockMvc.perform(get("/documents/checklist")).andExpect(status().isOk());
    }
}
