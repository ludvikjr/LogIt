# Implementation Plan: Creating and Editing a Training Block

**Feature ID**: `004-block-creation` | **Date**: 2026-11-26 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/004-block-creation/spec.md`

**Use cases**: UC02

## Summary

A coach opens an active client (or themselves via "Plan" on the "(you)" row) and creates a
multi-week block: empty or copied from the client's latest block and adjusted. A block has
workouts repeated every week; each workout has exercises from a curated exercise library with
sets, an amount in one of six units, RPE, a goal or cap weight and a note, and exercises can form
supersets whose rounds equal their sets. The coach edits current and upcoming blocks, replaces
and deletes exercises, and sees clients whose block is ending on the home screen.

The app edits the whole block as an in-memory draft with app-generated ids and saves it in one
request; the backend validates it (9a, 9b, dates) and stores it atomically, with a database
constraint against overlapping blocks (research R3, R5). The library is a data insert run only
under the `data` Liquibase context (constitution 1.5.0, research R1), loaded once by the app and
searched locally (R2). Plan summaries for the client list, client detail, home and profile come
from one backend computation (R8). Details in [research.md](research.md).

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001–003 (Spring Boot 4.2, Spring Data JPA/Hibernate 7, Liquibase;
Kotlin Multiplatform + Compose Multiplatform 1.12, Ktor, navigation-compose); PostgreSQL
extension `btree_gist` for the overlap constraint; no new libraries

**Storage**: PostgreSQL; schema changelog `sql/004-block-creation.sql` and data changelog
`data/004-block-creation.sql` (context `data`) – see [data-model.md](data-model.md); nothing new on
the device

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend, with the `data` context),
`kotlin.test` in `commonTest` (mobile); no UI tests

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: library search and filter results within 1 s (SC-003), achieved by local
search over about 150 exercises

**Constraints**: a block is saved only on confirmation and atomically (UC02 postconditions); blocks
of one client never overlap; finished blocks are read-only (constitution II); plan rows may change
without affecting future logs (research R6); entered data is kept when saving fails

**Scope**: 5 endpoints (`/coach/exercises`, `/coach/clients/{id}`, create, get and update block)
and the extended `/coach/clients`; about 15 screens, sheets and dialogs; changed client list,
coach home and profile

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | Every UC02 flow including 1a, 3a, 7a, 9a, 9b and both triggers is covered (spec, Use Case Coverage); alternation (deferred), progress (UC06), logging (UC04) and the client's view (UC03) are out of scope. The discard dialog and the rounds/sets sync are recorded clarifications of UC02 behaviour, not new functionality. |
| II | Plan and actual are separate data | yes | The plan has its own tables; no logged values exist yet. UC04 logs will copy the prescription they were logged against, so plan edits never rewrite history (research R6). Finished blocks are read-only. |
| III | Privacy and authorization by design | yes | All endpoints under `/coach/**`, scoped to the caller's active clients and the caller themself (research R9); authorization tests for every endpoint with another coach, an invited client and a client account. No health data. |
| IV | Logged data is never lost | yes | Not logging data, but a failed save keeps the whole draft and offers a retry (FR-027); leaving with changes asks for confirmation (FR-032a). |
| V | UI follows Figma | yes | Every screen and state maps to a frame (Design Mapping), including the 8 states designed for this feature. |
| VI | Simple basics, details on demand | yes | Exercises collapse to a summary, supersets collapsed by default; filters and adjustments are one level deeper. |
| VII | Tests where the logic can break | yes | Required unit tests for block and superset validation (9a, 9b) on both backend and app, plus draft operations, plan status and authorization (research R11). |
| VIII | Deliverable first | yes | UC02 follows UC09 in the constitution order; the coach side is demonstrable on its own, the client side comes with UC03. |
| — | Repository content | yes | No secrets; the exercise list is our own content without personal data; data inserts separated per constitution 1.5.0. |

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Fetch each node with the
`figma-design-to-code` workflow before implementing and compare with `get_screenshot`.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Client detail (current block) | 421:16312 (header, current block card, "New block" only) | `ClientDetailScreen` / `Route.ClientDetail(clientId)` | new |
| Client detail – no block | 333:13264 | `ClientDetailScreen` state | new |
| Client detail – upcoming block | 333:13415 | `ClientDetailScreen` state | new |
| Clients – active rows | 148:11061 (row subtitle and chevron) | `ClientsScreen` | changed |
| Clients – "(you)" with "Plan" | 334:14425 | `ClientsScreen` `OwnTrainingSection` | changed |
| Coach home – "Needs attention" | 148:10660 (rows with "Create plan" and footnote) | `NeedsAttention` in the coach home | new |
| Profile "Mode" subtitle | 202:12513 | `ProfileContent` | changed |
| New block sheet | 150:11426 | `NewBlockSheet` / `Route.NewBlock(clientId)` | new |
| New block (empty) / Edit block / New block (copied) | 153:11358, 153:11525, 421:16679 | `BlockFormScreen` (modes New, Edit, Copy) / `Route.BlockFlow` graph | new |
| New block – missing data | 333:13654 | `BlockFormScreen` error state | new |
| Add workout / Workout builder | 153:11462, 259:12579, 270:12954, 334:13445 | `WorkoutEditorScreen` | new |
| Workout builder – superset mismatch | 415:16007 | `WorkoutEditorScreen` error state | new |
| Add exercise, search results, no results | 149:11073, 149:11107, 334:14315 | `ExercisePickerSheet` (mode Add) | new |
| Exercise filters | 225:12527 | `ExerciseFilterSheet` | new |
| Replace exercise | 255:12569 | `ExercisePickerSheet` (mode Replace) | new |
| Exercise menu | 255:12517 | `ExerciseMenu` popover | new |
| Delete exercise dialog | 255:12549 | `DeleteExerciseDialog` | new |
| Discard changes dialog | 336:13674 | `DiscardChangesDialog` | new |
| Unit menu | 149:11237 | `UnitMenu` popover | new |
| RPE range | 271:13034 | `RpeDialog` | new |
| Adjust copied values | 154:11383 | `AdjustCopiedScreen` | new |

### Components

| Figma component / pattern (variant) | Compose component | Exists? |
|-------------------------------------|-------------------|---------|
| Button (Primary, Secondary, Destructive) | `LogItButton` | yes |
| Nav bar with back/close and the confirm circle | `LogItTopBar` | yes – add an optional trailing confirm button |
| Sheet with grabber and close | `LogItSheet` | yes |
| Card / list section / divider / icon tile | `LogItCard`, `ListSection`, `LogItDivider`, `IconTile` | yes |
| Details rows with value and chevron (block form) | `DetailsRow`, `DetailsPickerRow` | yes – add an error state |
| Date picker | `PlatformDatePicker` | yes – add a minimum date |
| Avatar, status chip, action pill | `Avatar`, `StatusChip`, `ActionChip` | yes |
| Info / note banner | `InfoBanner`, `InfoNote` | yes |
| Dialog with icon tile, title, text, two buttons | `LogItDialog` | no – create (generalize the 002 logout dialog) |
| Stepper (− value +) | `Stepper` | no – create |
| Segmented control (workout switch, Goal / Cap) | `SegmentedControl` | no – create |
| Filter chip (selectable, with optional icon) | `FilterChip` | no – create |
| Popover menu (exercise menu, unit menu) | `PopoverMenu` | no – create |
| Dashed empty state with icon tile | `EmptyState` | no – create |
| Search field with clear and filter button | `SearchField` | no – create |
| Number field (sets, amount, weight) and range field (RPE, amount) | `NumberField`, `RangeField` | no – create |
| Exercise card collapsed / expanded with rail and badge (1a, 2) | `ExerciseCard`, `SupersetCard` | no – create |
| Week row ("W1", dates, "N of M" / "Upcoming") | `WeekRow` | no – create |
| Weeks progress bar (client detail) | `WeeksProgress` | no – create |
| Tab bar (Coach) | `LogItTabBar` | yes |

### Tokens

All colors, type styles and effects exist in `LogItTheme`. The RPE inputs (20 px) and the RPE
hint (12 px) and the dialog title (18 px) in Figma are not tokens; they map to `Redesign/Title 1`,
`Redesign/Micro` and `Redesign/Title 2`. Icons to add from the frames (sizes as used): `copy`,
`edit`, `weight`, `zap`, `heart`, `filter`, `search`, `target`, `activity`, `rotate`, `link`,
`trash`, `more`, `chevron-down`, `timer`, `flame`, `check` (20, 14), `x` (20, 10), `plus` (24,
18, 16, 15, 14), `calendar` 14, `alert` 14, converted like in 001.

## Project Structure

### Documentation (this feature)

```text
specs/004-block-creation/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── blocks-api.yaml     # REST API (OpenAPI 3.1)
├── checklists/requirements.md
└── tasks.md                # /speckit-tasks
```

### Source Code (repository root)

Paths follow the structure of 001–003; only changed or new parts are listed.

```text
backend/src/main/
├── kotlin/com/logit/backend/
│   ├── block/
│   │   ├── api/                      # ExerciseController, ClientDetailController, BlockController, DTOs
│   │   ├── domain/                   # BlockService, BlockValidator, PlanStatusService, BlockCalendar
│   │   └── persistence/              # Exercise, TrainingBlock, Workout, Superset, PlannedExercise + repositories
│   ├── invite/api/                   # CoachClientsController: plan status and ownTraining (research R8)
│   └── common/config/                # LogItProperties: time-zone (research R4)
└── resources/
    ├── application.yml               # spring.liquibase.contexts default; dev profile adds data
    └── db/changelog/
        ├── db.changelog-master.yaml  # second includeAll for data/ with contextFilter data (one-time)
        ├── sql/004-block-creation.sql
        └── data/004-block-creation.sql   # curated exercise library, context data

backend/src/test/kotlin/com/logit/backend/block/   # validator and plan status unit tests, authorization and integration tests
backend/src/test/kotlin/com/logit/backend/support/ # IntegrationTest: data context, keep library tables

mobile/shared/src/
├── commonMain/kotlin/com/logit/app/
│   ├── block/                        # BlockApi, BlockDraft, BlockRules, ExerciseLibrary, view models,
│   │                                 # ClientDetailScreen, NewBlockSheet, BlockFormScreen, WorkoutEditorScreen,
│   │                                 # ExercisePickerSheet, ExerciseFilterSheet, AdjustCopiedScreen, dialogs
│   ├── coach/                        # CoachApi models with PlanStatus; ClientsScreen rows, "Plan"; NeedsAttention
│   ├── home/                         # profile "Mode" subtitle, coach home section
│   ├── designsystem/components/      # LogItDialog, Stepper, SegmentedControl, FilterChip, PopoverMenu,
│   │                                 # EmptyState, SearchField, NumberField, RangeField, ExerciseCard, WeekRow, WeeksProgress
│   └── navigation/                   # Route.ClientDetail, Route.NewBlock, Route.BlockFlow graph
├── commonMain/composeResources/drawable/   # new icons
└── commonTest/kotlin/com/logit/app/block/  # BlockDraft, BlockRules, ExerciseLibrary, view models
```

**Structure Decision**: Same monorepo layout. Blocks are a new backend module `block/` next to
`auth/` and `invite/`, and a new mobile package `block/`; the client list endpoint stays in
`invite/api/` and only gains the plan status from `block/domain/`.

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

No deviations.
