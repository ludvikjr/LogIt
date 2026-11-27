# CLAUDE.md

Guidance for Claude Code in the LogIt repository.

## Project

LogIt is a mobile application (iOS + Android) for personal coaches and their clients, the
practical part of a bachelor's thesis. The binding project rules are in
`.specify/memory/constitution.md`. Repository documents (constitution, specs, plans, tasks) may be
read by the thesis supervisor, the opponent and the examination committee. Keep them factual and
free of internal notes.

## Working on features

- Every feature goes through spec-kit: `/speckit-specify` → (`/speckit-clarify`) → `/speckit-plan`
  → `/speckit-tasks` → `/speckit-implement`. Outputs live in `specs/NNN-name/`.
- Do NOT use the superpowers skills `brainstorming`, `writing-plans`, `executing-plans` and
  `subagent-driven-development` for designing and planning features; spec-kit fills that role
  here. Skills for debugging, code review and verification before completion may be used.
- The spec, plan and tasks templates are customized in `.specify/templates/overrides/`. Do not
  change the original templates in `.specify/templates/`.
- The scope is defined by use cases UC01–UC11 in `docs/use-cases/`. Anything not in them is not
  implemented. Functionality in `docs/use-cases/deferred.md` is moved to a later version and is
  not implemented either.
- When behavior changes during implementation, update the spec first, then the code.

## Figma

- File `R2OHWABmO6U76IdqiberzM`, page **App design v2** (`125:9220`). Page **TBD** (`324:13220`)
  keeps the original frames of deferred functionality; do not implement from it.
- When simplifying a frame, first copy it to the TBD page with a note on why it was deferred and
  what changed, then edit the original.
- List of screens, components and tokens with `node-id`: `docs/design/figma-screens.md`.
- Load the `figma-design-to-code` skill before `get_design_context`. Figma output is a reference
  (React/Tailwind) and is translated into Compose Multiplatform through the shared theme and
  components in `designsystem/`, never copied.
- Colors, typography and shadows only from tokens. If a token or component is missing in code,
  add it to the design system first.
- Compare a finished screen with the frame screenshot (`get_screenshot`).
- When a frame is added or changed in Figma, update `docs/design/figma-screens.md`.

## Database

- Schema changes go through Liquibase formatted SQL changelogs, never XML/YAML changesets.
- The master changelog `backend/src/main/resources/db/changelog/db.changelog-master.yaml` runs
  all files in `db/changelog/sql/` (`includeAll`); it is not edited per feature.
- Each feature has one changelog named `[001-999]-feature-name.sql` after its feature ID (e.g.
  `001-login-coach-signup.sql`), starting with `--liquibase formatted sql`, with
  `--changeset logit:<file>-<n>` blocks and `--rollback` statements.
- Never edit a changeset that has been applied; add a new changeset instead.
- Data inserts (e.g. the exercise library content, sample data) never go into schema changelogs.
  They live in `backend/src/main/resources/db/changelog/data/`, one file per feature named like
  the schema changelog, and run only under the Liquibase context that the `dev` profile enables
  (constitution, Technical Constraints).
- Data access goes through Spring Data JPA (Hibernate); rules are in
  `specs/001-login-coach-signup/research.md` (R18). In short: `ddl-auto: validate`,
  `open-in-view: false`, entities extend `AssignedIdEntity` and are never data classes, new rows
  via `insert()` (not `save()`), plain UUID columns instead of associations unless the data is
  always needed together, bulk queries with `@Modifying(flushAutomatically = true)`.

## Language

- Everything in the repository is in English: constitution, specs, clarifications, checklists,
  plans, research, data models, quickstarts, contracts, tasks, documentation including use cases,
  code, identifiers, commit messages and UI texts (as in Figma). Localization is deferred to a later version.
- The thesis text is written in Czech outside the repository. Use cases in `docs/use-cases/` are
  English versions of the use cases in the thesis; when a use case changes here, remind the
  author to update the thesis as well.
- Communicate with the author in Czech.

## Git

- Commit messages contain no AI attribution: no `Co-Authored-By` trailer, no "Generated with"
  line, no mention of Claude or other AI tools. The same applies to pull request descriptions.
- Ask the author before every commit, merge, rebase and tag.
- NEVER push without the author's explicit consent. Ask before every push, even if a previous push
  was approved; consent applies to that one push only.

## Data

Interviews with research respondents contain personal data. Never copy them into the repository.
