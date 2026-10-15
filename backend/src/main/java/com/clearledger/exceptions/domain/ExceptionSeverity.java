package com.clearledger.exceptions.domain;

public enum ExceptionSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL;

    public static ExceptionSeverity forType(ExceptionType type) {
        return switch (type) {
            case DUPLICATE_RECORD, INVALID_RECORD -> CRITICAL;
            case MISSING_INTERNAL, MISSING_COUNTERPARTY -> HIGH;
            case AMOUNT_MISMATCH, QUANTITY_MISMATCH, PRICE_MISMATCH -> HIGH;
            case DATE_MISMATCH, CURRENCY_MISMATCH, INSTRUMENT_MISMATCH, ACCOUNT_MISMATCH -> MEDIUM;
        };
    }
}
