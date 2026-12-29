package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.Agreement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AgreementRepository extends JpaRepository<Agreement, Long> {

    @Query("""
            select a from Agreement a join fetch a.property p join fetch p.client
            where (:organizationId is null or a.organizationId = :organizationId) and p.id = :propertyId
            order by a.startDate desc
            """)
    List<Agreement> findHistoryOfProperty(@Param("organizationId") Long organizationId,
                                          @Param("propertyId") Long propertyId);

    @Query("""
            select a from Agreement a join fetch a.property p join fetch p.client
            where a.id = :agreementId and (:organizationId is null or a.organizationId = :organizationId)
            """)
    Optional<Agreement> findDetailedByIdAndOrganizationId(@Param("agreementId") Long agreementId,
                                                          @Param("organizationId") Long organizationId);

    long countByOrganizationId(Long organizationId);

    @Query("select count(a) from Agreement a where (:organizationId is null or a.organizationId = :organizationId)")
    long countForOrganization(@Param("organizationId") Long organizationId);

    boolean existsByOrganizationIdAndPropertyId(Long organizationId, Long propertyId);

    /**
     * Agreements that have not ended yet (still running, including those about to expire).
     */
    @Query("select count(a) from Agreement a where a.endDate >= :today "
            + "and (:organizationId is null or a.organizationId = :organizationId)")
    long countActiveForOrganization(@Param("organizationId") Long organizationId, @Param("today") LocalDate today);

    /**
     * Agreements ending in the window that nobody has renewed.
     */
    @Query("""
            select count(a) from Agreement a
            where (:organizationId is null or a.organizationId = :organizationId) and a.endDate between :fromDate and :toDate
              and not exists (select r.id from Agreement r where r.renewedFromAgreementId = a.id)
            """)
    long countUnrenewedEndingBetween(@Param("organizationId") Long organizationId,
                                     @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    /**
     * Agreements that ended before today and were never renewed.
     */
    @Query("""
            select count(a) from Agreement a
            where (:organizationId is null or a.organizationId = :organizationId) and a.endDate < :today
              and not exists (select r.id from Agreement r where r.renewedFromAgreementId = a.id)
            """)
    long countUnrenewedEndedBefore(@Param("organizationId") Long organizationId, @Param("today") LocalDate today);

    boolean existsByOrganizationIdAndRenewedFromAgreementId(Long organizationId, Long renewedFromAgreementId);

    /**
     * Agreements ending in the window that nobody has renewed yet; used to decide who gets a reminder.
     */
    @Query("""
            select a from Agreement a join fetch a.property p join fetch p.client
            where (:organizationId is null or a.organizationId = :organizationId)
              and a.endDate between :fromDate and :toDate
              and not exists (select r.id from Agreement r where r.renewedFromAgreementId = a.id)
            """)
    List<Agreement> findUnrenewedEndingBetween(@Param("organizationId") Long organizationId,
                                               @Param("fromDate") LocalDate fromDate,
                                               @Param("toDate") LocalDate toDate);

    @Query("""
            select a from Agreement a join fetch a.property p join fetch p.client
            where (:organizationId is null or a.organizationId = :organizationId)
              and a.endDate < :today
              and not exists (select r.id from Agreement r where r.renewedFromAgreementId = a.id)
            order by a.endDate desc
            """)
    List<Agreement> findUnrenewedEndedBefore(@Param("organizationId") Long organizationId,
                                             @Param("today") LocalDate today);

    /**
     *
     * @param propertyId
     */
    void deleteByPropertyId(Long propertyId);
}
