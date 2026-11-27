# Data Model: Profile of the Client and the Coach

No table, column or index is added (research R1). The feature reads existing data of `001`–`007`.

## Client profile (`GET /me/profile`)

| Field | Source | Notes |
|-------|--------|-------|
| `firstName` | `user_account.first_name` | |
| `clientSince` | `user_account.activated_at`, else `created_at` | date in `logit.time-zone`; the app shows "Month Year" (FR-001) |
| `coach` | `user_account` of `coach_id` | `firstName`; absent when the user has no coach |
| `currentBlock` | `PlanStatusService` of the caller | `id`, `name`; absent without a current block ("No plan", FR-003) |

## Coach profile (`GET /coach/profile`)

| Field | Source | Notes |
|-------|--------|-------|
| `firstName`, `lastName` | `user_account` | |
| `coachSince` | `user_account.created_at` | date; "Month Year" (FR-004) |
| `clients` | active users with `coach_id` = coach, without the coach | FR-005 |
| `blocksRunning` | those clients with a current block (`PlanStatusService`) | FR-005 |
| `reviewed` | `workout_feedback` of the coach on logs of those clients | one per log (research R3) |

The own training of a coach (`003`) is the coach's own `user_account` with `coach_id` = its id; it
is excluded from every count.
