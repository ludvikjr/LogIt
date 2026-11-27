# Implementation Plan: Providing Feedback to the Client

**Feature ID**: `007-coach-feedback` | **Date**: 2026-11-26 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/007-coach-feedback/spec.md`

**Use cases**: UC05 (including 5b, the response to change requests from UC04 6a); UC04 6a.2 changed

## Summary

The coach finds the workouts awaiting review on the home screen and in the feedback overview,
opens the workout review with the summary, the check-in and the exercises, answers the client's
comments and change requests with a comment on the exercise and sends overall feedback with quick
replies; the workout moves to the reviewed ones. The client is notified in recent activity and
reads the feedback from there or from the workout summary. Change requests are now sent with the
saved workout instead of immediately.

The backend marks a log as needing review when it is saved (research R1), stores change requests
with the log (R2), and adds idempotent endpoints for exercise comments (R3) and the overall
feedback (R4), dedicated reads for the review and the client's feedback (R6), the coach's lists
(R7) and the reviewed item in recent activity (R8). The app keeps unsent comments and feedback
encrypted on the device until they are sent or deleted (R5). Details in [research.md](research.md).

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001–006 (Spring Boot 4.2, Spring Data JPA/Hibernate 7, Liquibase;
Kotlin Multiplatform + Compose Multiplatform 1.12, Ktor, navigation-compose); no new libraries

**Storage**: PostgreSQL, schema changelog `sql/007-coach-feedback.sql` (see
[data-model.md](data-model.md)); on the device the coach's unsent drafts, encrypted like the
workout in progress (Android Keystore / iOS Keychain, research R5)

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in `commonTest`
(mobile); no new UI test (constitution VII requires one only for the UC04 main flow, which
`006` covers and this feature extends with the change request)

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: the overview and the home card are one request each; sending a comment or
the overall feedback is one request

**Constraints**: unsent comments and feedback are never lost and never visible to the client
(constitution IV, FR-014, FR-019); comment, feedback and check-in texts never in logs
(constitution III, FR-010); feedback never changes the plan or the logged values (constitution II,
FR-013, FR-033); the coach gets no feedback before the client finishes the workout (FR-035)

**Scope**: 6 new endpoints (`GET /coach/reviews`, `GET /coach/logs/{id}/review`,
`POST /coach/logs/{id}/exercises/{id}/comment`, `POST /coach/logs/{id}/feedback`,
`GET /me/logs/{id}/feedback`, `POST /me/logs/{id}/feedback/seen`), one removed
(`POST /me/change-requests`) and changed `006` requests and responses (log input, log, recent
activity, client detail "This week"); 3 new screens (feedback overview, workout review, coach
feedback) and changed coach home, client home recent activity, workout summary, client detail,
request change sheet and exercise feedback sheet

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | Every UC05 flow without videos (main steps 1–4 and 7–9, 5a, 5b, 6a) and the changed UC04 6a.2 are covered (spec, Use Case Coverage); the changes are recorded in `docs/use-cases/UC04.md`, `UC05.md`, `deferred.md` (client reply) and the spec's Clarifications. Videos (UC08), progress (UC06) and the coach's recent activity (UC06 1b) are out of scope. |
| II | Plan and actual are separate data | yes | Comments and feedback are separate tables referencing the log; neither they nor answered change requests change the plan or the logged values (FR-013, FR-033). |
| III | Privacy and authorization by design | yes | Coach endpoints only for active clients' logs that need review, client endpoints only for the caller's logs (research R9); authorization tests for every endpoint; texts masked in logs and covered by `LogSafetyTest` (R10); drafts encrypted on the device and cleared on logout (R5). |
| IV | Logged data is never lost | yes | A failed comment or feedback stays as an encrypted draft across app restarts and is retried with the same id (R3 – R5); change requests stay with the workout in progress when saving fails (R2). |
| V | UI follows Figma | yes | Every screen and state maps to a frame (Design Mapping), including the 10 states designed for this feature; deferred parts (client reply, video timeline) are on the TBD page and not implemented. |
| VI | Simple basics, details on demand | yes | The review shows the exercises awaiting feedback first and the others below; the reply field opens only on "Reply"; the client reaches the feedback from one item or one card. |
| VII | Tests where the logic can break | yes | `needs_review`, idempotent sending, the review ordering, drafts and authorization (research R12). |
| VIII | Deliverable first | yes | UC05 follows UC03/UC04 in the constitution order; the review with overall feedback (US1) is demonstrable on its own, the other stories build on it. |
| — | Repository content | yes | No secrets or personal data; no new file types. |

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Fetch each node with the
`figma-design-to-code` workflow before implementing and compare with `get_screenshot`. Video
parts of the frames (player, video count, "Review video") belong to UC08 and the progress chevron
of other exercises to UC06; they are not implemented.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Coach – Feedback inbox (waiting, reviewed, empty) | 195:12147, 198:12206, 361:14774 | `FeedbackInboxScreen` / `Route.FeedbackInbox` | new |
| Coach – Workout review and its states | 261:13761, 361:15139, 361:15409, 361:15683, 361:15951, 361:16128 | `WorkoutReviewScreen` / `Route.WorkoutReview(logId)` | new |
| Coach – Home (review card), nothing to review | 148:10660, 376:17090 | `ReviewCard` below "Needs attention" | new |
| Client – Block detail (feedback mark) | 376:17275 | `ClientBlockScreen` (`005`): chip "Feedback" in completed rows | changed |
| Workout detail (timer) | 259:12993, 354:15237 | `WorkoutTimerHero` (`006`): "Enter time manually" / "Change time" | changed |
| Coach – Client detail "This week" | 150:11041 | `ClientDetailScreen` (`006`): a waiting or reviewed workout opens the review | changed |
| Client – Coach feedback | 195:12278, 361:16411 | `CoachFeedbackScreen` / `Route.CoachFeedback(logId)` | new |
| Client – Home (recent activity) | 128:9299 | `RecentActivity` (`006`): the "reviewed your workout" item | changed |
| Workout summary – reviewed, commented | 361:16649, 366:15180 | `WorkoutSummaryScreen` (`006`): feedback card under the hero | changed |
| Request change sheet | 147:10696 | `RequestChangeSheet` (`006`): "Add request", note, no send error | changed |
| Exercise feedback sheet – change requested | 147:10576 | `FeedbackSheet` (`006`): "{coach} gets it when you finish the workout" | changed |

### Components

| Figma component / pattern (variant) | Compose component | Exists? |
|-------------------------------------|-------------------|---------|
| Segmented "Waiting · N" / "Reviewed" | `SegmentedControl` | yes |
| Inbox row card (avatar, client, workout · when, chips, quoted comment) | `ReviewRowCard` | no – create in `feedback/` |
| Chips ("Waiting 3 days", "1 comment", "RPE 8 · Hard", "Reviewed Fri", "Answered", "Pending") | `StatusChip` | yes |
| Empty state | `EmptyState` | yes |
| Info note under the list | `InfoNote` | yes |
| Review header (avatar, workout, client · date · week) and summary chips | `ReviewHeader` | no – create in `feedback/` |
| Check-in card | `CheckInCard` (private in `WorkoutSummaryScreen`) | yes – make it shared in `log/` |
| Comment bubble (client: `bg/inset`; coach: `accent/secondary-soft`; unsent: faded) with avatar and "Sent · {time}" / "Not sent" | `CommentBubble` | no – create in `feedback/` |
| Change request card (icon tile, "{exercise} instead", reason, "Pending" / "Answered") | `ChangeRequestCard` | no – create in `feedback/`; reuse in `FeedbackSheet` |
| Exercise awaiting feedback card (badge, name, prescription, RPE chip, comments, actions) | `ReviewExerciseCard` | no – create in `feedback/` |
| Other exercises rows (badge, name, prescription, top value) | `TopSetRow` pattern of `WorkoutSummaryScreen` | yes – reuse |
| Comment field with "Cancel" / "Send", overall feedback field | `TextArea` | yes |
| "Retry" / "Delete" / "Reply" soft buttons | `SoftButton` (private in `LogComponents`) | yes – make it shared |
| Coach message hero (gradient, avatar, title, text, chips) | `CoachMessageCard` with `drawHeroGlow` | no – create in `feedback/` |
| Error caption above the action (`status/danger`, Caption) | `FieldMessage` | yes |
| Recent activity item, summary feedback card (icon tile, title, caption, chevron) | `NavigationRow` / `ActivityCard` row | yes – extend `RecentActivity` |

### Tokens

All colors, type styles and effects exist in `LogItTheme`. The icons of the frames exist as
drawables (`rotate`, `trash`, `send`, `message`, `flame`, `check`, `clock`, `alert`, `edit`);
sizes missing in code are added from Figma like in 001.

## Project Structure

### Documentation (this feature)

```text
specs/007-coach-feedback/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── feedback-api.yaml   # REST API (OpenAPI 3.1)
├── checklists/requirements.md
└── tasks.md                # /speckit-tasks
```

### Source Code (repository root)

Paths follow the structure of 001–006; only changed or new parts are listed.

```text
backend/src/main/
├── kotlin/com/logit/backend/
│   ├── feedback/
│   │   ├── api/                      # CoachReviewController (/coach/reviews, /coach/logs/{id}/review,
│   │   │                             # comment, feedback), MyFeedbackController (/me/logs/{id}/feedback[/seen]), DTOs
│   │   ├── domain/                   # ReviewService, ExerciseCommentService, WorkoutFeedbackService, ReviewRules
│   │   └── persistence/              # ExerciseComment, WorkoutFeedback + repositories
│   └── log/                          # WorkoutLogService: change requests with the log, needs_review, feedback
│                                     # summary, reviewed items in activity; ChangeRequestService and its endpoint removed;
│                                     # CompletionService: reviewState in "This week"
└── resources/db/changelog/sql/007-coach-feedback.sql

backend/src/test/kotlin/com/logit/backend/feedback/   # rules, integration and authorization tests

mobile/shared/src/
├── commonMain/kotlin/com/logit/app/
│   ├── feedback/                     # FeedbackApi, ReviewRules, FeedbackDraftStore, FeedbackInboxViewModel,
│   │                                 # WorkoutReviewViewModel, CoachFeedbackViewModel, FeedbackInboxScreen,
│   │                                 # WorkoutReviewScreen, CoachFeedbackScreen, ReviewCard, components
│   ├── log/                          # change request kept in ActiveWorkout and sent with the log; sheets texts;
│   │                                 # summary feedback card; shared CheckInCard, SoftButton
│   ├── plan/                         # RecentActivity "reviewed your workout"
│   ├── block/                        # ClientDetailScreen opens the review
│   ├── core/session/                 # SessionManager logout listeners
│   └── navigation/                   # Route.FeedbackInbox, Route.WorkoutReview, Route.CoachFeedback
├── androidMain/…/feedback/           # draft store wiring with AndroidSecureTextStore
├── iosMain/…/feedback/               # draft store wiring with KeychainTextStore
└── commonTest/kotlin/com/logit/app/feedback/  # rules, draft store, view models
```

**Structure Decision**: Same monorepo layout. Feedback gets a new backend module `feedback/` next
to `log/`, because it is the coach's side of a log with its own tables and endpoints; `log/`
stays the owner of logs and change requests and reads the feedback summary for its responses. The
app gets a new package `feedback/`; the draft store reuses the platform `SecureTextStore`
implementations (constitution, Technical Constraints: platform code only where unavoidable).

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

No deviations.
