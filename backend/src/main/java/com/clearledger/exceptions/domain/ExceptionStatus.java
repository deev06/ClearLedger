package com.clearledger.exceptions.domain;

import java.util.Set;

public enum ExceptionStatus {
    OPEN,
    IN_REVIEW,
    RESOLVED,
    REOPENED;

    public boolean canTransitionTo(ExceptionStatus target) {
        if (target == null) return false;
        return switch (this) {
            case OPEN -> target == IN_REVIEW || target == RESOLVED;
            case IN_REVIEW -> target == RESOLVED || target == OPEN;
            case RESOLVED -> target == REOPENED;
            case REOPENED -> target == IN_REVIEW || target == RESOLVED;
        };
    }
}
