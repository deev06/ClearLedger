package com.clearledger.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        String code,
        String message,
        List<ErrorDetail> details,
        String requestId
) {
    public ApiError(String code, String message) {
        this(code, message, null, null);
    }

    public ApiError(String code, String message, List<ErrorDetail> details) {
        this(code, message, details, null);
    }
}
