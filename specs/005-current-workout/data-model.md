# Data Model: Viewing the Current Workout

The client reads the block model of `004` ([004 data-model](../004-block-creation/data-model.md));
this feature adds one column and read models.

## Schema change (`sql/005-current-workout.sql`)

| Table | Column | Type | Rules |
|-------|--------|------|-------|
| `workout` | `duration_minutes` | `smallint NULL` | `CHECK (duration_minutes BETWEEN 5 AND 300)`; the expected duration entered by the coach (FR-026); `NULL` = not set |

Changeset `logit:005-current-workout-1` with a rollback dropping the column. No data insert.

## Changed coach models (`004` contract)

- `WorkoutInput.durationMinutes`: optional integer 5–300; outside the range the save fails with
  `422 VALIDATION_FAILED` and the field error `workouts[i].durationMinutes` /
  `VALUE_OUT_OF_RANGE` (as the other values in `004`).
- `Workout.durationMinutes`: integer or `null`.
- Copying a block in the app copies `durationMinutes` with the workout (FR-027).

## Read models (client)

### Plan

| Field | Type | Notes |
|-------|------|-------|
| `today` | date | today in `logit.time-zone` (research R4) |
| `coach` | `{ firstName }` | coach of the caller (for a coach with own training, the caller) |
| `currentBlock` | `ClientBlock` or null | the block whose date range contains `today` (FR-002) |
| `nextBlock` | `ClientBlock` or null | the block with the earliest start date after `today` (FR-023) |

### ClientBlock

| Field | Type | Notes |
|-------|------|-------|
| `id`, `name` | uuid, string | |
| `startDate`, `endDate`, `weeks` | date, date, int | `endDate = startDate + 7·weeks − 1` |
| `status` | `CURRENT` / `UPCOMING` | finished blocks are not returned (research R1) |
| `currentWeek` | int or null | null for an upcoming block |
| `weekOverview` | list of `{ number, startDate, endDate, done, planned, status }` | `status` `PAST` / `CURRENT` / `UPCOMING`; `planned` = number of workouts; `done` = 0 until UC04 |
| `workouts` | list of `WorkoutSummary` in block order | |

### WorkoutSummary

| Field | Type | Notes |
|-------|------|-------|
| `id`, `name`, `position` | uuid, string, int | `position` from 0, used for the icon (research R8) |
| `durationMinutes` | int or null | FR-016 |
| `exerciseCount` | int | every planned exercise, superset members included (FR-015) |
| `supersetCount` | int | |
| `doneThisWeek` | boolean | false until UC04 (research R3) |

### ClientWorkout (preview)

| Field | Type | Notes |
|-------|------|-------|
| `id`, `name`, `durationMinutes` | uuid, string, int or null | |
| `block` | `{ id, name, startDate, status, currentWeek }` | chip "Week N · not done yet" or "Starts {date}" (FR-014, FR-023b) |
| `coach` | `{ firstName }` | avatar of the coach's note (FR-020) |
| `supersets` | list of `{ id, rounds }` | |
| `exercises` | list in workout order of `{ id, exerciseName, supersetId, sets, unit, amount {min, max}, rpe {min, max}, weight {kg, mode}, note }` | the prescription as in `004` |

## Derived values in the app

- **Up next** (FR-005): the first workout of `currentBlock.workouts` with `doneThisWeek = false`.
- **Week calendar** (FR-003): the 7 days from the start date of the current week, `today` marked.
- **Completion** (FR-003): `done` of the current week out of `planned`, as a count and a
  percentage.
- **Exercise labels** (FR-018): numbers and letters by the `004` rule (`labels()`).

## State transitions

None. Viewing changes nothing (FR-021); block statuses follow from the dates (`004`).
