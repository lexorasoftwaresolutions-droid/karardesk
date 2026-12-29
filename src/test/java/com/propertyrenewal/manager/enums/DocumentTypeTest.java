package com.propertyrenewal.manager.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentTypeTest {

    @Test
    void clientsNeedAadhaarAndPanAndPropertiesNeedIndexII() {
        assertThat(DocumentType.requiredFor(DocumentOwner.CLIENT))
                .containsExactly(DocumentType.OWNER_AADHAAR, DocumentType.OWNER_PAN);
        assertThat(DocumentType.requiredFor(DocumentOwner.PROPERTY)).containsExactly(DocumentType.INDEX_II);
    }

    @Test
    void labelsAreReadableAndOwnersAreSet() {
        assertThat(DocumentType.OWNER_AADHAAR.getLabel()).isEqualTo("Owner Aadhaar");
        assertThat(DocumentType.OWNER_PAN.getLabel()).isEqualTo("Owner PAN");
        assertThat(DocumentType.INDEX_II.getLabel()).isEqualTo("Index II");
        assertThat(DocumentType.INDEX_II.getOwner()).isEqualTo(DocumentOwner.PROPERTY);
    }
}
