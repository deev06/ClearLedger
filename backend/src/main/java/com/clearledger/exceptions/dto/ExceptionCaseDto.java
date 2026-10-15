package com.clearledger.exceptions.dto;

import com.clearledger.audit.dto.AuditEventDto;
import com.clearledger.exceptions.domain.ExceptionCase;
import com.clearledger.exceptions.domain.ExceptionSeverity;
import com.clearledger.exceptions.domain.ExceptionStatus;
import com.clearledger.exceptions.domain.ExceptionType;
import com.clearledger.reconciliation.dto.ReconciliationResultDto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ExceptionCaseDto(
        UUID id,
        UUID runId,
        UUID resultId,
        String tradeRef,
        ExceptionType type,
        ExceptionStatus status,
        ExceptionSeverity severity,
        String assignedTo,
        String resolutionNote,
        Instant createdAt,
        Instant updatedAt,
        List<AuditEventDto> auditEvents,
        ReconciliationResultDto result
) {
    public static ExceptionCaseDto from(
            ExceptionCase entity,
            List<AuditEventDto> auditEvents,
            ReconciliationResultDto result
    ) {
        return new ExceptionCaseDto(
                entity.getId(),
                entity.getRunId(),
                entity.getResultId(),
                entity.getTradeRef(),
                entity.getType(),
                entity.getStatus(),
                entity.getSeverity(),
                entity.getAssignedTo(),
                entity.getResolutionNote(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                auditEvents != null ? auditEvents : List.of(),
                result
        );
    }
}
