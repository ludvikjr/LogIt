# Research: Exercise results in a saved workout

**Feature**: `013-workout-detail` | **Date**: 2026-12-09

## R1. Where the data comes from

- **Decision**: The sheet reads the saved log that the summary already loads: `GET /api/v1/me/logs/{logId}`
  for the client and `GET /api/v1/coach/logs/{logId}` for the coach (`006`). The logged exercise of
  that response gets one optional field, `changeRequest` (the `ChangeRequest` schema of `007`), set
  when the client sent a request for the exercise, and the log gets `coachFirstName` (the coach of
  the block) for the avatar of the coach note. The comment bubble uses the initial of
  `loggedByName`, the author of the comment. No new endpoint.
- **Rationale**: the plan of the exercise (`prescription` with the note, the weight and the RPE),
  the logged sets, the comment and the actual RPE are already part of the log (`006`); only the change
  request is missing. The two endpoints already authorize the client and the active coach
  (constitution III), so no new authorization path appears.
- **Alternatives considered**: a new endpoint per logged exercise (a second authorization path for the
  same data); reading the request from `GET /me/logs/{id}/feedback` (`007`), which answers 404 until
  the coach replied – exactly the gap this feature closes.

## R2. Sheet route and its data

- **Decision**: A sheet route `ExerciseResults(logId, logExerciseId, coach)` with its own
  `LogSummaryViewModel` (`006`) that loads the log and shows the exercise with the given id. The
  summary and the workout review navigate to it; "Exercise progress" closes the sheet and opens the
  progress sheet (`008`), so closing the progress returns to the summary or the review.
- **Rationale**: the same pattern as `Route.ClientDetails` (`012` research R4): a sheet owns its
  data and survives process death through its route arguments; the review keeps its own state
  (unsent comments, the open reply) because it stays on the back stack.
- **Alternatives considered**: passing the logged exercise as a route argument (the navigation
  arguments would carry comments and reasons, which are kept out of logs, `007` FR-010); a local
  bottom sheet inside each screen (two copies of the same sheet, no back-stack handling).

## R3. Texts and computations in shared code

- **Decision**: `ExerciseResultsRules` in `log/` computes the rows of the sheet from a
  `LoggedExercise`: the plan line ("3 × 6"), the weight chip ("Goal 85 kg" / "Cap 85 kg"), the RPE
  chip ("RPE 7–8"), the set rows ("Set 2" – "6 × 82.5 kg", "8", "45 s", "Not logged"), the index of
  the top set (the same comparison as `WorkoutSummaryRules.topSetValue`), the section title "Sets ·
  {logged} of {planned}" and the caption of the exercise card ("{workout} · {Ddd, Mon d}" or
  "Swapped from {original}"). The feedback marks of the summary rows come from the same rules.
  `ReviewRules.changeRequests(n)` gives "1 change request" / "{n} change requests".
- **Rationale**: constitution VII – the numbering, the "Not logged" rows and the top set are logic
  that can break; pure functions are unit-tested in `commonTest`.
- **Alternatives considered**: formatting inside the composables (not testable without UI tests,
  which run only on iOS).

## R4. Change requests in the feedback overview

- **Decision**: `ReviewListItemDto` gets `changeRequestCount` (the change requests of the log,
  any state); the app shows the chip only in the waiting list (FR-011), like the comment and video
  counts.
- **Rationale**: a pending request alone puts the workout in the list (`007` FR-001); the count
  explains the row. The query reuses `ChangeRequestRepository.findByLogExerciseIdIn` over the logged
  exercises the list already loads.
- **Alternatives considered**: counting only pending requests (a workout waits until reviewed; the
  answered requests belong to the same review).

## R5. Privacy

- **Decision**: The new `changeRequest` field reuses `ChangeRequestDto`, whose `toString` hides the
  reason; the mobile `ChangeRequest` model already masks it. Comments are already masked in
  `LoggedExerciseDto` consumers (`007` FR-010). A test asserts the reason never reaches the log
  output.
- **Rationale**: reasons and comments can describe pain (health data, constitution III).
