# Data Model: Viewing History and Progress of Results

No new table (research R1). Schema changelog `sql/008-progress-history.sql` (changesets
`logit:008-progress-history-<n>` with rollbacks) adds indexes for the history queries.

## Indexes

| Index | Table | Columns | Used by |
|-------|-------|---------|---------|
| `ix_workout_log_exercise_exercise` | `workout_log_exercise` | `(exercise_id, log_id)` | sessions of an exercise (research R3) |
| `ix_workout_log_client_created` | `workout_log` | `(client_id, created_at DESC)` | activity of the last 30 days (research R5) |

## Derived values

- **Finished block**: a `training_block` with `BlockCalendar.status = FINISHED`; planned workouts
  = workouts of the block × `training_block.weeks`; logged = its `workout_log` rows; completion =
  logged / planned rounded to whole percent (FR-002).
- **Average completion**: sum of logged / sum of planned over the finished blocks (FR-002).
- **Session of an exercise**: a `workout_log_exercise` with `exercise_id` = the exercise and at
  least one `workout_log_set`, with the log's `log_date`.
- **Top set**: the set with the highest `workout_log_set.weight_kg`, ties by `amount`; without
  weight the highest `amount` (FR-010).
- **Estimated 1RM**: `round(weight_kg × (1 + amount / 30))` of the heaviest set with weight and a
  `REPS` amount of at most 12; absent otherwise (FR-010).
- **Personal record**: a session whose top set weight (without weight: amount) is higher than in
  every earlier session of the exercise of the client with a top set of the same kind (with or
  without weight); the first session of each kind is not a record (FR-011, Edge Cases). The gain
  is the difference to the best earlier top set of the same kind.
- **Month of the coach's overview**: block weeks whose start date (`start_date + 7 × (n − 1)`)
  falls in the current calendar month in `logit.time-zone` (Clarifications, FR-014).
- **Activity**: per log saved by the client in the last 30 days: `LOGGED`; per logged exercise
  `COMMENTED` (non-blank `feedback_comment`), `RATED` (`actual_rpe`), `SWAPPED` (`swapped`).

## Read models

See [contracts/progress-api.yaml](contracts/progress-api.yaml): `ClientProgress`,
`FinishedBlock`, `ExerciseProgress`, `Session`, `CoachProgress`, `ClientCompletion`,
`PersonalRecord`, `ActivityItem`, `PastBlock` in `ClientDetail` (`004`), and `ClientBlock`
(`005`) with `status = FINISHED`.

## State

No state changes: viewing history and progress never writes data (FR-028).
