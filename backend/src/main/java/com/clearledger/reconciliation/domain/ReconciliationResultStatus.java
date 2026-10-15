package com.clearledger.reconciliation.domain;

public enum ReconciliationResultStatus {
    MATCHED,
    MISMATCH,
    MISSING_INTERNAL,
    MISSING_COUNTERPARTY,
    DUPLICATE
}
