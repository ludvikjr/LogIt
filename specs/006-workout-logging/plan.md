# Implementation Plan: Logging Workout Progress

**Feature ID**: `006-workout-logging` | **Date**: 2026-11-26 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/006-workout-logging/spec.md`

**Use cases**: UC04 (with the actual RPE in step 6 and the alternative flow 5c)

## Summary

The client starts a workout from the preview, fills in the check-in and logs the sets of each
exercise (the first set by hand, the rest with "Fill remaining sets"), can give feedback with a
comment and the actual RPE, swap an exercise, request a change in the plan, enter the workout
time by hand or discard the workout; finishing saves the log and shows the summary. The coach can
log a workout for a client from the client detail. Completion of workouts appears on the client's
home, block detail and past weeks and in the coach's client detail, client list and "Needs
attention".

The backend stores each log as a separate copy of what was performed with its prescription
(research R1, R2) in one idempotent request (R3), sends change requests immediately (R9) and
fills the completion fields that `005` left at zero from one completion service (R7). The app
keeps the workout in progress encrypted on the device until it is saved or discarded (R4) and
computes the summary in shared code (R8). Details in [research.md](research.md).

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001–005 (Spring Boot 4.2, Spring Data JPA/Hibernate 7, Liquibase;
Kotlin Multiplatform + Compose Multiplatform 1.12, Ktor, navigation-compose); for the UI test of
the main flow `org.jetbrains.compose.ui:ui-test` (Compose Multiplatform 1.12) in `commonTest`

**Storage**: PostgreSQL, schema changelog `sql/006-workout-logging.sql` (see
[data-model.md](data-model.md)); on the device the workout in progress, encrypted like the session
(Android Keystore / iOS Keychain, research R4)

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in `commonTest`
(mobile), one Compose UI test of the main logging flow (constitution VII)

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: filling a set and "Fill remaining sets" are immediate (no network);
saving a workout is one request

**Constraints**: entered values are never lost (constitution IV: the workout in progress on the
device, retry with the same id); the check-in is health data, encrypted on the device and never
logged (constitution III); a log never changes when the plan changes (constitution II); past weeks
are closed (FR-003)

**Scope**: 6 new endpoints (`POST /me/workouts/{id}/logs`, `GET /me/logs/{id}`, `GET /me/activity`,
`POST /me/change-requests`, `POST /coach/clients/{id}/workouts/{id}/logs`, `GET /coach/logs/{id}`)
and changed `005`/`004` responses (completion, client detail "This week"); 8 screens, sheets and
dialogs (check-in, workout detail, feedback, request change, swap, discard, workout time,
summary) and changed home, block detail and client detail

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | Every UC04 flow (main, 1a, 4a, 5a, 5b, 5c, 6a, 8a) is covered (spec, Use Case Coverage); the actual RPE and 5c are recorded in `docs/use-cases/UC04.md` and the spec's Clarifications. Videos (UC08), the coach's review and answers to requests (UC05) and progress (UC06) are out of scope. |
| II | Plan and actual are separate data | yes | Logs are separate tables with a copy of the prescription; swaps and coach-logged workouts are explicitly marked (`swapped`, `logged_by_coach`); past weeks and finished blocks refuse logs (research R1, R2). |
| III | Privacy and authorization by design | yes | Logs and requests are readable only by the client and their coach (research R11); authorization tests for every endpoint; the check-in (health data) is encrypted on the device and masked in logs, covered by `LogSafetyTest`. |
| IV | Logged data is never lost | yes | The workout in progress is kept on the device across app restarts (R4); a failed save keeps all values and retries idempotently (R3); after the first set, the rest of an exercise is one tap (R5). |
| V | UI follows Figma | yes | Every screen and state maps to a frame (Design Mapping), including the 8 states designed for this feature. |
| VI | Simple basics, details on demand | yes | Supersets collapsed, feedback, swap and requests one level deeper in sheets. |
| VII | Tests where the logic can break | yes | Week and block completion, set filling, summary rules, idempotent saving, authorization, and the UI test of the main logging flow (research R12). |
| VIII | Deliverable first | yes | UC04 follows UC03 in the constitution order; logging by the client is demonstrable on its own, logging by the coach builds on it. |
| — | Repository content | yes | No secrets or personal data; no new file types. |

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Fetch each node with the
`figma-design-to-code` workflow before implementing and compare with `get_screenshot`.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Pre-workout check-in (client, coach) | 146:10494, 354:14667 | `CheckInSheet` / `Route.LogFlow` graph, `Route.CheckIn` | new |
| Workout detail | 259:12993, 269:13789, 265:13328, 269:14069, 354:14084, 354:14381, 354:15237 | `WorkoutLogScreen` / `Route.WorkoutLog` | new |
| Coach – Log workout for client | 261:13316 | `WorkoutLogScreen` (coach mode) | new |
| Workout time dialog | 354:15379 | `WorkoutTimeDialog` | new |
| Exercise feedback sheet | 147:10461, 147:10576 | `FeedbackSheet` / `Route.ExerciseFeedback` | new |
| Request change sheet | 147:10696, 354:14743 | `RequestChangeSheet` / `Route.RequestChange` | new |
| Swap exercise sheet, filters | 147:10802, 147:10852, 225:12636 | `ExercisePickerSheet` of `004` (mode Swap), `ExerciseFilterSheet` | changed |
| Discard workout alert | 146:10576 | `LogItDialog` | new use |
| Workout summary | 261:13140, 354:14849 | `WorkoutSummaryScreen` / `Route.LogSummary(logId)` | new |
| Workout preview "Start workout" | 261:12903 | `WorkoutPreviewScreen` (`005`) | changed |
| Home: completion, all done, recent activity | 128:9299, 354:14989 | `ThisWeekCard`, `RecentActivity` | changed / new |
| Block detail: completed rows, past weeks | 132:9538, 132:9719 | `ClientBlockScreen` (`005`) | changed |
| Coach – Client detail "This week" | 421:16312 | `ClientDetailScreen` (`004`) | changed |

### Components

| Figma component / pattern (variant) | Compose component | Exists? |
|-------------------------------------|-------------------|---------|
| Set row (Empty, Logged) with set badge, amount and weight fields | `SetRow` | no – create in `designsystem` |
| Exercise log card collapsed / expanded (badge, counter chip "n/N", swap and collapse buttons, prescription chips, coach note, set table, "Fill remaining sets", feedback row) | `ExerciseLogCard`, `SupersetLogCard` | no – create in `log/` |
| Workout timer hero (chip, time, started at, discard link) | `WorkoutTimerHero` | no – create in `log/` |
| Logging-for banner | `LoggingForBanner` | no – create |
| Text area (check-in, comment, reason) | `TextArea` | no – create in `designsystem` |
| Actual RPE row with the 10-segment bar and the band chip | `ActualRpeField` | no – create in `log/` |
| Summary hero, stat tiles, check-in card, top set rows | `SummaryHero`, `StatTile`, `CheckInCard`, `TopSetRow` | no – create in `log/` |
| Recent activity card "You logged a workout" with chips | `ActivityCard` | no – create in `plan/` |
| Dialog (discard), two-field dialog (workout time) | `LogItDialog`, `RpeDialog` pattern of `004` | yes – reuse; generalize the two-field dialog |
| Sheet, search field, filter chips, exercise rows | `LogItSheet`, `SearchField`, `FilterChip`, `ExercisePickerSheet` | yes |
| Coach note, prescription chips, completion ring, week card rows | `CoachNote`, `CompletionRing`, `WorkoutRow` (`005`) | yes |

### Tokens

All colors, type styles and effects exist in `LogItTheme`. Icons to add from the frames where
the code has no matching size (e.g. `timer`, `trophy`, `message`, `copy` for "Fill remaining
sets"), converted like in 001. The video icons of the feedback sheet belong to UC08.

## Project Structure

### Documentation (this feature)

```text
specs/006-workout-logging/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── logging-api.yaml    # REST API (OpenAPI 3.1)
├── checklists/requirements.md
└── tasks.md                # /speckit-tasks
```

### Source Code (repository root)

Paths follow the structure of 001–005; only changed or new parts are listed.

```text
backend/src/main/
├── kotlin/com/logit/backend/
│   ├── log/
│   │   ├── api/                      # MyLogController (/me/workouts/{id}/logs, /me/logs, /me/activity,
│   │   │                             # /me/change-requests), CoachLogController, DTOs
│   │   ├── domain/                   # WorkoutLogService, LogValidator, ChangeRequestService, CompletionService
│   │   └── persistence/              # WorkoutLog, WorkoutLogExercise, WorkoutLogSet, ChangeRequest + repositories
│   └── block/                        # MyPlanService, PlanStatusService, ClientDetailController use CompletionService
└── resources/db/changelog/sql/006-workout-logging.sql

backend/src/test/kotlin/com/logit/backend/log/   # validator and completion unit tests, integration and authorization tests

mobile/shared/src/
├── commonMain/kotlin/com/logit/app/
│   ├── log/                          # LogApi, ActiveWorkout (model + rules), ActiveWorkoutStore, WorkoutLogViewModel,
│   │                                 # CheckInSheet, WorkoutLogScreen, FeedbackSheet, RequestChangeSheet,
│   │                                 # WorkoutTimeDialog, WorkoutSummaryRules, WorkoutSummaryScreen, components
│   ├── plan/                         # completion in ThisWeekCard, ClientBlockScreen; RecentActivity; "Start workout"
│   ├── block/                        # ClientDetailScreen "This week" and "Log"; ExercisePickerSheet swap mode
│   ├── designsystem/components/      # SetRow, TextArea
│   └── navigation/                   # Route.LogFlow graph, Route.LogSummary
├── androidMain/…/log/AndroidActiveWorkoutStore.kt   # encrypted like AndroidSessionStore
├── iosMain/…/log/KeychainActiveWorkoutStore.kt      # Keychain like KeychainSessionStore
└── commonTest/kotlin/com/logit/app/log/             # rules, store round trip, view models, UI test of the main flow
```

**Structure Decision**: Same monorepo layout. Logs get a new backend module `log/` next to
`block/` (plan) because they are the "actual" side of constitution II; `block/` reads completion
from it. The app gets a new package `log/`; the encrypted store has platform implementations
because the session store already has them (constitution, Technical Constraints: platform code
only where unavoidable).

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

No deviations.
