package com.clearledger.reconciliation.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateReconciliationRunRequest(
        @NotNull(message = "counterpartyBatchId is required")
        UUID counterpartyBatchId,

        @NotNull(message = "internalBatchId is required")
        UUID internalBatchId
) {}
