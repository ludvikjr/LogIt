# Quickstart: Providing Feedback to the Client

**Feature ID**: `007-coach-feedback` | **Plan**: [plan.md](plan.md)

Run the environment as described in the README (section "Development Environment"), the backend
with the `dev` profile. API details are in [contracts/feedback-api.yaml](contracts/feedback-api.yaml),
tables in [data-model.md](data-model.md).

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Migration check

Before the first start with `schema 007`, the dev database has a change request sent during a
saved workout and one sent during a discarded workout (both from `006`). After the start, the
first has `log_exercise_id` of its logged exercise and the workout awaits review; the second is
deleted; logs with a client comment have `needs_review = true`.

## Manual validation scenarios

Prepare a coach with own training and an active client with a current block. As the client, log
three workouts: A with a comment and actual RPE 8 on one exercise and a comment on another, B with
only actual RPEs, C with only a change request ("Front squat instead", a reason).

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US5 | During workout C, before finishing, open the coach's overview | C is not there; the client's feedback sheet shows "{coach} gets it when you finish the workout" / "Pending" (147:10576, 147:10696) |
| 2 | US5 | Start another workout, add a change request, discard the workout | No request reaches the coach |
| 3 | US1 | As the coach, Home | Below "Needs attention" the card "2 workouts to review" with the client's avatar, "{n} comments · oldest since {day}" (148:10660) |
| 4 | US1 | Card link → overview "Waiting" | A and C, the longest waiting first, with the client, workout, waiting time, comments and A's first comment with "RPE 8 · Hard"; B is not listed (195:12147) |
| 5 | US1 | Open A | Summary chips, check-in, exercises awaiting feedback first with "RPE 8 · Hard", other exercises with their top set (261:13761) |
| 6 | US2 | "Reply" on the first exercise, write a comment, "Send" | "Sent · {time}" under the comment, no "Reply" (361:15139, 361:15409) |
| 7 | US2 | Turn off the connection, comment on the second exercise | "Not sent", "Can't send the comment…", "Retry", "Delete"; "Send feedback" disabled with the note (361:15139) |
| 8 | US2 | Close the app, open A again, turn the connection on, "Retry" | The draft is still there and is sent once |
| 9 | US3 | As the client before the overall feedback, open A's summary | "{coach} commented on your workout" (366:15180); the feedback shows the comments without overall feedback |
| 10 | US1 | As the coach, write the overall feedback, turn off the connection, "Send feedback" | "Can't send the feedback…", text kept, A stays waiting (361:16128) |
| 11 | US1 | Connection on, "Send feedback" | A is under "Reviewed" with today; the review is read-only (361:15683) |
| 12 | US1 | Send feedback on A from a second device that still shows it as waiting | "This workout has already been reviewed." (361:15951) |
| 13 | US3 | As the client, Home | Recent activity "{coach} reviewed your workout", marked new; opening it shows the feedback (195:12278) and the mark disappears |
| 14 | US5 | As the coach, open C, comment on the request | "Answered"; the client's feedback shows the answer (361:15683, 361:16411); the plan is unchanged |
| 15 | US4 | Review every waiting workout, open Home | Card "0 workouts to review" (376:17090); overview "Nothing to review" (361:14774) |
| 19 | US3 | As the client, Workouts → block detail | The completed workouts with feedback show "Feedback" (376:17275) |
| 20 | – | In a workout, tap "Enter time manually" | The workout time dialog; afterwards "Entered by hand" with "Change time" (259:12993, 354:15237) |
| 16 | US4 | Client detail → "This week" → A | Opens the review, not the summary |
| 17 | Edge | Log a workout with a comment in own training and as the coach for the client | Neither is in the overview |
| 18 | Auth | Call the endpoints with another coach's and another client's session (see below) | `404` / `403` |

## API check

```bash
curl -s -H "Authorization: Bearer $COACH_TOKEN" "http://localhost:8080/api/v1/coach/reviews?state=WAITING"
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $OTHER_COACH_TOKEN" http://localhost:8080/api/v1/coach/logs/$LOG_ID/review
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $OTHER_CLIENT_TOKEN" http://localhost:8080/api/v1/me/logs/$LOG_ID/feedback
```
