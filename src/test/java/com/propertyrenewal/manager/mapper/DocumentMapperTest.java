package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.TestData;
import com.propertyrenewal.manager.dto.response.DocumentStatusResponse;
import com.propertyrenewal.manager.entity.Document;
import com.propertyrenewal.manager.enums.DocumentType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentMapperTest {

    private final DocumentMapper mapper = Mappers.getMapper(DocumentMapper.class);

    @Test
    void uploadedDocumentIsReportedAsSubmittedWithTheLatestUploader() {
        Document document = TestData.clientDocument(9L, TestData.client(1L), DocumentType.OWNER_PAN);

        DocumentStatusResponse response = mapper.toStatusResponse(document);

        assertThat(response.submitted()).isTrue();
        assertThat(response.documentId()).isEqualTo(9L);
        assertThat(response.documentType()).isEqualTo(DocumentType.OWNER_PAN);
        assertThat(response.label()).isEqualTo("Owner PAN");
        assertThat(response.fileName()).isEqualTo("owner_pan.pdf");
        assertThat(response.sizeBytes()).isEqualTo(1234L);
        assertThat(response.uploadedBy()).isEqualTo("editor");
        assertThat(response.uploadedAt()).isEqualTo(TestData.AUDIT_TIME);
    }

    @Test
    void missingDocumentIsReportedAsPending() {
        DocumentStatusResponse response = DocumentStatusResponse.missing(DocumentType.INDEX_II);

        assertThat(response.submitted()).isFalse();
        assertThat(response.label()).isEqualTo("Index II");
        assertThat(response.documentId()).isNull();
        assertThat(response.fileName()).isNull();
    }
}
