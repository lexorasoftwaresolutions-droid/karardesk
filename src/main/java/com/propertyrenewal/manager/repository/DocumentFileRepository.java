package com.propertyrenewal.manager.repository;

import com.propertyrenewal.manager.entity.DocumentFile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentFileRepository extends JpaRepository<DocumentFile, Long> {
}
