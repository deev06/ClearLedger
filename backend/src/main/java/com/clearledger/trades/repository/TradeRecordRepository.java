package com.clearledger.trades.repository;

import com.clearledger.imports.domain.SourceSystem;
import com.clearledger.trades.domain.TradeRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TradeRecordRepository extends JpaRepository<TradeRecord, UUID> {
    List<TradeRecord> findByImportBatchIdOrderByRowNumberAsc(UUID importBatchId);
    Page<TradeRecord> findByImportBatchId(UUID importBatchId, Pageable pageable);
    long countBySourceSystem(SourceSystem sourceSystem);
}
