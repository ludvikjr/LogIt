---

description: "Task list for 005-current-workout"
---

# Tasks: Viewing the Current Workout

**Input**: Design documents from `/specs/005-current-workout/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII (research R9): unit tests of choosing the
current and next block and the weeks, validation of the workout duration, integration tests of the
`/me` endpoints, an authorization test for every endpoint (principle III), and app tests of the
plan rules and view model states. No UI tests. A test task belongs to the same story as the code
it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] home and workout preview, [US2] block overview, [US3] no workout scheduled,
  [US4] loading errors, [US5] workout duration (coach)
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- Changelog: `backend/src/main/resources/db/changelog/sql/005-current-workout.sql` (`schema 005`)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`)

---

## Phase 1: Setup

**Purpose**: icons

- [X] T001 [P] Export the icons listed in plan.md (Design Mapping → Tokens) from the frames into `mobile/shared/src/commonMain/composeResources/drawable/` with the converter used in 001 [Figma: 128:9299, 132:9538, 261:12903]

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: the duration column, the plan read model and `/me/plan`, the app's plan API, routes
and the shell

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

### Backend

- [X] T002 Create `schema 005` with the changeset `logit:005-current-workout-1` adding data-model.md `workout.duration_minutes` (with its check) and a rollback
- [X] T003 `Workout.durationMinutes` in `be/block/persistence/BlockEntities.kt` mapped to data-model.md `workout.duration_minutes` (nullable)
- [X] T004 `MyPlanService` in `be/block/domain/MyPlanService.kt` (research R1, R2, R4): blocks of the caller as client, the current block (date range contains today) and the next block (earliest start after today), `ClientBlock` with the weeks of `BlockCalendar` (`done` 0, research R3), workouts in block order with duration, exercise and superset counts and `doneThisWeek` false; finished blocks are never returned
- [X] T005 [P] Unit tests in `be-test/block/domain/MyPlanServiceTest.kt`: no block; a block starting tomorrow is the next block; on its start day it is current in week 1; on its last day it is current in the last week; the day after, it is neither; a current and a later block together; exercise and superset counts with a superset of three
- [X] T006 Client DTOs in `be/block/api/MyPlanDtos.kt` per contracts/plan-api.yaml (`PlanDto`, `ClientBlockDto`, `WorkoutSummaryDto`, `CoachDto`) and `GET /api/v1/me/plan` in `be/block/api/MyPlanController.kt` returning `today` and the coach's first name from `training_block.coach_id`; `/api/v1/me/**` requires an authenticated session in `be/common/security/SecurityConfig.kt` (no role)
- [X] T007 [P] Integration and authorization tests of `/me/plan` in `be-test/block/api/MyPlanApiIntegrationTest.kt`: no session 401; a client sees only their own blocks (another client's block of the same coach is absent); a coach with own training sees their own block; a coach without own training gets both blocks null; nothing is written by the call

### Mobile

- [X] T008 [P] `PlanApi` in `app/plan/PlanApi.kt` with the serializable models of contracts/plan-api.yaml (`Plan`, `ClientBlock`, `WorkoutSummary`, `ClientWorkout`, `ClientExercise`, `BlockContext`), calls through `authorized` like `BlockApi`, and `FakePlanApi` in `app-test/testing/Fakes.kt`
- [X] T009 [P] `PlanRules` and `PlanTexts` in `app/plan/PlanRules.kt` (data-model.md, Derived values): Up next (first workout not done this week), the seven days of the current week from its start date with today marked, completion count and percentage, the counts line ("45 min · 7 exercises", without duration when null), "N superset(s)"; tests in `app-test/plan/PlanRulesTest.kt` (block starting on a Wednesday, last day of a week, workout without duration, one and two supersets)
- [X] T010 [P] Design system in `app/designsystem/components/`: generalize `OwnPlanCard` to `PlanHeroCard` (overline, title, subtitle, optional chevron and click; `OwnPlanCard` stays as its `003` use), move `NextBlockCard` from `app/block/ClientDetailScreen.kt` to `PlanCards.kt` (client detail unchanged), add a light variant of `WeeksProgress` [Figma: 345:13681, 345:13725, 333:13415, 132:9538]
- [X] T011 Navigation in `app/navigation/Route.kt` and `app/App.kt`: `Route.ClientBlock(blockId)` and `Route.WorkoutPreview(workoutId)` with the push transitions of `004`; in `app/home/RoleShell.kt` enable the Workouts tab for clients and for client mode and pass `onOpenBlock` / `onOpenWorkout` to the tab contents (the Progress tab stays disabled)

**Checkpoint**: plan data and routes ready

---

## Phase 3: User Story 1 - See the upcoming workout on the home screen and preview it (Priority: P1) 🎯 MVP

**Goal**: The home screen shows the current week with "Up next"; the preview shows the full
prescription.

**Independent Test**: quickstart scenarios 5–8 and 13.

### Backend for User Story 1

- [X] T012 [US1] `GET /api/v1/me/workouts/{workoutId}` in `be/block/api/MyPlanController.kt` with `ClientWorkoutDto` per contracts/plan-api.yaml (research R6): workout, block context, coach first name, supersets, exercises in order with the exercise name; `404` for another user's workout or a finished block
- [X] T013 [P] [US1] Tests in `be-test/block/api/MyPlanApiIntegrationTest.kt`: a workout with a superset of three, all units, RPE value and range, Goal and Cap and notes is returned as saved by the coach (SC-002); authorization: no session 401, another client 404, the client's coach 404, a workout of a finished block 404

### Mobile for User Story 1

- [X] T014 [P] [US1] `CompletionRing` in `app/designsystem/components/PlanCards.kt` and `ThisWeekCard` with the week calendar and the "Up next" row with the play button in `app/plan/PlanComponents.kt` [Figma: 128:9299]
- [X] T015 [P] [US1] Preview components in `app/plan/WorkoutPreviewComponents.kt`: `PreviewHero` (chip, title, "About N min", "N exercises", "N supersets"), `PreviewExerciseCard` (badge, name, amount via `BlockTexts`, Goal/Cap and RPE chips, `CoachNote` with the coach's avatar), `PreviewSupersetCard` ("Superset · N rounds", rail, 1a, 1b … via the `004` numbering) [Figma: 261:12903]
- [X] T016 [US1] `PlanViewModel` in `app/plan/PlanViewModel.kt` (states loading, loaded, error; reload on every visit, FR-007) and `PlanHome` in `app/plan/PlanHome.kt` rendering `ThisWeekCard` for a current block; `RoleShell` shows `PlanHome` on Home for clients and in client mode (FR-008) [Figma: 128:9299, 184:12152]
- [X] T017 [US1] `WorkoutPreviewViewModel` in `app/plan/WorkoutPreviewViewModel.kt` and `WorkoutPreviewScreen` in `app/plan/WorkoutPreviewScreen.kt`: nav bar with back, hero, info note, "Exercises", cards in workout order; no progress icon, no "Start workout", no "more" button (spec, Out of Scope) [Figma: 261:12903]
- [X] T018 [P] [US1] Tests in `app-test/plan/PlanViewModelTest.kt` and `app-test/plan/WorkoutPreviewViewModelTest.kt`: loaded home with Up next, reload shows a changed plan, preview rows and grouping (1a–1c then 2), the chip "Week N · not done yet"
- [X] T019 [US1] Design check: compare the home card, the client-mode home and the preview with their frames and fix differences [Figma: 128:9299, 184:12152, 261:12903]

**Checkpoint**: US1 works on its own (MVP)

---

## Phase 4: User Story 2 - Select a workout from the block overview (Priority: P2)

**Goal**: The Workouts tab and the block detail with the current and past weeks.

**Independent Test**: quickstart scenarios 9–10.

- [X] T020 [US2] `GET /api/v1/me/blocks/{blockId}` in `be/block/api/MyPlanController.kt` returning `ClientBlockDto` for the caller's current or next block, `404` otherwise; tests in `be-test/block/api/MyPlanApiIntegrationTest.kt` (current block with past, current and upcoming weeks; another client, the client's coach and a finished block get 404)
- [X] T021 [P] [US2] Components in `app/plan/PlanComponents.kt`: client `CurrentBlockCard` (chip, chevron, name, "Week N of M · dates", weeks progress, "This week" row with dots and "N of M"), `BlockHeader`, `WeekCard` with ring, `WorkoutRow` (icon tile by position per research R8, name, counts line, "Start" pill / check / chevron), `PastWeekCard` (collapsible, "W{N}", "N of M", progress, workouts with status) [Figma: 131:9538, 132:9538, 132:9719]
- [X] T022 [US2] `WorkoutsTab` in `app/plan/WorkoutsTab.kt` ("YOUR TRAINING", "Workouts", the current block card opening the block detail; no calendar button, no past blocks) from `PlanViewModel` [Figma: 131:9538]
- [X] T023 [US2] `ClientBlockViewModel` in `app/plan/ClientBlockViewModel.kt` and `ClientBlockScreen` in `app/plan/ClientBlockScreen.kt` (reloads on every visit): header, current week with the workouts (row and "Start" open the preview, FR-012), past weeks latest first with the closed note, no section without past weeks [Figma: 132:9538, 132:9719]
- [X] T024 [P] [US2] Tests in `app-test/plan/ClientBlockViewModelTest.kt`: weeks order, past weeks only before the current week, first week without past weeks
- [X] T025 [US2] Design check of the Workouts tab and the block detail [Figma: 131:9538, 132:9538, 132:9719]

**Checkpoint**: US1 and US2 work

---

## Phase 5: User Story 3 - No workout scheduled (Priority: P3)

**Goal**: Home and Workouts without a current block; the next block can be opened read-only.

**Independent Test**: quickstart scenarios 1, 3, 4, 11 and 13.

- [X] T026 [US3] Home and Workouts states in `app/plan/PlanHome.kt` and `app/plan/WorkoutsTab.kt`: no block ("Your plan" / "No block scheduled" / "Your coach hasn't scheduled your next block yet."), next block ("Next block" / name / "Starts {date} · N weeks", opens the block detail), the "Next block" card under the current block in Workouts (FR-022, FR-023); client mode shows the own-plan card of `003` only when neither block exists [Figma: 345:13681, 345:13725, 345:13809, 345:13917, 345:14027, 330:13132]
- [X] T027 [US3] Next block in `app/plan/ClientBlockScreen.kt` ("Starts {date}", "First week · Week 1", rows with a chevron, no "Start", no completion, no past weeks; FR-023a) and in `app/plan/WorkoutPreviewScreen.kt` (chip "Starts {date}", FR-023b) [Figma: 345:14691, 345:14855]
- [X] T028 [P] [US3] Tests in `app-test/plan/PlanViewModelTest.kt` and `app-test/plan/ClientBlockViewModelTest.kt`: no block, next block only, current and next block, next block detail and preview chip
- [X] T029 [US3] Design check of the no-block and next-block states [Figma: 345:13681, 345:13725, 345:13809, 345:13917, 345:14027, 345:14691, 345:14855]

**Checkpoint**: US1–US3 work

---

## Phase 6: User Story 4 - The workout cannot be loaded (Priority: P4)

**Goal**: Loading errors with a retry.

**Independent Test**: quickstart scenario 12.

- [X] T030 [US4] Error states with `FieldMessage` and "Try again" (Secondary): `WorkoutPreviewScreen` "Can't load this workout. Check your connection and try again." (FR-024); `PlanHome`, `WorkoutsTab` and `ClientBlockScreen` "Can't load your plan. Check your connection and try again." (FR-025); texts in `app/plan/PlanTexts.kt` [Figma: 345:15102, 345:13764]
- [X] T031 [P] [US4] Tests in the view model tests of `app-test/plan/`: a failed load shows the error, retry after success shows the content, back is not blocked

**Checkpoint**: US1–US4 work

---

## Phase 7: User Story 5 - The coach sets the expected duration of a workout (Priority: P5)

**Goal**: "Duration (min)" in the workout editor, saved, copied and shown.

**Independent Test**: quickstart scenarios 2 and 7.

- [X] T032 [US5] Backend: `durationMinutes` in `WorkoutInput` and `WorkoutDto` in `be/block/api/BlockDtos.kt`, stored and returned by `be/block/domain/BlockService.kt`, validated in `be/block/domain/BlockValidator.kt` per data-model.md `workout.duration_minutes` (`VALUE_OUT_OF_RANGE` at `workouts[i].durationMinutes`)
- [X] T033 [P] [US5] Tests: `be-test/block/domain/BlockValidatorTest.kt` (null, 5, 300 accepted; 4, 301 refused) and `be-test/block/api/BlockApiIntegrationTest.kt` (create and update keep the duration; the client's plan and preview show it)
- [X] T034 [US5] App: `durationMinutes` in `app/block/BlockApi.kt` models, `app/block/BlockDraft.kt` (draft, conversion, copy, FR-027) and `app/block/BlockRules.kt` (5–300 per data-model.md `workout.duration_minutes`)
- [X] T035 [US5] "Duration (min)" field with the clock icon and placeholder "e.g. 45" in `app/block/WorkoutEditorScreen.kt`; workout rows "N min · N exercises · N supersets" in `app/block/BlockFormScreen.kt` (FR-028) [Figma: 153:11462, 259:12579, 153:11525]
- [X] T036 [P] [US5] Tests in `app-test/block/BlockDraftTest.kt`, `app-test/block/BlockRulesTest.kt` and `app-test/block/BlockEditorViewModelTest.kt`: duration converted both ways, copied with the block, out-of-range and non-whole values refused, row text with and without duration
- [X] T037 [US5] Design check of the duration field and the block form rows [Figma: 153:11462, 259:12579, 153:11525]

**Checkpoint**: all stories work

---

## Phase 8: Polish & Cross-Cutting Concerns

- [X] T038 [P] Documentation: KDoc of `RoleShell` and `OwnPlanCard` no longer describing client mode as without a plan; `docs/design/figma-screens.md` updated if frames changed during the design checks; constitution text about UC09 4a still accurate (no change expected)
- [X] T039 Security review: every `/me` query scoped to the caller (research R1), no personal data in logs (`be-test/common/LogSafetyTest.kt`), no secrets
- [ ] T040 Run `cd backend && ./gradlew test` and `cd mobile && ./gradlew :shared:allTests`, build the iOS app in Xcode, then the quickstart.md validation on Android and iOS

---

## Dependencies & Execution Order

- **Setup (Phase 1)** → **Foundational (Phase 2)** → stories in priority order US1 → US2 → US3 →
  US4 → US5 → **Polish**.
- Within Phase 2: T002 before T003; T003 before T004; T004 before T005 and T006; T006 before T007;
  T008 before T009 and T011.
- **US2** reuses `PlanViewModel` of US1; **US3** extends the screens of US1 and US2; **US4** adds
  error states to all client screens; **US5** is independent of US1–US4 on the coach side, its
  values appear in the client views built in US1–US3.
- Files changed by several stories (`MyPlanController.kt`, `PlanHome.kt`, `WorkoutsTab.kt`,
  `ClientBlockScreen.kt`, `WorkoutPreviewScreen.kt`, `RoleShell.kt`, `App.kt`) are edited
  sequentially.

### Parallel Opportunities

- Phase 2: backend track (T002–T007) in parallel with the mobile track (T008–T010).
- US1: backend T012–T013 in parallel with the components T014–T015.
- US5 can be built in parallel with US2–US4 (coach files only).

---

## Implementation Strategy

1. Phases 1–2, then US1 → validate (quickstart 5–8, 13) → demo (MVP)
2. US2 → validate (9–10)
3. US3 → validate (1, 3, 4, 11)
4. US4 → validate (12)
5. US5 → validate (2, 7)
6. Polish → full quickstart run

---

## Notes

- Commits are made only with the thesis author's approval and without AI attribution (see CLAUDE.md)
- Stop at any checkpoint to validate the story independently
