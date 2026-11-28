# Implementation Plan: Exercise Videos

**Feature ID**: `010-exercise-videos` | **Date**: 2026-11-27 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/010-exercise-videos/spec.md`

**Use cases**: UC08; UC05 (video parts of steps 2, 4, 5, 6, 9); UC06 (videos in 1a.2, 1b.2); UC04 (6)

## Summary

The client adds videos to the feedback of an exercise during a workout: the app checks the length
(at most 3 minutes), reduces the video to 720p with a thumbnail and uploads it at once; the saved
workout attaches the videos (research R2 – R4). The coach sees the videos in the review, plays them
through short-lived signed URLs and sends one review per video (R5, R6); the client sees the reviews.
Videos are deleted 90 days after the review (R7). The `007` review, the `008` month and activity get
the video counts (R8).

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21; Swift for the iOS picker, camera
and export glue

**Primary Dependencies**: as in 001–009; new on Android: AndroidX Media3 (ExoPlayer for playback,
Transformer for the reduction) and the Activity result APIs for the photo picker and the camera; on
iOS: AVFoundation, AVKit and PhotosUI (system frameworks); backend: Spring `ResourceRegion` for range
requests, no new library

**Storage**: PostgreSQL (`sql/010-exercise-videos.sql`, see [data-model.md](data-model.md)); video
files and thumbnails in the directory `logit.videos.dir` behind `VideoStorage` (research R1); on the
device the reduced file in the app cache until it is uploaded

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in `commonTest`
(mobile); manual tests of the picker, the camera and playback on the Android emulator and the iOS
simulator

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR) with a volume for
the videos

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: a 3-minute video is reduced to about 60 MB; playback starts without
downloading the whole file (range requests)

**Constraints**: logged values and the feedback survive any upload failure (constitution IV);
videos are personal data visible only to the client and their active coach (constitution III); no
review text in logs

**Scope**: 6 new endpoints (`POST /me/videos`, `PUT /me/videos/{id}/content`,
`DELETE /me/videos/{id}`, `GET /videos/{id}/stream`, `GET /videos/{id}/thumbnail`,
`POST /coach/videos/{id}/review`) and changed `006`–`008` responses; new screens: the set sheet, the
coach's video screen; changed: the feedback sheet, the feedback summary, the workout summary, the
inbox, the home card, the review, the client's coach feedback, the client's recent activity, the
coach's Progress tab and activity

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | UC08 completely and the video parts of UC05 and UC06 left by `007`/`008`; timeline comments and replies stay deferred; video links in the export belong to UC07. |
| II | Plan and actual are separate data | yes | Videos belong to the logged exercise, never to the plan. |
| III | Privacy and authorization by design | yes | Videos only for the client and their active coach, signed URLs per viewer for one hour, retention 90 days after the review, review texts masked; authorization tests for every endpoint (R9). |
| IV | Logged data is never lost | yes | Uploads are separate from the log; a failed upload keeps the feedback and the values and offers a retry (R3, R4). |
| V | UI follows Figma | yes | Every state maps to a frame, including the 4 designed for this feature (Design Mapping). |
| VI | Simple basics, details on demand | yes | The video count in the summary; the player and the review on demand. |
| VII | Tests where the logic can break | yes | Upload, attach, review and retention integration tests, token and duration unit tests, upload queue tests (R9). |
| VIII | Deliverable first | yes | US1 alone lets the client attach videos the coach can see in the review. |
| — | Repository content | yes | Video directory and secret only through environment variables; test videos are generated in tests, no media committed. |

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Fetch each node with the
`figma-design-to-code` workflow before implementing and compare with `get_screenshot`.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Exercise feedback sheet, uploading / failed | 147:10461, 395:15900 | `FeedbackSheet` (`006`) / `Route.LogFeedback` | changed |
| Set of a new video | 395:16026 | `VideoSetSheet` / `Route.LogVideoSet` | new |
| Workout detail – feedback summary | 269:13789 | `FeedbackCard` (`006`) | changed |
| Coach – Feedback inbox, home card | 195:12147, 148:10660 | `FeedbackInboxScreen`, `ReviewCard` (`007`) | changed |
| Coach – Workout review | 261:13761 | `WorkoutReviewScreen` (`007`) | changed |
| Coach – Video feedback, reviewed | 190:12239, 395:16161 | `VideoReviewScreen` / `Route.VideoReview(videoId)` | new |
| Client – Coach feedback, video no longer available | 195:12278, 395:16236 | `CoachFeedbackScreen` (`007`) | changed |
| Client – Home recent activity | 128:9299 | recent activity item (`006`/`007`) | changed |
| Coach – Progress, activity | 202:12288, 148:10660, 148:10875 | `CoachProgressScreen`, `ActivityRow` (`008`) | changed |

### Components

| Figma component (variant) | Compose component | Exists? |
|---------------------------|-------------------|---------|
| Video row (thumbnail, label, duration · status, remove / retry) | `VideoRow` | no – create in `video/` |
| Add video (dashed) | `AddVideoButton` | no – create |
| Upload progress bar | `SegmentedProgress` pattern / `LinearProgress` | create small `UploadProgress` |
| Player with label chip, scrubber and play button | `VideoPlayer` (expect/actual: ExoPlayer `PlayerView`, AVPlayer) | no – create, platform-specific |
| Radio list rows | the rows of the `011` export design / `ListSection` | create `RadioRow` in the design system |
| Comment bubbles | `CommentBubble` (`007`) | yes |
| Stat tile, activity item | `008` components | yes |

### Tokens

All colors, type styles and effects exist in `LogItTheme`. Icons `video`, `play`, `upload`, `x`
exist; `icon/rotate` for "Retry" exists (`007`).

## Project Structure

### Documentation (this feature)

```text
specs/010-exercise-videos/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── videos-api.yaml    # REST API (OpenAPI 3.1)
├── checklists/requirements.md
└── tasks.md               # /speckit-tasks
```

### Source Code (repository root)

```text
backend/src/main/
├── kotlin/com/logit/backend/
│   ├── video/
│   │   ├── api/            # MyVideoController, VideoStreamController, CoachVideoController, DTOs
│   │   ├── domain/         # VideoService, VideoStorage (+ FileVideoStorage), VideoTokens, VideoRetentionJob
│   │   └── persistence/    # ExerciseVideo entity and repository
│   ├── log/                # attaching videos on save, videos in the saved log
│   ├── feedback/           # review rule, counts, videos in the review and the coach feedback
│   └── progress/           # videosReviewed, UPLOADED activity
└── resources/db/changelog/sql/010-exercise-videos.sql

backend/src/test/kotlin/com/logit/backend/video/     # integration, authorization, token, retention tests

mobile/
├── shared/src/commonMain/kotlin/com/logit/app/
│   ├── video/              # VideoApi, UploadQueue, VideoRules, VideoRow, VideoSetSheet, VideoReviewScreen,
│   │                       # expect VideoPicker / VideoReducer / VideoPlayer
│   ├── log/, feedback/, progress/   # videos in the feedback sheet, summary, review, coach feedback, stats
├── shared/src/androidMain/kotlin/com/logit/app/video/   # Media3 Transformer and ExoPlayer, photo picker, camera
├── shared/src/iosMain/kotlin/com/logit/app/video/       # AVFoundation export and AVPlayer bridges
└── iosApp/             # PHPicker and camera presentation, Info.plist usage descriptions
```

**Structure Decision**: Same monorepo layout. A backend module `video/` owns the videos and their
storage; `log/`, `feedback/` and `progress/` read it. In the app, `video/` holds the shared logic and
UI; picking, reducing and playing are `expect`/`actual` because they need the platform media APIs
(constitution, Technical Constraints: platform-specific code for video).

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

No deviations.
