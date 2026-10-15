package com.clearledger.exceptions;

import com.clearledger.audit.domain.AuditEvent;
import com.clearledger.audit.repository.AuditEventRepository;
import com.clearledger.common.exception.InvalidStateTransitionException;
import com.clearledger.common.exception.ValidationException;
import com.clearledger.exceptions.domain.ExceptionCase;
import com.clearledger.exceptions.domain.ExceptionSeverity;
import com.clearledger.exceptions.domain.ExceptionStatus;
import com.clearledger.exceptions.domain.ExceptionType;
import com.clearledger.exceptions.dto.ExceptionCaseDto;
import com.clearledger.exceptions.dto.UpdateExceptionStatusRequest;
import com.clearledger.exceptions.repository.ExceptionCaseRepository;
import com.clearledger.exceptions.service.ExceptionCaseService;
import com.clearledger.reconciliation.repository.ReconciliationResultRepository;
import com.clearledger.trades.repository.TradeRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExceptionCaseServiceTest {

    private ExceptionCaseRepository exceptionCaseRepository;
    private AuditEventRepository auditEventRepository;
    private ReconciliationResultRepository reconciliationResultRepository;
    private TradeRecordRepository tradeRecordRepository;
    private ExceptionCaseService exceptionCaseService;

    private UUID exceptionId;
    private ExceptionCase sampleCase;

    @BeforeEach
    void setUp() {
        exceptionCaseRepository = mock(ExceptionCaseRepository.class);
        auditEventRepository = mock(AuditEventRepository.class);
        reconciliationResultRepository = mock(ReconciliationResultRepository.class);
        tradeRecordRepository = mock(TradeRecordRepository.class);

        exceptionCaseService = new ExceptionCaseService(
                exceptionCaseRepository,
                auditEventRepository,
                reconciliationResultRepository,
                tradeRecordRepository,
                new ObjectMapper()
        );

        exceptionId = UUID.randomUUID();
        sampleCase = new ExceptionCase(
                exceptionId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "TRD-1002",
                ExceptionType.PRICE_MISMATCH,
                ExceptionStatus.OPEN,
                ExceptionSeverity.HIGH,
                null,
                null,
                Instant.now(),
                Instant.now()
        );
        when(exceptionCaseRepository.findById(exceptionId)).thenReturn(Optional.of(sampleCase));
        when(auditEventRepository.findByExceptionCaseIdOrderByCreatedAtAsc(exceptionId)).thenReturn(List.of());
    }

    @Test
    @DisplayName("Should successfully transition OPEN -> IN_REVIEW and append audit record")
    void testTransitionOpenToInReview() {
        UpdateExceptionStatusRequest req = new UpdateExceptionStatusRequest(
                ExceptionStatus.IN_REVIEW, "Assigned for manual confirmation", "analyst_1"
        );

        ExceptionCaseDto result = exceptionCaseService.updateStatus(exceptionId, req);

        assertEquals(ExceptionStatus.IN_REVIEW, result.status());
        assertEquals("Assigned for manual confirmation", sampleCase.getResolutionNote());
        assertEquals("analyst_1", sampleCase.getAssignedTo());

        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditEventRepository).save(captor.capture());
        AuditEvent audit = captor.getValue();
        assertEquals("OPEN", audit.getFromStatus());
        assertEquals("IN_REVIEW", audit.getToStatus());
        assertEquals("Assigned for manual confirmation", audit.getNote());
    }

    @Test
    @DisplayName("Should reject invalid transition OPEN -> REOPENED with InvalidStateTransitionException")
    void testInvalidTransition() {
        UpdateExceptionStatusRequest req = new UpdateExceptionStatusRequest(
                ExceptionStatus.REOPENED, "Trying to reopen an open item", null
        );

        assertThrows(InvalidStateTransitionException.class, () ->
                exceptionCaseService.updateStatus(exceptionId, req));

        verify(auditEventRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should require at least 5 meaningful characters in note when resolving")
    void testResolveRequiresMeaningfulNote() {
        sampleCase.setStatus(ExceptionStatus.IN_REVIEW);

        UpdateExceptionStatusRequest blankNoteReq = new UpdateExceptionStatusRequest(
                ExceptionStatus.RESOLVED, "   ", null
        );
        ValidationException ex1 = assertThrows(ValidationException.class, () ->
                exceptionCaseService.updateStatus(exceptionId, blankNoteReq));
        assertTrue(ex1.getMessage().contains("at least 5 characters"));

        UpdateExceptionStatusRequest shortNoteReq = new UpdateExceptionStatusRequest(
                ExceptionStatus.RESOLVED, "done", null
        );
        ValidationException ex2 = assertThrows(ValidationException.class, () ->
                exceptionCaseService.updateStatus(exceptionId, shortNoteReq));
        assertTrue(ex2.getMessage().contains("at least 5 characters"));

        verify(auditEventRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should allow transition IN_REVIEW -> RESOLVED with valid explanation note")
    void testValidResolution() {
        sampleCase.setStatus(ExceptionStatus.IN_REVIEW);

        UpdateExceptionStatusRequest validReq = new UpdateExceptionStatusRequest(
                ExceptionStatus.RESOLVED, "Price discrepancy verified against broker feed", null
        );

        ExceptionCaseDto result = exceptionCaseService.updateStatus(exceptionId, validReq);

        assertEquals(ExceptionStatus.RESOLVED, result.status());
        verify(auditEventRepository).save(any(AuditEvent.class));
    }
}
