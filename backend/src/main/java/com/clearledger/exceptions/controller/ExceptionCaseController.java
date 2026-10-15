package com.clearledger.exceptions.controller;

import com.clearledger.common.api.PageResponse;
import com.clearledger.exceptions.domain.ExceptionStatus;
import com.clearledger.exceptions.domain.ExceptionType;
import com.clearledger.exceptions.dto.ExceptionCaseDto;
import com.clearledger.exceptions.dto.UpdateExceptionStatusRequest;
import com.clearledger.exceptions.service.ExceptionCaseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/exceptions")
public class ExceptionCaseController {

    private final ExceptionCaseService exceptionCaseService;

    public ExceptionCaseController(ExceptionCaseService exceptionCaseService) {
        this.exceptionCaseService = exceptionCaseService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<ExceptionCaseDto>> listExceptions(
            @RequestParam(name = "status", required = false) ExceptionStatus status,
            @RequestParam(name = "type", required = false) ExceptionType type,
            @RequestParam(name = "runId", required = false) UUID runId,
            @RequestParam(name = "query", required = false) String query,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        Page<ExceptionCaseDto> cases = exceptionCaseService.listExceptions(
                status,
                type,
                runId,
                query,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return ResponseEntity.ok(PageResponse.from(cases));
    }

    @GetMapping("/{exceptionId}")
    public ResponseEntity<ExceptionCaseDto> getException(@PathVariable UUID exceptionId) {
        return ResponseEntity.ok(exceptionCaseService.getException(exceptionId));
    }

    @PatchMapping("/{exceptionId}/status")
    public ResponseEntity<ExceptionCaseDto> updateStatus(
            @PathVariable UUID exceptionId,
            @Valid @RequestBody UpdateExceptionStatusRequest request
    ) {
        return ResponseEntity.ok(exceptionCaseService.updateStatus(exceptionId, request));
    }
}
