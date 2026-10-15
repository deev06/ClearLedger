package com.clearledger.audit.dto;

import com.clearledger.audit.domain.AuditEvent;
import java.time.Instant;
import java.util.UUID;

public record AuditEventDto(
        UUID id,
        UUID exceptionCaseId,
        String actor,
        String action,
        String fromStatus,
        String toStatus,
        String note,
        Instant createdAt
) {
    public static AuditEventDto from(AuditEvent entity) {
        return new AuditEventDto(
                entity.getId(),
                entity.getExceptionCaseId(),
                entity.getActor(),
                entity.getAction(),
                entity.getFromStatus(),
                entity.getToStatus(),
                entity.getNote(),
                entity.getCreatedAt()
        );
    }
}
