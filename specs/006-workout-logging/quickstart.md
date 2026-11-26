# Quickstart: Logging Workout Progress

**Feature ID**: `006-workout-logging` | **Plan**: [plan.md](plan.md)

Run the environment as described in the README (section "Development Environment"), the backend
with the `dev` profile. API details are in [contracts/logging-api.yaml](contracts/logging-api.yaml),
tables in [data-model.md](data-model.md).

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Manual validation scenarios

Prepare a coach and an active client with a current block in week 2 or later (start date moved
to the past in the dev database), with a workout containing a superset of three exercises, a
single exercise with a range and a cap, and a timed exercise.

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US1 | As the client, Home → "Up next" → "Start workout" | Check-in "Before you start" with today; every answer optional, "Start workout" also with nothing filled in (146:10494) |
| 2 | US1 | Enter 7.5 h and a pain note, "Start workout" | Workout detail, time running from 0:00, superset collapsed, singles expanded (259:12993) |
| 3 | US1 | In the single exercise enter 3 reps and 170 kg in set 1, "Fill remaining sets" | Sets 2 and 3 get 3 × 170, "3/3" with a check (354:14084) |
| 4 | US1 | In the timed exercise fill only set 1 | "1/3"; set 2 and 3 stay empty |
| 5 | US1 | Close the app, open it again | The workout continues with all values and the original start time |
| 6 | US1 | Tap the workout time, enter 0 h 52 min | "52:00" / "Entered by hand" (354:15237, 354:15379) |
| 7 | US1 | Turn off the connection, "Finish workout" | "Can't save the workout…", values kept (354:14381); with the connection on, the retry saves it once |
| 8 | US1 | Summary | Duration 52:00, total volume, sets "N of M" with the skipped sets missing, check-in answers, top sets (261:13140) |
| 9 | US2 | Home, Workouts → block detail, coach's client detail | "1 of N workouts", checked day, "Up next" the next workout, "Completed today" with a check, coach "This week" "Completed {date}"; opening it shows the summary |
| 10 | US2 | Log every workout of the week | Home "All workouts done" (354:14989) |
| 11 | US3 | In a workout, "Add feedback" on an exercise: comment, actual RPE 8 | "RPE 8 · Hard"; collapsed exercise shows "Your feedback" (147:10461) |
| 12 | US4 | Swap Barbell back squat for Front squat | "Swapped from Barbell back squat", no weight target, filled sets cleared (269:14069) |
| 13 | US5 | Start a workout, "Discard workout" → "Keep training", then confirm | Workout continues, then ends without saving; still not completed (146:10576) |
| 14 | US6 | Feedback → "Request change" → Front squat, a reason, "Send request" | "Pending" in the feedback (147:10576); plan unchanged; with no connection the error (354:14743) |
| 15 | US7 | As the coach, client detail → "This week" → "Log" | Check-in with the "Logging for" banner (354:14667), workout with "Save workout for {client}"; the client sees "Logged by {coach}" (354:14849) |
| 16 | Auth | Call the endpoints with another client's and another coach's session (see below) | `404` / `403` |

## API check

```bash
curl -s -H "Authorization: Bearer $CLIENT_TOKEN" http://localhost:8080/api/v1/me/activity
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $OTHER_CLIENT_TOKEN" http://localhost:8080/api/v1/me/logs/$LOG_ID
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $OTHER_COACH_TOKEN" http://localhost:8080/api/v1/coach/logs/$LOG_ID
```
