# Implementation Plan: Viewing History and Progress of Results

**Feature ID**: `008-progress-history` | **Date**: 2026-11-27 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/008-progress-history/spec.md`

**Use cases**: UC06 (1c delivered by `005` and `006`)

## Summary

The client gets the Progress tab with the totals of finished blocks and their list, and the
detail of a finished block with its weeks and workouts. The coach gets the Progress tab with the
overview of the current month, past blocks in the client detail and recent activity on the home
screen with the overview of all activity. Both open the progress of an exercise: the top set over
time with the goal and block starts, the estimated 1RM, the sessions and personal records.

Everything is read from the logs of `006` and the feedback of `007`; no table is added (research
R1). The backend computes finished blocks with `CompletionService` (R2), the sessions of an
exercise with `ProgressRules` for the top set, the 1RM and records (R3), the coach's month (R4) and
the activity (R5). The app adds a `progress/` package with a canvas chart (R6). Details in
[research.md](research.md).

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001–007 (Spring Boot 4.2, Spring Data JPA/Hibernate 7, Liquibase;
Kotlin Multiplatform + Compose Multiplatform 1.12, Ktor, navigation-compose); no new libraries,
the chart is drawn on a Compose `Canvas` (research R6)

**Storage**: PostgreSQL, schema changelog `sql/008-progress-history.sql` with indexes only (see
[data-model.md](data-model.md)); nothing stored on the device

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in `commonTest`
(mobile); unit tests of 1RM and personal records (constitution VII)

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: each screen is one request; the exercise progress serves every period from
one response

**Constraints**: read only (FR-028); check-in answers and comment texts never in logs
(constitution III, FR-030); finished blocks are closed (constitution II, FR-007)

**Scope**: 6 new endpoints (`GET /me/progress`, `GET /me/exercises/{id}/progress`,
`GET /coach/clients/{id}/exercises/{id}/progress`, `GET /coach/blocks/{id}/history`,
`GET /coach/progress`, `GET /coach/activity`) and changed `005`/`004` responses (finished blocks in
`/me/blocks/{id}`, past blocks in the client detail); new screens: client Progress tab, coach
Progress tab, exercise progress sheet, all activity; changed: coach home, client detail, block
detail (finished state) and the entry points of the exercise progress

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | Every UC06 flow is covered (spec, Use Case Coverage); 1c by `005`/`006`; videos (UC08), export (UC07) and the activity filter are out of scope. |
| II | Plan and actual are separate data | yes | History reads logs, which copy the prescription (`006`); finished blocks and past weeks stay closed (FR-007). |
| III | Privacy and authorization by design | yes | Endpoints scoped as in `004`–`007` (research R7) with authorization tests; comment texts and check-in answers masked in logs. |
| IV | Logged data is never lost | n/a | Only reads. |
| V | UI follows Figma | yes | Every screen and state maps to a frame (Design Mapping), including the 6 states designed for this feature. |
| VI | Simple basics, details on demand | yes | Totals first, blocks and weeks one level deeper, the exercise progress in a sheet on demand. |
| VII | Tests where the logic can break | yes | 1RM and personal records (required), completion of finished blocks and the month rule, authorization (research R8). |
| VIII | Deliverable first | yes | UC06 follows UC05 in the constitution order; US1 is demonstrable on its own. |
| — | Repository content | yes | No secrets or personal data; no new file types. |

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Fetch each node with the
`figma-design-to-code` workflow before implementing and compare with `get_screenshot`. Video
parts (UC08), the export icon (UC07) and the activity filter are not implemented.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Client – Progress, empty | 131:9679, 384:15337 | `ProgressScreen` in the Progress tab | new |
| Block detail – past block, week expanded | 132:9991, 384:15619 | `ClientBlockScreen` (`005`): finished state / `Route.ClientBlock` | changed |
| Exercise progress sheet and states | 278:13038, 384:15914, 384:16056 | `ExerciseProgressSheet` / `Route.ExerciseProgress(exerciseId, clientId?, plannedExerciseId?, label, prescription)` | new |
| Entry points (trend icon, rows) | 261:12903, 259:12993, 261:13140, 259:12579, 154:11383, 261:13316, 261:13761 | `WorkoutPreviewScreen`, `WorkoutLogScreen`, `WorkoutSummaryScreen`, `WorkoutEditorScreen`, `AdjustCopiedScreen`, `WorkoutReviewScreen` | changed |
| Coach – Progress, empty | 202:12288, 384:15431 | `CoachProgressScreen` in the Progress tab | new |
| Coach – Client detail (past blocks), past block | 421:16312, 150:11230 | `ClientDetailScreen` (`004`), `ClientBlockScreen` (coach) / `Route.CoachBlockHistory(blockId)` | changed / new route |
| Coach – Home (recent activity) | 148:10660 | `RecentActivityCard` in the coach home | new |
| Coach – All activity | 148:10875, 384:16366 | `AllActivityScreen` / `Route.Activity` | new |

### Components

| Figma component / pattern (variant) | Compose component | Exists? |
|-------------------------------------|-------------------|---------|
| Totals hero (dark card, three tiles) | `ProgressTotals` | no – create in `progress/` |
| Completed plan card (icon tile, name, dates, percent, bar, "N of M") | `FinishedBlockCard` | no – create in `progress/` |
| Completed hero with ring | `CompletionRing` (`005`) in a hero | yes – reuse |
| Week card collapsed / expanded | `PastWeekCard` (`005`/`006`) | yes – reuse |
| Range control "1M 3M 6M All" | `SegmentedControl` | yes |
| Line chart with goal line, block markers, selectable points | `TopSetChart` (Canvas) | no – create in `progress/` |
| Stat tiles "Est. 1RM", "Sessions", "To goal" | `StatTile` pattern of `WorkoutSummaryScreen` | yes – make shared |
| Recent sessions with "PR" chip | `SessionRow` | no – create in `progress/` |
| Coach totals ring hero, weekly bars, completion by client rows, records rows | `CoachTotals`, `WeeklyBars`, `ClientCompletionRow`, `RecordRow` | no – create in `progress/` |
| Activity item (icon tile, title, caption, quoted comment) | `ActivityRow` | no – create in `progress/` |
| Empty state | the pattern of `007` `EmptyInbox` | yes – make shared |
| Trend icon button | `RoundIconButton` with `icon/trendingUp` | icon missing – add |

### Tokens

All colors, type styles and effects exist in `LogItTheme`. Icons to add from Figma like in 001:
`trendingUp` (removed in `007`), `trophy` and `chart` sizes of the frames if missing.

## Project Structure

### Documentation (this feature)

```text
specs/008-progress-history/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── progress-api.yaml   # REST API (OpenAPI 3.1)
├── checklists/requirements.md
└── tasks.md                # /speckit-tasks
```

### Source Code (repository root)

Paths follow the structure of 001–007; only changed or new parts are listed.

```text
backend/src/main/
├── kotlin/com/logit/backend/
│   ├── progress/
│   │   ├── api/                      # MyProgressController (/me/progress, /me/exercises/{id}/progress),
│   │   │                             # CoachProgressController (/coach/progress, /coach/activity,
│   │   │                             # /coach/clients/{id}/exercises/{id}/progress, /coach/blocks/{id}/history), DTOs
│   │   └── domain/                   # ProgressRules, ClientProgressService, ExerciseProgressService,
│   │                                 # CoachProgressService, ActivityService
│   └── block/                        # MyPlanService: finished blocks in /me/blocks/{id}; ClientDetail.pastBlocks
└── resources/db/changelog/sql/008-progress-history.sql

backend/src/test/kotlin/com/logit/backend/progress/   # rules, integration and authorization tests

mobile/shared/src/
├── commonMain/kotlin/com/logit/app/
│   ├── progress/                     # ProgressApi, ProgressRules (periods, grouping), view models,
│   │                                 # ProgressScreen, CoachProgressScreen, ExerciseProgressSheet,
│   │                                 # TopSetChart, AllActivityScreen, RecentActivityCard, components
│   ├── plan/, log/, block/, feedback/ # trend icons and rows opening the exercise progress; finished block state
│   ├── home/                         # Progress tab enabled for both roles
│   └── navigation/                   # Route.ExerciseProgress, Route.CoachBlockHistory, Route.Activity
└── commonTest/kotlin/com/logit/app/progress/   # rules and view models
```

**Structure Decision**: Same monorepo layout. History and progress get a backend module
`progress/` that reads the `block/`, `log/` and `feedback/` repositories (read side only), and an
app package `progress/`. No platform-specific code.

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

No deviations.
