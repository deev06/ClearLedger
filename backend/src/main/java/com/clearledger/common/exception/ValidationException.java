package com.clearledger.common.exception;

import com.clearledger.common.api.ErrorDetail;
import java.util.List;

public class ValidationException extends RuntimeException {
    private final List<ErrorDetail> details;

    public ValidationException(String message) {
        super(message);
        this.details = List.of();
    }

    public ValidationException(String message, List<ErrorDetail> details) {
        super(message);
        this.details = details != null ? details : List.of();
    }

    public List<ErrorDetail> getDetails() {
        return details;
    }
}
