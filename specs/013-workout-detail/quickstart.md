# Quickstart: Exercise results in a saved workout

**Feature**: `013-workout-detail`

## Prerequisites

- Backend running with the `dev` profile, the Android emulator with `adb reverse tcp:8080 tcp:8080`
  (see README).
- A coach with an active client; the client has a current block with a workout that has a coach
  note, a planned weight and a planned RPE on an exercise.

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:testAndroidHostTest :shared:iosSimulatorArm64Test
```

## Scenarios

1. **Sets and plan (US1)**: as the client, log the workout with different weights per set and leave
   one planned set of another exercise empty; finish. In the summary, tap the first exercise: the
   sheet "Exercise results" shows the plan chips and the coach note, "Sets · n of m", each set with
   "{reps} × {kg} kg", "Top set" on the heaviest one, and "Not logged" for the empty set of the
   other exercise (Figma 425:17603, 425:17870).
2. **Feedback and change request (US2)**: log a workout with a comment, an actual RPE and a change
   request on one exercise. The summary row shows the message and send icons (Figma 425:18001); the
   sheet shows "RPE n · {band}", the comment and the request with "Pending". As the coach, reply to
   the exercise in the review; as the client, reopen the sheet: "Answered".
3. **Exercise progress (US1)**: in the sheet, tap "Exercise progress": the progress sheet opens;
   closing it returns to the summary.
4. **Coach (US3)**: as the coach, open the workout from the client detail and from the feedback
   overview; tap an exercise in the summary and in the review (also one among "Other exercises"):
   the same sheet opens; a comment being written in the review is kept after closing the sheet.
5. **Feedback overview (US4)**: a workout saved with a change request and no comment shows "1
   change request" in "Waiting" (Figma 425:18201); the "Reviewed" tab shows no counts.
6. **Timed and swapped exercise**: a plank (3 × 45 s) shows "45 s" per set and no "Top set"; a
   swapped exercise shows "Swapped from {original}" and no weight in the plan.
7. **Access (FR-010)**: `GET /api/v1/coach/logs/{id}` with another coach's session returns 404.
8. **Loading**: with the backend stopped, opening the sheet shows the loading indicator and then
   the load error with "Try again".
