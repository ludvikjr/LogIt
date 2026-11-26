# Research: Logging Workout Progress

Decisions for `006-workout-logging`. Earlier decisions that still apply: the block model, the
calendar of block weeks and the time zone (`004` research R3, R4), plan rows that may change
without affecting logs (`004` R6), the coach scoping (`004` R9), the client's `/me` endpoints
(`005` R1) and the plan response (`005` R2, R3).

## R1. A log entry is a separate copy of what was performed (FR-011, FR-018, FR-030; constitution II)

- **Decision**: New tables `workout_log`, `workout_log_exercise`, `workout_log_set` and
  `change_request` in `sql/006-workout-logging.sql` (see [data-model.md](data-model.md)). Each
  logged exercise stores a copy of its prescription (sets, unit, amount, RPE, weight, note,
  superset rounds) and the planned exercise id only as a reference without a foreign key, the
  original library exercise and the performed one (different when swapped). `workout_log` has a
  unique `(workout_id, week_number)`: a workout is logged at most once per week (FR-002).
- **Rationale**: plan edits never rewrite history and the coach sees exactly what was prescribed
  when the workout was done (`004` R6); the uniqueness is enforced by the database also for two
  devices (Edge Cases).
- **Alternatives considered**: storing only the sets with a reference to plan rows (an edit of the
  plan would change past logs); a JSON document per log (the summaries, completion and UC06
  progress need to query sets).

## R2. The app sends the prescription it started with (FR-011)

- **Decision**: When the workout starts, the app keeps the workout of the preview (`005`
  `GET /me/workouts/{id}`) as the snapshot; the save request carries each exercise's prescription
  from it. The backend checks that the workout belongs to the caller's current block, that every
  planned exercise id belongs to the workout (or is null for none), that exercise ids exist in the
  library and that values are within the `004` ranges.
- **Rationale**: a workout of 45–90 minutes can overlap a plan edit; only the app knows what the
  client saw. The values are the client's own data, so a forged prescription harms nobody else.
- **Alternatives considered**: copying the plan at save time on the backend (would log against a
  prescription the client did not see after an edit).

## R3. Saving: one idempotent request with an app-generated id (FR-018 – FR-020; constitution IV)

- **Decision**: `POST /me/workouts/{workoutId}/logs` (client) and
  `POST /coach/clients/{clientId}/workouts/{workoutId}/logs` (coach) with the whole log and an
  app-generated `id`. A repeated request with the same id returns the stored log (`200`); another
  log of the same workout in the same week answers `409 WORKOUT_ALREADY_LOGGED`; a date outside
  the current week or in the future answers `422` with `LOG_DATE_INVALID`. The week number is
  derived from the date on the backend.
- **Rationale**: a lost answer after a successful save must not create a second log (FR-020); the
  app retries with the same body.
- **Alternatives considered**: creating a log at "Start workout" and patching it (needs the
  network in the gym at every set and leaves half logs behind when the workout is discarded).

## R4. The workout in progress is stored encrypted on the device (FR-017, FR-016a; constitution III, IV)

- **Decision**: An `ActiveWorkoutStore` keeps the workout in progress (snapshot, check-in, sets,
  feedback, swaps, start time, the time entered by hand) as JSON, saved after every change and
  read at app start; one workout per signed-in user. Android stores it in SharedPreferences
  encrypted with an Android Keystore AES-GCM key, iOS in the Keychain, like the session (001
  research R10). It is cleared after a successful save, on discard and on logout.
- **Rationale**: the check-in is health data and must not lie unencrypted on the device; closing
  the app or the system killing it must not lose a workout.
- **Alternatives considered**: plain preferences (health data in clear text); a database on the
  device (one small document does not need it).

## R5. Filling sets (FR-012 – FR-014, Clarifications)

- **Decision**: Set fields start empty with hints (the prescribed amount, the goal or cap
  weight). A set counts as filled when its amount is entered; the weight is optional.
  "Fill remaining sets" appears once the first set has an amount and copies its amount and weight
  to every empty set of the exercise. Only filled sets are sent; an exercise without filled sets
  is sent with no sets (performed: no).
- **Rationale**: the clarification; one tap logs the rest of an exercise (constitution IV).
- **Alternatives considered**: one-tap acceptance of the prescription per set (rejected in the
  clarification).

## R6. Workout time (FR-008, FR-016a, FR-021)

- **Decision**: The app stores the start instant and computes the elapsed time from the device
  clock; finishing stores `started_at`, `finished_at` and `duration_seconds` = finish − start. A
  time entered by hand (1 min – 12 h) stops the timer and is sent as `duration_seconds` with
  `duration_manual = true`.
- **Rationale**: the timer survives the app being closed (R4) without a running service.
- **Alternatives considered**: a background timer service (not needed for a displayed elapsed time).

## R7. Completion in the plan and in the coach's views (FR-022 – FR-024, FR-037; constitution VII)

- **Decision**: `005` responses get real values: `WeekStatus.done` counts the logs of the week,
  `WorkoutSummary.doneThisWeek`, `completedOn` and `logId` come from the log of the current week,
  and each `WeekStatus` gets `logs` (workout id, log id, date, logged by coach) for the past weeks.
  `PlanStatus.workoutsLeft` subtracts the logs of the current and later weeks of the block. The
  client detail gets `thisWeek`. One `CompletionService` loads the logs of the relevant blocks in
  one query and serves all of them.
- **Rationale**: one rule for "done" everywhere (constitution VII: week and block completion are
  tested), and `005` screens already render the values.
- **Alternatives considered**: separate completion endpoints per screen (more requests and
  duplicated rules).

## R8. Summary computed in the app (FR-021)

- **Decision**: `GET /me/logs/{id}` and `GET /coach/logs/{id}` return the log with its exercises,
  sets, check-in and the week completion; duration, total volume, set and exercise counts and the
  top set (highest weight, ties more reps; "Bodyweight"; "Done" for timed and distance sets) are
  computed by `WorkoutSummaryRules` in the shared app code, used by the client and the coach.
- **Rationale**: pure functions in shared code are unit-tested once and give the same summary to
  both roles; UC06 will compute progress on the backend from the same sets.
- **Alternatives considered**: a summary DTO computed by the backend (a second copy of the same
  rules).

## R9. Change requests are sent immediately (FR-033 – FR-036, Clarifications)

- **Decision**: `POST /me/change-requests` with an app-generated id (idempotent like R3), the
  workout, the planned exercise, the proposed library exercise and the reason; stored as
  `PENDING` with the client's coach. The app keeps the sent request in the workout in progress to
  show "Pending". Reading and answering requests is UC05.
- **Rationale**: the clarification (sent at once, independent of the workout's save).
- **Alternatives considered**: sending with the log (rejected in the clarification).

## R10. Recent activity (FR-024)

- **Decision**: `GET /me/activity` returns the caller's latest 5 logs (date, workout name,
  duration, number of performed exercises, logged by coach). UC05 and UC08 add their own item
  types to the same list later.
- **Rationale**: a list with a type per item can grow without a new endpoint.
- **Alternatives considered**: putting recent logs into the plan response (mixes plan and history).

## R11. Authorization and health data (FR-006, FR-040; constitution III)

- **Decision**: Client endpoints are scoped to the caller as client (`005` R1); coach endpoints to
  the caller's active clients and the caller with own training (`004` R9). A log is readable by
  its client and the client's coach only. Check-in values are never logged; DTOs mask them in
  `toString`, and `LogSafetyTest` covers a request with a check-in.
- **Rationale**: the check-in is a special category of personal data (GDPR, constitution III).
- **Alternatives considered**: none.

## R12. Tests (constitution VII)

- **Decision**: Backend: unit tests of the week derivation from a date, the completion counts and
  workouts left; validation of the log input; integration tests of saving (idempotency, duplicate
  week, past week refused), of completion in `/me/plan` and the client detail; authorization tests
  of every new endpoint. App: tests of the set filling and "Fill remaining sets", the workout in
  progress store round trip, the summary rules, the view models (save failure and retry, discard)
  and one Compose UI test of the main logging flow (check-in, a set, "Fill remaining sets",
  finish, summary) with fakes (constitution VII).
- **Rationale**: these are the rules whose bugs lose or falsify results.
- **Alternatives considered**: UI tests of every screen (not required by the constitution).
