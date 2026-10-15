# Architecture Decision Log

Record decisions that materially affect design. Keep entries concise.

## ADR-001 — Modular monolith for the first release

- **Status:** Accepted
- **Context:** This is a solo portfolio project with limited first-session time. Reliability and a complete end-to-end workflow matter more than infrastructure complexity.
- **Decision:** One Spring Boot deployable application, one PostgreSQL database, one React frontend. Separate by domain package/feature.
- **Consequences:** Easier local setup and testing; clean module boundaries still allow future service extraction if justified.

## ADR-002 — Deterministic matching by trade reference

- **Status:** Accepted
- **Context:** Exact reproducible matching is easier to test and explain than fuzzy matching.
- **Decision:** Normalize trade reference; only compare when a key is unique on each side; surface duplicate keys as explicit exceptions.
- **Consequences:** No silent guesses. Fuzzy matching may be a future experimental feature and must show confidence/explanations if added.

## ADR-003 — Synthetic data only

- **Status:** Accepted
- **Decision:** Use the supplied artificial CSVs. Do not connect to real financial systems or imply affiliation with Apollo.
