package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.Property;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PropertyRepository extends JpaRepository<Property, Long> {

    /** Pass an empty string to list every property of the organization. */
    @Query("""
            select p from Property p join fetch p.client c
            where (:organizationId is null or p.organizationId = :organizationId)
              and (:searchText = ''
                   or lower(p.buildingName) like lower(concat('%', :searchText, '%'))
                   or lower(p.unitNumber) like lower(concat('%', :searchText, '%'))
                   or lower(p.surveyNumber) like lower(concat('%', :searchText, '%'))
                   or lower(p.location) like lower(concat('%', :searchText, '%'))
                   or lower(p.roadName) like lower(concat('%', :searchText, '%'))
                   or lower(c.ownerName) like lower(concat('%', :searchText, '%')))
            order by c.ownerName, p.buildingName
            """)
    List<Property> searchProperties(@Param("organizationId") Long organizationId,
                                    @Param("searchText") String searchText);

    @Query("""
            select p from Property p join fetch p.client c
            where (:organizationId is null or p.organizationId = :organizationId)
              and c.id = :clientId
              and (:searchText = ''
                   or lower(p.buildingName) like lower(concat('%', :searchText, '%'))
                   or lower(p.unitNumber) like lower(concat('%', :searchText, '%'))
                   or lower(p.surveyNumber) like lower(concat('%', :searchText, '%'))
                   or lower(p.location) like lower(concat('%', :searchText, '%'))
                   or lower(p.roadName) like lower(concat('%', :searchText, '%')))
            order by p.buildingName, p.unitNumber
            """)
    List<Property> searchPropertiesOfClient(@Param("organizationId") Long organizationId,
                                            @Param("clientId") Long clientId,
                                            @Param("searchText") String searchText);

    @Query("select p from Property p join fetch p.client where p.id = :propertyId "
            + "and (:organizationId is null or p.organizationId = :organizationId)")
    Optional<Property> findDetailedByIdAndOrganizationId(@Param("propertyId") Long propertyId,
                                                        @Param("organizationId") Long organizationId);

    long countByOrganizationId(Long organizationId);

    @Query("select count(p) from Property p where (:organizationId is null or p.organizationId = :organizationId)")
    long countForOrganization(@Param("organizationId") Long organizationId);

    @Query("select p.client.id as clientId, count(p) as total from Property p "
            + "where (:organizationId is null or p.organizationId = :organizationId) group by p.client.id")
    List<ClientPropertyCount> countPropertiesPerClient(@Param("organizationId") Long organizationId);

    long countByClientIdAndOrganizationId(Long clientId, Long organizationId);

    @Query("select count(p) from Property p where p.client.id = :clientId "
            + "and (:organizationId is null or p.organizationId = :organizationId)")
    long countByClientIdAndOptionalOrganizationId(@Param("clientId") Long clientId,
                                                  @Param("organizationId") Long organizationId);
}
