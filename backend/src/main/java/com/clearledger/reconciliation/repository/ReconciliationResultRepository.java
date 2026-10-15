package com.clearledger.reconciliation.repository;

import com.clearledger.reconciliation.domain.ReconciliationResult;
import com.clearledger.reconciliation.domain.ReconciliationResultStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ReconciliationResultRepository extends JpaRepository<ReconciliationResult, UUID> {
    List<ReconciliationResult> findByRunIdOrderByTradeRefAsc(UUID runId);

    @Query("SELECT r FROM ReconciliationResult r WHERE r.runId = :runId " +
           "AND (:status IS NULL OR r.status = :status) " +
           "AND (:query IS NULL OR LOWER(r.tradeRef) LIKE LOWER(CONCAT('%', :query, '%'))) " +
           "ORDER BY r.tradeRef ASC")
    Page<ReconciliationResult> findFiltered(
            @Param("runId") UUID runId,
            @Param("status") ReconciliationResultStatus status,
            @Param("query") String query,
            Pageable pageable
    );
}
