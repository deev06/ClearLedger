package com.clearledger.exceptions.service;

import com.clearledger.audit.domain.AuditEvent;
import com.clearledger.audit.dto.AuditEventDto;
import com.clearledger.audit.repository.AuditEventRepository;
import com.clearledger.common.exception.InvalidStateTransitionException;
import com.clearledger.common.exception.ResourceNotFoundException;
import com.clearledger.common.exception.ValidationException;
import com.clearledger.exceptions.domain.ExceptionCase;
import com.clearledger.exceptions.domain.ExceptionStatus;
import com.clearledger.exceptions.domain.ExceptionType;
import com.clearledger.exceptions.dto.ExceptionCaseDto;
import com.clearledger.exceptions.dto.UpdateExceptionStatusRequest;
import com.clearledger.exceptions.repository.ExceptionCaseRepository;
import com.clearledger.reconciliation.domain.ReconciliationResult;
import com.clearledger.reconciliation.dto.ReconciliationResultDto;
import com.clearledger.reconciliation.repository.ReconciliationResultRepository;
import com.clearledger.trades.dto.TradeRecordDto;
import com.clearledger.trades.repository.TradeRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ExceptionCaseService {

    private final ExceptionCaseRepository exceptionCaseRepository;
    private final AuditEventRepository auditEventRepository;
    private final ReconciliationResultRepository reconciliationResultRepository;
    private final TradeRecordRepository tradeRecordRepository;
    private final ObjectMapper objectMapper;

    public ExceptionCaseService(
            ExceptionCaseRepository exceptionCaseRepository,
            AuditEventRepository auditEventRepository,
            ReconciliationResultRepository reconciliationResultRepository,
            TradeRecordRepository tradeRecordRepository,
            ObjectMapper objectMapper
    ) {
        this.exceptionCaseRepository = exceptionCaseRepository;
        this.auditEventRepository = auditEventRepository;
        this.reconciliationResultRepository = reconciliationResultRepository;
        this.tradeRecordRepository = tradeRecordRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<ExceptionCaseDto> listExceptions(
            ExceptionStatus status,
            ExceptionType type,
            UUID runId,
            String query,
            Pageable pageable
    ) {
        return exceptionCaseRepository.findFiltered(status, type, runId, query, pageable)
                .map(ec -> ExceptionCaseDto.from(ec, null, null));
    }

    @Transactional(readOnly = true)
    public ExceptionCaseDto getException(UUID exceptionId) {
        ExceptionCase ec = exceptionCaseRepository.findById(exceptionId)
                .orElseThrow(() -> new ResourceNotFoundException("Exception case not found: " + exceptionId));

        List<AuditEventDto> audits = auditEventRepository.findByExceptionCaseIdOrderByCreatedAtAsc(ec.getId())
                .stream()
                .map(AuditEventDto::from)
                .toList();

        ReconciliationResultDto resultDto = null;
        if (ec.getResultId() != null) {
            ReconciliationResult res = reconciliationResultRepository.findById(ec.getResultId()).orElse(null);
            if (res != null) {
                TradeRecordDto cpTrade = res.getCounterpartyTradeId() != null
                        ? tradeRecordRepository.findById(res.getCounterpartyTradeId()).map(TradeRecordDto::from).orElse(null)
                        : null;
                TradeRecordDto intTrade = res.getInternalTradeId() != null
                        ? tradeRecordRepository.findById(res.getInternalTradeId()).map(TradeRecordDto::from).orElse(null)
                        : null;
                resultDto = ReconciliationResultDto.from(res, objectMapper, cpTrade, intTrade, ec.getId());
            }
        }

        return ExceptionCaseDto.from(ec, audits, resultDto);
    }

    @Transactional
    public ExceptionCaseDto updateStatus(UUID exceptionId, UpdateExceptionStatusRequest request) {
        ExceptionCase ec = exceptionCaseRepository.findById(exceptionId)
                .orElseThrow(() -> new ResourceNotFoundException("Exception case not found: " + exceptionId));

        ExceptionStatus currentStatus = ec.getStatus();
        ExceptionStatus targetStatus = request.status();

        if (currentStatus == targetStatus) {
            // No-op or update notes only
            if (request.note() != null && !request.note().isBlank()) {
                ec.setResolutionNote(request.note().trim());
            }
            if (request.assignedTo() != null) {
                ec.setAssignedTo(request.assignedTo().trim());
            }
            ec.setUpdatedAt(Instant.now());
            exceptionCaseRepository.save(ec);
            return getException(exceptionId);
        }

        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new InvalidStateTransitionException(
                    "Invalid transition: cannot move exception case from " + currentStatus + " to " + targetStatus
            );
        }

        if (targetStatus == ExceptionStatus.RESOLVED) {
            if (request.note() == null || request.note().trim().length() < 5) {
                throw new ValidationException("Resolution requires a meaningful note of at least 5 characters.");
            }
        }

        ec.setStatus(targetStatus);
        Instant now = Instant.now();
        ec.setUpdatedAt(now);

        if (request.note() != null && !request.note().isBlank()) {
            ec.setResolutionNote(request.note().trim());
        }
        if (request.assignedTo() != null) {
            ec.setAssignedTo(request.assignedTo().trim());
        }

        exceptionCaseRepository.save(ec);

        AuditEvent audit = new AuditEvent(
                UUID.randomUUID(),
                ec.getId(),
                "operations_user",
                "STATUS_CHANGE",
                currentStatus.name(),
                targetStatus.name(),
                request.note() != null ? request.note().trim() : "Status updated to " + targetStatus,
                now
        );
        auditEventRepository.save(audit);

        return getException(exceptionId);
    }
}
