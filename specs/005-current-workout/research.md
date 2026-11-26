# Research: Viewing the Current Workout

Decisions for `005-current-workout`. Earlier decisions that still apply: the block model, the
calendar of block weeks and the time zone (`004` research R3, R4), plan rows that may change
without affecting future logs (`004` R6) and the authorization rule for coach endpoints (`004` R9).

## R1. Client endpoints under `/api/v1/me/**` (FR-001, constitution III)

- **Decision**: The client side reads its plan from three endpoints under `/api/v1/me/`:
  `GET /me/plan`, `GET /me/blocks/{blockId}` and `GET /me/workouts/{workoutId}` (contract in
  [contracts/plan-api.yaml](contracts/plan-api.yaml)). They require an authenticated session and
  no role: every query is scoped to `training_block.client_id = caller`. That covers a client and a
  coach with own training (`003`: the coach is their own client), and returns nothing for anyone
  else. A block or workout of another user, or of a finished block, answers `404`.
- **Rationale**: the data belongs to the caller as a client, whatever their role; the `/me/` prefix
  states that no other user's id can be addressed. A finished block is history (UC06) and is not
  part of UC03.
- **Alternatives considered**: `/api/v1/client/**` with role `CLIENT` (a coach in client mode has
  no client role and would need a second path); reusing the coach endpoints (they are scoped to the
  coach's clients and expose the exercise library details the client does not need).

## R2. One plan response for the home screen and the Workouts tab (FR-003 – FR-013, FR-022, FR-023, SC-003)

- **Decision**: `GET /me/plan` returns `today`, the coach's first name and avatar initial, the
  current block and the next block, each as a `ClientBlock`: name, dates, length, status, current
  week, the weeks with dates, state and `done/planned`, and the workouts in block order with
  duration, number of exercises and supersets, and `doneThisWeek`. The home screen, the Workouts
  tab and the block detail are rendered from it; the block detail reloads its block with
  `GET /me/blocks/{id}` when it is shown. "Up next" is chosen in the app as the first workout not
  done this week (FR-005).
- **Rationale**: one small request per screen visit (a block has at most 16 weeks and a few
  workouts), always fresh (FR-007), and the same shape for the current and the next block.
- **Alternatives considered**: a separate home endpoint with only the current week (a second shape
  for the same data); caching the plan on the device (UC03 does not require offline access; spec
  Assumptions).

## R3. Completion before UC04 (FR-004, FR-011, FR-013)

- **Decision**: The response already carries `done` per week and `doneThisWeek` per workout; until
  UC04 adds workout logs they are computed as 0 / false. The app renders completed states only when
  the data says so; their visual states come with UC04.
- **Rationale**: the contract stays the same when UC04 fills the values, and the app does not show
  invented progress.
- **Alternatives considered**: omitting the fields now (UC04 would change the contract and every
  screen of this feature).

## R4. Today, the current week and the week calendar (FR-002, FR-003, Edge Cases)

- **Decision**: The backend decides today, the current block, the next block and the current week
  in `logit.time-zone` (`004` R4) and returns `today` in the plan response. The app draws the
  seven days of the current week from the week's start date (so a block starting on a Wednesday
  shows W T F S S M T) and marks `today` from the response.
- **Rationale**: the week shown and the day marked cannot disagree around midnight.
- **Alternatives considered**: the device date for "today" (could mark a day outside the week the
  backend chose).

## R5. Workout duration entered by the coach (FR-016, FR-026 – FR-028, Clarifications)

- **Decision**: `workout.duration_minutes` (nullable `integer`, check 5–300) in the changelog
  `sql/005-current-workout.sql`. The coach block contract (`004` `blocks-api.yaml`) gains the
  optional `durationMinutes` on `WorkoutInput` and `Workout`; outside the range the validator
  answers `422 VALIDATION_FAILED` with `VALUE_OUT_OF_RANGE`, as for the other values. The app adds
  the field to the workout draft, the workout editor, the copy and the block form rows.
- **Rationale**: the duration is part of the plan the coach sets (UC02 step 6); a nullable column
  keeps existing blocks valid without a data migration.
- **Alternatives considered**: computing an estimate from the prescription (rejected in the
  clarification).

## R6. Workout preview response (FR-014 – FR-020, FR-023b)

- **Decision**: `GET /me/workouts/{id}` returns the workout with its supersets and planned
  exercises (exercise name, sets, unit, amount, RPE, weight, note), the block context (id, name,
  start date, status, current week) and the coach's first name for the note avatar. The app reuses
  the `004` formatting of amounts, RPE and weight (`BlockTexts`) and the superset numbering
  (`labels()`), so the preview matches the coach's editor.
- **Rationale**: one request per preview; the same texts as the coach sees keep SC-002 testable.
- **Alternatives considered**: returning the full exercise library entries (equipment, muscles and
  groups are not shown in the preview).

## R7. Mobile structure (FR-003 – FR-025)

- **Decision**: A new package `app/plan/` with `PlanApi`, the models, `PlanViewModel` (home and
  Workouts tab), `ClientBlockViewModel`, `WorkoutPreviewViewModel` and the screens. `RoleShell`
  enables the Workouts tab for clients and for client mode and renders the plan content on Home;
  for a coach in client mode without a current or next block the own-plan card of `003` stays
  (FR-022). New routes `Route.ClientBlock(blockId)` and `Route.WorkoutPreview(workoutId)` open
  above the shell with the transitions from `004`. The Progress tab stays disabled (UC06).
- **Rationale**: the client side is a separate area from the coach's `block/` package and shares
  only its formatting and models of planned exercises.
- **Alternatives considered**: putting the client screens into `block/` (mixes the coach editor
  and the client views).

## R8. Workout icons (UI Reference, Assumptions)

- **Decision**: The workout icon is chosen by the workout's position in the block from the icons
  in Figma 132:9538 (dumbbell, bag, zap, heart), repeating after the fourth.
- **Rationale**: UC02 gives the coach no icon choice; the position is stable for a block.
- **Alternatives considered**: an icon per exercise type of the first exercise (unstable when the
  coach reorders or replaces exercises).

## R9. Tests (constitution III, VII)

- **Decision**: Backend: unit tests of choosing the current and next block and the weeks on
  boundary days (start, end, day after); validation of the duration; integration tests of the
  three endpoints including a superset workout; authorization tests for every endpoint with
  another client, the client's coach (coach endpoints are separate) and a coach without own
  training. Mobile: `commonTest` for "Up next", the week calendar days, the counts line, the
  preview rows and grouping, and the view model states (loaded, no block, next block, error and
  retry).
- **Rationale**: the date rules and the scoping are where the logic can break; the views
  themselves are compared with Figma.
- **Alternatives considered**: UI tests (the constitution reserves them for the UC04 main flow).
