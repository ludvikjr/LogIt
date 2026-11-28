# Quickstart: Exercise Videos

**Feature ID**: `010-exercise-videos` | **Plan**: [plan.md](plan.md)

Run the environment as described in the README (section "Development Environment"), the backend
with the `dev` profile and `LOGIT_VIDEOS_DIR` and `LOGIT_VIDEOS_SECRET` set (see `.env.example`). API
details are in [contracts/videos-api.yaml](contracts/videos-api.yaml).

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Data

A coach with an active client who has a current block; a test video of about 30 s and one of over
3 minutes in the emulator's gallery (`adb push` to `/sdcard/Movies`).

## Manual validation scenarios

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US1 | As the client, start a workout, open the feedback of an exercise, "Add video", pick the 30 s video | The set sheet with the last filled set preselected (395:16026); the row uploads with progress and ends "uploaded" (395:15900, 147:10461) |
| 2 | US1 | Add the video over 3 minutes | "Videos can be at most 3 minutes long."; nothing added |
| 3 | US1 | Turn off the network, add a video | "Upload failed" with "Retry"; the comment and logged sets stay; turn the network on, "Retry" uploads it |
| 4 | US1 | Remove a video, confirm the feedback, finish the workout | The removed video is gone; the summary lists the uploaded video |
| 5 | US2 | As the coach, "To review" | The workout waits with "1 video" |
| 6 | US2 | Open the review, "Review video", play it, write and send | The player with "Set {n} · {kg} kg × {reps}"; after sending "Reviewed" and the sent comment (190:12239, 395:16161) |
| 7 | US3 | As the client, home and the coach feedback | "{coach} reviewed your video"; the video with the comment (195:12278) |
| 8 | US4 | As the coach, Progress and activity | "Videos reviewed" 1; "{client} uploaded 1 video" |
| 9 | Edge | Move `reviewed_at` 91 days back in the dev database, run the retention job | "Video no longer available" with the comments (395:16236) |
| 10 | Auth | Play a stream URL after an hour, with another user's token, as another coach | `403` / `404` |
