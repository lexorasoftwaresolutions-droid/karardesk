package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.Role;
import com.propertyrenewal.manager.enums.RoleType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(RoleType name);
}
