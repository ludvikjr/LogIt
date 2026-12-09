---

description: "Task list for 007-coach-feedback"
---

# Tasks: Providing Feedback to the Client

**Input**: Design documents from `/specs/007-coach-feedback/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII (research R12): the rule for workouts awaiting
review, idempotent sending of comments and feedback, the review ordering, the draft store, an
authorization test for every new endpoint (principle III) and comment and feedback texts kept out
of logs. No new UI test (the UC04 main flow test of `006` stays). A test task belongs to the same
story as the code it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] review and overall feedback, [US2] exercise comments, [US3] client
  notified, [US4] home card and client detail, [US5] change requests
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components. Video
  parts (UC08) and the progress chevron (UC06) of the frames are not implemented.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- Changelog: `backend/src/main/resources/db/changelog/sql/007-coach-feedback.sql` (`schema 007`)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`)

---

## Phase 1: Setup

**Purpose**: icons

- [X] T001 [P] Export `icon/trendingUp` and the icon sizes missing in code (plan.md, Design Mapping → Tokens) from the frames into `mobile/shared/src/commonMain/composeResources/drawable/` with the converter used in 001 [Figma: 261:13761, 195:12278]

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: schema, entities, the review rule and access, the app's feedback API, the draft
store, shared components and routes

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

### Backend

- [X] T002 Create `schema 007` with changesets and rollbacks, in this order: (1) `change_request` gets data-model.md `change_request.log_exercise_id` (nullable at first), `change_request.answered_at` and the widened `change_request.status` check with the `ANSWERED` ⇔ `answered_at` check; existing rows are linked and the unlinkable ones deleted per data-model.md (migration of existing rows, research R2), then `log_exercise_id` becomes `NOT NULL` and unique; the changeset comment states that it migrates existing rows and inserts no data (constitution, Technical Constraints); (2) `workout_log` gets data-model.md `workout_log.needs_review` with its partial index and the update of existing logs per research R1; (3) table `exercise_comment` with data-model.md `exercise_comment.id`, `exercise_comment.log_id`, `exercise_comment.log_exercise_id`, `exercise_comment.coach_id`, `exercise_comment.text`, `exercise_comment.sent_at`; (4) table `workout_feedback` with data-model.md `workout_feedback.id`, `workout_feedback.log_id`, `workout_feedback.coach_id`, `workout_feedback.text`, `workout_feedback.sent_at`, `workout_feedback.seen_at` and the index on `(coach_id, sent_at DESC)`; the migration of existing rows is verified on the dev database in T042
- [X] T003 [P] Entities and repositories in `be/feedback/persistence/FeedbackEntities.kt` (`ExerciseComment`, `WorkoutFeedback`; extending `AssignedIdEntity`, plain UUID columns, new rows via `insert()`, texts masked in `toString`, research R10) and the changed `ChangeRequest` and `WorkoutLog.needsReview` in `be/log/persistence/LogEntities.kt`; queries: waiting logs of a coach's active clients, reviewed logs of a coach since a time, comments and requests of a log, feedback of logs by ids
- [X] T004 [P] Review rule in `be/log/domain/ReviewRules.kt` (research R1, FR-001): `needsReview(loggedByCoach, ownTraining, exercises)` true for a client log outside own training with a non-blank comment or a change request; set in `WorkoutLogService` when a log is saved; unit tests in `be-test/log/domain/ReviewRulesTest.kt` (comment, request only, RPE only, blank comment, coach-logged, own training)
- [X] T005 `ReviewAccess` in `be/feedback/domain/ReviewAccess.kt` (research R9, FR-026): resolves a log for a coach through `CoachClientAccess.client` and requires `needs_review`, otherwise `404 NOT_FOUND`; resolves a log for a client as its own; new problem codes `COMMENT_EXISTS`, `EXERCISE_NOT_AWAITING_FEEDBACK`, `WORKOUT_ALREADY_REVIEWED` in `be/common/api/ProblemCode.kt`
- [X] T006 [P] DTOs in `be/feedback/api/FeedbackDtos.kt` per contracts/feedback-api.yaml (`TextInput`, `ReviewListItem`, `WorkoutReview`, `ExerciseFeedback`, `ChangeRequest`, `CoachComment`, `OverallFeedback`, `ClientFeedback`, `FeedbackSummary`); `TextInput` validated per data-model.md `exercise_comment.text` and `workout_feedback.text` (`VALUE_OUT_OF_RANGE`); text fields masked in `toString` (research R10)

### Mobile

- [X] T007 [P] `FeedbackApi` in `app/feedback/FeedbackApi.kt` with the serializable models of contracts/feedback-api.yaml and calls through `authorized`, and `FakeFeedbackApi` in `app-test/testing/Fakes.kt`; new fields of the `006` models in `app/log/LogApi.kt` (`WorkoutLog.feedback`, `ActivityItem` of type `WORKOUT_REVIEWED`, `ThisWeekWorkout.reviewState`)
- [X] T008 [P] `FeedbackDraftStore` in `app/feedback/FeedbackDraftStore.kt` (research R5; data-model.md, Device: unsent drafts): JSON in its own `SecureTextStore`, one per signed-in coach, per log the unsent exercise comments and the unsent overall feedback with their send ids; wired with `AndroidSecureTextStore` and `KeychainTextStore` like the workout in progress in `AppContainer` and the platform entry points; `SessionManager.onLogout` becomes a list of listeners in `app/core/session/SessionManager.kt` and both stores clear on logout; tests in `app-test/feedback/FeedbackDraftStoreTest.kt` (round trip, another user ignored, cleared on logout)
- [X] T009 [P] Review rules in `app/feedback/ReviewRules.kt` (research R6, R7, R11): exercises awaiting feedback first in workout order, the others after them, not performed without filled sets (FR-008, FR-009); waiting time texts ("2 hours", "3 days") from `savedAt`; appending a quick reply to the feedback text (Edge Cases); tests in `app-test/feedback/ReviewRulesTest.kt`
- [X] T010 [P] Shared components: `CheckInCard` from `app/log/WorkoutSummaryScreen.kt` made reusable; `PillAction` (the pill actions of the review cards, which differ from `SoftButton`), `CommentBubble` (client, coach, unsent; avatar; meta line) and `ReviewExerciseCard` (badge, name, prescription with the top set from `WorkoutSummaryRules`, RPE chip, content slot) in `app/feedback/FeedbackComponents.kt` [Figma: 261:13761, 361:15139]
- [X] T011 Navigation in `app/navigation/Route.kt` and `app/App.kt`: `Route.FeedbackInbox`, `Route.WorkoutReview(logId)`, `Route.CoachFeedback(logId)`; the routes require a session

**Checkpoint**: storage, access, API, drafts and shared components ready

---

## Phase 3: User Story 1 - Review a workout and send overall feedback (Priority: P1) 🎯 MVP

**Goal**: The coach opens the overview, reviews a workout and sends overall feedback with a
quick reply; the workout moves to the reviewed ones and the client reads the feedback.

**Independent Test**: spec US1: a workout with a comment is listed, one with only RPE is not;
the review shows its content; feedback with a quick reply is sent and the workout is reviewed;
the client reads the feedback from the summary.

- [X] T012 [US1] `GET /api/v1/coach/reviews?state=WAITING|REVIEWED` in `be/feedback/api/CoachReviewController.kt` with `ReviewService` in `be/feedback/domain/ReviewService.kt` (research R7; FR-002, FR-003): waiting logs of active clients, the longest waiting first, with the comment count and the first client comment with its actual RPE; reviewed in the last 30 days by data-model.md `workout_feedback.sent_at`, newest first; integration tests in `be-test/feedback/api/ReviewApiIntegrationTest.kt` (order, RPE-only log missing, coach-logged and own training missing, 31 days old missing, inactive client missing)
- [X] T013 [US1] `GET /api/v1/coach/logs/{logId}/review` in `be/feedback/api/CoachReviewController.kt` (research R6; FR-006 – FR-009, FR-018): the `006` log, the client's name, `savedAt`, the state, per exercise the client comment, actual RPE, change request and coach comment, the overall feedback; tests in `be-test/feedback/api/ReviewApiIntegrationTest.kt`
- [X] T014 [US1] `POST /api/v1/coach/logs/{logId}/feedback` with `WorkoutFeedbackService` in `be/feedback/domain/WorkoutFeedbackService.kt` (research R4; FR-016 – FR-021): data-model.md `workout_feedback.id` from the app, same id returns `200`, another id `409 WORKOUT_ALREADY_REVIEWED`; tests in `be-test/feedback/api/FeedbackApiIntegrationTest.kt` (idempotent retry, second device refused, the log leaves the waiting list)
- [X] T015 [US1] Client reading: `GET /api/v1/me/logs/{logId}/feedback` in `be/feedback/api/MyFeedbackController.kt` (research R6; FR-023 – FR-025; `404` without comment and feedback) and `WorkoutLog.feedback` (`FeedbackSummary`) in `be/log/domain/WorkoutLogService.kt` and `be/log/api/LogDtos.kt` (research R8); tests in `be-test/feedback/api/MyFeedbackApiIntegrationTest.kt`
- [X] T016 [P] [US1] Authorization tests for `GET /coach/reviews`, `GET /coach/logs/{id}/review`, `POST /coach/logs/{id}/feedback`, `GET /me/logs/{id}/feedback` in `be-test/feedback/api/FeedbackAuthorizationTest.kt`: another coach, another client, an inactive client, a client calling coach endpoints, a coach-logged log and an own-training log → `404` / `403` (research R9)
- [X] T017 [P] [US1] `LogSafetyTest` in `be-test/common/LogSafetyTest.kt` extended with an overall feedback text: it never appears in the application log (FR-010, research R10)
- [X] T018 [US1] `FeedbackInboxViewModel` and `FeedbackInboxScreen` in `app/feedback/`: "To review", "Waiting · N" / "Reviewed", row cards with avatar, client, workout · day, "Waiting {time}", "{n} comment(s)", "RPE {n} · {band}" and the quoted first comment; reviewed rows with "Reviewed {day}"; the note under the list; empty state "Nothing to review"; load error with retry (FR-005); tests in `app-test/feedback/FeedbackInboxViewModelTest.kt` [Figma: 195:12147, 198:12206, 361:14774]
- [X] T019 [US1] `WorkoutReviewViewModel` in `app/feedback/WorkoutReviewViewModel.kt`: loads the review with a load error and retry (FR-005), overall feedback text with quick replies (research R11), send enabled with text, send with the id kept in `FeedbackDraftStore` so that a failure keeps the draft and a retry reuses the id (FR-019), `WORKOUT_ALREADY_REVIEWED` shows the note and reloads (FR-020), reviewed state read-only; tests in `app-test/feedback/WorkoutReviewViewModelTest.kt`
- [X] T020 [US1] `WorkoutReviewScreen` in `app/feedback/WorkoutReviewScreen.kt`: header, summary chips (duration, "N of M sets", volume, swaps) from `WorkoutSummaryRules`, "Before the workout" with `CheckInCard` (hidden for a skipped check-in), "Waiting for your feedback · N" with `ReviewExerciseCard`, "Other exercises" rows with the top set and "Not performed", "Overall feedback" field with quick-reply chips, "Send feedback" with "{client} gets a notification with your feedback." and the send error; read-only reviewed variant with "Sent · {date, time}" and "This workout has already been reviewed." [Figma: 261:13761, 361:16128, 361:15683, 361:15951]
- [X] T021 [US1] Entry from the coach home: `ReviewCard` with the number of workouts awaiting review and the link to the overview in the coach home content (`app/home/RoleShell.kt` `coachHome` slot, `app/App.kt`) [Figma: 148:10660]
- [X] T022 [US1] Client side: `CoachFeedbackViewModel` and `CoachFeedbackScreen` in `app/feedback/` ("Feedback"; `CoachMessageCard` with "{coach} reviewed your workout", workout · date, the text; "On your exercises" with the client's comment, "RPE {n} · {band} · 1 comment from {coach}" and the coach's comment; load error with retry) and the feedback card under the hero of `app/log/WorkoutSummaryScreen.kt` ("{coach} reviewed your workout" / "{date} · N comments", opens the coach feedback) [Figma: 195:12278, 361:16649]
- [X] T023 [US1] Design check of the overview, the review states, the coach feedback and the summary card [Figma: 195:12147, 198:12206, 361:14774, 261:13761, 361:16128, 361:15683, 361:15951, 195:12278, 361:16649]

**Checkpoint**: the coach reviews workouts with overall feedback and the client reads it

---

## Phase 4: User Story 2 - Comment on an exercise (Priority: P2)

**Goal**: The coach replies to an exercise with the client's comment; a failed comment stays as an
unsent draft until retried or deleted.

**Independent Test**: spec US2: two exercises with comments, one sent, one failed offline, the
draft survives reopening, the retry sends it once; the client sees both comments.

- [X] T024 [US2] `POST /api/v1/coach/logs/{logId}/exercises/{logExerciseId}/comment` in `be/feedback/api/CoachReviewController.kt` with `ExerciseCommentService` in `be/feedback/domain/ExerciseCommentService.kt` (research R3; FR-011 – FR-015, FR-021): data-model.md `exercise_comment.id` from the app, same id `200`, data-model.md `exercise_comment.log_exercise_id` unique (`409 COMMENT_EXISTS`), only an exercise awaiting feedback (`409 EXERCISE_NOT_AWAITING_FEEDBACK`), not after the overall feedback (`409 WORKOUT_ALREADY_REVIEWED`); tests in `be-test/feedback/api/CommentApiIntegrationTest.kt`; authorization cases added to `be-test/feedback/api/FeedbackAuthorizationTest.kt`; a comment text added to `be-test/common/LogSafetyTest.kt`
- [X] T025 [US2] Comments in `WorkoutReviewViewModel` (`app/feedback/WorkoutReviewViewModel.kt`): "Reply" opens the field with the client's comment above it, send enabled with text, sent comment with its time and no reply (FR-012), failure kept in `FeedbackDraftStore` as "Not sent" with retry (same id) and delete (FR-014), drafts restored when the review opens, overall feedback blocked while a comment is unsent (FR-017); tests in `app-test/feedback/WorkoutReviewViewModelTest.kt`
- [X] T026 [US2] Comment states in `ReviewExerciseCard` and `WorkoutReviewScreen`: "Reply", the comment field with "Cancel" / "Send", the sent coach comment with "Sent · {time}", the faded unsent comment with "Not sent", "Can't send the comment. Check your connection and try again.", "Retry" / "Delete", and "Send or delete the unsent comment before you send the feedback." above the disabled "Send feedback" [Figma: 361:15139, 361:15409]
- [X] T027 [US2] Comments before the overall feedback on the client side (FR-024, FR-025): `CoachFeedbackScreen` without the coach message when the feedback is null, and the summary card "{coach} commented on your workout" / "{date} · N comment(s)" in `app/log/WorkoutSummaryScreen.kt`; backend test of `GET /me/logs/{id}/feedback` and `WorkoutLog.feedback` with comments only in `be-test/feedback/api/MyFeedbackApiIntegrationTest.kt` [Figma: 366:15180]
- [X] T028 [US2] Design check of the comment states [Figma: 361:15139, 361:15409, 366:15180]

**Checkpoint**: exercise comments work with drafts and retries

---

## Phase 5: User Story 3 - The client is notified and views the feedback (Priority: P3)

**Goal**: The client sees "{coach} reviewed your workout" as new in recent activity and opens the
feedback from there.

**Independent Test**: spec US3: after the overall feedback the item is new on the client's home;
opening it shows the feedback and the item is no longer new.

- [X] T029 [US3] Recent activity and seen (research R8; FR-022): `GET /api/v1/me/activity` in `be/log/domain/WorkoutLogService.kt` merges `WORKOUT_REVIEWED` items (coach name, review date, comment count, `isNew` from data-model.md `workout_feedback.seen_at`) with the logged ones, newest first, at most 5, reading the feedback through the `feedback/persistence` repositories (no service calls between `log/` and `feedback/`); `POST /api/v1/me/logs/{logId}/feedback/seen` in `be/feedback/api/MyFeedbackController.kt`; tests in `be-test/feedback/api/MyFeedbackApiIntegrationTest.kt` and authorization cases in `be-test/feedback/api/FeedbackAuthorizationTest.kt`
- [X] T030 [US3] Client home: the "{coach} reviewed your workout" item (date, workout name, comment count, the new mark) in `app/plan/RecentActivity.kt` opening `Route.CoachFeedback`; `CoachFeedbackViewModel` marks the feedback as seen when the screen opens; tests in `app-test/feedback/CoachFeedbackViewModelTest.kt` [Figma: 128:9299]
- [X] T031 [US3] Design check of the recent activity item and the coach feedback [Figma: 128:9299, 195:12278]

**Checkpoint**: the client is notified in the app

---

## Phase 6: User Story 4 - Workouts to review on the home screen and reviewed workouts (Priority: P4)

**Goal**: The home card lists the workouts waiting longest; the client detail opens the review of
a waiting or reviewed workout.

**Independent Test**: spec US4: with four waiting workouts the card shows 4 and three rows; a row
opens its review; after reviewing, the count drops; the card is hidden with none waiting.

- [X] T032 [US4] `ReviewCard` complete in the coach home (FR-027, FR-028): the three workouts waiting longest with client, workout and waiting time opening their review, the link to the overview, hidden with no workout awaiting review; refreshed when returning from a review [Figma: 148:10660]
- [X] T033 [US4] Client detail opens the review (FR-029; research R7): `ThisWeekWorkout.reviewState` in `be/log/domain/CompletionService.kt` and `be/log/api/LogDtos.kt` with a test in `be-test/block/api/BlockApiIntegrationTest.kt`; `app/block/ClientDetailScreen.kt` opens `Route.WorkoutReview` for `WAITING` and `REVIEWED`, the summary otherwise [Figma: 421:16312]
- [X] T034 [US4] Design check of the home card [Figma: 148:10660]

**Checkpoint**: the coach finds the workouts to review from the home screen and the client detail

---

## Phase 7: User Story 5 - Answer a change request (Priority: P5)

**Goal**: Change requests travel with the saved workout; the coach answers them with the exercise
comment and the client sees the answer.

**Independent Test**: spec US5: a request added during a workout is not visible to the coach
until the workout is saved; discarding sends none; the coach's comment answers it; the plan does
not change.

- [X] T035 [US5] Change requests with the log (research R2; FR-034, FR-035): `LoggedExerciseInput.changeRequest` in `be/log/api/LogDtos.kt`; validation in `be/log/domain/LogValidator.kt` (data-model.md `change_request.proposed_exercise_id`, `change_request.reason`; `SAME_EXERCISE`, `EXERCISE_UNKNOWN`, `REQUEST_NOT_ALLOWED` for a swapped exercise or one without a planned exercise); stored in `WorkoutLogService.save` as `PENDING` with data-model.md `change_request.log_exercise_id` and counted by `ReviewRules`; `POST /me/change-requests`, `ChangeRequestService` and their tests removed; tests in `be-test/log/api/LogApiIntegrationTest.kt` (request saved with the log, a retry creates no second request, request-only log awaits review)
- [X] T036 [US5] Answering (FR-030 – FR-033): `ExerciseCommentService` marks the exercise's pending request `ANSWERED` with data-model.md `change_request.answered_at`; the review and the client feedback return the request with its state; tests in `be-test/feedback/api/CommentApiIntegrationTest.kt` (answered, plan unchanged)
- [X] T037 [US5] App: the change request kept in `ActiveWorkout` (`app/log/ActiveWorkout.kt`, data-model.md, Device: the workout in progress) and sent in `WorkoutLogInput`, dropped on discard; `WorkoutLogViewModel.sendRequest` replaced by adding the request without a network call; `RequestChangeSheet` with "Add request" and "{coach} gets the request when you finish the workout. Today's workout and your plan stay the same." and no send error; `FeedbackSheet` with "{coach} gets it when you finish the workout" / "Pending"; tests in `app-test/log/ActiveWorkoutTest.kt` and `app-test/log/WorkoutLogViewModelTest.kt` [Figma: 147:10696, 147:10576]
- [X] T038 [US5] `ChangeRequestCard` in `app/feedback/FeedbackComponents.kt` ("{exercise} instead", the reason, "Pending" / "Answered") in the review card above the comment field and in the coach feedback [Figma: 361:15409, 361:15683, 361:16411]
- [X] T039 [US5] Design check of the request sheet, the feedback sheet and the request states [Figma: 147:10696, 147:10576, 361:15409, 361:15683, 361:16411]

**Checkpoint**: change requests are answered in the review

---

## Phase 8: Polish & Cross-Cutting Concerns

- [X] T040 [P] Documentation: KDoc of `006` code no longer describing immediate change requests or answers "in UC05"; `docs/design/figma-screens.md` updated if frames change during the design checks
- [X] T041 Security review: every new endpoint scoped (research R9), comment, feedback and reason texts not in logs, drafts encrypted on both platforms and cleared on logout, no secrets
- [X] T042 Run the quickstart.md scenarios on the Android emulator (stop the emulator afterwards) and build the iOS app for the simulator; verify the migration of `schema 007` on the dev database (quickstart.md, Migration check)

---

## Phase 9: Changes after the author's review (2026-11-27)

**Purpose**: quick replies deferred, the review card as in Figma, the explicit manual time action
and the feedback mark in the block detail (spec Clarifications 2026-11-27)

- [X] T043 [US1] Remove the quick replies from `app/feedback/FeedbackScreens.kt`, `app/feedback/FeedbackViewModels.kt` and `app/feedback/ReviewRules.kt` with their tests; remove `ic_trending_up_14` if unused (FR-016, research R11) [Figma: 261:13761]
- [X] T044 [US4] `ReviewCard` as in Figma below "Needs attention" in `app/App.kt`: avatars of up to three clients waiting longest, "{n} workouts to review", "{n} comments · oldest since {day}", the whole card opening the overview, and "0 workouts to review" / "Nothing is waiting for your feedback" with nothing waiting; texts in `app/feedback/ReviewRules.kt` with tests (FR-027, FR-028) [Figma: 148:10660, 376:17090]
- [X] T045 [P] [US3] `hasFeedback` in `WorkoutSummaryDto` and `LogRefDto` set by `be/block/domain/MyPlanService.kt` from the `feedback` repositories (research R13); test in `be-test/feedback/api/FeedbackApiIntegrationTest.kt`
- [X] T046 [US3] The chip "Feedback" in the completed rows of the current week and the past weeks in `app/plan/PlanScreens.kt` / `app/plan/PlanComponents.kt` (FR-037) [Figma: 376:17275]
- [X] T047 [P] "Enter time manually" / "Change time" pill in `WorkoutTimerHero` (`app/log/LogComponents.kt`) opening the workout time dialog (FR-036, research R14) [Figma: 259:12993, 354:15237]
- [X] T048 Design check of the changed screens and the tests of both parts [Figma: 148:10660, 376:17090, 376:17275, 259:12993, 354:15237, 261:13761]

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: no dependencies
- **Foundational (Phase 2)**: depends on Setup; blocks all stories
- **User stories (Phase 3–7)**: depend on Foundational; done in priority order
- **Polish (Phase 8)**: after all stories

### User Story Dependencies

- **US1**: after Foundational; the MVP
- **US2**: builds on the review of US1 (`WorkoutReviewViewModel`, `WorkoutReviewScreen`)
- **US3**: needs the overall feedback of US1
- **US4**: needs the lists and the review of US1
- **US5**: needs the comment endpoint of US2 for answering; T035 and T037 (requests with the log)
  can be done right after Foundational

### Within Each User Story

- Backend endpoints before the screens that call them; tests with the code they test.
- UI tasks carry [Figma: node-id] and every story ends with a design check against Figma.

### Parallel Opportunities

- Phase 2: T003, T004 and T006 (backend) and T007 – T010 (mobile) touch different files.
- US1: T016 and T017 in parallel with the endpoints; T018 in parallel with T019 – T020.
- US5: T035 (backend) and T037 (app) in parallel.

## Parallel Example: User Story 1

```text
T016 Authorization tests in be-test/feedback/api/FeedbackAuthorizationTest.kt
T017 LogSafetyTest extension in be-test/common/LogSafetyTest.kt
T018 FeedbackInboxScreen in app/feedback/
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Setup and Foundational
2. US1: overview, review, overall feedback, client reading
3. **STOP and VALIDATE** with quickstart.md scenarios 3–5, 10–13

### Incremental Delivery

1. US1 → MVP
2. US2 → exercise comments with drafts
3. US3 → notification in recent activity
4. US4 → home card rows and client detail
5. US5 → change requests sent with the workout and answered

---

## Notes

- [P] tasks = different files, no dependencies
- Commits are made only with the thesis author's approval (see CLAUDE.md)
- Stop at any checkpoint to validate the story independently
