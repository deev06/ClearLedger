# API Contract — Initial Version

Prefix: `/api/v1`. All payloads use JSON except CSV uploads. Use DTOs and ISO-8601 date/time strings. Return meaningful HTTP status codes and a common error envelope.

## Error envelope

```json
{
  "code": "VALIDATION_ERROR",
  "message": "The uploaded file contains invalid rows.",
  "details": [
    { "field": "quantity", "message": "Must be greater than zero.", "row": 4 }
  ],
  "requestId": "optional-correlation-id"
}
```

Do not leak stack traces, SQL, environment variables, or secrets in API errors.

## Health

`GET /api/v1/health`

Response: `{ "status": "UP", "application": "clearledger" }`. Database health can be added as a separate indicator if implemented accurately.

## Imports

`POST /api/v1/imports`

- Content type: `multipart/form-data`
- Parts: `file` (CSV), `sourceSystem` (`COUNTERPARTY` or `INTERNAL_LEDGER`)
- Return the import batch, row counts, and row-level errors where available.
- Same SHA-256 digest + same source must not create duplicate imported records. Return the existing batch with a clear duplicate/reused indication or a documented `409` response; choose one behavior and document it.

`GET /api/v1/imports?page=0&size=20&sourceSystem=COUNTERPARTY`

- Paginated import batch list.

`GET /api/v1/imports/{batchId}`

- Batch detail and any persisted validation errors.

## Reconciliation

`POST /api/v1/reconciliation-runs`

Request:

```json
{
  "counterpartyBatchId": "uuid",
  "internalBatchId": "uuid"
}
```

Response: run ID, status, start/finish timestamps, total result count, match count, exception count, and match rate when defined. Validate that one batch for each correct source system is supplied.

`GET /api/v1/reconciliation-runs?page=0&size=20`

`GET /api/v1/reconciliation-runs/{runId}`

`GET /api/v1/reconciliation-runs/{runId}/results?page=0&size=50&status=MISMATCH&query=TRD-1001`

Filters are optional. Results must have deterministic ordering, pagination metadata, status, trade reference, field differences, and linked exception IDs where applicable.

## Exceptions

`GET /api/v1/exceptions?page=0&size=20&status=OPEN&type=PRICE_MISMATCH&query=TRD-1001`

`GET /api/v1/exceptions/{exceptionId}`

Returns case details, source/internal field values where available, resolution state, and chronological audit events.

`PATCH /api/v1/exceptions/{exceptionId}/status`

Request:

```json
{
  "status": "IN_REVIEW",
  "note": "Investigating price discrepancy with source statement."
}
```

Validate lifecycle transition. For `RESOLVED`, require a non-empty meaningful note. Persist state update and audit event atomically.

## Dashboard

`GET /api/v1/dashboard/summary`

Provide only server-calculated values and explicitly defined time windows. Include latest run, totals, matched count, open exception count, recent-run data, and available source data. Empty values should be zero/null consistently, not fabricated.

## API implementation rules

- Use consistent response types, HTTP statuses, pagination envelopes, and global exception handling.
- Keep import/upload limits configurable, with a safe default (for example 5 MB for demo CSV files).
- Validate file extension and parse the content; extension alone is not enough.
- Sanitize filenames for display and never use them as filesystem paths.
- Consider request size and CSV row count limits.
- Add API tests for happy paths, malformed files, wrong source/batch combinations, invalid state transitions, and missing IDs.
