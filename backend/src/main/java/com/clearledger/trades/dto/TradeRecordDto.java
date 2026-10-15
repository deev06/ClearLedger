package com.clearledger.trades.dto;

import com.clearledger.imports.domain.SourceSystem;
import com.clearledger.trades.domain.TradeRecord;
import com.clearledger.trades.domain.TradeSide;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TradeRecordDto(
        UUID id,
        UUID importBatchId,
        SourceSystem sourceSystem,
        int rowNumber,
        String tradeRef,
        String accountCode,
        String instrument,
        TradeSide side,
        BigDecimal quantity,
        BigDecimal price,
        String currency,
        LocalDate tradeDate,
        LocalDate settlementDate,
        String counterparty,
        Instant createdAt
) {
    public static TradeRecordDto from(TradeRecord entity) {
        return new TradeRecordDto(
                entity.getId(),
                entity.getImportBatchId(),
                entity.getSourceSystem(),
                entity.getRowNumber(),
                entity.getTradeRef(),
                entity.getAccountCode(),
                entity.getInstrument(),
                entity.getSide(),
                entity.getQuantity(),
                entity.getPrice(),
                entity.getCurrency(),
                entity.getTradeDate(),
                entity.getSettlementDate(),
                entity.getCounterparty(),
                entity.getCreatedAt()
        );
    }
}
