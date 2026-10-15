-- ClearLedger Schema Migration V1
-- Compliant with DOMAIN_MODEL.md

CREATE TABLE import_batch (
    id UUID PRIMARY KEY,
    source_system VARCHAR(32) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    sha256_digest VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    total_rows INT NOT NULL DEFAULT 0,
    accepted_rows INT NOT NULL DEFAULT 0,
    rejected_rows INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_import_batch_source_digest UNIQUE (source_system, sha256_digest)
);

CREATE TABLE import_row_error (
    id UUID PRIMARY KEY,
    import_batch_id UUID NOT NULL REFERENCES import_batch(id) ON DELETE CASCADE,
    row_number INT NOT NULL,
    field_name VARCHAR(64),
    error_message VARCHAR(255) NOT NULL,
    raw_data TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_import_row_error_batch ON import_row_error(import_batch_id);

CREATE TABLE trade_record (
    id UUID PRIMARY KEY,
    import_batch_id UUID NOT NULL REFERENCES import_batch(id) ON DELETE CASCADE,
    source_system VARCHAR(32) NOT NULL,
    row_number INT NOT NULL,
    trade_ref VARCHAR(64) NOT NULL,
    account_code VARCHAR(64) NOT NULL,
    instrument VARCHAR(64) NOT NULL,
    side VARCHAR(16) NOT NULL,
    quantity NUMERIC(18, 6) NOT NULL,
    price NUMERIC(18, 6) NOT NULL,
    currency VARCHAR(8) NOT NULL,
    trade_date DATE NOT NULL,
    settlement_date DATE NOT NULL,
    counterparty VARCHAR(128) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_trade_record_batch_ref ON trade_record(import_batch_id, trade_ref);
CREATE INDEX idx_trade_record_source ON trade_record(source_system);

CREATE TABLE reconciliation_run (
    id UUID PRIMARY KEY,
    counterparty_batch_id UUID NOT NULL REFERENCES import_batch(id),
    internal_batch_id UUID NOT NULL REFERENCES import_batch(id),
    status VARCHAR(32) NOT NULL,
    started_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    total_records INT NOT NULL DEFAULT 0,
    matched_count INT NOT NULL DEFAULT 0,
    mismatch_count INT NOT NULL DEFAULT 0,
    missing_internal_count INT NOT NULL DEFAULT 0,
    missing_counterparty_count INT NOT NULL DEFAULT 0,
    duplicate_count INT NOT NULL DEFAULT 0,
    exception_count INT NOT NULL DEFAULT 0,
    match_rate NUMERIC(5, 2),
    created_by VARCHAR(64) NOT NULL DEFAULT 'operations_user'
);

CREATE INDEX idx_rec_run_completed_at ON reconciliation_run(completed_at DESC);

CREATE TABLE reconciliation_result (
    id UUID PRIMARY KEY,
    run_id UUID NOT NULL REFERENCES reconciliation_run(id) ON DELETE CASCADE,
    trade_ref VARCHAR(64) NOT NULL,
    counterparty_trade_id UUID REFERENCES trade_record(id) ON DELETE SET NULL,
    internal_trade_id UUID REFERENCES trade_record(id) ON DELETE SET NULL,
    status VARCHAR(32) NOT NULL,
    mismatch_fields TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_rec_result_run_status ON reconciliation_result(run_id, status);
CREATE INDEX idx_rec_result_run_ref ON reconciliation_result(run_id, trade_ref);

CREATE TABLE exception_case (
    id UUID PRIMARY KEY,
    run_id UUID NOT NULL REFERENCES reconciliation_run(id) ON DELETE CASCADE,
    result_id UUID NOT NULL REFERENCES reconciliation_result(id) ON DELETE CASCADE,
    trade_ref VARCHAR(64) NOT NULL,
    type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    severity VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    assigned_to VARCHAR(64),
    resolution_note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_exception_case_run_status ON exception_case(run_id, status);
CREATE INDEX idx_exception_case_status_type ON exception_case(status, type);

CREATE TABLE audit_event (
    id UUID PRIMARY KEY,
    exception_case_id UUID NOT NULL REFERENCES exception_case(id) ON DELETE CASCADE,
    actor VARCHAR(64) NOT NULL DEFAULT 'operations_user',
    action VARCHAR(64) NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_event_case_created ON audit_event(exception_case_id, created_at ASC);
