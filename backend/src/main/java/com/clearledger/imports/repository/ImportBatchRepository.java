package com.clearledger.imports.repository;

import com.clearledger.imports.domain.ImportBatch;
import com.clearledger.imports.domain.SourceSystem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ImportBatchRepository extends JpaRepository<ImportBatch, UUID> {
    Optional<ImportBatch> findBySourceSystemAndSha256Digest(SourceSystem sourceSystem, String sha256Digest);
    Page<ImportBatch> findBySourceSystem(SourceSystem sourceSystem, Pageable pageable);
}
