package com.clearledger.reconciliation.domain;

public record MismatchField(
        String field,
        String counterpartyValue,
        String internalValue,
        String message
) {
    public MismatchField(String field, String counterpartyValue, String internalValue) {
        this(field, counterpartyValue, internalValue, null);
    }
}
