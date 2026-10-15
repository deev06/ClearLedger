package com.clearledger.imports.dto;

import com.clearledger.imports.domain.ImportRowError;
import java.time.Instant;
import java.util.UUID;

public record ImportRowErrorDto(
        UUID id,
        UUID importBatchId,
        int rowNumber,
        String fieldName,
        String errorMessage,
        String rawData,
        Instant createdAt
) {
    public static ImportRowErrorDto from(ImportRowError entity) {
        return new ImportRowErrorDto(
                entity.getId(),
                entity.getImportBatchId(),
                entity.getRowNumber(),
                entity.getFieldName(),
                entity.getErrorMessage(),
                entity.getRawData(),
                entity.getCreatedAt()
        );
    }
}
