# Synthetic Dataset Guide

These CSVs are synthetic portfolio fixtures. They are not based on actual trades or any real financial institution. Keep the exact header format:

`trade_ref,account_code,instrument,side,quantity,price,currency,trade_date,settlement_date,counterparty`

## Intended fixture behavior

The two supplied files are designed to cover 8 unique trade-reference groups:

- 3 should match.
- 2 should have field mismatches.
- 1 appears only in the counterparty file (missing internal).
- 1 appears only in the internal ledger (missing counterparty).
- 1 trade reference is duplicated on one source side and must be flagged as ambiguous.

That yields 8 unique reference groups; exact exception-case count is determined by the discrepancy fields and the implemented exception model. Assert expected values with tests after implementing the fixtures.

## Import behavior expectations

- Header names are trimmed and interpreted case-insensitively.
- Blank file, missing required header, invalid decimal/date, unsupported side, and missing required values must return useful validation errors.
- Preserve CSV row numbers for error display.
- Mixed valid/invalid rows should not silently discard errors. For the first MVP, persist valid rows and retain a structured record of rejected row details, or explicitly document an intentional all-or-nothing rule if chosen.
- Re-uploading the exact same file for the same source must not create duplicate records.
- Reconciliation output must be deterministic across repeated runs.

## Fixture edits

When changing fixtures, update this file, tests, and README together. Do not seed fake dashboard numbers; summaries should be calculated from these imported rows/runs.
