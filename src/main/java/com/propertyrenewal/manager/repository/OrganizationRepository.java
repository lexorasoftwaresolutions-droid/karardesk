package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<Organization> findAllByOrderByName();
}
