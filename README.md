# ClearLedger — Trade Reconciliation & Exception Management Engine

ClearLedger is a portfolio-grade trade reconciliation and exception-management application built as a clean modular monolith. It provides operations teams with deterministic matching, row-level CSV validation, repeatable SHA-256 duplicate protection, field discrepancy analysis, and an append-only audit trail for exception lifecycle resolution.

> [!NOTE]
> ClearLedger is a simulated educational product using generated synthetic CSV fixtures. It does not connect to live financial institutions and does not imply Apollo affiliation or endorsement.

---

## Architecture Overview

```text
Operations User
     │
     ▼
React 18 + TypeScript UI (Vite + Tailwind CSS + shadcn tokens)
     │  REST JSON & Multipart CSV
     ▼
Spring Boot 3.3.5 Modular Monolith (Java LTS)
 ├── imports         (Streaming Apache Commons CSV parser, SHA-256 duplicate digest)
 ├── trades          (Normalized TradeRecord model, BigDecimal currency & quantities)
 ├── reconciliation  (Pure domain ReconciliationEngine, transactional atomic persistence)
 ├── exceptions      (Guarded lifecycle state machine, mandatory resolution notes)
 ├── audit           (Append-only chronological audit log)
 └── dashboard       (Real server-calculated metrics & discrepancy breakdowns)
     │
     ▼
PostgreSQL 16 (Managed via Flyway schema migrations)
```

---

## Technology Choices & Rationale

| Layer | Selection | Rationale & Trade-offs |
|---|---|---|
| **Backend Framework** | Spring Boot 3.3.5 | Industry standard for financial systems; robust JPA transaction boundaries and bean validation. |
| **Language Runtime** | Java 21 LTS / Java 25 | Pattern matching, records for immutable DTOs, virtual threads, and long-term support. |
| **Database** | PostgreSQL 16 | ACID transactions, native UUID and `NUMERIC(18,6)` support; strictly avoids floating-point inaccuracies. |
| **Migrations** | Flyway 10 | Versioned, repeatable DDL migrations (`V1__initial_schema.sql`) preventing implicit auto-DDL drift. |
| **CSV Parsing** | Apache Commons CSV 1.11 | RFC-4180 compliance, streaming memory footprint, case-insensitive header mapping. |
| **Frontend Core** | React 18.3 + TypeScript 5 + Vite | Fast HMR, strict type safety, predictable build output. |
| **Styling & Tokens** | Tailwind CSS 3.4 + Radix UI | Calm editorial fintech aesthetic with custom CSS variables (warm ivory, ink, sage, powder blue, lavender, peach). |
| **Motion** | `motion/react` | Subtle micro-interactions respecting `prefers-reduced-motion`. |
| **Charts** | Recharts 2.15 | Clean discrepancy breakdown chart driven directly by persisted reconciliation counts. |

---

## Core Operational Workflow

1. **Import Counterparty CSV:** Upload `sample-data/counterparty-trades.csv` into the `COUNTERPARTY` source. Validates 8 rows, computes SHA-256 digest, and rejects duplicates.
2. **Import Internal Ledger CSV:** Upload `sample-data/internal-ledger-trades.csv` into `INTERNAL_LEDGER`. Validates 6 rows.
3. **Run Reconciliation:** Compares batches deterministically across all normalized fields:
   - **3 Matched:** `TRD-1001`, `TRD-1003`, `TRD-1005` (with decimal scale equivalence, e.g. `100` == `100.000`).
   - **2 Field Mismatches:** `TRD-1002` (price discrepancy: `18.250` vs `18.350`), `TRD-1004` (settlement date discrepancy: `2026-09-04` vs `2026-09-05`).
   - **1 Missing Internal:** `TRD-1007` (only present in counterparty file).
   - **1 Missing Counterparty:** `TRD-1009` (only present in internal ledger).
   - **1 Duplicate:** `TRD-1008` (duplicate record on counterparty side flagged as ambiguous).
   - **Total:** 8 unique trade reference groups, 5 actionable exception cases.
4. **Manage Exception:** Transition `TRD-1002` from `OPEN` → `IN_REVIEW` → `RESOLVED` with mandatory audit explanation note.
5. **Audit Trail:** View chronological log of state changes, actors, notes, and timestamps.
6. **Dashboard Overview:** Displays live KPIs computed from the database.

---

## Prerequisites

- **Java**: JDK 21+ (`java -version`)
- **Maven**: 3.9+ (`mvn -version`)
- **Node.js**: v18+ (`node -v` and `npm -v`)
- **PostgreSQL**: Local PostgreSQL 16 instance or Docker (`docker-compose up -d`)

---

## Local Setup

### 1. Database Setup

Either start local PostgreSQL via Docker Compose:
```bash
docker compose up -d
```
Or use a local PostgreSQL server with the default credentials:
```bash
createdb clearledger
```

### 2. Run the Backend

```bash
cd backend
mvn spring-boot:run
```
The backend starts on `http://localhost:8080`.
Verify health check:
```bash
curl http://localhost:8080/api/v1/health
# Response: {"status":"UP","application":"clearledger","database":"UP"}
```

### 3. Run the Frontend

```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173` in your browser.

---

## Testing & Verification

### Run Backend Unit & Integration Tests
```bash
cd backend
mvn test
```
**Results:** 15 tests run, 0 failures, 0 errors.
- `ReconciliationEngineTest`: 6 tests verifying decimal scale equivalence, duplicate precedence, missing records, price/date mismatches, and exact fixture assertions.
- `CsvParserServiceTest`: 4 tests verifying whitespace trimming, case-insensitive headers, row-level error reporting, and invalid values.
- `ExceptionCaseServiceTest`: 4 tests verifying lifecycle transitions, invalid transition rejections, minimum 5-character resolution notes, and audit event creation.
- `ReconciliationIntegrationTest`: End-to-end HTTP integration test running through health check, CSV upload, duplicate upload prevention, reconciliation execution, exception resolution, and dashboard metrics.

### Run Frontend Typecheck & Build
```bash
cd frontend
npm run build
```
Vite and TypeScript verify 0 type errors and produce the optimized production bundle.

---

## API Contract Summary

All endpoints are prefixed with `/api/v1`:

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/health` | System and database health status |
| `POST` | `/imports` | Multipart CSV upload with SHA-256 duplicate detection |
| `GET` | `/imports` | Paginated list of import batches |
| `GET` | `/imports/{id}` | Batch detail with row validation errors |
| `POST` | `/reconciliation-runs` | Execute reconciliation between two source batches |
| `GET` | `/reconciliation-runs` | Paginated list of historical reconciliation runs |
| `GET` | `/reconciliation-runs/{id}/results` | Paginated and filterable run results with field diffs |
| `GET` | `/exceptions` | Paginated exception queue with status and type filters |
| `GET` | `/exceptions/{id}` | Exception case detail with audit events |
| `PATCH` | `/exceptions/{id}/status` | Apply lifecycle status transition with required note |
| `GET` | `/dashboard/summary` | Real-time persisted dashboard KPIs and discrepancy breakdown |

---

## Known Boundaries & Future Roadmap

- **Authentication:** Currently uses demo actor labels (`operations_user`). Spring Security integration is staged for future extension.
- **Large Dataset Streaming:** Chunked batching for files with >100,000 rows can be introduced via Spring Batch.
- **Fuzzy Matching:** Current matching is strictly deterministic by trade reference. Optional secondary fuzzy matching can be added with user-configurable confidence thresholds.
