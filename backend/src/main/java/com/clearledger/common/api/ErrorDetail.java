package com.clearledger.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorDetail(
        String field,
        String message,
        Integer row
) {
    public ErrorDetail(String field, String message) {
        this(field, message, null);
    }
}
