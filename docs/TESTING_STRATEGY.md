# Testing Strategy

## Unit tests — highest priority

### CSV parsing/validation
- Valid header and normal rows.
- Case/whitespace normalization.
- Missing required header.
- Empty required fields.
- Invalid side/date/decimal/currency.
- Negative or invalid quantity; negative price.
- CSV values with quoting/commas handled by a real CSV library.
- Mixed valid and invalid rows preserve row numbers and accepted/rejected counts.

### Reconciliation matching engine
- One record per side with all fields equal => `MATCHED`.
- Price mismatch only.
- Quantity, currency, date, account, and instrument mismatches.
- Counterparty row absent internally => `MISSING_INTERNAL`.
- Internal row absent from counterparty file => `MISSING_COUNTERPARTY`.
- Duplicate key on one side => duplicate result; never silently select one record.
- Duplicate key on both sides.
- Decimal scale differences such as 10.0 and 10.000 compare consistently.
- Deterministic ordering independent of database insertion order.
- Empty datasets and no-match case.

### Exception lifecycle
- Every allowed state transition.
- Invalid transitions rejected.
- `RESOLVED` requires a valid note.
- Audit event written on every successful change.
- State change and audit event roll back together on persistence failure.

## Integration/API tests

- Health route.
- Import valid CSV, invalid file, malformed header, oversized file, mixed valid/invalid rows.
- Duplicate content upload for a given source doesn't create duplicate rows.
- Same file digest uploaded for the other source is allowed because source differs.
- Can't reconcile two batches from the same source system.
- Reconciliation produces expected persisted results and summary values.
- Invalid/missing IDs return predictable `4xx` responses.
- Filters and pagination are stable.
- Dashboard response agrees with persisted data.

Use PostgreSQL-backed integration tests for SQL-specific behavior. Testcontainers is preferred if the host/Docker setup supports it; otherwise document an explicit local PostgreSQL test profile. Don't silently replace SQL integration coverage with mocks.

## Frontend checks

- TypeScript strict check and lint pass.
- Empty dashboard state is honest.
- Failed API calls show a recoverable error rather than stale fake data.
- Upload rejects unsupported formats and shows row counts when API returns them.
- Filters/page navigation are wired to real API state.
- Exception transition requires confirmation/note as defined.
- Keyboard focus, reduced motion, and narrow viewport tested manually or with automation.

## Fixture acceptance

Create automated assertions for the included fixtures. Expected result groups: 8 unique trade-reference groups; 3 matched, 2 mismatch groups, 1 missing-internal, 1 missing-counterparty, 1 duplicate group. Field-level exception count is determined by the exact fixture contents and should be asserted in tests. The dataset guide describes the specific planned data conditions.

If you change fixture records, update the expected counts in tests and documentation.
