package com.propertyrenewal.manager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The bytes of an uploaded file, stored in the database so the API stays stateless in any cloud. */
@Entity
@Table(name = "document_files")
public class DocumentFile {

    @Id
    @Column(name = "document_id")
    private Long documentId;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false)
    private byte[] content;

    public DocumentFile() {
    }

    public DocumentFile(Long documentId, byte[] content) {
        this.documentId = documentId;
        this.content = content;
    }

    public Long getDocumentId() { return documentId; }
    public void setDocumentId(Long documentId) { this.documentId = documentId; }
    public byte[] getContent() { return content; }
    public void setContent(byte[] content) { this.content = content; }
}
