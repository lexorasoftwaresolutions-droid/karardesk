package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.Document;
import com.propertyrenewal.manager.enums.DocumentType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    Optional<Document> findByOrganizationIdAndClientIdAndDocumentType(Long organizationId, Long clientId, DocumentType type);

    Optional<Document> findByOrganizationIdAndPropertyIdAndDocumentType(Long organizationId, Long propertyId, DocumentType type);

    List<Document> findByOrganizationIdAndClientId(Long organizationId, Long clientId);

    List<Document> findByOrganizationIdAndPropertyId(Long organizationId, Long propertyId);

    /** Metadata only (file bytes are in another table). */
    List<Document> findByOrganizationId(Long organizationId);

    long countByOrganizationId(Long organizationId);

    @Query("select d from Document d where (:organizationId is null or d.organizationId = :organizationId)")
    List<Document> findAllForOrganizationRead(@Param("organizationId") Long organizationId);

    @Query("select count(d) from Document d where (:organizationId is null or d.organizationId = :organizationId)")
    long countForOrganization(@Param("organizationId") Long organizationId);

    @Query("select d from Document d where d.client.id = :clientId "
            + "and d.documentType = :type and (:organizationId is null or d.organizationId = :organizationId)")
    Optional<Document> findClientDocumentForRead(@Param("organizationId") Long organizationId,
                                                 @Param("clientId") Long clientId,
                                                 @Param("type") DocumentType type);

    @Query("select d from Document d where d.property.id = :propertyId "
            + "and d.documentType = :type and (:organizationId is null or d.organizationId = :organizationId)")
    Optional<Document> findPropertyDocumentForRead(@Param("organizationId") Long organizationId,
                                                    @Param("propertyId") Long propertyId,
                                                    @Param("type") DocumentType type);

    @Query("select d from Document d where d.client.id = :clientId "
            + "and (:organizationId is null or d.organizationId = :organizationId)")
    List<Document> findClientDocumentsForRead(@Param("organizationId") Long organizationId, @Param("clientId") Long clientId);

    @Query("select d from Document d where d.property.id = :propertyId "
            + "and (:organizationId is null or d.organizationId = :organizationId)")
    List<Document> findPropertyDocumentsForRead(@Param("organizationId") Long organizationId, @Param("propertyId") Long propertyId);
}
