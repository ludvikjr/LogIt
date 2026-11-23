# Implementation Plan: [FEATURE]

**Branch**: `[###-feature-name]` | **Date**: [DATE] | **Spec**: [link]

**Input**: Feature specification from `/specs/[###-feature-name]/spec.md`

**Use cases**: [copy from spec, e.g., UC10, UC11]

**Note**: This template is filled in by the `/speckit-plan` command; its definition describes the execution workflow.

<!--
  LogIt: write the plan content in Czech; code identifiers stay in English.
-->

## Summary

[Extract from feature spec: primary requirement + technical approach from research]

## Technical Context

<!--
  The values below are fixed by the LogIt constitution ("Technická omezení").
  Keep them; only fill in the feature-specific parts and concrete versions.
  If the repository already pins versions (Gradle version catalogs in backend/ and mobile/), use those.
-->

**Language/Version**: Kotlin [version] (mobile + backend), JVM [version] (backend)

**Primary Dependencies**: Kotlin Multiplatform + Compose Multiplatform (mobile); Spring Boot (backend); both built with Gradle; [feature-specific libraries]

**Storage**: PostgreSQL with versioned migrations (backend); [local storage on device, if the feature needs it]

**Testing**: [unit test framework for shared code], [Spring Boot test setup], [UI test only for the UC04 main flow]

**Target Platform**: iOS [min version], Android [min SDK], backend on [runtime]

**Project Type**: mobile-app + API (monorepo)

**Performance Goals**: [domain-specific or N/A]

**Constraints**: [e.g., input preserved on failed save (principle IV), health data never logged (principle III)]

**Scale/Scope**: [screens and endpoints added by this feature]

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| # | Princip | Splněno? | Jak / poznámka |
|---|---------|----------|----------------|
| I | Use-casy jsou zdroj pravdy | [ano/ne] | [každý UC scénář ze spec má pokrytí; nic nad rámec UC] |
| II | Plán a skutečnost jsou oddělená data | [ano/ne/N/A] | [] |
| III | Soukromí a oprávnění od návrhu | [ano/ne/N/A] | [autorizace na backendu, autorizační testy, zdravotní údaje mimo logy] |
| IV | Zapsaná data se neztratí | [ano/ne/N/A] | [] |
| V | UI podle Figmy | [ano/ne/N/A] | [viz Design Mapping] |
| VI | Jednoduché základy, detaily na vyžádání | [ano/ne/N/A] | [] |
| VII | Testy tam, kde se láme logika | [ano/ne] | [které unit a autorizační testy vzniknou] |
| VIII | Nejdřív to, co se dá dodat | [ano/ne] | [feature jde dodat a předvést samostatně] |

Any "ne" MUST be justified in Complexity Tracking.

## Design Mapping *(mandatory if the feature has UI)*

<!--
  Constitution principle V. Source: Figma file R2OHWABmO6U76IdqiberzM, page "App design v2".
  Use the Figma MCP (get_variable_defs, get_metadata, get_screenshot) on the frames listed in
  the spec's UI Reference. All values come from the shared Compose theme; if a token or
  component does not exist in code yet, add a task to create it in the design system first.
-->

### Screens

| Obrazovka (spec) | Figma frame | Composable / route | Nová / úprava |
|------------------|-------------|--------------------|---------------|
| [Log in] | [180:11781] | [LoginScreen] | [nová] |

### Components

| Figma component (variant) | Compose component | Existuje? |
|---------------------------|-------------------|-----------|
| [Button / Primary] | [LogItButton(style = Primary)] | [ne – vytvořit] |

### Tokens

[List the token groups this feature uses (e.g., `accent/primary`, `text/secondary`,
`Redesign/Body`, `Redesign/Card`) and any token missing from the Compose theme.]

## Project Structure

### Documentation (this feature)

```text
specs/[###-feature]/
├── plan.md              # This file (/speckit-plan command output)
├── research.md          # Phase 0 output (/speckit-plan command)
├── data-model.md        # Phase 1 output (/speckit-plan command)
├── quickstart.md        # Phase 1 output (/speckit-plan command)
├── contracts/           # Phase 1 output (/speckit-plan command) – REST API contract
└── tasks.md             # Phase 2 output (/speckit-tasks command - NOT created by /speckit-plan)
```

### Source Code (repository root)
<!--
  LogIt is a monorepo (constitution "Technická omezení"). If mobile/ and backend/ already
  exist, show only the paths this feature touches. If this is the first feature, define the
  initial layout here; later plans MUST follow it.
-->

```text
backend/                 # Kotlin + Spring Boot, Gradle (gradlew), own CI pipeline
├── src/main/kotlin/[base package]/
│   └── [feature module: api/, domain/, persistence/]
├── src/main/resources/db/migration/
└── src/test/kotlin/[base package]/

mobile/                  # Kotlin Multiplatform + Compose Multiplatform, Gradle (gradlew), own CI pipeline
├── composeApp/src/commonMain/kotlin/[base package]/
│   ├── designsystem/    # theme (Figma tokens) + shared components
│   └── [feature]/       # screens, view models, data access
├── composeApp/src/commonTest/kotlin/[base package]/
├── composeApp/src/androidMain/
├── composeApp/src/iosMain/
└── iosApp/
```

**Structure Decision**: [Document the selected structure and reference the real
directories captured above]

## Complexity Tracking

> **Fill ONLY if Constitution Check has violations that must be justified**

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| [e.g., platform-specific UI] | [current need] | [why shared Compose UI is insufficient] |
