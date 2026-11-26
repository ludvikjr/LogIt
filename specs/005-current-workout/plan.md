# Implementation Plan: Viewing the Current Workout

**Feature ID**: `005-current-workout` | **Date**: 2026-11-26 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/005-current-workout/spec.md`

**Use cases**: UC03 (with an addition to UC02 step 6)

## Summary

A client (or a coach in client mode) sees on the home screen the current week of their block with
its completion, a calendar of the week's days and "Up next"; the Workouts tab shows the current
block and a planned next block; the block detail lists the week's workouts and the past weeks;
the workout preview shows the full prescription with supersets and the coach's notes. Without a
current block the home screen says nothing is scheduled or when the next block starts, and the next
block can be opened read-only. The coach enters an expected duration for each workout, which the
client sees.

The backend adds three read-only endpoints under `/api/v1/me/**` scoped to the caller's own blocks
(research R1) and one nullable column for the workout duration (R5). The app renders the home
screen, the Workouts tab and the block detail from one plan response that is reloaded on every
visit (R2), and the preview from a workout response, reusing the `004` formatting (R6).
Completion values are part of the contract and stay 0 until UC04 (R3). Details in
[research.md](research.md).

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001–004 (Spring Boot 4.2, Spring Data JPA/Hibernate 7, Liquibase;
Kotlin Multiplatform + Compose Multiplatform 1.12, Ktor, navigation-compose); no new libraries

**Storage**: PostgreSQL; schema changelog `sql/005-current-workout.sql` (one column, see
[data-model.md](data-model.md)); nothing on the device

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in `commonTest`
(mobile); no UI tests

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: home screen content within 2 s of opening the app (SC-003): one request of
a few kilobytes per screen visit

**Constraints**: viewing never changes the plan or creates log entries (FR-021); a client sees only
their own current and next block (FR-001); the coach's changes are visible on the next visit
(FR-007); a failed load offers a retry (FR-024, FR-025)

**Scope**: 3 new endpoints (`/me/plan`, `/me/blocks/{id}`, `/me/workouts/{id}`) and a changed
coach block contract (`durationMinutes`); 4 client screens with their states (home content,
Workouts tab, block detail, workout preview); changed workout editor, block form rows and role
shell

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | Every UC03 flow (main, 2a, 3a, 4a) is covered (spec, Use Case Coverage). The workout duration is an addition to UC02 step 6 recorded in `docs/use-cases/UC02.md` and the spec's Clarifications; the next-block view is a recorded clarification of 2a. Logging (UC04), progress and past blocks (UC06), recent activity and feedback (UC04, UC05, UC08) are out of scope. |
| II | Plan and actual are separate data | yes | Read-only views of the plan; completion values will come from separate log data in UC04 (research R3). |
| III | Privacy and authorization by design | yes | Every query scoped to `client_id = caller` on the backend (research R1); authorization tests for each endpoint with another client, the client's coach and a coach without own training. No health data. |
| IV | Logged data is never lost | n/a | Nothing is entered by the client; the coach's duration follows the `004` save rules. |
| V | UI follows Figma | yes | Every screen and state maps to a frame (Design Mapping), including the 9 states and the duration field designed for this feature. |
| VI | Simple basics, details on demand | yes | Home shows the week and the next workout only; the block detail and past weeks are one level deeper, the past week's workouts on expansion. |
| VII | Tests where the logic can break | yes | Backend: current/next block and week boundaries, duration validation, endpoint integration and authorization tests; mobile: Up next, week days, counts, preview rows and view model states (research R9). |
| VIII | Deliverable first | yes | UC03 follows UC02 in the constitution order and is demonstrable on its own: a coach plans a block and the client sees it. |
| — | Repository content | yes | No secrets or personal data; no new file types. |

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Fetch each node with the
`figma-design-to-code` workflow before implementing and compare with `get_screenshot`.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Home with the current week | 128:9299 ("This week" card only), 184:12152 (client mode) | `PlanHome` in `RoleShell` Home tab | new |
| Home – no block / next block / can't load | 345:13681, 345:13725, 345:13764; 330:13132 (client mode, `003`) | `PlanHome` states | new |
| Workouts tab | 131:9538 (header and current block card; no calendar button, no past blocks) | `WorkoutsTab` in `RoleShell` | new |
| Workouts – no block / next block / current and next | 345:13809, 345:13917, 345:14027 | `WorkoutsTab` states | new |
| Block detail (current block) | 132:9538, 132:9719 (no "more" button) | `ClientBlockScreen` / `Route.ClientBlock(blockId)` | new |
| Block detail – next block | 345:14691 | `ClientBlockScreen` state | new |
| Workout preview | 261:12903 (no progress icon, no "Start workout", no "more" button) | `WorkoutPreviewScreen` / `Route.WorkoutPreview(workoutId)` | new |
| Workout preview – next block / can't load | 345:14855, 345:15102 | `WorkoutPreviewScreen` states | new |
| Coach – Add workout / Workout builder – duration | 153:11462, 259:12579 | `WorkoutEditorScreen` | changed |
| Coach – Block builder rows with duration | 153:11525 | `BlockFormScreen` | changed |

### Components

| Figma component / pattern (variant) | Compose component | Exists? |
|-------------------------------------|-------------------|---------|
| Tab bar (Client, Workouts enabled) | `LogItTabBar` | yes – enable Workouts for the client role |
| Training mode bar, own-plan card | `TrainingModeBar`, `OwnPlanCard` | yes – generalize `OwnPlanCard` to a hero card with overline, title, subtitle and optional chevron (no block, next block) |
| "This week" hero card with completion ring, week calendar and "Up next" row with play button | `ThisWeekCard`, `CompletionRing`, `WeekCalendar` | no – create |
| Current block card on accent with weeks progress and "This week" row with dots | `CurrentBlockCard` (client) | no – create; reuse `WeeksProgress` |
| Next block card (white, chip "Next block", chevron) | `NextBlockCard` | yes (private in `ClientDetailScreen`) – move to the design system |
| Block header (overline, title, chips, progress) | `BlockHeader` | no – create; `StatusChip` exists |
| Weeks progress on a light background | `WeeksProgress` | yes – add a light variant |
| Week card with ring and workout rows (icon tile, name, subtitle, "Start" pill / check / chevron) | `WeekCard`, `WorkoutRow` | no – create; `IconTile`, `ActionChip` exist |
| Past week card, collapsible | `PastWeekCard` | no – create |
| Note with icon | `InfoNote` | yes |
| Preview hero (dark card, chip, title, meta chips) | `PreviewHero` | no – create |
| Exercise card with badge, amount, Goal/Cap and RPE chips, coach note; superset card with chip and rail | `PreviewExerciseCard`, `PreviewSupersetCard`, `CoachNote` | no – create |
| Error text and "Try again" (Secondary) | `FieldMessage`, `LogItButton` | yes |
| Duration field with clock icon | `LabeledField` + `NumberField` | yes |

### Tokens

All colors, type styles and effects exist in `LogItTheme`. Icons to add from the frames where the
code has no matching size: the workout icons of 132:9538 (dumbbell, bag, zap, heart in the icon
tile size), `play`, the Goal/Cap weight and RPE chip icons and `clock` of 261:12903, converted like
in 001.

## Project Structure

### Documentation (this feature)

```text
specs/005-current-workout/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── plan-api.yaml       # REST API (OpenAPI 3.1)
├── checklists/requirements.md
└── tasks.md                # /speckit-tasks
```

### Source Code (repository root)

Paths follow the structure of 001–004; only changed or new parts are listed.

```text
backend/src/main/
├── kotlin/com/logit/backend/
│   └── block/
│       ├── api/                      # MyPlanController (/me/plan, /me/blocks, /me/workouts), client DTOs;
│       │                             # durationMinutes in WorkoutInput/WorkoutDto
│       ├── domain/                   # MyPlanService (current/next block, weeks, summaries), BlockValidator (duration)
│       └── persistence/              # Workout.durationMinutes
└── resources/db/changelog/sql/005-current-workout.sql

backend/src/test/kotlin/com/logit/backend/block/   # plan service unit tests, /me integration and authorization tests

mobile/shared/src/
├── commonMain/kotlin/com/logit/app/
│   ├── plan/                         # PlanApi, models, PlanViewModel, ClientBlockViewModel,
│   │                                 # WorkoutPreviewViewModel, PlanHome, WorkoutsTab,
│   │                                 # ClientBlockScreen, WorkoutPreviewScreen, PlanTexts
│   ├── block/                        # duration in BlockApi, BlockDraft, WorkoutEditorScreen, BlockFormScreen
│   ├── home/                         # RoleShell: Workouts tab, plan content on Home
│   ├── designsystem/components/      # ThisWeekCard, CompletionRing, WeekCalendar, BlockHeader, WeekCard,
│   │                                 # WorkoutRow, PastWeekCard, PreviewHero, PreviewExerciseCard, CoachNote,
│   │                                 # hero/next block cards
│   └── navigation/                   # Route.ClientBlock, Route.WorkoutPreview
├── commonMain/composeResources/drawable/   # new icons
└── commonTest/kotlin/com/logit/app/plan/   # plan rules and view models
```

**Structure Decision**: Same monorepo layout. The client endpoints live in the existing backend
module `block/` next to the coach endpoints (they read the same tables); the client screens get a
new mobile package `plan/` and share only formatting and models with `block/` (research R7).

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

No deviations.
