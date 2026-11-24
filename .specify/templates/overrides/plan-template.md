# Implementation Plan: [FEATURE NAME]

**Feature ID**: `[###-feature-name]` | **Date**: [DATE] | **Spec**: [link]

**Input**: Feature specification from `/specs/[###-feature-name]/spec.md`

**Use cases**: [copied from the spec, e.g., UC10, UC11]

<!--
  LogIt rules for plans:
  - The whole repository is in English, including this plan, research.md, data-model.md,
    quickstart.md and contracts/.
-->

## Summary

[Primary requirement from the spec and the technical approach chosen in research]

## Technical Context

<!--
  The values below are set by the constitution (section "Technical Constraints"). Keep them and
  fill in only feature-specific parts and concrete versions. If the repository already pins
  versions (Gradle version catalogs in backend/ and mobile/), use those. Mark unknowns as
  "NEEDS CLARIFICATION" and resolve them in Phase 0.
-->

**Language/Version**: Kotlin [version] (mobile app and backend), JVM [version] (backend)

**Primary Dependencies**: Kotlin Multiplatform + Compose Multiplatform (mobile); Spring Boot (backend); both built with Gradle; [feature-specific libraries]

**Storage**: PostgreSQL with versioned migrations (backend); [on-device storage, if the feature needs it]

**Testing**: [framework for shared-code tests], [backend tests], [UI test only for the UC04 main flow]

**Target Platform**: iOS [min version], Android [min SDK], backend on [runtime]

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: [domain-specific, or "not specified"]

**Constraints**: [e.g., entered data is kept when saving fails (principle IV), health data never in logs (principle III)]

**Scope**: [screens and endpoints the feature adds]

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | [yes/no] | [every UC scenario from the spec is covered; nothing beyond the UCs] |
| II | Plan and actual are separate data | [yes/no/n/a] | [] |
| III | Privacy and authorization by design | [yes/no/n/a] | [backend authorization, authorization tests, health data kept out of logs] |
| IV | Logged data is never lost | [yes/no/n/a] | [] |
| V | UI follows Figma | [yes/no/n/a] | [see Design Mapping] |
| VI | Simple basics, details on demand | [yes/no/n/a] | [] |
| VII | Tests where the logic can break | [yes/no] | [which unit and authorization tests will be written] |
| VIII | Deliverable first | [yes/no] | [the feature can be delivered and demonstrated on its own] |
| — | Repository content | [yes/no] | [no sensitive data or environment metadata; .gitignore covers new file types] |

Every "no" MUST be justified in Complexity Tracking.

## Design Mapping *(mandatory if the feature has UI)*

<!--
  Constitution principle V. Source: Figma file R2OHWABmO6U76IdqiberzM, page "App design v2".
  For the frames in the spec's "UI Reference" use the Figma MCP (get_variable_defs,
  get_metadata, get_screenshot). All values come from the shared Compose theme; if a token or
  component does not exist in code yet, first add a task to create it in the design system.
  For states marked [MISSING DESIGN], decide which existing screens and components they are
  derived from.
-->

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| [Log in] | [180:11781] | [LoginScreen] | [new] |

### Components

| Figma component (variant) | Compose component | Exists? |
|---------------------------|-------------------|---------|
| [Button / Primary] | [LogItButton(style = Primary)] | [no – create] |

### Tokens

[Token groups the feature uses (e.g., `accent/primary`, `text/secondary`, `Redesign/Body`,
`Redesign/Card`) and tokens still missing in the Compose theme.]

## Project Structure

### Documentation (this feature)

```text
specs/[###-feature]/
├── plan.md              # This file (/speckit-plan output)
├── research.md          # Phase 0 output (/speckit-plan)
├── data-model.md        # Phase 1 output (/speckit-plan)
├── quickstart.md        # Phase 1 output (/speckit-plan)
├── contracts/           # Phase 1 output (/speckit-plan) – REST API contract
└── tasks.md             # Phase 2 output (/speckit-tasks – NOT created by /speckit-plan)
```

### Source Code (repository root)

<!--
  LogIt is a monorepo (constitution, "Technical Constraints"). If mobile/ and backend/ already
  exist, list only the paths the feature touches. The first feature defines the default
  structure here; later plans MUST follow it.
-->

```text
backend/                 # Kotlin + Spring Boot, Gradle (gradlew), own CI pipeline
├── src/main/kotlin/[base package]/
│   └── [feature module: api/, domain/, persistence/]
├── src/main/resources/db/changelog/
│   ├── db.changelog-master.yaml   # includeAll of sql/ (do not edit per feature)
│   └── sql/[###-feature-name].sql  # this feature's Liquibase formatted SQL changelog
└── src/test/kotlin/[base package]/

mobile/                  # Kotlin Multiplatform + Compose Multiplatform, Gradle (gradlew), own CI pipeline
├── shared/src/commonMain/kotlin/[base package]/
│   ├── designsystem/    # theme (Figma tokens) + shared components
│   └── [feature]/       # screens, view models, data access
├── shared/src/commonTest/kotlin/[base package]/
├── shared/src/androidMain/
├── shared/src/iosMain/
├── androidApp/              # Android application module
└── iosApp/
```

**Structure Decision**: [Chosen structure with references to the real directories above]

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

| Deviation | Why needed | Why a simpler alternative is insufficient |
|-----------|------------|-------------------------------------------|
| [e.g., platform-specific UI] | [current need] | [why shared Compose UI is not enough] |
