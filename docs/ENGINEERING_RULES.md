# Engineering Rules

## Code quality

- TypeScript strict mode; avoid `any` except at a documented boundary.
- Java: use clear names, small methods, constructor injection, immutable DTOs where practical, enums for fixed status values, and `BigDecimal` for quantities/prices.
- Never put all business logic in controllers, React page components, or one giant service.
- Use a consistent formatter and lint configuration. Don't reformat unrelated files in a feature change.
- Avoid speculative interfaces and patterns. Add abstractions when the domain has a concrete need.
- Keep dependencies modest and check compatibility before installation.

## Data integrity

- Validate server-side inputs.
- Use database constraints for invariants where appropriate.
- Use Flyway migrations; never rely on implicit entity auto-DDL in a shared environment.
- Transactions must cover logical units of work (import persistence; run/results/exceptions; exception update/audit).
- Do not use floating point for price/quantity comparisons.
- Sort result output deterministically.
- Use a CSV parser library; do not parse rows with naïve comma splitting.

## API/UI contract

- Use DTOs and a common error response.
- Keep loading, empty, error, disabled, and success states honest and accessible.
- UI is a client of the API, not an independent hard-coded prototype.
- Do not show a success toast until the server confirms success.
- Never hide validation errors; associate row-level problems with row numbers when practical.

## Security baseline

- No secrets in code or committed `.env` files.
- `.env.example` uses placeholder values only.
- Limit upload size and row count; sanitize filenames; validate actual content.
- Use parameterized repository queries; avoid concatenated SQL.
- Apply security headers/CORS intentionally and keep CORS restrictive for deployed environments.
- Demo data only; never connect to actual financial institutions or process real funds.
- If authentication is implemented, use Spring Security, framework password hashing, established session/token practices, and tests. Never roll custom crypto.

## Performance and accessibility

- Paginate result/exception tables on the server.
- Add indexes supported by actual query patterns.
- Avoid loading every row into the browser for the MVP.
- Use responsive layout, visible focus, keyboard-accessible dialogs/menus, proper labels, and reduced-motion handling.
- Motion must not hide information or delay task completion.

## Documentation and honesty

- README explains how to start the app, seed/sample data, run tests, troubleshoot setup, API routes, architecture, and limitations.
- Record known shortcuts (e.g. demo actor instead of real authentication) so they're not mistaken for production-grade features.
- Never claim tests, deployment, benchmarks, or security audits passed unless verified.
