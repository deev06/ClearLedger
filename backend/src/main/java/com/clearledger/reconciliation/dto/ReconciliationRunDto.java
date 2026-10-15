package com.clearledger.reconciliation.dto;

import com.clearledger.reconciliation.domain.ReconciliationRun;
import com.clearledger.reconciliation.domain.ReconciliationRunStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReconciliationRunDto(
        UUID id,
        UUID counterpartyBatchId,
        UUID internalBatchId,
        ReconciliationRunStatus status,
        Instant startedAt,
        Instant completedAt,
        int totalRecords,
        int matchedCount,
        int mismatchCount,
        int missingInternalCount,
        int missingCounterpartyCount,
        int duplicateCount,
        int exceptionCount,
        BigDecimal matchRate,
        String createdBy
) {
    public static ReconciliationRunDto from(ReconciliationRun entity) {
        return new ReconciliationRunDto(
                entity.getId(),
                entity.getCounterpartyBatchId(),
                entity.getInternalBatchId(),
                entity.getStatus(),
                entity.getStartedAt(),
                entity.getCompletedAt(),
                entity.getTotalRecords(),
                entity.getMatchedCount(),
                entity.getMismatchCount(),
                entity.getMissingInternalCount(),
                entity.getMissingCounterpartyCount(),
                entity.getDuplicateCount(),
                entity.getExceptionCount(),
                entity.getMatchRate(),
                entity.getCreatedBy()
        );
    }
}
