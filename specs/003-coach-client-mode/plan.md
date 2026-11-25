# Implementation Plan: Switching Between Coach Mode and Client Mode

**Feature ID**: `003-coach-client-mode` | **Date**: 2026-11-25 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/003-coach-client-mode/spec.md`

**Use cases**: UC09

## Summary

A coach with own training switches the app between coach mode and client mode from the profile,
from the "(you)" item in the client list, or from the screen after signup. The mode is local to
the device: it is stored with the session, so the app reopens in the last mode while the login
lasts and every new login starts in coach mode (research R1). Client mode reuses the existing
role shell with the client tab bar, a training mode bar on every tab and the client home in the
state without a scheduled block (UC09 4a), since blocks come with UC02 and UC03 (research R3).
The only backend change is an idempotent `PUT /api/v1/coach/own-training` that turns own
training on for the caller from the signup confirmation, with an error and retry when it fails
(research R2, R4). Details in [research.md](research.md).

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001 and 002 (Spring Boot 4.2, Spring Data JPA/Hibernate 7;
Kotlin Multiplatform + Compose Multiplatform 1.12, Ktor, navigation-compose); no new libraries

**Storage**: PostgreSQL without schema change, so no Liquibase changelog for this feature
(data-model.md); the app mode is a new field of the stored session on the device (research R1)

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in
`commonTest` (mobile); no UI tests

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: switching shows the target home within 1 s (SC-003); switching is a local
state change without a request

**Constraints**: client mode loads and shows no data of the coach's clients (FR-008); switching
changes no data (FR-012); only the caller's own account can turn own training on (FR-013);
switching works offline (spec, Assumptions)

**Scope**: 1 endpoint; changed role shell (client mode, training mode bar, own-plan card,
profile "Mode" section), "Your own training" section in the client list, signup confirmation
with turning own training on and its error state

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | Every UC09 flow including the error flow 1b.1a is covered (spec, Use Case Coverage). Plan content, week information and the other client-mode tabs stay out until UC02/UC03/UC04/UC06 (spec, Out of Scope). |
| II | Plan and actual are separate data | n/a | No training data. |
| III | Privacy and authorization by design | yes | The endpoint requires the `COACH` role and takes no account id, so it changes only the caller (research R2); client mode composes no coach-only content and loads no client data (research R3); authorization tests for client and anonymous callers (research R7). |
| IV | Logged data is never lost | n/a | No logged data; a failed own-training request keeps the user on the screen with a retry (FR-011). |
| V | UI follows Figma | yes | Every screen and state maps to a frame (Design Mapping), including the three states designed for this feature (330:13132, 330:13247, 330:13395). |
| VI | Simple basics, details on demand | yes | Client mode shows only the mode bar, greeting and own-plan state; nothing beyond the frames. |
| VII | Tests where the logic can break | yes | Backend integration and authorization tests of the endpoint; shared tests of the mode rules in `SessionManager`, the signup view model and the client-list item (research R7). |
| VIII | Deliverable first | yes | Delivered after UC01 per constitution 1.4.0; demonstrable on its own with the state without a block. |
| — | Repository content | yes | No new secrets, file types or environment files. |

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Fetch each node with the
`figma-design-to-code` workflow before implementing and compare with `get_screenshot`.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Coach – Profile, "Mode" section | 202:12513 (Mode section only) | `ProfileContent` in `RoleShell` (`Route.Home`) | changed |
| Client – My training (coach) – no block | 330:13132 (structure from 184:12152) | `RoleShell(mode = CLIENT)` Home tab: `TrainingModeBar`, home header, `OwnPlanCard` | new state |
| Profile in client mode | 129:9625 (header and "Log out") + training mode bar | `ProfileContent` in client mode | changed |
| Coach – Clients, "Your own training" | 148:11061 / 330:13247 (section only) | `ClientsScreen` with `OwnTrainingSection` | changed |
| Coach – Account created | 180:11948 | `AccountCreatedScreen` + `OwnTrainingViewModel` | changed |
| Coach – Account created – own training failed | 330:13395 | `AccountCreatedScreen` error state | new state |

The bell button of 330:13132 and 184:12152 belongs to notifications, which no use case of this
feature covers; the home header stays as in 001.

### Components

| Figma component / pattern (variant) | Compose component | Exists? |
|-------------------------------------|-------------------|---------|
| Tab bar (Client, Home active) | `LogItTabBar(role = Client)` | yes |
| Training mode bar (dark bar with avatar, two text lines and the "Coaching" pill with swap icon) | `TrainingModeBar` | no – create in `designsystem/components/` |
| Hero card on `bg/hero` with glow (overline, Title 1, caption) | `OwnPlanCard` built on `drawHeroGlow` | no – create |
| Mode row (icon tile, title, subtitle, round swap button) in a list section | `ListSection` + `ModeSwitchRow` | `ListSection` yes; row no – create |
| Person row with avatar, subtitle, chip and chevron | `PersonRow` (chip and chevron in `trailing`), `Avatar`, `StatusChip` | yes |
| Error caption below a card | `FieldMessage(isError = true)` | yes |
| Navigation row (Account created) | `NavigationRow` | yes – taps during the request are ignored by the view model |

### Tokens

All colors, type styles and effects already exist in `LogItTheme` (`bg/hero`, `accent/tertiary`,
`accent/tertiary-soft`, `status/danger`, `Redesign/Title 1`, `Redesign/Overline`,
`Redesign/Caption`). Icon to add from the frames: `icon/swap` (14 px in the "Coaching" pill,
18 px in the profile button), converted like in 001; `icon/dumbbell` and `icon/chevron-right`
exist.

## Project Structure

### Documentation (this feature)

```text
specs/003-coach-client-mode/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── own-training-api.yaml   # REST API (OpenAPI 3.1)
├── checklists/requirements.md
└── tasks.md                    # /speckit-tasks
```

### Source Code (repository root)

Paths follow the structure of 001 and 002; only changed or new parts are listed.

```text
backend/src/main/kotlin/com/logit/backend/
└── auth/
    ├── api/                          # OwnTrainingController: PUT /api/v1/coach/own-training
    └── domain/                       # OwnTrainingService: sets coach_id = id for the caller

backend/src/test/kotlin/com/logit/backend/auth/   # integration and authorization tests (research R7)

mobile/shared/src/
├── commonMain/kotlin/com/logit/app/
│   ├── core/session/                 # StoredSession.mode, AppMode, SessionManager.setMode/updateUser
│   ├── auth/                         # AuthApi (or OwnTrainingApi): enableOwnTraining()
│   ├── auth/signup/                  # AccountCreatedScreen + OwnTrainingViewModel, error state
│   ├── home/                         # RoleShell by mode, TrainingModeBar use, OwnPlanCard, profile Mode section
│   ├── coach/                        # ClientsScreen: "Your own training" section
│   └── designsystem/components/      # TrainingModeBar, OwnPlanCard, ModeSwitchRow
├── commonMain/composeResources/drawable/   # ic_swap_14, ic_swap_18
└── commonTest/kotlin/com/logit/app/  # SessionManager mode, OwnTrainingViewModel, own-training item
```

**Structure Decision**: Same monorepo layout as 001 and 002. The endpoint belongs to the `auth`
module next to `/me`, because it changes the caller's own account, while its path stays under
`/api/v1/coach/**` to reuse the coach authorization rule. On mobile the mode lives in
`core/session/` with the session, and the shell changes stay in `home/`.

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

No deviations.
