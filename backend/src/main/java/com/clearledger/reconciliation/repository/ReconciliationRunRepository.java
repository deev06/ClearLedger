package com.clearledger.reconciliation.repository;

import com.clearledger.reconciliation.domain.ReconciliationRun;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReconciliationRunRepository extends JpaRepository<ReconciliationRun, UUID> {
    Page<ReconciliationRun> findAllByOrderByStartedAtDesc(Pageable pageable);

    @Query("SELECT r FROM ReconciliationRun r ORDER BY r.startedAt DESC LIMIT 1")
    Optional<ReconciliationRun> findLatestRun();
}
