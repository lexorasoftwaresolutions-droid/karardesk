package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.Reminder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    @Query("select r from Reminder r join fetch r.agreement where (:organizationId is null or r.organizationId = :organizationId) "
            + "order by r.scheduledFor desc, r.id desc")
    List<Reminder> findAllOfOrganization(@Param("organizationId") Long organizationId);

    boolean existsByAgreementIdAndDaysBeforeExpiryAndWhatsappTemplateName(
            Long agreementId, int daysBeforeExpiry, String whatsappTemplateName);
}
