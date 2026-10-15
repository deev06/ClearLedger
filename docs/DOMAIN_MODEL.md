# Domain Model and Reconciliation Rules

## Core vocabulary

- **Source system:** `COUNTERPARTY` or `INTERNAL_LEDGER`.
- **Import batch:** one uploaded CSV, its digest, source, status, row counts, and timestamps.
- **Trade record:** normalized row imported from a source.
- **Reconciliation run:** deterministic comparison of an internal batch and a counterparty batch.
- **Reconciliation result:** result for a unique business trade reference (or ambiguous group).
- **Exception case:** actionable mismatch/missing/duplicate/invalid issue.
- **Audit event:** append-only record of an exception state change or resolution action.

## CSV fields

Required header columns (exact labels are case-insensitive after trimming):

`trade_ref,account_code,instrument,side,quantity,price,currency,trade_date,settlement_date,counterparty`

- `trade_ref`: non-empty business reference; not guaranteed unique within a file.
- `account_code`: non-empty account label from synthetic dataset.
- `instrument`: e.g. `ACME`, `NOVA`, or `UST10Y` synthetic identifiers.
- `side`: `BUY` or `SELL`.
- `quantity`: positive decimal, scale up to 6 places.
- `price`: non-negative decimal, scale up to 6 places.
- `currency`: uppercase ISO-like 3-character currency code; sample data is synthetic and amounts are not real quotes.
- `trade_date`, `settlement_date`: ISO `YYYY-MM-DD`.
- `counterparty`: non-empty label.

Trim strings; normalize `trade_ref`, `account_code`, `instrument`, `side`, `currency`, and `counterparty` to a consistent comparison representation without corrupting the display version. Document case-normalization choices.

## Suggested entities

### `import_batch`
- `id` UUID primary key
- `source_system` enum
- `original_filename` (sanitized, length-limited)
- `sha256_digest`
- `status`: `COMPLETED`, `COMPLETED_WITH_ERRORS`, `FAILED`
- `total_rows`, `accepted_rows`, `rejected_rows`
- `created_at` UTC timestamp
- Unique constraint: `(source_system, sha256_digest)`

### `trade_record`
- `id` UUID
- `import_batch_id` foreign key
- `source_system`
- `row_number`
- `trade_ref`, `account_code`, `instrument`, `side`, `quantity`, `price`, `currency`, `trade_date`, `settlement_date`, `counterparty`
- `created_at`
- Indexes on `(import_batch_id, trade_ref)` and appropriate reconciliation filters.
- Do not unique-constrain `trade_ref` alone because duplicate inputs must be detected and surfaced.

### `reconciliation_run`
- `id` UUID
- `counterparty_batch_id`, `internal_batch_id`
- `status`: `COMPLETED`, `FAILED`
- `started_at`, `completed_at`
- summary counts (or calculate counts from results consistently)
- `created_by` can be a demo actor label until real auth exists.

### `reconciliation_result`
- `id` UUID
- `run_id` foreign key
- `trade_ref` (may be ambiguous)
- optional `counterparty_trade_id` and `internal_trade_id`
- `status`: `MATCHED`, `MISMATCH`, `MISSING_INTERNAL`, `MISSING_COUNTERPARTY`, `DUPLICATE`
- `mismatch_fields` structured JSON or normalized child rows; pick one and explain why
- Unique semantics should prevent duplicate results for the same business-key group per run.

### `exception_case`
- `id` UUID
- `run_id`, `result_id` foreign keys
- `type`: `MISSING_INTERNAL`, `MISSING_COUNTERPARTY`, `AMOUNT_MISMATCH`, `QUANTITY_MISMATCH`, `PRICE_MISMATCH`, `CURRENCY_MISMATCH`, `DATE_MISMATCH`, `ACCOUNT_MISMATCH`, `INSTRUMENT_MISMATCH`, `DUPLICATE_RECORD`, `INVALID_RECORD`
- `status`: `OPEN`, `IN_REVIEW`, `RESOLVED`, `REOPENED`
- `severity`: derived/documented from type; don't imply regulated risk scoring
- `assigned_to` optional demo owner
- `resolution_note` optional
- `created_at`, `updated_at`

### `audit_event`
- `id` UUID
- `exception_case_id` foreign key
- `actor` (demo user label until authentication exists)
- `action`, `from_status`, `to_status`, `note`, `created_at` UTC instant
- append-only: application code must not edit or delete past events.

A CSV row that fails validation can either be recorded as a row-level import error associated with the batch or, if this model is too large for the first slice, represented in the import response and persisted in an `import_row_error` table in a later step. Pick one implementation and document it; do not silently drop rejected rows.

## Reconciliation algorithm

1. User selects exactly one counterparty batch and one internal batch.
2. Load accepted records from both batches and normalize comparison keys.
3. Group records separately by normalized `trade_ref`.
4. Take the union of all keys from both sides, in deterministic sorted order.
5. For each trade reference:
   - First, if more than one record exists on either side, emit one `DUPLICATE` result with `DUPLICATE_RECORD` exception; do not arbitrarily pair records. This takes precedence even if the opposite side has no row, because the duplicate makes the key ambiguous.
   - Otherwise, if no record exists on one side, emit `MISSING_INTERNAL` or `MISSING_COUNTERPARTY` result and exception.
   - Exactly one record per side: compare configured fields: `account_code`, `instrument`, `side`, `quantity`, `price`, `currency`, `trade_date`, `settlement_date`, `counterparty`.
   - If all compared values agree under the documented normalization/decimal rules: `MATCHED`.
   - If one or more fields differ: `MISMATCH`, with field-level difference records and one exception per differing field (or a single case covering the differences; choose one approach and document it consistently).
6. Persist the run, results, exceptions, and summary in one transaction. If it fails, roll back all run results and mark/report failure consistently. Avoid a half-complete successful run.
7. Re-run against the same batches is allowed; each run gets a distinct ID and deterministic results. Prevent duplicate initiation only if simultaneous requests would cause harmful duplicate work.

## Decimal comparisons

Use `BigDecimal.compareTo` or canonical scale-normalized comparisons. Do not compare floating-point prices/quantities. Decide whether trailing zeros are semantically equal (`1.0` equals `1.000`) and test it. Exact amount equality is the MVP rule; tolerance rules can be configurable in an advanced phase.

## Exception lifecycle

Allowed transitions:

- `OPEN` -> `IN_REVIEW` or `RESOLVED`
- `IN_REVIEW` -> `RESOLVED` or `OPEN`
- `RESOLVED` -> `REOPENED`
- `REOPENED` -> `IN_REVIEW` or `RESOLVED`

Every transition requires a valid requested state; resolution requires a meaningful note (at least 5 non-whitespace characters). Persist status and append audit event atomically. Do not accept arbitrary status strings.

## Summary definitions

- `totalResults`: number of result groups in the selected run.
- `matchedCount`: results with `MATCHED` status.
- `exceptionCount`: number of exception cases created for the run, not the number of unique trade references.
- `openExceptionCount`: exception cases whose status is not `RESOLVED`.
- `matchRate`: `matchedCount / totalResults * 100`, only when `totalResults > 0`; otherwise return null or omit and show an honest empty state. Clearly document denominator and rounding.
