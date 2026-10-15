package com.clearledger.reconciliation.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_run", indexes = {
        @Index(name = "idx_rec_run_completed_at", columnList = "completed_at DESC")
})
public class ReconciliationRun {

    @Id
    private UUID id;

    @Column(name = "counterparty_batch_id", nullable = false)
    private UUID counterpartyBatchId;

    @Column(name = "internal_batch_id", nullable = false)
    private UUID internalBatchId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ReconciliationRunStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "total_records", nullable = false)
    private int totalRecords;

    @Column(name = "matched_count", nullable = false)
    private int matchedCount;

    @Column(name = "mismatch_count", nullable = false)
    private int mismatchCount;

    @Column(name = "missing_internal_count", nullable = false)
    private int missingInternalCount;

    @Column(name = "missing_counterparty_count", nullable = false)
    private int missingCounterpartyCount;

    @Column(name = "duplicate_count", nullable = false)
    private int duplicateCount;

    @Column(name = "exception_count", nullable = false)
    private int exceptionCount;

    @Column(name = "match_rate", precision = 5, scale = 2)
    private BigDecimal matchRate;

    @Column(name = "created_by", nullable = false, length = 64)
    private String createdBy;

    public ReconciliationRun() {
    }

    public ReconciliationRun(UUID id, UUID counterpartyBatchId, UUID internalBatchId,
                             ReconciliationRunStatus status, Instant startedAt, Instant completedAt,
                             int totalRecords, int matchedCount, int mismatchCount,
                             int missingInternalCount, int missingCounterpartyCount,
                             int duplicateCount, int exceptionCount, BigDecimal matchRate,
                             String createdBy) {
        this.id = id;
        this.counterpartyBatchId = counterpartyBatchId;
        this.internalBatchId = internalBatchId;
        this.status = status;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.totalRecords = totalRecords;
        this.matchedCount = matchedCount;
        this.mismatchCount = mismatchCount;
        this.missingInternalCount = missingInternalCount;
        this.missingCounterpartyCount = missingCounterpartyCount;
        this.duplicateCount = duplicateCount;
        this.exceptionCount = exceptionCount;
        this.matchRate = matchRate;
        this.createdBy = createdBy;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getCounterpartyBatchId() {
        return counterpartyBatchId;
    }

    public void setCounterpartyBatchId(UUID counterpartyBatchId) {
        this.counterpartyBatchId = counterpartyBatchId;
    }

    public UUID getInternalBatchId() {
        return internalBatchId;
    }

    public void setInternalBatchId(UUID internalBatchId) {
        this.internalBatchId = internalBatchId;
    }

    public ReconciliationRunStatus getStatus() {
        return status;
    }

    public void setStatus(ReconciliationRunStatus status) {
        this.status = status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public int getTotalRecords() {
        return totalRecords;
    }

    public void setTotalRecords(int totalRecords) {
        this.totalRecords = totalRecords;
    }

    public int getMatchedCount() {
        return matchedCount;
    }

    public void setMatchedCount(int matchedCount) {
        this.matchedCount = matchedCount;
    }

    public int getMismatchCount() {
        return mismatchCount;
    }

    public void setMismatchCount(int mismatchCount) {
        this.mismatchCount = mismatchCount;
    }

    public int getMissingInternalCount() {
        return missingInternalCount;
    }

    public void setMissingInternalCount(int missingInternalCount) {
        this.missingInternalCount = missingInternalCount;
    }

    public int getMissingCounterpartyCount() {
        return missingCounterpartyCount;
    }

    public void setMissingCounterpartyCount(int missingCounterpartyCount) {
        this.missingCounterpartyCount = missingCounterpartyCount;
    }

    public int getDuplicateCount() {
        return duplicateCount;
    }

    public void setDuplicateCount(int duplicateCount) {
        this.duplicateCount = duplicateCount;
    }

    public int getExceptionCount() {
        return exceptionCount;
    }

    public void setExceptionCount(int exceptionCount) {
        this.exceptionCount = exceptionCount;
    }

    public BigDecimal getMatchRate() {
        return matchRate;
    }

    public void setMatchRate(BigDecimal matchRate) {
        this.matchRate = matchRate;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }
}
