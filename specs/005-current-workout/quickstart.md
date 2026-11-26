# Quickstart: Viewing the Current Workout

**Feature ID**: `005-current-workout` | **Plan**: [plan.md](plan.md)

Run the environment as described in the README (section "Development Environment"), the backend
with the `dev` profile. API details are in [contracts/plan-api.yaml](contracts/plan-api.yaml), the
column and read models in [data-model.md](data-model.md).

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Manual validation scenarios

Prepare a coach with own training and one active client without a block. Create blocks as the
coach (`004`); a block starting in the past needs a dev database edit of `start_date`.

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US3 | Log in as the client | Home "No block scheduled" / "Your coach hasn't scheduled your next block yet." (Figma 345:13681); Workouts tab the same (345:13809) |
| 2 | US5 | As the coach, create a block for the client starting next week: "Full body strength" with 45 min, a superset of 3 exercises × 4 rounds and 4 more exercises with notes, Goal and Cap weights, RPE values and ranges and a 45 s plank; a second workout without a duration | Duration field in the workout editor (153:11462, 259:12579); the block form row shows "45 min · 7 exercises · 1 superset" |
| 3 | US3 | As the client, open Home | "Next block · {name} · Starts {date} · 4 weeks" (345:13725) |
| 4 | US3 | Open the card, then "Full body strength" | Block detail "Starts {date}", "First week" without "Start" (345:14691); preview with the chip "Starts {date}" and no start button (345:14855) |
| 5 | US1 | Move the block start to a past date so that today is in week 2 | Home "This week · Week 2 of 4", "0 of 2 workouts", the week's 7 days from the block's weekday with today marked, "Up next" the first workout with "45 min · 7 exercises" (128:9299) |
| 6 | US1 | "Up next" | Preview "Week 2 · not done yet", "About 45 min", "7 exercises", "1 superset", the info note, "Superset · 4 rounds" with 1a–1c, then 2, 3…; values match the coach's editor (261:12903) |
| 7 | US1 | Open the second workout from the block detail | No duration anywhere for it |
| 8 | US1 | As the coach, change a value and a note; as the client, go back to Home and open the workout again | The changed values are shown |
| 9 | US2 | Workouts tab → current block card → a workout's "Start" | Block detail with "Week 2 · {dates}", "0/2", "Past weeks" with "Week 1" and the closed note (132:9538); "Start" opens the preview |
| 10 | US2 | Expand "Week 1" | Workouts listed as not completed (132:9719) |
| 11 | US3 | As the coach, plan another block after the current one | Workouts tab shows the "Next block" card under the current block (345:14027); Home shows only the current week |
| 12 | US4 | Stop the backend, open a workout; open Home | "Can't load this workout…" (345:15102) / "Can't load your plan…" (345:13764) with "Try again"; after starting the backend, "Try again" loads the content |
| 13 | Own | As the coach, switch to client mode with an own current block | Home and Workouts as for a client under the training mode bar; without an own block the own-plan card of `003` (330:13132) |
| 14 | Auth | Call the endpoints for another client's workout and as the client's coach (see below) | `404` |

## API check

```bash
curl -s -H "Authorization: Bearer $CLIENT_TOKEN" http://localhost:8080/api/v1/me/plan
curl -s -H "Authorization: Bearer $CLIENT_TOKEN" http://localhost:8080/api/v1/me/workouts/$WORKOUT_ID
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $OTHER_CLIENT_TOKEN" http://localhost:8080/api/v1/me/workouts/$WORKOUT_ID
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $COACH_TOKEN" http://localhost:8080/api/v1/me/blocks/$BLOCK_ID
```
