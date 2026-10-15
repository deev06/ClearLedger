package com.clearledger.dashboard.dto;

import com.clearledger.reconciliation.dto.ReconciliationRunDto;
import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryDto(
        long totalBatches,
        long totalCounterpartyTrades,
        long totalInternalTrades,
        long totalRuns,
        long totalRecordsReconciled,
        long totalMatchedRecords,
        long openExceptionsCount,
        long resolvedExceptionsCount,
        BigDecimal latestMatchRate,
        ReconciliationRunDto latestRun,
        List<ReconciliationRunDto> recentRuns
) {}
