package com.clearledger.reconciliation.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_result", indexes = {
        @Index(name = "idx_rec_result_run_status", columnList = "run_id, status"),
        @Index(name = "idx_rec_result_run_ref", columnList = "run_id, trade_ref")
})
public class ReconciliationResult {

    @Id
    private UUID id;

    @Column(name = "run_id", nullable = false)
    private UUID runId;

    @Column(name = "trade_ref", nullable = false, length = 64)
    private String tradeRef;

    @Column(name = "counterparty_trade_id")
    private UUID counterpartyTradeId;

    @Column(name = "internal_trade_id")
    private UUID internalTradeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ReconciliationResultStatus status;

    @Column(name = "mismatch_fields", columnDefinition = "TEXT")
    private String mismatchFields;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public ReconciliationResult() {
    }

    public ReconciliationResult(UUID id, UUID runId, String tradeRef, UUID counterpartyTradeId,
                                UUID internalTradeId, ReconciliationResultStatus status,
                                String mismatchFields, Instant createdAt) {
        this.id = id;
        this.runId = runId;
        this.tradeRef = tradeRef;
        this.counterpartyTradeId = counterpartyTradeId;
        this.internalTradeId = internalTradeId;
        this.status = status;
        this.mismatchFields = mismatchFields;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getRunId() {
        return runId;
    }

    public void setRunId(UUID runId) {
        this.runId = runId;
    }

    public String getTradeRef() {
        return tradeRef;
    }

    public void setTradeRef(String tradeRef) {
        this.tradeRef = tradeRef;
    }

    public UUID getCounterpartyTradeId() {
        return counterpartyTradeId;
    }

    public void setCounterpartyTradeId(UUID counterpartyTradeId) {
        this.counterpartyTradeId = counterpartyTradeId;
    }

    public UUID getInternalTradeId() {
        return internalTradeId;
    }

    public void setInternalTradeId(UUID internalTradeId) {
        this.internalTradeId = internalTradeId;
    }

    public ReconciliationResultStatus getStatus() {
        return status;
    }

    public void setStatus(ReconciliationResultStatus status) {
        this.status = status;
    }

    public String getMismatchFields() {
        return mismatchFields;
    }

    public void setMismatchFields(String mismatchFields) {
        this.mismatchFields = mismatchFields;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
