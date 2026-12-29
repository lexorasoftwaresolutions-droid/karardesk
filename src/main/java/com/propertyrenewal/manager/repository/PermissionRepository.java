package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.Permission;
import com.propertyrenewal.manager.enums.ModulePermission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    List<Permission> findByCodeIn(Collection<ModulePermission> codes);
}
