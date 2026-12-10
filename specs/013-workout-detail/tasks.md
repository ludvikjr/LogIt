---

description: "Task list for 013-workout-detail"
---

# Tasks: Exercise results in a saved workout

**Input**: Design documents from `/specs/013-workout-detail/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII: unit tests of `ExerciseResultsRules` and the
request count text (research R3), backend integration and authorization tests of the changed
responses (principle III) and a log-safety test of the change request reason (R5). A test task
belongs to the same story as the code it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] the client sees every set, [US2] the client sees their feedback and change
  request, [US3] the coach sees the same results, [US4] the feedback overview counts change requests
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- No changelog: the feature adds no schema (data-model.md)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`)

---

## Phase 1: Setup

No setup: no new dependency, icon or schema (plan, Tokens: `ic_clipboard_14`, `ic_dumbbell_16`,
`ic_message_16`, `ic_send_14`, `ic_trending_up_16` exist as drawables).

---

## Phase 2: Foundational (Blocking Prerequisites)

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

- [X] T001 [P] `ExerciseResultsRules` in `app/log/ExerciseResultsRules.kt` (research R3; data-model.md "Derived in the app"): the plan line ("3 × 6", "3 × 45 s"), the weight chip ("Goal 85 kg" / "Cap 85 kg") and the RPE chip ("RPE 7–8") of data-model.md `LoggedExercise.prescription`, the set rows of `LoggedExercise.sets` numbered 1…max(planned, highest logged) with "6 × 82.5 kg", "8", "45 s" or "Not logged", the top-set index (the comparison of `WorkoutSummaryRules.topSetValue`, none for non-rep units or without weights), "Sets · {logged} of {planned}", the card caption ("{workout} · {Ddd, Mon d}" or "Swapped from {original}") and the summary row marks (comment, change request); unit tests in `app-test/log/ExerciseResultsRulesTest.kt` (missing set, extra set, ties, timed, bodyweight, swapped)
- [X] T002 [P] Extract the exercise header card and the section title with an icon tile from `app/progress/ExerciseProgressSheet.kt` into public composables `ExerciseHeaderCard(label, name, caption)` and `IconSectionTitle(icon, title)` in the same file; the progress sheet uses them unchanged [Figma: 278:13051, 278:13208]
- [X] T003 `Route.ExerciseResults(logId, logExerciseId, coach)` in `app/navigation/Route.kt` and its `sheet` destination in `app/App.kt` with its own `LogSummaryViewModel` (research R2); add the route to the routes without the tab bar like `Route.ExerciseProgress`

**Checkpoint**: Foundation ready – user story work can begin

---

## Phase 3: User Story 1 - The client sees every set of a saved workout (Priority: P1) 🎯 MVP

**Goal**: Tapping an exercise in the summary opens "Exercise results" with the plan and every set;
"Exercise progress" continues to the progress sheet.

**Independent Test**: As a client, finish a workout with several weights, open an exercise in the
summary and compare the sets (quickstart scenarios 1, 3, 6).

### Implementation for User Story 1

- [X] T004 [US1] `ExerciseResultsSheet` in `app/log/ExerciseResultsSheet.kt`: `LogItSheet` "Exercise results", `ExerciseHeaderCard` with the label from `exerciseLabels` and the caption, "Plan" with the amount, the weight and RPE chips and `CoachNote` with the initial of data-model.md `WorkoutLog.coachFirstName`, "Sets · n of m" with the set rows and the "Top set" chip, the row "Exercise progress" / "Top set over time and records"; `LoadingIndicator` while loading and the load error with "Try again" (spec FR-001 – FR-004, FR-006, FR-009, Edge Cases) [Figma: 425:17603]
- [X] T005 [US1] `coachFirstName` in the saved log: `WorkoutLogDto` in `be/log/api/LogDtos.kt` filled in `WorkoutLogService.dto` (`be/log/domain/WorkoutLogService.kt`) from the block's coach, and `WorkoutLog.coachFirstName` (default "") in `app/log/LogApi.kt` (data-model.md `WorkoutLog.coachFirstName`, contracts/exercise-results-api.yaml `WorkoutLog`); assertion in `be-test/log/api/LogApiIntegrationTest.kt`
- [X] T006 [US1] Summary rows in `app/log/WorkoutSummaryScreen.kt` open `Route.ExerciseResults` through a new `onOpenExercise` callback instead of the progress; `App.kt` wires it for the client and the coach; "Exercise progress" in the sheet pops the sheet and opens `Route.ExerciseProgress` with the same `ProgressTarget` as before (`008` FR-008, FR-009) [Figma: 425:18001]
- [X] T007 [US1] Design check: compare the sheet with the screenshots of 425:17603 and 425:17870 and fix differences

**Checkpoint**: User Story 1 is fully functional and independently tested

---

## Phase 4: User Story 2 - The client sees their own feedback and change request (Priority: P1)

**Goal**: The sheet shows the actual RPE, the comment and the change request with "Pending" or
"Answered"; the summary rows mark comments and change requests.

**Independent Test**: Save a workout with a comment, an RPE and a change request; check the row
marks and the sheet; answer as the coach and check "Answered" (quickstart scenario 2).

### Tests for User Story 2 (required by principle VII)

- [X] T008 [P] [US2] In `be-test/log/api/LogApiIntegrationTest.kt`: `GET /api/v1/me/logs/{id}` of a log saved with a change request contains `changeRequest` with the proposed exercise, the reason and `PENDING`; after the coach's comment on the exercise it is `ANSWERED` with `answeredAt`; an exercise without a request has `changeRequest: null`; `GET /api/v1/coach/logs/{id}` of the active coach contains the same, another coach gets 404
- [X] T009 [P] [US2] In `be-test/feedback/api/FeedbackLogSafetyTest.kt` (or `be-test/log/api/CheckInLogSafetyTest.kt`): reading a log with a change request writes neither the reason nor the comment into the log output (research R5)

### Implementation for User Story 2

- [X] T010 [US2] `changeRequest: ChangeRequestDto?` in `LoggedExerciseDto` (`be/log/api/LogDtos.kt`) filled in `WorkoutLogService.dto` through `ChangeRequestRepository.findByLogExerciseIdIn` with the proposed exercise's name (data-model.md `LoggedExercise.changeRequest`, `ChangeRequest.status`; contracts/exercise-results-api.yaml `LoggedExercise`)
- [X] T011 [US2] `changeRequest: ChangeRequest? = null` in the app's `LoggedExercise` (`app/log/LogApi.kt`, the model of `app/feedback/FeedbackApi.kt`); parsing test in `app-test/log/` next to the existing log parsing tests
- [X] T012 [US2] Section "Feedback" of `ExerciseResultsSheet`: `RpeChip`, `CommentBubble` with the initial of `loggedByName`, `ChangeRequestCard` with "Pending" or "Answered"; no section without data (FR-005, FR-007) [Figma: 425:17603]
- [X] T013 [US2] Row marks of the summary in `app/log/WorkoutSummaryScreen.kt`: the message icon and the send icon in `accent/secondary` before the top set (FR-008) [Figma: 425:18001]
- [X] T014 [US2] Design check: compare the summary with the screenshot of 425:18001 and fix differences

**Checkpoint**: User Stories 1 and 2 both work independently

---

## Phase 5: User Story 3 - The coach sees the same results (Priority: P2)

**Goal**: The coach opens the sheet from the summary of a client's workout and from the workout
review.

**Independent Test**: As a coach, open an exercise from the summary and from the review, among
the awaiting and the other exercises (quickstart scenario 4).

### Implementation for User Story 3

- [X] T015 [US3] `WorkoutReviewScreen` in `app/feedback/FeedbackScreens.kt`: the exercise card header of an awaiting exercise and the rows of "Other exercises" open `Route.ExerciseResults(logId, exercise.id, coach = true)` through a new `onOpenExercise` callback wired in `app/App.kt`; the review keeps its state on the back stack (FR-001, research R2)
- [X] T016 [US3] Design check: compare the coach variant of the sheet with 425:17870 (swapped exercise, a set not logged) and fix differences

**Checkpoint**: User Stories 1–3 work independently

---

## Phase 6: User Story 4 - The coach sees change requests in the feedback overview (Priority: P3)

**Goal**: A waiting row shows "{n} change request(s)".

**Independent Test**: Save a workout with only a change request; the waiting row shows "1 change
request" (quickstart scenario 5).

### Tests for User Story 4 (required by principle VII)

- [X] T017 [P] [US4] In `be-test/feedback/api/ReviewApiIntegrationTest.kt`: a waiting log with one change request has `changeRequestCount: 1`, a log without any has 0
- [X] T018 [P] [US4] `ReviewRules.changeRequests(n)` ("1 change request", "2 change requests") with a test in `app-test/feedback/ReviewRulesTest.kt`

### Implementation for User Story 4

- [X] T019 [US4] `changeRequestCount` in `ReviewListItemDto` (`be/feedback/api/FeedbackDtos.kt`) filled in `ReviewService.items` (`be/feedback/domain/ReviewService.kt`) through `ChangeRequestRepository.findByLogExerciseIdIn` (data-model.md `ReviewListItem.changeRequestCount`, research R4)
- [X] T020 [US4] `changeRequestCount: Int = 0` in the app's `ReviewListItem` (`app/feedback/FeedbackApi.kt`) and the chip with `ic_send_14` in `accent/secondary-soft` / `accent/secondary` after the comment chip of `ReviewRowCard` in the waiting list (FR-011) [Figma: 425:18201]

**Checkpoint**: All user stories are independently functional

---

## Phase 7: Polish & Cross-Cutting Concerns

- [X] T021 [P] Update the contracts the feature changes: `specs/006-workout-logging/contracts/logging-api.yaml` (`WorkoutLog.coachFirstName`, `LoggedExercise.changeRequest`) and `specs/007-coach-feedback/contracts/feedback-api.yaml` (`ReviewListItem.changeRequestCount`) reference `specs/013-workout-detail/contracts/exercise-results-api.yaml`
- [X] T022 [P] Update the earlier specs whose behavior changes: `specs/006-workout-logging/spec.md` (FR-021: the summary row opens the exercise results), `specs/007-coach-feedback/spec.md` (FR-008, FR-009: the review's exercises open the exercise results) and `specs/008-progress-history/spec.md` (FR-008: the progress of an exercise is opened from the exercise results)
- [X] T023 Security review: no comment or reason in logs or error messages (FR-010), the new fields only in the responses of contracts/exercise-results-api.yaml
- [X] T024 Run the automated checks of quickstart.md (`backend ./gradlew test`, shared tests incl. iOS) and the iOS compile (Kotlin/Native compile and test link) and the Xcode app build for the simulator
- [X] T025 Quickstart scenarios 1–8 on the Android emulator (scenario 7 through `ExerciseResultsApiIntegrationTest`)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Foundational (Phase 2)**: No dependencies – BLOCKS all user stories
- **User Stories (Phase 3+)**: All depend on Foundational; done sequentially by priority
  (US1 → US2 → US3 → US4)
- **Polish (Phase 7)**: Depends on all user stories

### User Story Dependencies

- **US1 (P1)**: after Foundational; independent
- **US2 (P1)**: the sheet of US1 (T004) for the feedback section; the backend part is independent
- **US3 (P2)**: the sheet and route of US1 (T003, T004)
- **US4 (P3)**: independent of US1–US3

### Within Each User Story

- Backend response before the app model, the model before the screen; each story with UI ends with
  a design check against Figma.
- Tests belong to the story they test; a story is not done until they pass.

### Parallel Opportunities

- T001 and T002 touch different files.
- T008 and T009 with T010; T017 and T018 with T019.
- US4 can run in parallel with US1–US3.

---

## Parallel Example: User Story 4

```text
T017 ReviewApiIntegrationTest – change request count (backend)
T018 ReviewRules.changeRequests + test (app)
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 2: Foundational
2. Phase 3: User Story 1
3. **STOP and VALIDATE**: quickstart scenarios 1, 3, 6

### Incremental Delivery

1. Foundational → US1 (sets) → US2 (feedback) → US3 (coach) → US4 (overview chip)
2. Each story adds value without breaking the previous ones

---

## Notes

- [P] tasks = different files, no dependencies
- The [USn] story label maps a task to its story for traceability
- Stop at any checkpoint to validate the story independently
