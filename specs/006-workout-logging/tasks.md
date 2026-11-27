---

description: "Task list for 006-workout-logging"
---

# Tasks: Logging Workout Progress

**Input**: Design documents from `/specs/006-workout-logging/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII (research R12): week and block completion, set
filling, summary rules, the validation of logs, idempotent saving, the workout in progress store,
an authorization test for every endpoint (principle III), health data kept out of logs, and one
UI test of the main logging flow. A test task belongs to the same story as the code it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] log a workout, [US2] completion, [US3] feedback, [US4] swap, [US5] discard,
  [US6] change request, [US7] logging by the coach
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- Changelog: `backend/src/main/resources/db/changelog/sql/006-workout-logging.sql` (`schema 006`)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`)

---

## Phase 1: Setup

**Purpose**: icons and the UI test dependency

- [X] T001 [P] Export the icons listed in plan.md (Design Mapping → Tokens) from the frames into `mobile/shared/src/commonMain/composeResources/drawable/` with the converter used in 001 [Figma: 259:12993, 261:13140, 354:14084]
- [X] T002 [P] Add `org.jetbrains.compose.ui:ui-test` to `commonTest` of `mobile/shared/build.gradle.kts` (version catalog `mobile/gradle/libs.versions.toml`) for the UI test of the main flow (constitution VII)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: schema, entities, the log service with validation and completion, the app's log API,
the workout in progress model and store, routes

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

### Backend

- [X] T003 Create `schema 006` with changesets and rollbacks: table `workout_log` with data-model.md `workout_log.id`, `workout_log.client_id`, `workout_log.block_id`, `workout_log.workout_id`, `workout_log.week_number`, `workout_log.log_date`, `workout_log.started_at`, `workout_log.finished_at`, `workout_log.duration_seconds`, `workout_log.duration_manual`, `workout_log.logged_by`, `workout_log.logged_by_coach`, `workout_log.sleep_hours`, `workout_log.pain`, `workout_log.other_factors`, `workout_log.created_at`, the unique week constraint and the index; table `workout_log_exercise` with data-model.md `workout_log_exercise.id`, `workout_log_exercise.log_id`, `workout_log_exercise.position`, `workout_log_exercise.planned_exercise_id`, `workout_log_exercise.superset_key`, `workout_log_exercise.superset_rounds`, `workout_log_exercise.original_exercise_id`, `workout_log_exercise.exercise_id`, `workout_log_exercise.swapped`, the prescription copy columns, `workout_log_exercise.feedback_comment`, `workout_log_exercise.actual_rpe`; table `workout_log_set` with data-model.md `workout_log_set.log_exercise_id`, `workout_log_set.set_number`, `workout_log_set.amount`, `workout_log_set.weight_kg`; table `change_request` with data-model.md `change_request.id`, `change_request.client_id`, `change_request.coach_id`, `change_request.block_id`, `change_request.workout_id`, `change_request.planned_exercise_id`, `change_request.original_exercise_id`, `change_request.proposed_exercise_id`, `change_request.reason`, `change_request.status`, `change_request.created_at`
- [X] T004 [P] Entities and repositories in `be/log/persistence/LogEntities.kt` per data-model.md (extending `AssignedIdEntity`, plain UUID columns, new rows via `insert()`); queries: logs of blocks by block ids, a log with its exercises and sets, the latest logs of a client
- [X] T005 [P] `CompletionService` in `be/log/domain/CompletionService.kt` (research R7): logs of given blocks grouped by block, week and workout; `done` per week, `doneThisWeek`, `completedOn`, `logId`, `loggedByCoach`, and workouts left of a current block; unit tests in `be-test/log/domain/CompletionTest.kt` (empty, one log, a full week, logs in past weeks do not reduce workouts left of later weeks, a coach log)
- [X] T006 `LogValidator` in `be/log/domain/LogValidator.kt` (research R2, R3; contract ValidationFailed): the date per data-model.md `workout_log.log_date` and FR-003, including the previous week on the first day of a week (`LOG_DATE_INVALID`), check-in per data-model.md `workout_log.sleep_hours`, `workout_log.pain`, `workout_log.other_factors` (`CHECK_IN_INVALID`), duration per data-model.md `workout_log.duration_seconds` (`DURATION_INVALID`), planned exercises of the workout (`EXERCISE_NOT_IN_WORKOUT`), library exercises (`EXERCISE_UNKNOWN`), prescription ranges as `004`, sets per data-model.md `workout_log_set.set_number`, `workout_log_set.amount`, `workout_log_set.weight_kg`, feedback per data-model.md `workout_log_exercise.feedback_comment`, `workout_log_exercise.actual_rpe` (`VALUE_OUT_OF_RANGE`), at least one set (`NO_SETS`); unit tests in `be-test/log/domain/LogValidatorTest.kt`
- [X] T007 `WorkoutLogService` in `be/log/domain/WorkoutLogService.kt` (research R1 – R3): saves a log for a client (logged by the client or by the coach) in one transaction after validation, derives the week from the date, returns the stored log for a repeated id, answers `409 WORKOUT_ALREADY_LOGGED` on the unique week constraint, reads a log with exercise names and the week progress
- [X] T008 DTOs in `be/log/api/LogDtos.kt` per contracts/logging-api.yaml; `CheckIn` masks its values in `toString` (research R11)
- [X] T009 Completion in the `005` and `004` responses through `CompletionService`: `WeekStatusDto.done` and `logs`, `WorkoutSummaryDto.doneThisWeek`, `completedOn`, `logId` and the preview's `doneThisWeek`, `logId` in `be/block/domain/MyPlanService.kt`; `workoutsLeft` in `be/block/domain/PlanStatusService.kt`; integration test in `be-test/block/api/MyPlanApiIntegrationTest.kt` with a saved log

### Mobile

- [X] T010 [P] `LogApi` in `app/log/LogApi.kt` with the serializable models of contracts/logging-api.yaml, calls through `authorized`, and `FakeLogApi` in `app-test/testing/Fakes.kt`; new fields of the `005` models (`WeekStatus.logs`, `WorkoutSummary.completedOn`, `logId`) and `004` `ClientDetail.thisWeek`
- [X] T011 [P] `ActiveWorkout` model and rules in `app/log/ActiveWorkout.kt` (data-model.md, Device; research R4 – R6): created from the workout snapshot of the preview (or the coach's block), per exercise the performed exercise, set values, feedback; filling and clearing a set, "Fill remaining sets" from the first set, filled count and completion of an exercise, elapsed time and the time entered by hand, conversion to `WorkoutLogInput` with only filled sets; tests in `app-test/log/ActiveWorkoutTest.kt`
- [X] T012 [P] `ActiveWorkoutStore` in `app/log/ActiveWorkoutStore.kt` (interface, JSON, one per user) with `AndroidActiveWorkoutStore` in `mobile/shared/src/androidMain/kotlin/com/logit/app/log/` (Keystore AES-GCM as `AndroidSessionStore`) and `KeychainActiveWorkoutStore` in `mobile/shared/src/iosMain/kotlin/com/logit/app/log/` (as `KeychainSessionStore`), wired in `AppContainer` and the platform entry points; cleared on logout; round-trip test with an in-memory store in `app-test/log/ActiveWorkoutStoreTest.kt`
- [X] T013 [P] Design-system components in `app/designsystem/components/`: `SetRow` (Empty and Logged, badge, amount field with unit, weight field with "kg", hints) and `TextArea` [Figma: 259:12993, 146:10494]
- [X] T014 Navigation in `app/navigation/Route.kt` and `app/App.kt`: `Route.LogFlow(workoutId, clientId?)` graph whose entry owns one `WorkoutLogViewModel` (check-in, workout, feedback, request change, swap picker), `Route.LogSummary(logId, coach)`; a workout in progress found at app start opens the workout; the routes require a session

**Checkpoint**: storage, API and the workout model ready

---

## Phase 3: User Story 1 - Log a workout (Priority: P1) 🎯 MVP

**Goal**: The client starts a workout, logs sets, finishes it and sees the summary.

**Independent Test**: quickstart scenarios 1–8.

### Backend for User Story 1

- [X] T015 [US1] `MyLogController` in `be/log/api/MyLogController.kt`: `POST /api/v1/me/workouts/{workoutId}/logs` and `GET /api/v1/me/logs/{logId}` per contracts/logging-api.yaml, scoped to the caller as client (the workout of the caller's current block; research R11)
- [X] T016 [P] [US1] Integration and authorization tests in `be-test/log/api/MyLogApiIntegrationTest.kt`: a full log with a superset, a timed exercise, skipped sets and the time entered by hand is stored and read back with the prescription copy; a retry with the same id returns it once; a second log of the workout in the week gets 409; a date in a past week or in the future gets 422; the plan changed after logging leaves the log unchanged (SC-004); no session 401, another client and the coach 404; health data not in the log output (`be-test/common/LogSafetyTest.kt`)

### Mobile for User Story 1

- [X] T017 [P] [US1] `WorkoutSummaryRules` in `app/log/WorkoutSummaryRules.kt` (research R8, FR-021): duration, total volume, sets and exercises completed, top set (highest weight, ties more reps, "Bodyweight", "Done"); tests in `app-test/log/WorkoutSummaryRulesTest.kt`
- [X] T018 [US1] `WorkoutLogViewModel` in `app/log/WorkoutLogViewModel.kt`: start from the preview snapshot with the check-in (sleep required, date within FR-003), restore from the store, every change saved to the store, finish (at least one set) with save, failure with retry using the same id, clearing the store after the save, `409` and a closed week offering only discarding (FR-017a); tests in `app-test/log/WorkoutLogViewModelTest.kt`
- [X] T019 [US1] "Start workout" in `app/plan/WorkoutPreviewScreen.kt` for a not completed workout of the current week only (FR-001) and `CheckInSheet` in `app/log/CheckInSheet.kt` [Figma: 261:12903, 146:10494]
- [X] T020 [US1] `WorkoutLogScreen` in `app/log/WorkoutLogScreen.kt` with `WorkoutTimerHero`, `SupersetLogCard`, `ExerciseLogCard` (collapsed/expanded, counter, set table, "Fill remaining sets") and the save error; `WorkoutTimeDialog` in `app/log/WorkoutTimeDialog.kt` [Figma: 259:12993, 269:13789, 265:13328, 354:14084, 354:14381, 354:15237, 354:15379]
- [X] T021 [US1] `WorkoutSummaryScreen` in `app/log/WorkoutSummaryScreen.kt`: hero, stat tiles, "This week", "Before the workout", "Exercises · top set", "Done" [Figma: 261:13140]
- [X] T022 [P] [US1] UI test of the main flow in `mobile/shared/src/iosTest/kotlin/com/logit/app/log/LogWorkoutUiTest.kt` (runs on the iOS simulator; Android host tests have no UI environment): check-in, first set, "Fill remaining sets", finish, summary with fakes (constitution VII)
- [X] T023 [US1] Design check of the check-in, the workout detail states and the summary [Figma: 146:10494, 259:12993, 354:14084, 354:14381, 354:15237, 354:15379, 261:13140]

**Checkpoint**: US1 works on its own (MVP)

---

## Phase 4: User Story 2 - Completed workouts everywhere (Priority: P2)

**Goal**: Completion on the client's and the coach's screens, summaries of completed workouts, recent activity.

**Independent Test**: quickstart scenarios 9–10.

- [X] T024 [US2] `GET /api/v1/me/activity` in `be/log/api/MyLogController.kt` (research R10); `thisWeek` in `ClientDetailDto` of `be/block/api/BlockDtos.kt` and `be/block/api/BlockControllers.kt`; tests in `be-test/log/api/MyLogApiIntegrationTest.kt` and `be-test/block/api/BlockApiIntegrationTest.kt` (activity of 6 logs returns the latest 5; client detail this week with a coach log)
- [X] T025 [US2] Client completion in `app/plan/PlanComponents.kt` and `app/plan/PlanScreens.kt`: checked days in the week calendar, "All workouts done" / "Next week starts {date}", completed rows ("Completed today/yesterday/N days ago" with a check) opening the summary, past weeks with dates and checks; `PlanTexts.completed` and its tests in `app-test/plan/PlanRulesTest.kt` [Figma: 128:9299, 354:14989, 132:9538, 132:9719]
- [X] T026 [US2] `RecentActivity` on the client home in `app/plan/RecentActivity.kt` ("You logged a workout" / "{coach} logged a workout for you", date, chips; opens the summary) [Figma: 128:9299, 354:14989]
- [X] T027 [US2] Coach "This week" in `app/block/ClientDetailScreen.kt` ("Completed {date}" / "Not done yet", opens the summary through `GET /coach/logs/{id}`) and `GET /api/v1/coach/logs/{logId}` in `be/log/api/CoachLogController.kt` with authorization tests in `be-test/log/api/CoachLogApiIntegrationTest.kt` [Figma: 150:11041]
- [X] T028 [US2] Design check of the completion states [Figma: 128:9299, 354:14989, 132:9538, 132:9719, 150:11041]

**Checkpoint**: US1 and US2 work

---

## Phase 5: User Story 3 - Give feedback on an exercise (Priority: P3)

**Goal**: Comment and actual RPE per exercise.

**Independent Test**: quickstart scenario 11.

- [X] T029 [US3] `FeedbackSheet` in `app/log/FeedbackSheet.kt` with `ActualRpeField` (10 segments, "RPE 8 · Hard"), feedback in `ActiveWorkout` and its summary on the card ("Comment · RPE 8", "Your feedback"); band texts and tests in `app-test/log/ActiveWorkoutTest.kt` [Figma: 147:10461, 269:13789]
- [X] T030 [US3] Design check of the feedback sheet and the feedback states [Figma: 147:10461, 269:13789]

---

## Phase 6: User Story 4 - Swap an exercise (Priority: P4)

**Goal**: Swap with the library search, carried values, no weight target.

**Independent Test**: quickstart scenario 12.

- [X] T031 [US4] Swap mode of `ExercisePickerSheet` in `app/block/ExercisePickerScreens.kt` ("Swap exercise", "Replacing", the carry-over note) and the swap in `ActiveWorkout` (FR-029: same sets, amount, RPE, note, no weight, filled sets cleared, "Swapped from"); tests in `app-test/log/ActiveWorkoutTest.kt`; backend test of a swapped exercise in `be-test/log/api/MyLogApiIntegrationTest.kt` [Figma: 147:10802, 147:10852, 225:12636, 269:14069]
- [X] T032 [US4] Design check of the swap sheet and the swapped card [Figma: 147:10802, 147:10852, 269:14069]

---

## Phase 7: User Story 5 - Discard a workout (Priority: P5)

**Goal**: Discard with confirmation, nothing saved.

**Independent Test**: quickstart scenario 13.

- [X] T033 [US5] "Discard workout" link and back handling in `app/log/WorkoutLogScreen.kt` with `LogItDialog` ("Discard workout?", "Discard workout", "Keep training"); the view model clears the store without a request; tests in `app-test/log/WorkoutLogViewModelTest.kt` [Figma: 146:10576]

---

## Phase 8: User Story 6 - Request a change (Priority: P6)

**Goal**: Change requests sent immediately with the workout.

**Independent Test**: quickstart scenario 14.

- [X] T034 [US6] `POST /api/v1/me/change-requests` in `be/log/api/MyLogController.kt` with `ChangeRequestService` in `be/log/domain/ChangeRequestService.kt` (idempotent id, the client's coach, data-model.md `change_request.reason`, `SAME_EXERCISE`); tests and authorization in `be-test/log/api/ChangeRequestApiIntegrationTest.kt`
- [X] T035 [US6] `RequestChangeSheet` in `app/log/RequestChangeSheet.kt` (library search of `004`, "Why?", "Send request", failure text) and the "Pending" state in `FeedbackSheet`; sent requests kept in `ActiveWorkout`; tests in `app-test/log/WorkoutLogViewModelTest.kt` [Figma: 147:10696, 147:10576, 354:14743]

---

## Phase 9: User Story 7 - The coach logs a workout (Priority: P7)

**Goal**: "Log" in the client detail and logging on behalf of the client.

**Independent Test**: quickstart scenario 15.

- [X] T036 [US7] `POST /api/v1/coach/clients/{clientId}/workouts/{workoutId}/logs` in `be/log/api/CoachLogController.kt` (logged by the coach, `CoachClientAccess` scoping); tests and authorization in `be-test/log/api/CoachLogApiIntegrationTest.kt`
- [X] T037 [US7] "Log" in the coach's "This week" (`app/block/ClientDetailScreen.kt`) opening `Route.LogFlow` in coach mode: `LoggingForBanner`, check-in and workout as for the client, "Save workout for {client}", no "Request change"; "Logged by {coach}" on the summary and in recent activity [Figma: 150:11041, 354:14667, 261:13316, 354:14849]
- [X] T038 [US7] Design check of the coach logging states [Figma: 354:14667, 261:13316, 354:14849]

**Checkpoint**: all stories work

---

## Phase 10: Polish & Cross-Cutting Concerns

- [X] T039 [P] Documentation: KDoc of the `005` screens no longer describing completion as coming with UC04; `docs/design/figma-screens.md` updated if frames changed during the design checks
- [X] T040 Security review: every new endpoint scoped (research R11), check-in values not in logs (`be-test/common/LogSafetyTest.kt`), the workout in progress encrypted on both platforms, no secrets
- [ ] T041 Run `cd backend && ./gradlew test` and `cd mobile && ./gradlew :shared:allTests`, build the iOS app in Xcode, then the quickstart.md validation on Android and iOS

---

## Dependencies & Execution Order

- **Setup (Phase 1)** → **Foundational (Phase 2)** → stories in priority order US1 → US2 → US3 →
  US4 → US5 → US6 → US7 → **Polish**.
- Within Phase 2: T003 before T004; T004 before T005 – T007; T006 before T007; T007 before T009;
  T010 before T011 and T014; T011 before T012.
- **US2** needs saved logs of US1; **US3 – US6** extend the workout screen of US1; **US7** reuses
  the whole logging flow and the "This week" of US2.
- Files changed by several stories (`WorkoutLogScreen.kt`, `ActiveWorkout.kt`,
  `WorkoutLogViewModel.kt`, `MyLogController.kt`, `ClientDetailScreen.kt`, `App.kt`) are edited
  sequentially.

### Parallel Opportunities

- Phase 1: both tasks.
- Phase 2: backend track (T003 – T009) in parallel with the mobile track (T010 – T013).
- US1: backend T015 – T016 in parallel with T017.
- US6 backend (T034) in parallel with US3 – US5 app tasks.

---

## Implementation Strategy

1. Phases 1–2, then US1 → validate (quickstart 1–8) → demo (MVP)
2. US2 → validate (9–10)
3. US3 – US6 → validate (11–14)
4. US7 → validate (15)
5. Polish → full quickstart run

---

## Notes

- Commits are made only with the thesis author's approval and without AI attribution (see CLAUDE.md)
- Stop at any checkpoint to validate the story independently
