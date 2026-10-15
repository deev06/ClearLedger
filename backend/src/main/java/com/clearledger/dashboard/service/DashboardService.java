package com.clearledger.dashboard.service;

import com.clearledger.dashboard.dto.DashboardSummaryDto;
import com.clearledger.exceptions.domain.ExceptionStatus;
import com.clearledger.exceptions.repository.ExceptionCaseRepository;
import com.clearledger.imports.domain.SourceSystem;
import com.clearledger.imports.repository.ImportBatchRepository;
import com.clearledger.reconciliation.domain.ReconciliationRun;
import com.clearledger.reconciliation.dto.ReconciliationRunDto;
import com.clearledger.reconciliation.repository.ReconciliationRunRepository;
import com.clearledger.trades.repository.TradeRecordRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class DashboardService {

    private final ImportBatchRepository importBatchRepository;
    private final TradeRecordRepository tradeRecordRepository;
    private final ReconciliationRunRepository reconciliationRunRepository;
    private final ExceptionCaseRepository exceptionCaseRepository;

    public DashboardService(
            ImportBatchRepository importBatchRepository,
            TradeRecordRepository tradeRecordRepository,
            ReconciliationRunRepository reconciliationRunRepository,
            ExceptionCaseRepository exceptionCaseRepository
    ) {
        this.importBatchRepository = importBatchRepository;
        this.tradeRecordRepository = tradeRecordRepository;
        this.reconciliationRunRepository = reconciliationRunRepository;
        this.exceptionCaseRepository = exceptionCaseRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDto getSummary() {
        long totalBatches = importBatchRepository.count();
        long totalCpTrades = tradeRecordRepository.countBySourceSystem(SourceSystem.COUNTERPARTY);
        long totalIntTrades = tradeRecordRepository.countBySourceSystem(SourceSystem.INTERNAL_LEDGER);
        long totalRuns = reconciliationRunRepository.count();

        long openExceptions = exceptionCaseRepository.countByStatusNot(ExceptionStatus.RESOLVED);
        long resolvedExceptions = exceptionCaseRepository.countByStatus(ExceptionStatus.RESOLVED);

        Optional<ReconciliationRun> latestRunOpt = reconciliationRunRepository.findLatestRun();
        ReconciliationRunDto latestRunDto = latestRunOpt.map(ReconciliationRunDto::from).orElse(null);

        List<ReconciliationRunDto> recentRuns = reconciliationRunRepository
                .findAll(PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "startedAt")))
                .getContent()
                .stream()
                .map(ReconciliationRunDto::from)
                .toList();

        long totalRecordsReconciled = 0;
        long totalMatchedRecords = 0;
        for (ReconciliationRun run : reconciliationRunRepository.findAll()) {
            totalRecordsReconciled += run.getTotalRecords();
            totalMatchedRecords += run.getMatchedCount();
        }

        BigDecimal latestMatchRate = latestRunDto != null ? latestRunDto.matchRate() : null;

        return new DashboardSummaryDto(
                totalBatches,
                totalCpTrades,
                totalIntTrades,
                totalRuns,
                totalRecordsReconciled,
                totalMatchedRecords,
                openExceptions,
                resolvedExceptions,
                latestMatchRate,
                latestRunDto,
                recentRuns
        );
    }
}
