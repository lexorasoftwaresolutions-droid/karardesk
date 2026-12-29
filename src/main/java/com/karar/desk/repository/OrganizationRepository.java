package com.karar.desk.repository;

import com.karar.desk.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<Organization> findAllByOrderByName();
}
