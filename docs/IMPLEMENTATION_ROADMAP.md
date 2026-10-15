# Implementation Roadmap

## Stage 0 — Foundation and first visual pass

- Inspect tooling and choose compatible stable versions.
- Create backend/frontend directories, local PostgreSQL service, Flyway migration, and health endpoint.
- Add design tokens, app shell, typed API client, navigation, reusable page headers, loading/empty/error components.
- Confirm one command/test can verify each app builds.

**Done when:** app starts locally; frontend renders the real ClearLedger shell; backend health returns an honest status; no secret is required.

## Stage 1 — CSV import vertical slice

- Implement the documented CSV parser and row validation.
- Import each source separately; compute SHA-256; persist batch and accepted records.
- Return accepted/rejected row counts and clear errors.
- Use sample CSV fixtures from `sample-data/`.
- Show imports in the UI with real data and status.

**Done when:** importing the same file twice cannot duplicate stored records; malformed headers/files return a clear error; row-level errors are visible or retrievable.

## Stage 2 — Reconciliation engine

- Implement grouping, duplicate detection, missing-on-either-side, field differences, and decimal comparisons.
- Persist runs/results/exceptions atomically.
- Add tests for all important matching cases and result counts.
- Add endpoint to start a run and retrieve paginated run results.

**Done when:** the provided sample pair yields the documented results deterministically and automated tests assert the counts.

## Stage 3 — Product UI and exception workflow

- Overview KPIs computed from API response.
- Reconciliation run list and detail/result table.
- Filterable exception queue and case detail panel/dialog.
- Valid exception status transitions, resolution note, audit history.
- Implement useful loading, empty, success, and error states.

**Done when:** import -> run -> inspect mismatch -> resolve with note can be completed in the UI end-to-end.

## Stage 4 — Quality and delivery

- Complete unit/integration/API tests.
- Add Docker Compose for frontend/backend/PostgreSQL or clearly documented local app runs plus Compose DB.
- Add GitHub Actions to run backend tests/build and frontend lint/type-check/build.
- README with architecture diagram, setup, fixture workflow, API docs, known limitations, and screenshots from the real app.
- Make accessibility/reduced-motion/responsive pass.

**Done when:** tests/build run from a clean checkout and documented setup works.

## Stage 5 — Advanced extensions (only after core workflow)

Choose one extension at a time based on learning value:

1. Spring Security demo authentication and role-based permissions.
2. Background reconciliation jobs with visible job statuses.
3. Kafka event publishing/consuming for completed-run and exception-created events.
4. Large-file processing using chunked persistence and measured performance.
5. Analytics/data warehouse export or a Snowflake/Spark/Flink extension if there is a real learning goal.
6. Cloud deployment with environment-based secrets and a least-privilege database account.

Do not claim these exist until implemented and tested. Benchmark before adding caching or elaborate infrastructure.
