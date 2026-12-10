# Implementation Plan: Exercise results in a saved workout

**Feature ID**: `013-workout-detail` | **Date**: 2026-12-09 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/013-workout-detail/spec.md`

**Use cases**: UC04, UC05, UC06

## Summary

A saved workout shows the full results of each exercise: tapping an exercise in the summary (`006`)
or in the coach's workout review (`007`) opens the sheet "Exercise results" with the plan, every
set, the client's feedback and the change request with its state; "Exercise progress" continues to
the progress sheet (`008`). The saved log response gets the change request of each exercise and the
coach's first name (research R1); the feedback overview rows get the number of change requests
(R4). No schema change and no new endpoint.

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001–012; nothing new

**Storage**: none new – reads `workout_log`, `workout_log_exercise`, `workout_log_set`,
`change_request` ([data-model.md](data-model.md))

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in `commonTest`
(mobile); the quickstart on the Android emulator

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: not specified; one more lookup of change requests per loaded log

**Constraints**: comments and change request reasons can describe pain: never in logs (`007`
FR-010, constitution III); readable only by the client and the active coach

**Scope**: changed responses `GET /api/v1/me/logs/{logId}`, `GET /api/v1/coach/logs/{logId}` and
`GET /api/v1/coach/reviews` ([contracts/exercise-results-api.yaml](contracts/exercise-results-api.yaml));
new sheet route `ExerciseResults`; changed screens: workout summary, workout review, feedback
overview

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | UC04 step 8 and postconditions (the log entry with actual values and feedback visible to both), UC04 6a.2, UC05 steps 2 and 4, UC06 1c.4 and 1d; UC04 step 8 updated (Clarifications) |
| II | Plan and actual are separate data | yes | the sheet shows the plan stored with the log and the logged sets side by side; nothing is merged or changed |
| III | Privacy and authorization by design | yes | the data rides on endpoints that already authorize the client and the active coach (R1); authorization tests for both log endpoints; reasons masked in `toString` (R5) |
| IV | Logged data is never lost | n/a | read-only |
| V | UI follows Figma | yes | frames 425:17603, 425:17870, 425:18001, 425:18201 designed before planning; see Design Mapping |
| VI | Simple basics, details on demand | yes | the summary keeps its overview with small marks; the details open in a sheet |
| VII | Tests where the logic can break | yes | unit tests of `ExerciseResultsRules` and the request count text (R3); backend integration tests of the change request in the log and the overview count; authorization and log-safety tests |
| VIII | Deliverable first | yes | US1 (the sheet with plan and sets) works on its own; US2–US4 add the feedback, the coach's entry points and the overview chip |
| — | Repository content | yes | no new file types, example values only |

Post-design re-check: unchanged, all gates pass.

## Design Mapping *(mandatory if the feature has UI)*

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Workout summary – exercise feedback | 425:18001 | `WorkoutSummaryScreen` (`Route.LogSummary`) | changed: row marks, the row opens the sheet |
| Exercise results sheet | 425:17603, 425:17870 | `ExerciseResultsSheet` (`Route.ExerciseResults`, sheet) | new |
| Coach – Workout review | 261:13761 | `WorkoutReviewScreen` (`Route.WorkoutReview`) | changed: exercises open the sheet |
| Coach – Feedback inbox – change request | 425:18201 | `FeedbackInboxScreen` (`ReviewRowCard`) | changed: chip "{n} change request(s)" |

### Components

| Figma component (variant) | Compose component | Exists? |
|---------------------------|-------------------|---------|
| Sheet header (278:13045) | `LogItSheet` | yes |
| Exercise card of the progress sheet (278:13051) | the header card of `ExerciseProgressSheet` | yes – extract `ExerciseHeaderCard(label, name, caption)` to share |
| Section title with icon tile (278:13208) | the "Recent sessions" title of `ExerciseProgressSheet` | yes – extract `IconSectionTitle(icon, title)` to share |
| Plan chips and coach note (261:12944, 261:12952) | `StatusChip`, `CoachNote` | yes |
| History card rows (278:13217) | `LogItCard` + rows | yes – set row built in the sheet |
| PR chip (278:13222) as "Top set" | `StatusChip` (`accent/secondary-soft`) | yes |
| RPE chip (261:13799), comment bubble (361:16491), change request card (361:16496) | `RpeChip`, `CommentBubble`, `ChangeRequestCard` | yes |
| Row card with chevron (366:15193) | `ProfileRow` in a `LogItCard` | yes |
| Inbox chips (195:12147) | `StatusChip` | yes |

### Tokens

`text/primary`, `text/secondary`, `accent/primary` + `accent/primary-soft` (tiles, plan amount),
`accent/secondary` + `accent/secondary-soft` (coach note, "Top set", "Pending", the feedback marks),
`bg/surface`, `bg/inset`, `border/subtle`; typography `Redesign/Body Strong`, `Redesign/Caption`,
`Redesign/Title 2`. Icons `icon/clipboard` (Plan), `icon/dumbbell`, `icon/message`, `icon/send`,
`icon/trendingUp` exist as drawables in the sizes used (14–18 dp); `ic_clipboard` is checked in the
tasks and added through `svg2vector` if missing. No token is missing.

## Project Structure

### Documentation (this feature)

```text
specs/013-workout-detail/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/exercise-results-api.yaml
└── tasks.md             # /speckit-tasks
```

### Source Code (repository root)

```text
backend/src/main/kotlin/com/logit/backend/
├── log/api/LogDtos.kt, log/domain/WorkoutLogService.kt     # changeRequest per exercise, coachFirstName
└── feedback/api/FeedbackDtos.kt, feedback/domain/ReviewService.kt   # changeRequestCount
backend/src/test/kotlin/com/logit/backend/
├── log/api/LogApiIntegrationTest.kt              # the request in the log for client and coach
└── feedback/api/ReviewApiIntegrationTest.kt, FeedbackLogSafetyTest.kt   # count, reason not logged

mobile/shared/src/commonMain/kotlin/com/logit/app/
├── log/LogApi.kt                                 # LoggedExercise.changeRequest, WorkoutLog.coachFirstName
├── log/ExerciseResultsRules.kt, log/ExerciseResultsSheet.kt   # new
├── log/WorkoutSummaryScreen.kt                   # marks, row opens the sheet
├── feedback/FeedbackScreens.kt, feedback/ReviewRules.kt, feedback/FeedbackApi.kt   # review rows, inbox chip
├── progress/ExerciseProgressSheet.kt             # shared header card and section title
├── navigation/Route.kt, App.kt                   # Route.ExerciseResults
mobile/shared/src/commonTest/kotlin/com/logit/app/
└── log/ExerciseResultsRulesTest.kt, feedback/ReviewRulesTest.kt, log/…   # rules and parsing
```

**Structure Decision**: existing modules; the sheet lives in `log/` next to the summary that owns
the log data.

## Complexity Tracking

No deviations.
