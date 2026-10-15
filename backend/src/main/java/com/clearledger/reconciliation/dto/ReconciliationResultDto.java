package com.clearledger.reconciliation.dto;

import com.clearledger.reconciliation.domain.MismatchField;
import com.clearledger.reconciliation.domain.ReconciliationResult;
import com.clearledger.reconciliation.domain.ReconciliationResultStatus;
import com.clearledger.trades.dto.TradeRecordDto;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReconciliationResultDto(
        UUID id,
        UUID runId,
        String tradeRef,
        UUID counterpartyTradeId,
        UUID internalTradeId,
        ReconciliationResultStatus status,
        List<MismatchField> mismatchFields,
        TradeRecordDto counterpartyTrade,
        TradeRecordDto internalTrade,
        UUID linkedExceptionId,
        Instant createdAt
) {
    public static ReconciliationResultDto from(
            ReconciliationResult entity,
            ObjectMapper objectMapper,
            TradeRecordDto cpTrade,
            TradeRecordDto intTrade,
            UUID linkedExceptionId
    ) {
        List<MismatchField> diffs = List.of();
        if (entity.getMismatchFields() != null && !entity.getMismatchFields().isBlank()) {
            try {
                diffs = objectMapper.readValue(entity.getMismatchFields(), new TypeReference<>() {});
            } catch (Exception ignored) {
            }
        }

        return new ReconciliationResultDto(
                entity.getId(),
                entity.getRunId(),
                entity.getTradeRef(),
                entity.getCounterpartyTradeId(),
                entity.getInternalTradeId(),
                entity.getStatus(),
                diffs,
                cpTrade,
                intTrade,
                linkedExceptionId,
                entity.getCreatedAt()
        );
    }
}
