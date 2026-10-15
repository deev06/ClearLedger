package com.clearledger.reconciliation.controller;

import com.clearledger.common.api.PageResponse;
import com.clearledger.reconciliation.domain.ReconciliationResultStatus;
import com.clearledger.reconciliation.dto.CreateReconciliationRunRequest;
import com.clearledger.reconciliation.dto.ReconciliationResultDto;
import com.clearledger.reconciliation.dto.ReconciliationRunDto;
import com.clearledger.reconciliation.service.ReconciliationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reconciliation-runs")
public class ReconciliationController {

    private final ReconciliationService reconciliationService;

    public ReconciliationController(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @PostMapping
    public ResponseEntity<ReconciliationRunDto> createRun(@Valid @RequestBody CreateReconciliationRunRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reconciliationService.createRun(request));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ReconciliationRunDto>> listRuns(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        Page<ReconciliationRunDto> runs = reconciliationService.listRuns(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "startedAt"))
        );
        return ResponseEntity.ok(PageResponse.from(runs));
    }

    @GetMapping("/{runId}")
    public ResponseEntity<ReconciliationRunDto> getRun(@PathVariable UUID runId) {
        return ResponseEntity.ok(reconciliationService.getRun(runId));
    }

    @GetMapping("/{runId}/results")
    public ResponseEntity<PageResponse<ReconciliationResultDto>> getResults(
            @PathVariable UUID runId,
            @RequestParam(name = "status", required = false) ReconciliationResultStatus status,
            @RequestParam(name = "query", required = false) String query,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "50") int size
    ) {
        Page<ReconciliationResultDto> results = reconciliationService.getResults(
                runId,
                status,
                query,
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "tradeRef"))
        );
        return ResponseEntity.ok(PageResponse.from(results));
    }
}
