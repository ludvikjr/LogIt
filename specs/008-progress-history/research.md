# Research: Viewing History and Progress of Results

Decisions for `008-progress-history`. Earlier decisions that still apply: the block calendar and
the time zone (`004` research R3, R4), plan rows that may change without affecting logs (`004` R6),
the coach scoping (`004` R9), the client's `/me` endpoints (`005` R1), logs as a copy of what was
performed (`006` R1), one completion service (`006` R7), the summary computed in the app (`006`
R8), the review state of a log (`007` R1, R7) and texts kept out of logs (`006` R11, `007` R10).

## R1. History is derived from the existing tables (FR-001 – FR-007, FR-028)

- **Decision**: No new table. Finished blocks, their completion, the sessions of an exercise,
  personal records and the activity are computed from `training_block`, `workout`,
  `workout_log`, `workout_log_exercise`, `workout_log_set`, `exercise_comment` and
  `workout_feedback`. The changelog `sql/008-progress-history.sql` adds indexes only: logged
  exercises by performed exercise, and logs by client and creation time.
- **Rationale**: UC06 only reads (postconditions: the data does not change); derived values
  cannot drift from the logs.
- **Alternatives considered**: stored statistics updated on save (duplicated data, migrations for
  every rule change).

## R2. Finished blocks and their detail (FR-001 – FR-007)

- **Decision**: `GET /me/progress` returns the totals and the finished blocks of the caller
  (status `FINISHED` of `BlockCalendar`), each with planned and logged workouts from
  `CompletionService`. `GET /me/blocks/{id}` (`005`) also serves finished blocks: all weeks are
  `PAST` and the response is `ClientBlock` with `status = FINISHED`. For the coach,
  `GET /coach/blocks/{id}/history` returns the same `ClientBlock` of an active client's block, and
  the client detail (`004`) gets `pastBlocks`. Logging into a finished block stays refused by the
  `006` date rules (FR-007).
- **Rationale**: the block detail of `005` already renders weeks, past weeks and their logs; a
  finished block is the same model with every week in the past.
- **Alternatives considered**: a separate model for finished blocks (a second week view).

## R3. Progress of an exercise (FR-008 – FR-012; constitution VII)

- **Decision**: `GET /me/exercises/{exerciseId}/progress` and
  `GET /coach/clients/{clientId}/exercises/{exerciseId}/progress`, both with optional
  `plannedExerciseId` for the goal of the plan context. The backend returns every session of the
  exercise of the client (logged exercises whose performed exercise is the id, in date order)
  with the date, log id, sets, actual RPE, the top set, the estimated 1RM and the personal-record
  flag, the block starts, the goal (`weight` and `mode` of the planned exercise, or of the latest
  prescription of the exercise in the client's blocks) and the unit. The app filters the period
  (1M, 3M, 6M, All counted back from today), and computes the change, the sessions count and "To
  goal" from the returned sessions. `ProgressRules` on the backend holds the top set (highest
  weight, ties more repetitions; without weight the highest amount), the Epley 1RM
  (weight × (1 + reps / 30), rounded, only for reps ≤ 12 with weight) and the record rule (a top set
  above every earlier one of the same kind, with or without weight; the first session of each kind
  not a record), with unit tests.
- **Rationale**: a record depends on the whole history, not only on the period shown; the data per
  exercise is small, so one request serves every period switch.
- **Alternatives considered**: computing records in the app from a period (wrong records); a
  request per period (needless round trips).

## R4. The coach's overview of the month (FR-013 – FR-020)

- **Decision**: `GET /coach/progress` for the current calendar month in `logit.time-zone`: for
  each active client (not the coach), the block weeks starting in the month give the planned
  workouts (workouts of the block × those weeks) and the logs in them the done ones; totals,
  completion by client ordered from the highest, "Workouts per week" for the last six calendar
  weeks from Monday (logs of all active clients by log date, the current week flagged), and the
  records of the month from `ProgressRules` over each client's history, newest first, with the
  gain over the previous record.
- **Rationale**: the clarified month rule (Clarifications); one request for the whole tab.
- **Alternatives considered**: calendar-day planning (no fixed workout days, rejected in
  Clarifications).

## R5. Recent activity of the coach (FR-021 – FR-026)

- **Decision**: `GET /coach/activity?limit=N` returns activities of the last 30 days of the
  coach's active clients, derived from logs saved by the clients (not `logged_by_coach`, not own
  training): one `LOGGED` item per log, and per logged exercise `COMMENTED` (with the comment),
  `RATED` (actual RPE) and `SWAPPED` (original and performed exercise), all with the log's
  `created_at`, the workout, the client and the log's review state (`007` R7), newest first, plus
  the total count. The home asks for 4 items and shows "Show all activity (N)"; the overview asks
  for all and groups them in the app ("This week", "Last week", "Earlier"). Comment texts are
  masked in logs.
- **Rationale**: the activity is a view of the logs; the total count drives the home button.
- **Alternatives considered**: an activity table written on save (duplicated data).

## R6. App structure (FR-008, FR-021)

- **Decision**: A new package `progress/` with `ProgressApi`, the client's `ProgressScreen`, the
  coach's `CoachProgressScreen`, `ExerciseProgressSheet` with a chart drawn on a Compose `Canvas`,
  `ActivityList` and `AllActivityScreen`. The finished block detail reuses `ClientBlockScreen`
  (`005`) with the finished state. The Progress tab is enabled for both roles in `RoleShell`. The
  trend icon opens `ExerciseProgressSheet` from the workout preview, the workout in progress, the
  summary rows, the workout editor, the adjustment of a copied block, the coach's logging and the
  review rows, each passing the exercise, the label, the prescription and the planned exercise.
- **Rationale**: no chart library is needed for one line chart with markers; a canvas keeps the
  design tokens and avoids a dependency for both platforms.
- **Alternatives considered**: a charting library (new dependency for one chart, styling outside
  the theme).

## R7. Authorization (FR-027; constitution III)

- **Decision**: Client endpoints are scoped to the caller; coach endpoints resolve the client
  through `CoachClientAccess` (active clients and, for history, the coach themself with own
  training), and the coach's overview and activity use only active clients. Every new endpoint has
  tests with another client and another coach.
- **Rationale**: the same rule as `004`–`007`.
- **Alternatives considered**: none.

## R8. Tests (constitution VII)

- **Decision**: Backend: unit tests of `ProgressRules` (top set, 1RM with the 12-rep limit,
  records including ties and the first session), of the completion of finished blocks and of the
  month rule (a block week starting on the last day of a month); integration tests of
  `/me/progress`, a finished block detail, the exercise progress with swaps, the coach's overview
  and the activity (coach-logged and own training excluded, 30 days); authorization tests of every
  new endpoint. App: tests of the period filter and the values of the sheet, the activity grouping
  and the view models.
- **Rationale**: 1RM and personal records are required by constitution VII; the completion rules
  decide what coaches act on.
- **Alternatives considered**: none.
