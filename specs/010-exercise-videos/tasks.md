---

description: "Task list for 010-exercise-videos"
---

# Tasks: Exercise Videos

**Input**: Design documents from `/specs/010-exercise-videos/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII (research R9): an authorization test for every new
endpoint (principle III), integration tests of the upload, attach, removal, review and retention,
unit tests of the signed token and the duration rule, app tests of the upload queue and the set
preselection. A test task belongs to the same story as the code it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] the client adds videos, [US2] the coach reviews a video, [US3] the client sees
  the reviews, [US4] videos in the coach's overview
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- Changelog: `backend/src/main/resources/db/changelog/sql/010-exercise-videos.sql` (`schema 010`)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`);
  platform code in `mobile/shared/src/androidMain/` and `mobile/shared/src/iosMain/`
  (`android/`, `ios/`), Swift in `mobile/iosApp/`

---

## Phase 1: Setup

- [X] T001 [P] Configuration `logit.videos.dir` and `logit.videos.secret` in `be/common/config/LogItProperties.kt`, `backend/src/main/resources/application.yml`, `.env.example` and the test profile; the local video folder covered by `.gitignore`
- [X] T002 [P] Dependencies: AndroidX Media3 (`media3-exoplayer`, `media3-ui`, `media3-transformer`) in `mobile/gradle/libs.versions.toml` and `mobile/shared/build.gradle.kts`; `NSCameraUsageDescription`, `NSMicrophoneUsageDescription`, `NSPhotoLibraryUsageDescription` in `mobile/iosApp/iosApp/Info.plist`
- [X] T003 [P] Create `schema 010` with `exercise_video` of data-model.md (columns, checks, indexes) and rollbacks

---

## Phase 2: Foundational (Blocking Prerequisites)

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

- [X] T004 [P] `ExerciseVideo` entity and `ExerciseVideoRepository` in `be/video/persistence/VideoEntities.kt` (data-model.md, exercise_video); `review_text` with the sensitive string type of `007`
- [X] T005 [P] `VideoStorage` and `FileVideoStorage` in `be/video/domain/VideoStorage.kt` (research R1): save, open as a resource, delete, keys by video id; size limit 100 MB; tests in `be-test/video/domain/FileVideoStorageTest.kt`
- [X] T006 [P] `VideoTokens` in `be/video/domain/VideoTokens.kt` (research R5): HMAC of video id, viewer and expiry, URLs for stream and thumbnail; unit tests in `be-test/video/domain/VideoTokensTest.kt` (valid, expired, other video, tampered)
- [X] T007 [P] DTOs `VideoInput`, `VideoDto`, `ReviewInput` in `be/video/api/VideoDtos.kt` per contracts/videos-api.yaml; review text masked in `toString`
- [X] T008 [P] `VideoApi` with the models of contracts/videos-api.yaml in `app/video/VideoApi.kt`, `KtorVideoApi` (multipart upload with progress), `AppContainer.videoApi`, `FakeVideoApi` in `app-test/testing/Fakes.kt`; `videos` in the log models of `app/log/LogApi.kt`
- [X] T009 [P] `expect` declarations in `app/video/VideoPlatform.kt`: `VideoPicker` (gallery, camera with a 180 s limit), `VideoReducer` (720p MP4 and a JPEG thumbnail, duration), `VideoPlayer` composable; `VideoRules` in `app/video/VideoRules.kt` (duration limit, preselected set = last filled set, labels "Set {n} video", "Set {n} · {kg} kg × {reps}", "{m}:{ss}") with tests in `app-test/video/VideoRulesTest.kt`
- [X] T010 Navigation in `app/navigation/Route.kt` and `app/App.kt`: `Route.LogVideoSet`, `Route.VideoReview(videoId)`

**Checkpoint**: storage, tokens, API models and platform contracts ready

---

## Phase 3: User Story 1 - The client adds videos to an exercise (Priority: P1) 🎯 MVP

**Goal**: videos in the exercise feedback, uploaded during the workout and attached on save.

**Independent Test**: quickstart scenarios 1–4.

- [X] T011 [US1] `POST /api/v1/me/videos`, `PUT /api/v1/me/videos/{id}/content`, `DELETE /api/v1/me/videos/{id}` with `VideoService` in `be/video/domain/VideoService.kt` and `MyVideoController` (research R3; FR-001 – FR-006, FR-019, FR-020): idempotent create and upload, refusal over 180 s and 100 MB, removal only before the save; tests in `be-test/video/api/VideoUploadIntegrationTest.kt` and authorization cases in `be-test/video/api/VideoAuthorizationTest.kt`
- [X] T012 [US1] Attaching on save in `be/log/domain/WorkoutLogService.kt` (`LoggedExerciseInput.videos`, research R3, R4): only the caller's unattached videos, `PENDING` allowed; the saved log and the summary list the videos with signed URLs; a coach-logged workout takes no videos; tests in `be-test/video/api/VideoAttachIntegrationTest.kt`
- [X] T013 [US1] `UploadQueue` in `app/video/UploadQueue.kt` (research R3, R4): reduce, create, upload with progress, failure and retry, removal, continuing after the workout is saved; the feedback and the logged values never depend on it; tests in `app-test/video/UploadQueueTest.kt`
- [X] T014 [P] [US1] Android `actual`s in `android/video/`: photo picker (`PickVisualMedia`), camera (`ACTION_VIDEO_CAPTURE` with `EXTRA_DURATION_LIMIT` 180), Media3 Transformer to 720p and a thumbnail with `MediaMetadataRetriever`
- [X] T015 [P] [US1] iOS `actual`s in `ios/video/` and the Swift bridge in `mobile/iosApp/`: `PHPickerViewController`, `UIImagePickerController` camera with `videoMaximumDuration` 180, `AVAssetExportSession` 1280×720 and `AVAssetImageGenerator`
- [X] T016 [US1] Videos in the feedback sheet (`app/log/LogScreens.kt`, `app/log/LogComponents.kt`, `app/video/VideoComponents.kt`): "Videos" with `VideoRow` (thumbnail, label, duration · uploading with `UploadProgress` / uploaded / "Upload failed" with "Retry"), remove, `AddVideoButton`; `VideoSetSheet` with `RadioRow` (new in `app/designsystem/components/`) and "Add video"; "Videos can be at most 3 minutes long."; no "Videos" when the coach logs for a client (spec, Edge Cases) [Figma: 147:10461, 395:15900, 395:16026]
- [X] T017 [US1] The feedback summary with the number of videos (`FeedbackCard`, `006` FR-025) and the videos in the workout summary (`app/log/WorkoutSummaryScreen.kt`); discarding a workout removes its videos (FR-019) [Figma: 269:13789]
- [X] T018 [US1] Design check [Figma: 147:10461, 395:15900, 395:16026, 269:13789]

**Checkpoint**: the client attaches videos; the coach's review lists them after US2

---

## Phase 4: User Story 2 - The coach reviews a video (Priority: P1)

**Goal**: videos in the inbox and the review, playback and one review per video.

**Independent Test**: quickstart scenarios 5, 6 and 10.

- [X] T019 [US2] `007` changes in `be/feedback/`: a log awaits review with an uploaded attached video (FR-009, `needs_review` on save and when a pending video finishes uploading); the inbox and the home card count videos (FR-010); the review lists the videos of each exercise with signed URLs (FR-011); tests in `be-test/video/api/VideoReviewIntegrationTest.kt`
- [X] T020 [US2] `GET /api/v1/videos/{id}/stream` and `/thumbnail` in `be/video/api/VideoStreamController.kt` (research R5): permitted without a session in `be/common/security/SecurityConfig.kt` (the token authorizes), token check, range requests (`206`), `410` for a deleted video; tests of ranges, expired and foreign tokens and a former client's video in `be-test/video/api/VideoStreamTest.kt`
- [X] T021 [US2] `POST /api/v1/coach/videos/{id}/review` in `be/video/api/CoachVideoController.kt` (research R6; FR-013, FR-014): idempotent by review id, `ALREADY_REVIEWED`, only active clients; tests and authorization cases
- [X] T022 [P] [US2] `VideoPlayer` `actual`s: Media3 ExoPlayer with `PlayerView` in `android/video/`, `AVPlayer` with `AVPlayerLayer` in `ios/video/`; play, pause, scrubber with the times as in Figma
- [X] T023 [US2] `VideoReviewScreen` and its view model in `app/video/VideoReviewScreen.kt`: the player with "Set {n} · {kg} kg × {reps}", the client's comment, the review field, "Send review" with the footnote, the "Reviewed" state with the sent comment, sending failure with retry (`007` drafts); "Review video" rows in `app/feedback/FeedbackScreens.kt`; "{n} videos" in the inbox and the home card [Figma: 190:12239, 395:16161, 261:13761, 195:12147, 148:10660]
- [X] T024 [US2] Design check [Figma: 190:12239, 395:16161, 261:13761, 195:12147]

**Checkpoint**: the loop client → coach works

---

## Phase 5: User Story 3 - The client sees the reviews of their videos (Priority: P2)

**Goal**: the reviewed videos in the coach feedback, the recent activity item and retention.

**Independent Test**: quickstart scenarios 7 and 9.

- [X] T025 [US3] `007` client side in `be/feedback/`: the coach feedback lists the videos with their reviews (FR-015), `review_seen_at` set when opened, the client's recent activity item "{coach} reviewed your video" (FR-016); tests
- [X] T026 [US3] `VideoRetentionJob` in `be/video/domain/VideoRetentionJob.kt` (research R7; FR-022): daily deletion of the files 90 days after the review or after the save, `deleted_at`; deletion of videos not attached 24 hours after creation and of `PENDING` videos 24 hours after the save (R3, R4); tests with the mutable clock in `be-test/video/domain/VideoRetentionJobTest.kt`
- [X] T027 [US3] The coach feedback in `app/feedback/FeedbackScreens.kt` with "Set {n} video · 1 comment from {coach}", "Watch video" opening the player, "Video no longer available"; the recent activity item on the client home [Figma: 195:12278, 395:16236, 128:9299]
- [X] T028 [US3] Design check [Figma: 195:12278, 395:16236, 128:9299]

---

## Phase 6: User Story 4 - Videos in the coach's overview (Priority: P3)

**Goal**: "Videos reviewed" and the video items of the activity.

**Independent Test**: quickstart scenario 8.

- [X] T029 [US4] `008` changes in `be/progress/`: `CoachProgress.videosReviewed` (data-model.md, Derived values) and the `UPLOADED` activity item with `videoCount`; tests in `be-test/progress/api/`
- [X] T030 [US4] The tile "Videos reviewed" in `app/progress/ProgressScreens.kt` and the activity row "{client} uploaded {n} video(s)" with the video icon tile (`HistoryRules.title`, tests) [Figma: 202:12288, 148:10660, 148:10875]
- [X] T031 [US4] Design check [Figma: 202:12288, 148:10875]

---

## Phase 7: Polish & Cross-Cutting Concerns

- [X] T032 [P] Documentation: KDoc of `006`–`008` code no longer describing videos as "UC08 later"; README (the video folder and secret); `docs/design/figma-screens.md` updated if frames change during the design checks
- [X] T033 Security review: every new endpoint scoped, tokens per viewer and expiring, no video path or review text in logs, the video folder outside the repository
- [ ] T034 Run the quickstart.md scenarios on the Android emulator (stop the emulator afterwards) and on the iOS simulator (picker, export, playback), the shared tests on the iOS simulator and build the iOS app
- [X] T035 Strip the location and other recording metadata from the reduced video (FR-024, research R2): the sharing metadata filter and replaced metadata in `ios/video/IosVideo.kt`, `InAppMp4Muxer` keeping only the orientation in `android/video/AndroidVideo.kt`; `IosVideoReducerTest` in `mobile/shared/src/iosTest/`; an upload of a movie with a location checked on the Android emulator

---

## Dependencies & Execution Order

- **Setup (T001 – T003)** in parallel; **Foundational (T004 – T010)** after Setup, T004 – T009 in
  parallel, T010 last.
- **US1** first (videos must exist); **US2** after T011 – T012; **US3** after T021; **US4** after
  T021 and T012.
- Within US1: T011 → T012; T013 after T008 and T009; T014 and T015 in parallel; T016 after T013 –
  T015; T017 after T016.
- **Polish** after all stories.

## Parallel Example

- T001, T002 and T003 together; then T004 – T009 together.
- US1: T014 (Android) and T015 (iOS) in parallel; US2: T022 in parallel with T019 – T021.

## Implementation Strategy

- **MVP**: Setup, Foundational, US1 and US2 – the client uploads and the coach reviews.
- Then US3, US4 and the polish; each story is demonstrable on the emulator.
