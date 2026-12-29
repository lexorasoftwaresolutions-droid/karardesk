package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    @EntityGraph(attributePaths = {"role", "permissions"})
    Optional<AppUser> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    @EntityGraph(attributePaths = {"role", "permissions"})
    List<AppUser> findByOrganizationIdOrderByFullName(Long organizationId);

    /** Every user of every organization; reserved for the platform-wide user directory. */
    @EntityGraph(attributePaths = {"role", "permissions"})
    List<AppUser> findAllByOrderByOrganizationIdAscFullNameAsc();

    @EntityGraph(attributePaths = {"role", "permissions"})
    Optional<AppUser> findByIdAndOrganizationId(Long id, Long organizationId);

    /** Lookup across organizations; for super admins only. */
    @EntityGraph(attributePaths = {"role", "permissions"})
    Optional<AppUser> findWithRoleAndPermissionsById(Long id);

    @Query("select u.organizationId as organizationId, count(u) as total from AppUser u group by u.organizationId")
    List<OrganizationUserCount> countUsersPerOrganization();
}
