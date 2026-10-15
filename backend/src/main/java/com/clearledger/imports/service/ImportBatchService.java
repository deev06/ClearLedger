package com.clearledger.imports.service;

import com.clearledger.common.exception.ResourceNotFoundException;
import com.clearledger.common.exception.ValidationException;
import com.clearledger.imports.domain.ImportBatch;
import com.clearledger.imports.domain.ImportBatchStatus;
import com.clearledger.imports.domain.ImportRowError;
import com.clearledger.imports.domain.SourceSystem;
import com.clearledger.imports.dto.ImportBatchDto;
import com.clearledger.imports.dto.ImportRowErrorDto;
import com.clearledger.imports.repository.ImportBatchRepository;
import com.clearledger.imports.repository.ImportRowErrorRepository;
import com.clearledger.trades.domain.TradeRecord;
import com.clearledger.trades.repository.TradeRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ImportBatchService {

    private static final Logger log = LoggerFactory.getLogger(ImportBatchService.class);

    private final ImportBatchRepository importBatchRepository;
    private final ImportRowErrorRepository importRowErrorRepository;
    private final TradeRecordRepository tradeRecordRepository;
    private final CsvParserService csvParserService;

    public ImportBatchService(
            ImportBatchRepository importBatchRepository,
            ImportRowErrorRepository importRowErrorRepository,
            TradeRecordRepository tradeRecordRepository,
            CsvParserService csvParserService
    ) {
        this.importBatchRepository = importBatchRepository;
        this.importRowErrorRepository = importRowErrorRepository;
        this.tradeRecordRepository = tradeRecordRepository;
        this.csvParserService = csvParserService;
    }

    @Transactional
    public ImportBatchDto importCsv(MultipartFile file, SourceSystem sourceSystem) {
        if (file == null || file.isEmpty()) {
            throw new ValidationException("Uploaded file cannot be empty.");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            originalFilename = "upload.csv";
        }
        // Sanitize filename for display
        originalFilename = originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception e) {
            throw new ValidationException("Unable to read uploaded file: " + e.getMessage());
        }

        String sha256Digest = calculateSha256(bytes);

        // Check for duplicate import
        Optional<ImportBatch> existing = importBatchRepository.findBySourceSystemAndSha256Digest(sourceSystem, sha256Digest);
        if (existing.isPresent()) {
            ImportBatch batch = existing.get();
            log.info("Duplicate file detected for source {} with digest {}. Returning existing batch {}.",
                    sourceSystem, sha256Digest, batch.getId());
            List<ImportRowErrorDto> errors = importRowErrorRepository
                    .findByImportBatchIdOrderByRowNumberAsc(batch.getId())
                    .stream()
                    .map(ImportRowErrorDto::from)
                    .toList();
            return ImportBatchDto.from(batch, true, errors);
        }

        UUID batchId = UUID.randomUUID();

        // Parse and validate rows
        CsvParserService.ParseResult parseResult;
        try (InputStream is = file.getInputStream()) {
            parseResult = csvParserService.parse(is, batchId, sourceSystem);
        } catch (ValidationException ve) {
            throw ve;
        } catch (Exception e) {
            throw new ValidationException("Failed to process CSV file: " + e.getMessage());
        }

        ImportBatchStatus status;
        if (parseResult.rowErrors().isEmpty()) {
            status = ImportBatchStatus.COMPLETED;
        } else if (parseResult.validRecords().isEmpty()) {
            status = ImportBatchStatus.FAILED;
        } else {
            status = ImportBatchStatus.COMPLETED_WITH_ERRORS;
        }

        ImportBatch batch = new ImportBatch(
                batchId,
                sourceSystem,
                originalFilename,
                sha256Digest,
                status,
                parseResult.totalRows(),
                parseResult.validRecords().size(),
                parseResult.rowErrors().size(),
                Instant.now()
        );

        importBatchRepository.save(batch);

        if (!parseResult.validRecords().isEmpty()) {
            tradeRecordRepository.saveAll(parseResult.validRecords());
        }

        if (!parseResult.rowErrors().isEmpty()) {
            importRowErrorRepository.saveAll(parseResult.rowErrors());
        }

        List<ImportRowErrorDto> errorDtos = parseResult.rowErrors().stream()
                .map(ImportRowErrorDto::from)
                .toList();

        return ImportBatchDto.from(batch, false, errorDtos);
    }

    @Transactional(readOnly = true)
    public ImportBatchDto getBatch(UUID batchId) {
        ImportBatch batch = importBatchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Import batch not found: " + batchId));

        List<ImportRowErrorDto> errors = importRowErrorRepository
                .findByImportBatchIdOrderByRowNumberAsc(batch.getId())
                .stream()
                .map(ImportRowErrorDto::from)
                .toList();

        return ImportBatchDto.from(batch, false, errors);
    }

    @Transactional(readOnly = true)
    public Page<ImportBatchDto> listBatches(SourceSystem sourceSystem, Pageable pageable) {
        Page<ImportBatch> page = (sourceSystem != null)
                ? importBatchRepository.findBySourceSystem(sourceSystem, pageable)
                : importBatchRepository.findAll(pageable);

        return page.map(b -> ImportBatchDto.from(b, false, null));
    }

    @Transactional(readOnly = true)
    public List<ImportRowErrorDto> getBatchErrors(UUID batchId) {
        if (!importBatchRepository.existsById(batchId)) {
            throw new ResourceNotFoundException("Import batch not found: " + batchId);
        }
        return importRowErrorRepository.findByImportBatchIdOrderByRowNumberAsc(batchId)
                .stream()
                .map(ImportRowErrorDto::from)
                .toList();
    }

    private String calculateSha256(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 algorithm unavailable", e);
        }
    }
}
