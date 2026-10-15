package com.clearledger.reconciliation.service;

import com.clearledger.exceptions.domain.ExceptionCase;
import com.clearledger.exceptions.domain.ExceptionSeverity;
import com.clearledger.exceptions.domain.ExceptionStatus;
import com.clearledger.exceptions.domain.ExceptionType;
import com.clearledger.reconciliation.domain.MismatchField;
import com.clearledger.reconciliation.domain.ReconciliationResult;
import com.clearledger.reconciliation.domain.ReconciliationResultStatus;
import com.clearledger.trades.domain.TradeRecord;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Component
public class ReconciliationEngine {

    private final ObjectMapper objectMapper;

    public ReconciliationEngine(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public record EngineOutput(
            List<ReconciliationResult> results,
            List<ExceptionCase> exceptions,
            int totalRecords,
            int matchedCount,
            int mismatchCount,
            int missingInternalCount,
            int missingCounterpartyCount,
            int duplicateCount,
            int exceptionCount,
            BigDecimal matchRate
    ) {}

    public EngineOutput reconcile(
            UUID runId,
            List<TradeRecord> counterpartyTrades,
            List<TradeRecord> internalTrades
    ) {
        Instant now = Instant.now();

        // Group by normalized trade_ref
        Map<String, List<TradeRecord>> cpByRef = new HashMap<>();
        for (TradeRecord tr : counterpartyTrades) {
            String normKey = normalizeKey(tr.getTradeRef());
            cpByRef.computeIfAbsent(normKey, k -> new ArrayList<>()).add(tr);
        }

        Map<String, List<TradeRecord>> intByRef = new HashMap<>();
        for (TradeRecord tr : internalTrades) {
            String normKey = normalizeKey(tr.getTradeRef());
            intByRef.computeIfAbsent(normKey, k -> new ArrayList<>()).add(tr);
        }

        // Union of keys in deterministic order
        TreeSet<String> allKeys = new TreeSet<>();
        allKeys.addAll(cpByRef.keySet());
        allKeys.addAll(intByRef.keySet());

        List<ReconciliationResult> results = new ArrayList<>();
        List<ExceptionCase> exceptions = new ArrayList<>();

        int matchedCount = 0;
        int mismatchCount = 0;
        int missingInternalCount = 0;
        int missingCounterpartyCount = 0;
        int duplicateCount = 0;

        for (String key : allKeys) {
            List<TradeRecord> cpList = cpByRef.getOrDefault(key, Collections.emptyList());
            List<TradeRecord> intList = intByRef.getOrDefault(key, Collections.emptyList());

            UUID resultId = UUID.randomUUID();
            String displayRef = !cpList.isEmpty() ? cpList.getFirst().getTradeRef() : intList.getFirst().getTradeRef();

            // Rule 1: Duplicate key on either side takes precedence
            if (cpList.size() > 1 || intList.size() > 1) {
                duplicateCount++;
                UUID cpId = cpList.size() == 1 ? cpList.getFirst().getId() : null;
                UUID intId = intList.size() == 1 ? intList.getFirst().getId() : null;

                String detail = String.format("Ambiguous records detected: Counterparty count = %d, Internal count = %d",
                        cpList.size(), intList.size());

                ReconciliationResult result = new ReconciliationResult(
                        resultId,
                        runId,
                        displayRef,
                        cpId,
                        intId,
                        ReconciliationResultStatus.DUPLICATE,
                        toJson(List.of(new MismatchField("duplicate_count", String.valueOf(cpList.size()), String.valueOf(intList.size()), detail))),
                        now
                );
                results.add(result);

                ExceptionCase exc = new ExceptionCase(
                        UUID.randomUUID(),
                        runId,
                        resultId,
                        displayRef,
                        ExceptionType.DUPLICATE_RECORD,
                        ExceptionStatus.OPEN,
                        ExceptionSeverity.forType(ExceptionType.DUPLICATE_RECORD),
                        null,
                        null,
                        now,
                        now
                );
                exceptions.add(exc);
                continue;
            }

            // Rule 2: Missing on internal side
            if (intList.isEmpty()) {
                missingInternalCount++;
                TradeRecord cp = cpList.getFirst();
                ReconciliationResult result = new ReconciliationResult(
                        resultId,
                        runId,
                        displayRef,
                        cp.getId(),
                        null,
                        ReconciliationResultStatus.MISSING_INTERNAL,
                        toJson(List.of(new MismatchField("existence", "PRESENT", "MISSING", "Trade record not found in internal ledger"))),
                        now
                );
                results.add(result);

                ExceptionCase exc = new ExceptionCase(
                        UUID.randomUUID(),
                        runId,
                        resultId,
                        displayRef,
                        ExceptionType.MISSING_INTERNAL,
                        ExceptionStatus.OPEN,
                        ExceptionSeverity.forType(ExceptionType.MISSING_INTERNAL),
                        null,
                        null,
                        now,
                        now
                );
                exceptions.add(exc);
                continue;
            }

            // Rule 3: Missing on counterparty side
            if (cpList.isEmpty()) {
                missingCounterpartyCount++;
                TradeRecord internal = intList.getFirst();
                ReconciliationResult result = new ReconciliationResult(
                        resultId,
                        runId,
                        displayRef,
                        null,
                        internal.getId(),
                        ReconciliationResultStatus.MISSING_COUNTERPARTY,
                        toJson(List.of(new MismatchField("existence", "MISSING", "PRESENT", "Trade record not found in counterparty statement"))),
                        now
                );
                results.add(result);

                ExceptionCase exc = new ExceptionCase(
                        UUID.randomUUID(),
                        runId,
                        resultId,
                        displayRef,
                        ExceptionType.MISSING_COUNTERPARTY,
                        ExceptionStatus.OPEN,
                        ExceptionSeverity.forType(ExceptionType.MISSING_COUNTERPARTY),
                        null,
                        null,
                        now,
                        now
                );
                exceptions.add(exc);
                continue;
            }

            // Rule 4: Exactly one on each side -> Compare fields
            TradeRecord cp = cpList.getFirst();
            TradeRecord internal = intList.getFirst();

            List<MismatchField> mismatches = compareFields(cp, internal);

            if (mismatches.isEmpty()) {
                matchedCount++;
                ReconciliationResult result = new ReconciliationResult(
                        resultId,
                        runId,
                        displayRef,
                        cp.getId(),
                        internal.getId(),
                        ReconciliationResultStatus.MATCHED,
                        null,
                        now
                );
                results.add(result);
            } else {
                mismatchCount++;
                ReconciliationResult result = new ReconciliationResult(
                        resultId,
                        runId,
                        displayRef,
                        cp.getId(),
                        internal.getId(),
                        ReconciliationResultStatus.MISMATCH,
                        toJson(mismatches),
                        now
                );
                results.add(result);

                // Create exception for each mismatched field to support granular resolution
                for (MismatchField diff : mismatches) {
                    ExceptionType excType = mapFieldToExceptionType(diff.field());
                    ExceptionCase exc = new ExceptionCase(
                            UUID.randomUUID(),
                            runId,
                            resultId,
                            displayRef,
                            excType,
                            ExceptionStatus.OPEN,
                            ExceptionSeverity.forType(excType),
                            null,
                            null,
                            now,
                            now
                    );
                    exceptions.add(exc);
                }
            }
        }

        int totalRecords = allKeys.size();
        BigDecimal matchRate = null;
        if (totalRecords > 0) {
            matchRate = BigDecimal.valueOf(matchedCount)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(totalRecords), 2, RoundingMode.HALF_UP);
        }

        return new EngineOutput(
                results,
                exceptions,
                totalRecords,
                matchedCount,
                mismatchCount,
                missingInternalCount,
                missingCounterpartyCount,
                duplicateCount,
                exceptions.size(),
                matchRate
        );
    }

    private List<MismatchField> compareFields(TradeRecord cp, TradeRecord internal) {
        List<MismatchField> diffs = new ArrayList<>();

        // account_code
        if (!normalizeKey(cp.getAccountCode()).equals(normalizeKey(internal.getAccountCode()))) {
            diffs.add(new MismatchField("account_code", cp.getAccountCode(), internal.getAccountCode(), "Account code discrepancy"));
        }

        // instrument
        if (!normalizeKey(cp.getInstrument()).equals(normalizeKey(internal.getInstrument()))) {
            diffs.add(new MismatchField("instrument", cp.getInstrument(), internal.getInstrument(), "Instrument discrepancy"));
        }

        // side
        if (cp.getSide() != internal.getSide()) {
            diffs.add(new MismatchField("side", cp.getSide().name(), internal.getSide().name(), "Trade side mismatch"));
        }

        // quantity (BigDecimal comparison: 100.000 == 100)
        if (cp.getQuantity().compareTo(internal.getQuantity()) != 0) {
            diffs.add(new MismatchField("quantity", cp.getQuantity().toPlainString(), internal.getQuantity().toPlainString(), "Quantity discrepancy"));
        }

        // price (BigDecimal comparison: 42.500 == 42.5)
        if (cp.getPrice().compareTo(internal.getPrice()) != 0) {
            diffs.add(new MismatchField("price", cp.getPrice().toPlainString(), internal.getPrice().toPlainString(), "Price discrepancy"));
        }

        // currency
        if (!normalizeKey(cp.getCurrency()).equals(normalizeKey(internal.getCurrency()))) {
            diffs.add(new MismatchField("currency", cp.getCurrency(), internal.getCurrency(), "Currency discrepancy"));
        }

        // trade_date
        if (!cp.getTradeDate().equals(internal.getTradeDate())) {
            diffs.add(new MismatchField("trade_date", cp.getTradeDate().toString(), internal.getTradeDate().toString(), "Trade date discrepancy"));
        }

        // settlement_date
        if (!cp.getSettlementDate().equals(internal.getSettlementDate())) {
            diffs.add(new MismatchField("settlement_date", cp.getSettlementDate().toString(), internal.getSettlementDate().toString(), "Settlement date discrepancy"));
        }

        // counterparty
        if (!normalizeKey(cp.getCounterparty()).equals(normalizeKey(internal.getCounterparty()))) {
            diffs.add(new MismatchField("counterparty", cp.getCounterparty(), internal.getCounterparty(), "Counterparty name discrepancy"));
        }

        return diffs;
    }

    private ExceptionType mapFieldToExceptionType(String field) {
        return switch (field) {
            case "price" -> ExceptionType.PRICE_MISMATCH;
            case "quantity" -> ExceptionType.QUANTITY_MISMATCH;
            case "currency" -> ExceptionType.CURRENCY_MISMATCH;
            case "trade_date", "settlement_date" -> ExceptionType.DATE_MISMATCH;
            case "account_code" -> ExceptionType.ACCOUNT_MISMATCH;
            case "instrument" -> ExceptionType.INSTRUMENT_MISMATCH;
            default -> ExceptionType.AMOUNT_MISMATCH;
        };
    }

    private String normalizeKey(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private String toJson(List<MismatchField> list) {
        try {
            return objectMapper.writeValueAsString(list);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }
}
