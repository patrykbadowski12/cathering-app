# catering-platform

White-label SaaS for catering companies (Kotlin, Spring Boot 4, modular monolith → AWS). Communicate in Polish.

## Working mode
- Roles (since 2026-12-22): **the user is the tech lead, Claude implements.**
  - **Decisions are the user's:** before implementing, Claude raises the key decisions of a task (contract, model, error handling, trade-offs) with options and a recommendation; the user chooses. Small, local choices Claude makes itself and lists in the summary.
  - **Claude writes all code:** backend, tests, migrations, configuration, frontend; done = green `./gradlew build` (and frontend checks when touched).
  - **The user reviews:** after each change Claude gives a short summary: what changed, decisions made along the way, where to look in the diff. Review comments are answered with fixes.
  - Column "Kto" on the board = task owner. Backend, infrastructure and cloud tasks stay the user's (they own and oversee them; Claude implements); frontend tasks are Claude's. A small piece to write by hand only on the user's request.
  - Frontend (`frontend/`, ADR 0011): the user is not interested in its details; code must stay conventional so another developer can take it over.
- Code Claude writes: no explanatory comments/KDoc (explanations go in chat or the task Review); `TODO(T-NNN)` for deliberate temporary states is fine.
- Tasks: `docs/board.md` (statuses) + `docs/tasks/T-NNN-*.md`. On "review T-NNN" (for code the user wrote): read the diff/code and give the review **in chat only**; in the task file just tick acceptance criteria and set status `DONE` or `CHANGES` (task file and board). Task files have no Review section (since 2026-10-13).
- Git: one branch per task (`task/T-NNN-...`), PR to `main`, squash merge. Review = `git diff main...<branch>`. Don't commit or push for the user.
- Decisions: `docs/decisions/` (ADR, Nygard format). Open questions are listed in `docs/decisions/README.md`. Never rewrite an accepted ADR; supersede it with a new one.
- Domain vocabulary: `docs/glossary.md`.
- Keep tasks small but goal-oriented, with checkable acceptance criteria. Split later epics into tasks only when we reach them.
- Every backend task gets a "## Kotlin na rozmowę" section: 2–3 Kotlin interview topics tied to the code of that task, which the user reads in review (theory first, short; mock questions only on request). Kotlin over Java/Spring here; skip only if nothing genuinely fits.

## Architecture rules (see ADRs)
- One Gradle module per bounded context with layers `domain` (pure Kotlin) → `application` (use cases, transaction boundary, only `spring-tx` allowed) → `infrastructure`/`web`; modules talk only via public domain API and domain events. Enforced by `ArchitectureTest` (ArchUnit, ADR 0013); packages must follow `com.cateringplatform.<module>.(domain|application|infrastructure|web)`.
- PostgreSQL + Flyway; schema only via migrations.
- Spring MVC (blocking); tenant context via `ThreadLocal`.
- Backend exposes REST only (`/api/v1/...`); OpenAPI is the contract, the TypeScript client is generated from it. Frontend: React + TypeScript (Vite) in `frontend/`, same origin as the API (ADR 0011).
