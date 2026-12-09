# Quickstart: Viewing History and Progress of Results

**Feature ID**: `008-progress-history` | **Plan**: [plan.md](plan.md)

Run the environment as described in the README (section "Development Environment"), the backend
with the `dev` profile. API details are in [contracts/progress-api.yaml](contracts/progress-api.yaml).

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Data

A coach with two active clients. Client A has two finished blocks (start dates moved to the past
in the dev database, e.g. 24 and 12 planned workouts with 21 and 11 logs) with the barbell back
squat logged in six sessions with rising weights, one session swapped to it, and a current block
with logs in this month including a comment, an actual RPE and a swap. Client B has a current
block with logs in this month only.

## Manual validation scenarios

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US1 | As client A, Progress tab | Totals "32" / "2" / "89%", two blocks newest first with percent and "N of M workouts completed" (131:9679) |
| 2 | US1 | Open the newer block, expand a week, open a workout | Ring and weeks (132:9991, 384:15619); the summary of the workout |
| 3 | US1 | Look for logging in the finished block | None; "This block is finished. Workouts can no longer be logged." |
| 4 | US1 | As client B, Progress tab | "No results yet" (384:15337) |
| 5 | US2 | As client A, summary → back squat row | Sheet with 3M, latest top set, change, chart with goal and block starts, 1RM, sessions, "To goal", PR marks (278:13038) |
| 6 | US2 | Switch 1M / 6M / All, tap a point | Values and header change |
| 7 | US2 | Open the progress of a pull-up without weight and of an exercise never logged | 384:16056, 384:15914 |
| 8 | US2 | As the coach, review → other exercise row; block editor → trend icon | The client's progress |
| 9 | US3 | As the coach, Progress tab | Percent, planned and done this month, active clients, new PRs, six weeks, completion by client, records (202:12288) |
| 10 | US3 | Tap client A → "Past blocks" → a block | Client detail with past blocks; past block detail with "{client} finished this block…" (421:16312, 150:11230) |
| 11 | US4 | As the coach, Home | "Recent activity" with four items and "Show all activity (N)" (148:10660) |
| 12 | US4 | "See all" | "Activity" grouped by period with logged, commented, rated, swapped items (148:10875, 384:16366); an item opens the review or the summary |
| 13 | Edge | Log a workout as the coach for client B and in own training | No activity item; not in the overview |
| 14 | Auth | Call the endpoints with another coach's and another client's session | `404` / `403` |
