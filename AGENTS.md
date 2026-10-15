# Agent Instructions — ClearLedger

Read this file plus all files in `docs/` before implementation. They are the source of truth; when two instructions conflict, prioritize security/data integrity, then architecture/domain rules, then design, then convenience.

## Non-negotiable rules

1. **No pretend functionality.** Do not render fake KPIs, nonfunctional buttons, dead-end pages, or success toasts before the API confirms success. Every visible interaction must work or be explicitly disabled with a clear explanation.
2. **No invented metrics.** Use numbers calculated from persisted sample data. Never claim production, security certification, financial compliance, or real-world performance that has not been verified.
3. **Synthetic data only.** No real personal or financial data, no external integrations to real brokers or financial institutions, no real transactions.
4. **Start simple.** A modular monolith is the default. Do not split into microservices or add Kafka/Spark/Flink/Snowflake until the core workflow works and tests pass.
5. **Preserve project docs.** If a decision changes the architecture, data model, API contract, or visual system, update the appropriate Markdown file in the same change.
6. **Small vertical slices.** Prefer a working import → persist → reconcile → display flow over many incomplete features.
7. **Verify commands.** After edits, run relevant tests, lint/type checks, and builds. Report exactly what ran and what failed; do not claim tests passed if you did not run them.
8. **Readable code.** Use meaningful names, small methods, explicit domain types, validated inputs, and consistent error handling. Avoid giant components/controllers/services.
9. **Accessibility.** Keyboard navigation, visible focus states, semantic HTML, labels, good contrast, responsive layouts, and reduced-motion support are required.
10. **Do not dump entire files into chat unnecessarily.** Make changes directly in the workspace and summarize files, commands, test results, and next actions.

## Working protocol

- First inspect the repo, OS/tool versions, available package managers, and existing files. Do not overwrite an existing working app without inspecting it.
- Read `docs/ARCHITECTURE.md`, `docs/DESIGN_SYSTEM.md`, `docs/DOMAIN_MODEL.md`, `docs/API_CONTRACT.md`, `docs/IMPLEMENTATION_ROADMAP.md`, `docs/TESTING_STRATEGY.md`, `docs/ENGINEERING_RULES.md`, and `docs/DATASET_GUIDE.md`.
- Briefly report the planned first vertical slice, then implement it. Planning is not a substitute for working code.
- Prefer one root-level `docker-compose.yml` for local PostgreSQL and local app instructions; keep the app runnable without cloud credentials.
- Add a minimal but complete README with prerequisites, one-command local setup where feasible, environment variables, tests, architecture, sample workflow, and known limitations.
- Never commit secrets. Keep `.env` files ignored and use `.env.example` with harmless placeholder values.
- If dependencies or tooling are unavailable, choose the smallest safe alternative and document it rather than silently skipping the feature.

## Definition of done for a change

- Acceptance criteria are met.
- Happy path and relevant error paths are handled.
- Appropriate automated tests are added and executed.
- UI states include loading, empty, success, and error where applicable.
- No console errors, build errors, or newly introduced lint/type errors remain.
- Docs are updated when behavior or setup changes.
