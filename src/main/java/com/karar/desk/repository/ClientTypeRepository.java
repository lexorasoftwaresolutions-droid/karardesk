package com.karar.desk.repository;

import com.karar.desk.entity.ClientType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClientTypeRepository extends JpaRepository<ClientType, Long> {

    Optional<ClientType> findByOrganizationIdAndNameIgnoreCase(Long organizationId, String name);
}
