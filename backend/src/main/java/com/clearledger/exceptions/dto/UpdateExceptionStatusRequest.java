package com.clearledger.exceptions.dto;

import com.clearledger.exceptions.domain.ExceptionStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateExceptionStatusRequest(
        @NotNull(message = "status is required")
        ExceptionStatus status,

        String note,

        String assignedTo
) {}
