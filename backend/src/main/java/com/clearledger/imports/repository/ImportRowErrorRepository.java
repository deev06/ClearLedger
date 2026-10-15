package com.clearledger.imports.repository;

import com.clearledger.imports.domain.ImportRowError;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ImportRowErrorRepository extends JpaRepository<ImportRowError, UUID> {
    List<ImportRowError> findByImportBatchIdOrderByRowNumberAsc(UUID importBatchId);
    Page<ImportRowError> findByImportBatchId(UUID importBatchId, Pageable pageable);
}
