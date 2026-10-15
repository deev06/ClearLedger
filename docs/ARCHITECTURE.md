# Architecture

## Architecture decision

Use a **modular monolith** with a React frontend and Spring Boot backend backed by PostgreSQL. This keeps the first implementation approachable while demonstrating service boundaries, data integrity, API design, tests, and automated delivery. Do not introduce networked microservices until a real need is demonstrated.

## System context

```text
User
  |
  v
React + TypeScript UI (Vite)
  |  JSON over HTTP
  v
Spring Boot REST API
  |-- imports module
  |-- trades module
  |-- reconciliation module
  |-- exceptions module
  |-- audit module
  |
  v
PostgreSQL

Local development: Docker Compose
CI: GitHub Actions -> frontend checks/build + backend tests/build
```

## Frontend responsibilities

- Render Overview, Reconciliation Runs, Imports, and Exceptions views.
- Upload CSV files and show row-level validation outcomes.
- Display real API responses, filters, pagination, loading skeletons, empty states, and recoverable errors.
- Keep API access in a typed client/service layer, not scattered raw `fetch` calls throughout the UI.
- Keep domain formatting (dates, decimal display, status labels) in shared utilities.

Suggested frontend structure:

```text
frontend/
  src/
    app/                 # app shell, router, providers
    components/ui/       # shadcn/ui primitives
    components/shared/   # status badge, page header, empty/error states
    features/overview/
    features/imports/
    features/reconciliation/
    features/exceptions/
    lib/api/              # typed API client, schemas, errors
    lib/format/           # date, currency, ID formatters
    styles/               # design tokens
```

## Backend responsibilities

- Validate requests at the API boundary and return stable DTOs.
- Parse CSV using a robust CSV parser (not `String.split(",")`).
- Persist import batches, trade records, runs, results, exceptions, and audit events.
- Keep reconciliation deterministic and transactionally consistent.
- Use service classes to orchestrate work; keep comparison/matching rules separately testable.

Suggested backend packages (adjust if generator conventions differ):

```text
backend/src/main/java/.../clearledger/
  common/       # API error model, exception handling, clock/config
  imports/      # CSV upload, parsing, validation, batch status
  trades/       # trade records, repositories, DTOs
  reconciliation/ # matching engine, runs, results
  exceptions/   # exception cases and lifecycle
  audit/        # append-only audit entries
```

## Data flow: reconciliation

1. User uploads one side's CSV.
2. API validates file type/size and computes SHA-256 digest.
3. Service checks whether the same digest has already been imported for that source system. If yes, return the original batch or a clear duplicate-import response without inserting records again.
4. Parser processes rows using the documented header format. Keep valid rows and collect row-level validation errors; malformed file/header is a file-level error.
5. Accepted normalized rows and import results are committed transactionally.
6. User starts a reconciliation run after both sides have imported batches.
7. The service groups records by normalized trade reference. Matching is one-to-one only when exactly one candidate exists on each side. Duplicate/ambiguous groups create explicit exceptions.
8. Compare configured fields. Persist the run, result rows, and initial exception cases atomically.
9. UI fetches run summary and paginated results. Changing an exception status writes both state change and audit event in one transaction.

## Main design decisions

- **Money and quantities:** Java `BigDecimal` + PostgreSQL `NUMERIC`; never use `double` for comparison or storage.
- **Time:** date-only fields use ISO local dates; audit/event timestamps use UTC instants.
- **Identity:** UUID primary keys; trade reference is a business key, not a database primary key.
- **Repeat safety:** digest uniqueness by source system prevents re-importing the same file. The domain matching rules identify duplicate business keys within a file.
- **Persistence:** Flyway owns schema migrations. Avoid runtime schema auto-update outside local experimentation.
- **API:** DTOs at the boundary; never expose ORM entities directly.
- **Transactionality:** a reconciliation run is either committed with all its result/exception records or not committed.
- **Security scope:** portfolio demo only. If auth is added, use secure established Spring Security patterns; never invent a home-grown cryptographic scheme.

## Not in the first release

Real broker integrations, payment execution, financial advice, production-grade multi-tenancy, complex RBAC administration, microservices, Kafka, Spark/Flink, Snowflake, and real personally identifiable/financial data. The optional later roadmap describes extension points.
