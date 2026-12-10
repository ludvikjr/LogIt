---

description: "Task list for 008-progress-history"
---

# Tasks: Viewing History and Progress of Results

**Input**: Design documents from `/specs/008-progress-history/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII (research R8): 1RM and personal records, the
completion of finished blocks and the month rule, an authorization test for every new endpoint
(principle III) and comment texts kept out of logs. A test task belongs to the same story as the
code it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] client's finished blocks, [US2] exercise progress, [US3] coach's overview,
  [US4] coach's recent activity
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components. Video
  parts (UC08), the export icon (UC07) and the activity filter are not implemented.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- Changelog: `backend/src/main/resources/db/changelog/sql/008-progress-history.sql` (`schema 008`)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`)

---

## Phase 1: Setup

- [X] T001 [P] Export `icon/trendingUp` and the icon sizes of the frames missing in code (plan.md, Tokens) into `mobile/shared/src/commonMain/composeResources/drawable/` with the converter used in 001 [Figma: 278:13038, 131:9679, 202:12288]
- [X] T002 [P] Create `schema 008` with the indexes of data-model.md (Indexes) and rollbacks

---

## Phase 2: Foundational (Blocking Prerequisites)

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

- [X] T003 [P] `ProgressRules` in `be/progress/domain/ProgressRules.kt` (research R3; data-model.md, Derived values): top set (highest weight, ties more reps; without weight the highest amount), Epley 1RM rounded for weight and at most 12 reps, personal records over the whole history (first session not a record); unit tests in `be-test/progress/domain/ProgressRulesTest.kt` with known values (constitution VII)
- [X] T004 [P] DTOs in `be/progress/api/ProgressDtos.kt` per contracts/progress-api.yaml; comment texts masked in `toString`
- [X] T005 [P] `ProgressApi` in `app/progress/ProgressApi.kt` with the models of contracts/progress-api.yaml and `FakeProgressApi` in `app-test/testing/Fakes.kt`; `ClientDetail.pastBlocks` in `app/block/BlockApi.kt`
- [X] T006 Navigation in `app/navigation/Route.kt` and `app/App.kt`: `Route.ExerciseProgress(exerciseId, clientId?, plannedExerciseId?, label, prescription)`, `Route.CoachBlockHistory(blockId)`, `Route.Activity`; the Progress tab enabled for both roles in `app/home/RoleShell.kt`; shared `EmptyState` from the `007` empty inbox (the stat tiles of the progress sheet have no icon, so the sheet keeps its own `Stat` instead of the summary's `StatTile`)

**Checkpoint**: rules, API and routes ready

---

## Phase 3: User Story 1 - The client reviews finished blocks (Priority: P1) 🎯 MVP

**Goal**: The Progress tab with the totals and finished blocks; the detail of a finished block.

**Independent Test**: spec US1: totals and list with known numbers; a block with weeks, a week with workouts, a workout's summary; no logging; empty state.

- [X] T007 [US1] `GET /api/v1/me/progress` with `ClientProgressService` in `be/progress/domain/ClientProgressService.kt` (research R2; FR-001 – FR-004) and finished blocks in `GET /api/v1/me/blocks/{id}` in `be/block/domain/MyPlanService.kt` (every week `PAST`); tests in `be-test/progress/api/ClientProgressApiIntegrationTest.kt` (totals, rounding, 0 %, a block finishing today vs. yesterday, logging into a finished block refused)
- [X] T008 [US1] `ProgressScreen` in `app/progress/ProgressScreen.kt` with `ProgressTotals` and `FinishedBlockCard`, the empty state and the load error with retry (FR-029) [Figma: 131:9679, 384:15337]
- [X] T009 [US1] Finished state of `ClientBlockScreen` in `app/plan/PlanScreens.kt`: "Completed" hero with the ring "{done} / {planned}", "Weeks" newest first with `PastWeekCard` expanding to workouts that open the summary, the note "This block is finished. Workouts can no longer be logged." [Figma: 132:9991, 384:15619]
- [X] T010 [P] [US1] Authorization tests for `/me/progress` and a finished `/me/blocks/{id}` in `be-test/progress/api/ProgressAuthorizationTest.kt`
- [ ] T011 [US1] Design check [Figma: 131:9679, 384:15337, 132:9991, 384:15619]

**Checkpoint**: the client sees finished blocks

---

## Phase 4: User Story 2 - Progress of an exercise (Priority: P2)

**Goal**: The exercise progress sheet from every entry point of UC06 1d.

**Independent Test**: spec US2: periods, tapping a point, 1RM, sessions, "To goal", PR marks, no sessions, without weight; the coach sees the client's progress.

- [X] T012 [US2] `GET /api/v1/me/exercises/{exerciseId}/progress` and `GET /api/v1/coach/clients/{clientId}/exercises/{exerciseId}/progress` with `ExerciseProgressService` in `be/progress/domain/ExerciseProgressService.kt` (research R3; FR-009 – FR-012): sessions of the performed exercise including swaps, top set, 1RM, PR, block starts, the goal of `plannedExerciseId` or the latest prescription; tests in `be-test/progress/api/ExerciseProgressApiIntegrationTest.kt`; authorization cases in `be-test/progress/api/ProgressAuthorizationTest.kt`
- [X] T013 [P] [US2] App rules in `app/progress/HistoryRules.kt` (named apart from the backend `ProgressRules`): period filter (1M, 3M, 6M, All from today), the latest top set and the change, "To goal" (not for a cap), texts "77.5 kg" / "10 reps" / "45 s"; tests in `app-test/progress/HistoryRulesTest.kt`
- [X] T014 [US2] `ExerciseProgressSheet` and `ExerciseProgressViewModel` in `app/progress/`: exercise card, range control, header with the selected session, `TopSetChart` on a Canvas (top set line, goal or cap line, block start markers, selectable points), stat tiles, "Recent sessions" with `SessionRow` and "PR", footnote; states without sessions and without weight; load error with retry [Figma: 278:13038, 384:15914, 384:16056]
- [X] T015 [US2] Client entry points: trend icon in `WorkoutPreviewScreen` (`app/plan/PlanScreens.kt`) and `WorkoutLogScreen` (`app/log/LogScreens.kt`, `app/log/LogComponents.kt`), the top-set rows of `WorkoutSummaryScreen` (`app/log/WorkoutSummaryScreen.kt`) opening `Route.ExerciseProgress` [Figma: 261:12903, 259:12993, 261:13140]
- [X] T016 [US2] Coach entry points: trend icon in `WorkoutEditorScreen` (`app/block/WorkoutEditorScreen.kt`), `AdjustCopiedScreen` (`app/block/AdjustCopiedScreen.kt`), the coach's `WorkoutLogScreen`, and the exercises of `WorkoutReviewScreen` (`app/feedback/FeedbackScreens.kt`), awaiting feedback and other, opening the client's progress [Figma: 259:12579, 154:11383, 261:13316, 261:13761]
- [ ] T017 [US2] Design check [Figma: 278:13038, 384:15914, 384:16056, 261:12903, 259:12993, 261:13140, 259:12579, 154:11383, 261:13316, 261:13761]

**Checkpoint**: exercise progress from every entry point

---

## Phase 5: User Story 3 - The coach's overview of the month (Priority: P3)

**Goal**: The coach's Progress tab, past blocks in the client detail and the past block detail.

**Independent Test**: spec US3: totals, six weeks, completion by client, records; client → past block.

- [X] T018 [US3] `GET /api/v1/coach/progress` with `CoachProgressService` in `be/progress/domain/CoachProgressService.kt` (research R4; FR-013 – FR-020): block weeks starting in the month, six calendar weeks, completion by client from the highest, records of the month with the gain, only active clients; tests in `be-test/progress/api/CoachProgressApiIntegrationTest.kt` (a block week starting on the last day of the month, own training excluded) and authorization cases
- [X] T019 [US3] `ClientDetail.pastBlocks` in `be/block/api/BlockDtos.kt` and `be/block/api/BlockControllers.kt`, `GET /api/v1/coach/blocks/{blockId}/history` in `be/progress/api/CoachProgressController.kt` (research R2); tests and authorization cases in `be-test/progress/api/CoachProgressApiIntegrationTest.kt`
- [X] T020 [US3] `CoachProgressScreen` and its view model in `app/progress/`: `CoachTotals` with the ring, the tiles "Active clients" and "New PRs", `WeeklyBars` with "This week is still in progress.", `ClientCompletionRow` (bar colors of FR-016) opening the client detail, `RecordRow`; the empty state and the load error [Figma: 202:12288, 384:15431]
- [X] T021 [US3] "Past blocks" in `app/block/ClientDetailScreen.kt` and the coach's past block through `Route.CoachBlockHistory` reusing the finished state of T009 with "{client} finished this block. Workouts can no longer be logged."; completed workouts open the review or the summary (`007` FR-029) [Figma: 421:16312, 150:11230]
- [ ] T022 [US3] Design check [Figma: 202:12288, 384:15431, 421:16312, 150:11230]

**Checkpoint**: the coach's overview and past blocks

---

## Phase 6: User Story 4 - The coach's recent activity (Priority: P4)

**Goal**: Recent activity on the coach's home and the overview of all activity.

**Independent Test**: spec US4: items of a logged workout with a comment, RPE and a swap; overview grouped; an item opens the review or the summary.

- [X] T023 [US4] `GET /api/v1/coach/activity?limit=N` with `ActivityService` in `be/progress/domain/ActivityService.kt` (research R5; FR-021 – FR-026): LOGGED, COMMENTED, RATED, SWAPPED items of the last 30 days, total count, review state; coach-logged and own training excluded; tests in `be-test/progress/api/ActivityApiIntegrationTest.kt`, authorization cases, and a comment text in `be-test/common/LogSafetyTest.kt`
- [X] T024 [US4] `RecentActivityCard` on the coach home (`app/App.kt`, `app/progress/`) with four items, "See all" and "Show all activity (N)", hidden without activity; `AllActivityScreen` with "This week", "Last week", "Earlier" (grouping in `app/progress/ProgressRules.kt` with tests); items open `Route.WorkoutReview` or `Route.LogSummary`; load error with retry in the overview (FR-029) [Figma: 148:10660, 148:10875, 384:16366]
- [ ] T025 [US4] Design check [Figma: 148:10660, 148:10875, 384:16366]

**Checkpoint**: recent activity

---

## Phase 7: Polish & Cross-Cutting Concerns

- [X] T026 [P] Documentation: KDoc of `005`–`007` code no longer describing history and progress as "UC06"; `docs/design/figma-screens.md` updated if frames change during the design checks
- [X] T027 Security review: every new endpoint scoped (research R7), comment texts and check-in answers not in logs, no secrets
- [ ] T028 Run the quickstart.md scenarios on the Android emulator (stop the emulator afterwards), the shared tests on the iOS simulator and build the iOS app

---

## Dependencies & Execution Order

- **Setup (Phase 1)** and **Foundational (Phase 2)** block all stories.
- **US1** is the MVP. **US2** needs the rules of T003. **US3** reuses the finished block state of
  T009 and the records of T003. **US4** is independent of US1–US3 after Foundational.
- Within a story: backend endpoints before the screens; tests with the code they test; every story
  ends with a design check against Figma.

### Parallel Opportunities

- Phase 1 and T003 – T005 in parallel.
- US2: T013 in parallel with T012; T015 and T016 touch different files.
- US4 can be done in parallel with US2/US3 by a second developer.

## Implementation Strategy

1. Setup and Foundational
2. US1 → MVP, validate with quickstart.md scenarios 1–4
3. US2 → exercise progress
4. US3 → coach's overview and past blocks
5. US4 → recent activity

## Notes

- [P] tasks = different files, no dependencies
- Commits are made only with the thesis author's approval (see CLAUDE.md)
- No field of data-model.md is new; the indexes are cited in T002
