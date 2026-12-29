package com.karar.desk.repository;

import com.karar.desk.entity.Permission;
import com.karar.desk.enums.ModulePermission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    List<Permission> findByCodeIn(Collection<ModulePermission> codes);
}
