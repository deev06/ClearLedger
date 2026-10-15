package com.clearledger.imports.dto;

import com.clearledger.imports.domain.ImportBatch;
import com.clearledger.imports.domain.ImportBatchStatus;
import com.clearledger.imports.domain.SourceSystem;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ImportBatchDto(
        UUID id,
        SourceSystem sourceSystem,
        String originalFilename,
        String sha256Digest,
        ImportBatchStatus status,
        int totalRows,
        int acceptedRows,
        int rejectedRows,
        boolean duplicate,
        Instant createdAt,
        List<ImportRowErrorDto> errors
) {
    public static ImportBatchDto from(ImportBatch entity, boolean isDuplicate, List<ImportRowErrorDto> errors) {
        return new ImportBatchDto(
                entity.getId(),
                entity.getSourceSystem(),
                entity.getOriginalFilename(),
                entity.getSha256Digest(),
                entity.getStatus(),
                entity.getTotalRows(),
                entity.getAcceptedRows(),
                entity.getRejectedRows(),
                isDuplicate,
                entity.getCreatedAt(),
                errors != null ? errors : List.of()
        );
    }
}
