package com.clearledger.imports.controller;

import com.clearledger.common.api.PageResponse;
import com.clearledger.imports.domain.SourceSystem;
import com.clearledger.imports.dto.ImportBatchDto;
import com.clearledger.imports.dto.ImportRowErrorDto;
import com.clearledger.imports.service.ImportBatchService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/imports")
public class ImportBatchController {

    private final ImportBatchService importBatchService;

    public ImportBatchController(ImportBatchService importBatchService) {
        this.importBatchService = importBatchService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportBatchDto> importCsv(
            @RequestParam("file") MultipartFile file,
            @RequestParam("sourceSystem") SourceSystem sourceSystem
    ) {
        ImportBatchDto result = importBatchService.importCsv(file, sourceSystem);
        HttpStatus status = result.duplicate() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(result);
    }

    @GetMapping
    public ResponseEntity<PageResponse<ImportBatchDto>> listBatches(
            @RequestParam(name = "sourceSystem", required = false) SourceSystem sourceSystem,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        Page<ImportBatchDto> batches = importBatchService.listBatches(
                sourceSystem,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return ResponseEntity.ok(PageResponse.from(batches));
    }

    @GetMapping("/{batchId}")
    public ResponseEntity<ImportBatchDto> getBatch(@PathVariable UUID batchId) {
        return ResponseEntity.ok(importBatchService.getBatch(batchId));
    }

    @GetMapping("/{batchId}/errors")
    public ResponseEntity<List<ImportRowErrorDto>> getBatchErrors(@PathVariable UUID batchId) {
        return ResponseEntity.ok(importBatchService.getBatchErrors(batchId));
    }
}
