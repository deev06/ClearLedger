package com.clearledger.imports.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "import_row_error")
public class ImportRowError {

    @Id
    private UUID id;

    @Column(name = "import_batch_id", nullable = false)
    private UUID importBatchId;

    @Column(name = "row_number", nullable = false)
    private int rowNumber;

    @Column(name = "field_name", length = 64)
    private String fieldName;

    @Column(name = "error_message", nullable = false)
    private String errorMessage;

    @Column(name = "raw_data", columnDefinition = "TEXT")
    private String rawData;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public ImportRowError() {
    }

    public ImportRowError(UUID id, UUID importBatchId, int rowNumber, String fieldName,
                          String errorMessage, String rawData, Instant createdAt) {
        this.id = id;
        this.importBatchId = importBatchId;
        this.rowNumber = rowNumber;
        this.fieldName = fieldName;
        this.errorMessage = errorMessage;
        this.rawData = rawData;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getImportBatchId() {
        return importBatchId;
    }

    public void setImportBatchId(UUID importBatchId) {
        this.importBatchId = importBatchId;
    }

    public int getRowNumber() {
        return rowNumber;
    }

    public void setRowNumber(int rowNumber) {
        this.rowNumber = rowNumber;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getRawData() {
        return rawData;
    }

    public void setRawData(String rawData) {
        this.rawData = rawData;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
