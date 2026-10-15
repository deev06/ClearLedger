# ClearLedger — Start Here

ClearLedger is a portfolio project: a trade reconciliation and exception-management application using **synthetic data only**. It is not affiliated with Apollo and must never imply access to Apollo systems or real financial data.

## How to use this pack in Antigravity

1. Create a new folder/repository named `clearledger` and copy this entire pack into its root, preserving the folders.
2. Open the project folder in Antigravity.
3. Open `prompts/ANTIGRAVITY_MASTER_PROMPT.md` and use it as the first project instruction.
4. Tell the agent to read `AGENTS.md` and every file in `docs/` before writing code.
5. Let it inspect your local Java/Node/Docker tooling, propose a concise first milestone, then begin implementation. Do not let it spend the whole first session producing plans.
6. Work in small vertical slices. Run commands/tests, inspect changed files, and ask it to fix real errors before adding more features.

## MVP target

A working local application where a user can import a pair of CSV files (counterparty trades + internal ledger), validate and store records, run a deterministic reconciliation, inspect matched/unmatched/mismatched records, and update an exception status with a note. The front end must use real API responses; no permanently hard-coded dashboard numbers.

## First-session target (about 5–6 hours)

- Establish the project structure and development commands.
- Build a polished, responsive dashboard shell with real loading/empty/error states.
- Build the backend health endpoint, database migration, and trade-import API.
- Load the sample data, run reconciliation, and show its results end-to-end.
- Add the most important tests and document what works and what remains.

If the entire stack cannot be finished in that session, complete one working vertical slice and clearly document the unfinished parts. Never fake functionality.

## Suggested stack

- Backend: Java LTS, Spring Boot, Spring Web, Spring Validation, Spring Data JPA, PostgreSQL, Flyway.
- Frontend: React + TypeScript + Vite, Tailwind CSS, shadcn/ui, lucide-react, Motion for React (`motion/react`), Recharts only where a real chart adds insight.
- Quality: JUnit 5, Spring Boot Test, Testcontainers if available and practical, ESLint/TypeScript checks, Docker Compose, GitHub Actions.

Choose mutually compatible stable releases and record the versions in the README. Do not pick a dependency only because an AI-generated snippet mentions it.

## Files in this pack

- `AGENTS.md`: always-follow project rules.
- `prompts/ANTIGRAVITY_MASTER_PROMPT.md`: main prompt to give Antigravity.
- `docs/ARCHITECTURE.md`: components, responsibilities, data flow, boundaries.
- `docs/DESIGN_SYSTEM.md`: visual direction and concrete UI rules.
- `docs/DOMAIN_MODEL.md`: entities, invariants, matching rules, exception lifecycle.
- `docs/API_CONTRACT.md`: initial API contract and error format.
- `docs/IMPLEMENTATION_ROADMAP.md`: sequenced MVP and extensions.
- `docs/TESTING_STRATEGY.md`: test matrix and acceptance criteria.
- `docs/ENGINEERING_RULES.md`: coding, security, performance, delivery expectations.
- `docs/DATASET_GUIDE.md`: CSV format and fixture expectations.
- `sample-data/`: synthetic demo files.
- `.env.example`, `.gitignore`: setup hygiene.

## The rule that matters most

Build a small, coherent and reliable application first. Avoid prematurely building distributed microservices, adding Kafka/Spark/Flink/Snowflake merely for keyword matching, or creating UI screens that are not backed by working behavior.
