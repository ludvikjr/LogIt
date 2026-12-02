# Data Model: Exporting Workout Results

**Feature ID**: `011-results-export` | **Date**: 2026-12-02 | **Plan**: [plan.md](plan.md)

The feature adds **no tables and no schema changelog**. It reads the data of `004`–`010` and builds
the file in memory (research R1). The entities below are request and result shapes, not persisted.

## Sources

| Source table (feature) | Used for |
|------------------------|----------|
| `user_account` (`001`, `002`) | the coach's active clients, client names, order of the client list |
| `training_block` (`004`) | block name, current block, number of blocks, month of the first block |
| `workout` (`004`) | workout name |
| `workout_log` (`006`, `007`) | date, block, week, logged by coach, check-in answers (sleep, pain, other factors) |
| `workout_log_exercise` (`006`) | exercise and planned exercise (swap), the prescription copy (amount range, unit, RPE range, weight and its mode), actual RPE, client's comment |
| `workout_log_set` (`006`) | set number, performed amount and weight – one row each |
| `exercise_comment` (`007`) | the coach's comment on the exercise |
| `workout_feedback` (`007`) | the coach's feedback on the workout |
| `exercise_video` (`010`) | videos of a set that are not deleted (`deleted_at IS NULL`) → video links |
| exercise library (`004`) | exercise names |

## ExportRequest

| Field | Type | Rules |
|-------|------|-------|
| `clientId` | UUID, optional | absent = all active clients (UC07 1a); present = an active client of the coach, never the coach's own training |
| `period` | `CURRENT_BLOCK` \| `ALL_BLOCKS` \| `RANGE` | required |
| `from`, `to` | date | required only for `RANGE`, `from <= to`, both inclusive on `workout_log.log_date` |
| `content` | set of `SETS`, `RPE`, `COMMENTS`, `VIDEOS` | at least one of `SETS`, `RPE`, `COMMENTS` (FR-005); defaults in the app: the first three on, `VIDEOS` off |
| `format` | `XLSX` \| `CSV` | required; the app defaults to `XLSX` |

Validation failures answer `422 VALIDATION_FAILED`; no rows in the period `422 NOTHING_TO_EXPORT`.

## ExportSummary (sheet header)

| Field | Type | Notes |
|-------|------|-------|
| `clientCount` | int | `1` for one client, otherwise the number of active clients |
| `clientName` | string, optional | one client only |
| `blockCount` | int | blocks of the client(s) that have started |
| `workoutsLogged` | int | saved logs of the client(s) |
| `currentBlock` | `{ name, startDate, endDate }`, optional | one client: the block running today; all clients: absent |
| `hasCurrentBlock` | boolean | one client: a current block exists; all clients: at least one client has one |
| `firstBlockStart` | date, optional | start of the earliest block → "Since {Month Year}" |

## ExportRow (one performed set)

| Column | Type in XLSX | Content switch | Source |
|--------|--------------|----------------|--------|
| Client | text | always | `user_account` name |
| Date | date | always | `workout_log.log_date` |
| Block | text | always | `training_block.name` |
| Week | number | always | `workout_log.week_number` |
| Workout | text | always | `workout.name` |
| Logged by coach | text `Yes`/empty | always | `workout_log.logged_by_coach` |
| Exercise | text | always | `workout_log_exercise.exercise_id` → name |
| Planned exercise | text | always | `original_exercise_id` → name when `swapped` |
| Set | number | always | `workout_log_set.set_number` |
| Planned amount | number or text range | SETS | `amount_min`, `amount_max` |
| Planned weight (kg) | number or text `max N` | SETS | `weight_kg`, `weight_mode` (`GOAL` → number, `CAP` → `max N`) |
| Amount | number | SETS | `workout_log_set.amount` |
| Unit | text | SETS | `workout_log_exercise.unit` |
| Weight (kg) | number or empty | SETS | `workout_log_set.weight_kg` |
| Planned RPE | number or text range | RPE | `rpe_min`, `rpe_max` |
| Actual RPE | number or empty | RPE | `workout_log_exercise.actual_rpe` |
| Exercise comment | text | COMMENTS | `workout_log_exercise.feedback_comment` |
| Coach comment | text | COMMENTS | `exercise_comment.text` (sent) |
| Workout feedback | text | COMMENTS | `workout_feedback.text` (sent) |
| Sleep (h) | number | COMMENTS | `workout_log.sleep_hours` |
| Pain | text | COMMENTS | `workout_log.pain` |
| Other factors | text | COMMENTS | `workout_log.other_factors` |
| Video links | text, one link per line | VIDEOS | `exercise_video` of the log exercise and `set_number`, not deleted → `{PUBLIC_BASE_URL}/r/video#id={id}` |

Ordering: client (client list order), `log_date`, `started_at`, exercise `position`, `set_number`.

## ExportFile

| Format | Shape |
|--------|-------|
| CSV | header row + `ExportRow`s of all exported clients in one table (research R3) |
| XLSX | one sheet per exported client named after the client (research R7), header row frozen and filtered, typed cells |

Not stored on the server; on the device it lives in the cache `exports/` directory until the next
export (research R9).

## VideoLinkTarget (`GET /videos/{videoId}/link`)

| Field | Type | Notes |
|-------|------|-------|
| `viewer` | `COACH` \| `CLIENT` | the coach of the video's active client, or the client who uploaded it |
| `logId` | UUID | the workout log of the video |
| `reviewed` | boolean | the client opens the coach feedback when `true`, otherwise the workout summary |

Anyone else or a deleted or not yet attached video → `404 NOT_FOUND`.
