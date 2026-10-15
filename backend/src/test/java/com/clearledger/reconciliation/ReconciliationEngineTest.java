package com.clearledger.reconciliation;

import com.clearledger.exceptions.domain.ExceptionStatus;
import com.clearledger.exceptions.domain.ExceptionType;
import com.clearledger.imports.domain.SourceSystem;
import com.clearledger.reconciliation.domain.ReconciliationResult;
import com.clearledger.reconciliation.domain.ReconciliationResultStatus;
import com.clearledger.reconciliation.service.ReconciliationEngine;
import com.clearledger.trades.domain.TradeRecord;
import com.clearledger.trades.domain.TradeSide;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ReconciliationEngineTest {

    private ReconciliationEngine engine;
    private UUID runId;
    private UUID batchId1;
    private UUID batchId2;

    @BeforeEach
    void setUp() {
        engine = new ReconciliationEngine(new ObjectMapper());
        runId = UUID.randomUUID();
        batchId1 = UUID.randomUUID();
        batchId2 = UUID.randomUUID();
    }

    private TradeRecord makeTrade(
            UUID batchId, SourceSystem source, int row, String ref, String acct,
            String inst, TradeSide side, String qty, String price, String ccy,
            String tDate, String sDate, String cp
    ) {
        return new TradeRecord(
                UUID.randomUUID(), batchId, source, row, ref, acct, inst, side,
                new BigDecimal(qty), new BigDecimal(price), ccy,
                LocalDate.parse(tDate), LocalDate.parse(sDate), cp, Instant.now()
        );
    }

    @Test
    @DisplayName("Should match records when all fields agree even with different decimal representations")
    void testExactMatchWithDecimalScaleEquivalence() {
        TradeRecord cp = makeTrade(batchId1, SourceSystem.COUNTERPARTY, 2, "TRD-1001", "ACCT-01", "ACME",
                TradeSide.BUY, "100", "42.500", "USD", "2026-09-01", "2026-09-03", "Northstar Capital");
        TradeRecord internal = makeTrade(batchId2, SourceSystem.INTERNAL_LEDGER, 2, "TRD-1001", "ACCT-01", "ACME",
                TradeSide.BUY, "100.0000", "42.5", "USD", "2026-09-01", "2026-09-03", "Northstar Capital");

        ReconciliationEngine.EngineOutput output = engine.reconcile(runId, List.of(cp), List.of(internal));

        assertEquals(1, output.totalRecords());
        assertEquals(1, output.matchedCount());
        assertEquals(0, output.mismatchCount());
        assertEquals(0, output.exceptionCount());
        assertEquals(0, new BigDecimal("100.00").compareTo(output.matchRate()));
        assertEquals(ReconciliationResultStatus.MATCHED, output.results().get(0).getStatus());
    }

    @Test
    @DisplayName("Should flag MISMATCH and create PRICE_MISMATCH exception when price differs")
    void testPriceMismatch() {
        TradeRecord cp = makeTrade(batchId1, SourceSystem.COUNTERPARTY, 3, "TRD-1002", "ACCT-01", "NOVA",
                TradeSide.SELL, "250", "18.250", "USD", "2026-09-01", "2026-09-03", "Northstar Capital");
        TradeRecord internal = makeTrade(batchId2, SourceSystem.INTERNAL_LEDGER, 3, "TRD-1002", "ACCT-01", "NOVA",
                TradeSide.SELL, "250", "18.350", "USD", "2026-09-01", "2026-09-03", "Northstar Capital");

        ReconciliationEngine.EngineOutput output = engine.reconcile(runId, List.of(cp), List.of(internal));

        assertEquals(1, output.totalRecords());
        assertEquals(0, output.matchedCount());
        assertEquals(1, output.mismatchCount());
        assertEquals(1, output.exceptionCount());

        ReconciliationResult res = output.results().get(0);
        assertEquals(ReconciliationResultStatus.MISMATCH, res.getStatus());
        assertTrue(res.getMismatchFields().contains("price"));
        assertEquals(ExceptionType.PRICE_MISMATCH, output.exceptions().get(0).getType());
        assertEquals(ExceptionStatus.OPEN, output.exceptions().get(0).getStatus());
    }

    @Test
    @DisplayName("Should flag MISSING_INTERNAL when record only exists in counterparty statement")
    void testMissingInternal() {
        TradeRecord cp = makeTrade(batchId1, SourceSystem.COUNTERPARTY, 7, "TRD-1007", "ACCT-05", "UST10Y",
                TradeSide.SELL, "40", "98.875", "USD", "2026-09-04", "2026-09-08", "Harbor Markets");

        ReconciliationEngine.EngineOutput output = engine.reconcile(runId, List.of(cp), List.of());

        assertEquals(1, output.totalRecords());
        assertEquals(1, output.missingInternalCount());
        assertEquals(1, output.exceptionCount());
        assertEquals(ReconciliationResultStatus.MISSING_INTERNAL, output.results().get(0).getStatus());
        assertEquals(ExceptionType.MISSING_INTERNAL, output.exceptions().get(0).getType());
    }

    @Test
    @DisplayName("Should flag MISSING_COUNTERPARTY when record only exists in internal ledger")
    void testMissingCounterparty() {
        TradeRecord internal = makeTrade(batchId2, SourceSystem.INTERNAL_LEDGER, 7, "TRD-1009", "ACCT-05", "UST10Y",
                TradeSide.SELL, "60", "98.900", "USD", "2026-09-04", "2026-09-08", "Harbor Markets");

        ReconciliationEngine.EngineOutput output = engine.reconcile(runId, List.of(), List.of(internal));

        assertEquals(1, output.totalRecords());
        assertEquals(1, output.missingCounterpartyCount());
        assertEquals(1, output.exceptionCount());
        assertEquals(ReconciliationResultStatus.MISSING_COUNTERPARTY, output.results().get(0).getStatus());
        assertEquals(ExceptionType.MISSING_COUNTERPARTY, output.exceptions().get(0).getType());
    }

    @Test
    @DisplayName("Should flag DUPLICATE and never arbitrarily pair records when a key is duplicated on one side")
    void testDuplicatePrecedence() {
        TradeRecord cp1 = makeTrade(batchId1, SourceSystem.COUNTERPARTY, 8, "TRD-1008", "ACCT-06", "NOVA",
                TradeSide.BUY, "80", "18.125", "USD", "2026-09-04", "2026-09-08", "Blue Peak");
        TradeRecord cp2 = makeTrade(batchId1, SourceSystem.COUNTERPARTY, 9, "TRD-1008", "ACCT-06", "NOVA",
                TradeSide.BUY, "80", "18.125", "USD", "2026-09-04", "2026-09-08", "Blue Peak");

        ReconciliationEngine.EngineOutput output = engine.reconcile(runId, List.of(cp1, cp2), List.of());

        assertEquals(1, output.totalRecords());
        assertEquals(1, output.duplicateCount());
        assertEquals(1, output.exceptionCount());
        assertEquals(ReconciliationResultStatus.DUPLICATE, output.results().get(0).getStatus());
        assertEquals(ExceptionType.DUPLICATE_RECORD, output.exceptions().get(0).getType());
    }

    @Test
    @DisplayName("Should deterministically produce exact documented outcomes for standard sample fixtures")
    void testDatasetGuideFixtureExpectations() {
        // Counterparty dataset (8 rows, 7 trade refs: TRD-1001, 1002, 1003, 1004, 1005, 1007, 1008 duplicate)
        List<TradeRecord> cpTrades = List.of(
                makeTrade(batchId1, SourceSystem.COUNTERPARTY, 2, "TRD-1001", "ACCT-01", "ACME", TradeSide.BUY, "100", "42.500", "USD", "2026-09-01", "2026-09-03", "Northstar Capital"),
                makeTrade(batchId1, SourceSystem.COUNTERPARTY, 3, "TRD-1002", "ACCT-01", "NOVA", TradeSide.SELL, "250", "18.250", "USD", "2026-09-01", "2026-09-03", "Northstar Capital"),
                makeTrade(batchId1, SourceSystem.COUNTERPARTY, 4, "TRD-1003", "ACCT-02", "UST10Y", TradeSide.BUY, "50", "99.125", "USD", "2026-09-02", "2026-09-04", "Harbor Markets"),
                makeTrade(batchId1, SourceSystem.COUNTERPARTY, 5, "TRD-1004", "ACCT-03", "ACME", TradeSide.SELL, "75", "43.000", "USD", "2026-09-02", "2026-09-04", "Northstar Capital"),
                makeTrade(batchId1, SourceSystem.COUNTERPARTY, 6, "TRD-1005", "ACCT-02", "NOVA", TradeSide.BUY, "300", "17.950", "USD", "2026-09-03", "2026-09-07", "Harbor Markets"),
                makeTrade(batchId1, SourceSystem.COUNTERPARTY, 7, "TRD-1007", "ACCT-05", "UST10Y", TradeSide.SELL, "40", "98.875", "USD", "2026-09-04", "2026-09-08", "Harbor Markets"),
                makeTrade(batchId1, SourceSystem.COUNTERPARTY, 8, "TRD-1008", "ACCT-06", "NOVA", TradeSide.BUY, "80", "18.125", "USD", "2026-09-04", "2026-09-08", "Blue Peak Partners"),
                makeTrade(batchId1, SourceSystem.COUNTERPARTY, 9, "TRD-1008", "ACCT-06", "NOVA", TradeSide.BUY, "80", "18.125", "USD", "2026-09-04", "2026-09-08", "Blue Peak Partners")
        );

        // Internal dataset (6 rows: TRD-1001, 1002, 1003, 1004, 1005, 1009)
        List<TradeRecord> internalTrades = List.of(
                makeTrade(batchId2, SourceSystem.INTERNAL_LEDGER, 2, "TRD-1001", "ACCT-01", "ACME", TradeSide.BUY, "100.000", "42.5", "USD", "2026-09-01", "2026-09-03", "Northstar Capital"),
                makeTrade(batchId2, SourceSystem.INTERNAL_LEDGER, 3, "TRD-1002", "ACCT-01", "NOVA", TradeSide.SELL, "250", "18.350", "USD", "2026-09-01", "2026-09-03", "Northstar Capital"),
                makeTrade(batchId2, SourceSystem.INTERNAL_LEDGER, 4, "TRD-1003", "ACCT-02", "UST10Y", TradeSide.BUY, "50", "99.125", "USD", "2026-09-02", "2026-09-04", "Harbor Markets"),
                makeTrade(batchId2, SourceSystem.INTERNAL_LEDGER, 5, "TRD-1004", "ACCT-03", "ACME", TradeSide.SELL, "75", "43.000", "USD", "2026-09-02", "2026-09-05", "Northstar Capital"),
                makeTrade(batchId2, SourceSystem.INTERNAL_LEDGER, 6, "TRD-1005", "ACCT-02", "NOVA", TradeSide.BUY, "300", "17.950", "USD", "2026-09-03", "2026-09-07", "Harbor Markets"),
                makeTrade(batchId2, SourceSystem.INTERNAL_LEDGER, 7, "TRD-1009", "ACCT-05", "UST10Y", TradeSide.SELL, "60", "98.900", "USD", "2026-09-04", "2026-09-08", "Harbor Markets")
        );

        ReconciliationEngine.EngineOutput output = engine.reconcile(runId, cpTrades, internalTrades);

        // Documented in DATASET_GUIDE.md: 8 unique trade reference groups
        assertEquals(8, output.totalRecords(), "Must yield exactly 8 unique trade-reference groups");
        assertEquals(3, output.matchedCount(), "Must have exactly 3 MATCHED (TRD-1001, TRD-1003, TRD-1005)");
        assertEquals(2, output.mismatchCount(), "Must have exactly 2 MISMATCH (TRD-1002 price, TRD-1004 date)");
        assertEquals(1, output.missingInternalCount(), "Must have exactly 1 MISSING_INTERNAL (TRD-1007)");
        assertEquals(1, output.missingCounterpartyCount(), "Must have exactly 1 MISSING_COUNTERPARTY (TRD-1009)");
        assertEquals(1, output.duplicateCount(), "Must have exactly 1 DUPLICATE (TRD-1008)");
        assertEquals(5, output.exceptionCount(), "Must produce exactly 5 exception cases");

        // 3 / 8 = 37.50%
        assertEquals(0, new BigDecimal("37.50").compareTo(output.matchRate()));
    }
}
