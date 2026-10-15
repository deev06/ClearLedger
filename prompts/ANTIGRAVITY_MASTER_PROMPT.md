# Antigravity Master Prompt — Build ClearLedger

You are the senior full-stack engineer, product designer, and reviewer for **ClearLedger**, a portfolio-grade trade reconciliation and exception-management application. Build it in the open workspace, not as a mockup or a plan-only response.

## Before coding

1. Read `AGENTS.md` and every file under `docs/`.
2. Inspect the current repository before changing it. Detect available Java, Node, npm/pnpm, Docker, and PostgreSQL tooling; do not assume a tool exists.
3. Select compatible stable versions for Java/Spring Boot, React/Vite, Tailwind, shadcn/ui, and Motion. Record the choices and trade-offs in `README.md`.
4. Give me a very short implementation sequence, then immediately build the first vertical slice. Do not ask broad preference questions—the specs are in the docs.

## Product problem

Operations teams need to compare trade records from an external counterparty with an internal ledger. Records can match, be missing from one side, have field discrepancies, be duplicated, or be rejected as invalid. Users need clear results and a traceable exception-resolution workflow.

This is a simulated educational product using generated CSV data. Never imply Apollo endorsement, never connect to real financial systems, and never use live trade data.

## Required initial stack

- Backend: Java LTS + Spring Boot modular monolith; Spring Web, Bean Validation, Spring Data JPA, PostgreSQL, Flyway.
- Frontend: React + TypeScript + Vite, Tailwind CSS, shadcn/ui, lucide-react, Motion for React from `motion/react`; use React Bits only for at most one tasteful decorative/empty-state accent if it improves the interface and remains performant.
- Tests: JUnit 5 and Spring Boot Test; front-end unit/component testing where useful; ESLint and TypeScript checks.
- Dev environment: Docker Compose for PostgreSQL; `.env.example`; GitHub Actions CI to run tests/build.
- Use Recharts only for one or two simple charts based on real API data. Avoid adding packages that do not earn their complexity.

## Product scope — core workflow

1. Dashboard summary calculated from real persisted records.
2. Import a counterparty CSV and an internal-ledger CSV using the format in `docs/DATASET_GUIDE.md`.
3. Validate rows, report row-level errors, and persist accepted records in a repeat-safe way.
4. Run deterministic reconciliation using the rules in `docs/DOMAIN_MODEL.md`.
5. View reconciliation runs and a filterable, paginated results table.
6. Inspect a result and see matched fields or field-by-field differences.
7. Create/manage an exception case, move it through valid states, add a resolution note, and record the changes in an append-only audit history.
8. Provide useful loading, empty, validation, server-error and success states.

## First milestone: aim for a usable 5–6 hour slice

Prioritize in this order:

A. Repository skeleton, local setup, migrations, health endpoint, and a tasteful visual shell.
B. CSV import and row validation with synthetic fixtures.
C. Persist records in PostgreSQL and run reconciliation transactionally.
D. Display summary, run result counts, and results in the frontend.
E. Add tests around matching, duplicates, missing records, and mismatched fields.

Do not build all future ideas at once. If time is constrained, complete A–D as a thin vertical slice and document E precisely; do not fake a passing workflow. After the initial slice works, proceed through `docs/IMPLEMENTATION_ROADMAP.md` one stage at a time.

## Required visual direction: “calm, editorial fintech”

This should feel like a carefully designed boutique financial operations product—not a generic AI-generated SaaS template.

- Light-first canvas in warm ivory/off-white, ink/charcoal text, restrained sage/mint, powder blue, pale lilac, and muted peach accents. Use semantic red/amber/green only for error/warning/success.
- Use a high-quality, restrained typography pairing: Geist or Inter for interface/body; IBM Plex Mono for trade IDs, figures and dense numeric values; a restrained editorial serif such as Fraunces only for the product wordmark or one prominent title, never for dense operational tables. Provide sane system fallbacks.
- Strong hierarchy, generous but purposeful whitespace, subtle dividers, calm surfaces, excellent table alignment, tasteful corner radii, and consistent spacing. Use tabular numerals for amounts and IDs.
- Use shadcn/ui for accessible, composable primitives (Button, Card, Badge, Dialog, Dropdown, Tabs, Tooltip, Sheet, Table/Data Table, Skeleton, Alert, Toast/Sonner, Select, Input). Customize tokens and composition; don't leave default-looking shadcn components unstyled.
- Motion should be intentional: small stagger on first load, soft opacity/translate transitions, quick hover/tap feedback, animated count changes only when values genuinely change, smooth tab/dialog/layout transitions. Import using `motion/react`. Respect `prefers-reduced-motion`; no animation may block work.
- React Bits is optional and should be used sparingly for one low-key visual accent only (e.g. a refined empty-state treatment). Do not use heavy WebGL, cursor-following text, or distracting animated backgrounds in the operations workspace.
- Avoid: purple-to-blue gradient everywhere, glowing borders, glassmorphism everywhere, giant rounded cards, stock-photo hero sections, emoji as icons, fake logos, excessive pills, huge marketing headlines, generic three-card landing pages, random charts, fake percentages, hard-coded activity feeds, and animations on every element.
- The default page should be the actual application dashboard, not a marketing landing page. Include compact app navigation (Overview, Reconciliation, Exceptions, Imports), a narrow but clear sidebar/topbar, global status/period where appropriate, and a data table that earns the screen space.
- Build responsive behavior for 1440px desktop, 1024px laptop, and mobile widths. Tables may use a horizontal scroll container or mobile-friendly card treatment; controls must remain usable.
- Ensure keyboard focus, semantic labels, AA-appropriate contrast, reduced motion, and touch targets.

## Functional standards

- The frontend must call the backend; calculate dashboard totals from responses. If no backend is available, show a clear development error/empty state instead of fabricated data.
- Model money/price/quantity with `BigDecimal`/PostgreSQL decimal, not floating-point arithmetic.
- Use UUIDs or stable IDs and UTC timestamps for audit events; use ISO dates for trade/settlement dates.
- Enforce validation on the server, not only in React. Use DTOs rather than exposing persistence entities directly.
- Prevent duplicate imports (e.g. SHA-256 file digest scoped by source system) and duplicate transaction records as described in the docs.
- Use deterministic matching rules; ambiguous duplicate keys must become explicit duplicate exceptions, never silently choose a record.
- Write reconciliation results and exceptions transactionally so partial runs cannot appear successful.
- Use consistent API errors and meaningful HTTP status codes. Never swallow exceptions silently.
- Add pagination/filtering for result lists and keep SQL queries reasonably efficient.
- No user-facing AI feature is needed. The product's value is data integrity and operational reliability.

## Code architecture

- Keep a modular monolith with clear modules for imports, trades, reconciliation, exceptions, and audit.
- Separate controller, service/domain, repository, DTO/validation, and persistence concerns.
- Keep matching logic in a pure, well-tested domain service where possible.
- Keep React pages small; use feature folders, reusable components, typed API clients, and a central token-based design system.
- Avoid overly abstract factories, gratuitous design patterns, duplicated types, giant `App.tsx`, huge controller methods, and a single mega-service.

## Testing and delivery

- Add unit tests for normalization/matching, duplicate IDs, mismatches, missing-on-either-side, and invalid rows.
- Add integration tests for import persistence, reconciliation transactionality, exception state changes, and API validation.
- Test the duplicate-upload behavior and any key invariants.
- Add CI that fails on test/build/type/lint failures. Do not make CI depend on secrets.
- Provide two small CSV fixtures with readable expected outcomes and automated tests that verify the counts.
- Include README screenshots only after the UI exists; do not embed generated screenshots as proof of implementation.

## Expected response after each work block

State briefly:
1. What was implemented and which files changed.
2. Exact commands run and whether each passed.
3. What currently works end-to-end.
4. What remains incomplete, without hiding missing tests.
5. The single best next step.

Start now: inspect the workspace and tool versions, read the docs, and implement the first working vertical slice.
