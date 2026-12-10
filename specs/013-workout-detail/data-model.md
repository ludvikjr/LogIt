# Data Model: Exercise results in a saved workout

**Feature**: `013-workout-detail` | **Date**: 2026-12-09

No schema change. The feature reads the tables of `006` and `007`.

## Read entities

### LoggedExercise (`workout_log_exercise`, `006`)

| Field | Source | Shown as |
|-------|--------|----------|
| `exerciseName`, `originalExerciseName`, `swapped` | exercise names | card title; "Swapped from {original}" when swapped |
| `prescription.sets`, `unit`, `amount` | planned values at logging | "3 × 6", "3 × 45 s" |
| `prescription.rpe` | planned RPE | "RPE 7–8" |
| `prescription.weight` (`weightKg`, `mode`) | planned weight | "Goal 85 kg" / "Cap 85 kg" |
| `prescription.note` | coach's note | coach note bubble |
| `sets[]` (`number`, `amount`, `weightKg`) | `workout_log_set` | "Set {n}" rows |
| `actualRpe` | 1–10 | "RPE 8 · Hard" (`006` FR-025 bands) |
| `feedbackComment` | the comment | comment bubble |
| `changeRequest` | **new in the response**, `change_request` by `log_exercise_id` | change request card with "Pending" / "Answered" |

### ChangeRequest (`change_request`, `006`/`007`)

Read by `log_exercise_id` (unique, `007`). Fields in the response: `proposedExerciseId`,
`proposedExerciseName`, `reason`, `status` (`PENDING` → `ANSWERED` when the coach comments on the
exercise, `007` FR-031), `answeredAt`. The `reason` is sensitive and never logged.

### WorkoutLog (`workout_log`, `006`)

Gains `coachFirstName`, the first name of the coach of the block (`training_block.coach_id`), for
the avatar of the coach note.

### ReviewListItem (`007`)

Gains `changeRequestCount`: the number of change requests among the logged exercises of the log.

## Derived in the app

| Value | Rule |
|-------|------|
| Set rows | numbers 1…max(`prescription.sets`, highest logged number); a missing number is "Not logged" |
| Top set | among reps sets with a weight, the highest weight, ties more reps; none for other units or without weights |
| Sets title | "Sets · {logged sets} of {planned sets}" |
| Summary row marks | message icon when `feedbackComment` is not blank; send icon when `changeRequest` is present |
