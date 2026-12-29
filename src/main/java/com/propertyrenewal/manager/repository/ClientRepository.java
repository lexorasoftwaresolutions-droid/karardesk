package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Long> {

    /** Pass an empty string to list every client of the organization. */
    @Query("""
            select c from Client c
            left join fetch c.address
            left join fetch c.clientType
            where (:organizationId is null or c.organizationId = :organizationId)
              and (:searchText = ''
                   or lower(c.ownerName) like lower(concat('%', :searchText, '%'))
                   or lower(c.clientCode) like lower(concat('%', :searchText, '%'))
                   or c.mobileWhatsapp like concat('%', :searchText, '%'))
            order by c.ownerName
            """)
    List<Client> searchClients(@Param("organizationId") Long organizationId, @Param("searchText") String searchText);

    @Query("""
            select c from Client c
            left join fetch c.address
            left join fetch c.clientType
            where c.id = :clientId and (:organizationId is null or c.organizationId = :organizationId)
            """)
    Optional<Client> findDetailedByIdAndOrganizationId(@Param("clientId") Long clientId,
                                                      @Param("organizationId") Long organizationId);

    long countByOrganizationId(Long organizationId);

    @Query("select count(c) from Client c where (:organizationId is null or c.organizationId = :organizationId)")
    long countForOrganization(@Param("organizationId") Long organizationId);

    boolean existsByOrganizationIdAndPanNumber(Long organizationId, String panNumber);

    boolean existsByOrganizationIdAndPanNumberAndIdNot(Long organizationId, String panNumber, Long id);
}
