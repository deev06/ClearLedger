package com.clearledger.reconciliation.service;

import com.clearledger.audit.domain.AuditEvent;
import com.clearledger.audit.repository.AuditEventRepository;
import com.clearledger.common.exception.ResourceNotFoundException;
import com.clearledger.common.exception.ValidationException;
import com.clearledger.exceptions.domain.ExceptionCase;
import com.clearledger.exceptions.repository.ExceptionCaseRepository;
import com.clearledger.imports.domain.ImportBatch;
import com.clearledger.imports.domain.SourceSystem;
import com.clearledger.imports.repository.ImportBatchRepository;
import com.clearledger.reconciliation.domain.ReconciliationResult;
import com.clearledger.reconciliation.domain.ReconciliationResultStatus;
import com.clearledger.reconciliation.domain.ReconciliationRun;
import com.clearledger.reconciliation.domain.ReconciliationRunStatus;
import com.clearledger.reconciliation.dto.CreateReconciliationRunRequest;
import com.clearledger.reconciliation.dto.ReconciliationResultDto;
import com.clearledger.reconciliation.dto.ReconciliationRunDto;
import com.clearledger.reconciliation.repository.ReconciliationResultRepository;
import com.clearledger.reconciliation.repository.ReconciliationRunRepository;
import com.clearledger.trades.domain.TradeRecord;
import com.clearledger.trades.dto.TradeRecordDto;
import com.clearledger.trades.repository.TradeRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class ReconciliationService {

    private final ImportBatchRepository importBatchRepository;
    private final TradeRecordRepository tradeRecordRepository;
    private final ReconciliationRunRepository reconciliationRunRepository;
    private final ReconciliationResultRepository reconciliationResultRepository;
    private final ExceptionCaseRepository exceptionCaseRepository;
    private final AuditEventRepository auditEventRepository;
    private final ReconciliationEngine reconciliationEngine;
    private final ObjectMapper objectMapper;

    public ReconciliationService(
            ImportBatchRepository importBatchRepository,
            TradeRecordRepository tradeRecordRepository,
            ReconciliationRunRepository reconciliationRunRepository,
            ReconciliationResultRepository reconciliationResultRepository,
            ExceptionCaseRepository exceptionCaseRepository,
            AuditEventRepository auditEventRepository,
            ReconciliationEngine reconciliationEngine,
            ObjectMapper objectMapper
    ) {
        this.importBatchRepository = importBatchRepository;
        this.tradeRecordRepository = tradeRecordRepository;
        this.reconciliationRunRepository = reconciliationRunRepository;
        this.reconciliationResultRepository = reconciliationResultRepository;
        this.exceptionCaseRepository = exceptionCaseRepository;
        this.auditEventRepository = auditEventRepository;
        this.reconciliationEngine = reconciliationEngine;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ReconciliationRunDto createRun(CreateReconciliationRunRequest request) {
        if (request.counterpartyBatchId().equals(request.internalBatchId())) {
            throw new ValidationException("Cannot reconcile a batch against itself.");
        }

        ImportBatch cpBatch = importBatchRepository.findById(request.counterpartyBatchId())
                .orElseThrow(() -> new ResourceNotFoundException("Counterparty batch not found: " + request.counterpartyBatchId()));

        if (cpBatch.getSourceSystem() != SourceSystem.COUNTERPARTY) {
            throw new ValidationException("Batch " + request.counterpartyBatchId() + " has source " +
                    cpBatch.getSourceSystem() + ", expected COUNTERPARTY.");
        }

        ImportBatch intBatch = importBatchRepository.findById(request.internalBatchId())
                .orElseThrow(() -> new ResourceNotFoundException("Internal ledger batch not found: " + request.internalBatchId()));

        if (intBatch.getSourceSystem() != SourceSystem.INTERNAL_LEDGER) {
            throw new ValidationException("Batch " + request.internalBatchId() + " has source " +
                    intBatch.getSourceSystem() + ", expected INTERNAL_LEDGER.");
        }

        List<TradeRecord> cpTrades = tradeRecordRepository.findByImportBatchIdOrderByRowNumberAsc(cpBatch.getId());
        List<TradeRecord> intTrades = tradeRecordRepository.findByImportBatchIdOrderByRowNumberAsc(intBatch.getId());

        UUID runId = UUID.randomUUID();
        Instant startTime = Instant.now();

        ReconciliationEngine.EngineOutput output = reconciliationEngine.reconcile(runId, cpTrades, intTrades);

        Instant completedTime = Instant.now();

        ReconciliationRun run = new ReconciliationRun(
                runId,
                cpBatch.getId(),
                intBatch.getId(),
                ReconciliationRunStatus.COMPLETED,
                startTime,
                completedTime,
                output.totalRecords(),
                output.matchedCount(),
                output.mismatchCount(),
                output.missingInternalCount(),
                output.missingCounterpartyCount(),
                output.duplicateCount(),
                output.exceptionCount(),
                output.matchRate(),
                "operations_user"
        );

        reconciliationRunRepository.save(run);
        reconciliationResultRepository.saveAll(output.results());
        exceptionCaseRepository.saveAll(output.exceptions());

        // Create initial audit event for every created exception case
        List<AuditEvent> initialAuditEvents = new ArrayList<>();
        for (ExceptionCase exc : output.exceptions()) {
            initialAuditEvents.add(new AuditEvent(
                    UUID.randomUUID(),
                    exc.getId(),
                    "system",
                    "EXCEPTION_CREATED",
                    null,
                    exc.getStatus().name(),
                    "Exception created during reconciliation run " + runId,
                    completedTime
            ));
        }
        if (!initialAuditEvents.isEmpty()) {
            auditEventRepository.saveAll(initialAuditEvents);
        }

        return ReconciliationRunDto.from(run);
    }

    @Transactional(readOnly = true)
    public ReconciliationRunDto getRun(UUID runId) {
        ReconciliationRun run = reconciliationRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Reconciliation run not found: " + runId));
        return ReconciliationRunDto.from(run);
    }

    @Transactional(readOnly = true)
    public Page<ReconciliationRunDto> listRuns(Pageable pageable) {
        return reconciliationRunRepository.findAllByOrderByStartedAtDesc(pageable)
                .map(ReconciliationRunDto::from);
    }

    @Transactional(readOnly = true)
    public Page<ReconciliationResultDto> getResults(
            UUID runId,
            ReconciliationResultStatus status,
            String query,
            Pageable pageable
    ) {
        if (!reconciliationRunRepository.existsById(runId)) {
            throw new ResourceNotFoundException("Reconciliation run not found: " + runId);
        }

        Page<ReconciliationResult> page = reconciliationResultRepository.findFiltered(runId, status, query, pageable);

        // Fetch exceptions linked to these results
        Map<UUID, UUID> resultToExceptionId = new HashMap<>();
        List<ExceptionCase> exceptions = exceptionCaseRepository.findByRunId(runId);
        for (ExceptionCase ec : exceptions) {
            resultToExceptionId.put(ec.getResultId(), ec.getId());
        }

        return page.map(r -> {
            TradeRecordDto cpTrade = null;
            if (r.getCounterpartyTradeId() != null) {
                cpTrade = tradeRecordRepository.findById(r.getCounterpartyTradeId())
                        .map(TradeRecordDto::from)
                        .orElse(null);
            }

            TradeRecordDto intTrade = null;
            if (r.getInternalTradeId() != null) {
                intTrade = tradeRecordRepository.findById(r.getInternalTradeId())
                        .map(TradeRecordDto::from)
                        .orElse(null);
            }

            UUID linkedExceptionId = resultToExceptionId.get(r.getId());

            return ReconciliationResultDto.from(r, objectMapper, cpTrade, intTrade, linkedExceptionId);
        });
    }
}
