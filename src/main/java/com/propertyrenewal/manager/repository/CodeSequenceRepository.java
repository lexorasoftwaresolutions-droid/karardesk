package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.CodeSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CodeSequenceRepository extends JpaRepository<CodeSequence, Long> {

    /** Row lock so two requests never receive the same number. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from CodeSequence s where s.organizationId = :organizationId and s.sequenceName = :sequenceName")
    Optional<CodeSequence> findForUpdate(@Param("organizationId") Long organizationId,
                                         @Param("sequenceName") String sequenceName);
}
