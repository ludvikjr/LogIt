# Research: Exercise Videos

Decisions for `010-exercise-videos`. Earlier decisions that still apply: the session and the problem
format of `001`, the coach scoping of active clients (`004` research R9), the log as a copy of what
was performed and its idempotent save (`006` R1, R3), texts kept out of logs (`006` R11, `007` R10),
the review state of a log and idempotent comments (`007` R1, R3, R7) and the activity of `008` R5.

## R1. Video files are stored by the backend behind a storage interface (FR-008, FR-021)

- **Decision**: the backend stores video files and thumbnails through a `VideoStorage` interface. The
  first implementation writes files to a directory set by `logit.videos.dir` (a container volume in
  production, a folder under `build/` in tests); the database keeps only metadata and the storage key.
  The server refuses files over 100 MB.
- **Rationale**: the project runs one backend container (README, deployment); a volume needs no new
  service, and the interface allows an object store later without touching the domain.
- **Alternatives considered**: an S3-compatible object store (MinIO) – one more service in the
  development environment for no benefit at this scale; files in PostgreSQL (`bytea`) – large rows,
  bloated backups and no range reads.

## R2. Videos are reduced on the device before the upload (FR-020, FR-021)

- **Decision**: the app checks the duration (at most 180 s) right after picking or recording, then
  re-encodes the video to H.264/AAC MP4 with the longer side at most 1280 px (720p) and about
  2.5 Mbit/s, and makes a JPEG thumbnail of the first frame. Android uses Media3 Transformer and
  `MediaMetadataRetriever`; iOS uses `AVAssetExportSession` with the 1280×720 preset and
  `AVAssetImageGenerator`. The camera is limited to 180 s (`EXTRA_DURATION_LIMIT`,
  `videoMaximumDuration`).
- **Metadata (FR-024)**: phone cameras store the recording location in the file (iOS the QuickTime
  key `com.apple.quicktime.location.ISO6709`, Android the `©xyz` user data box), together with the
  device and the recording date. Both exports copy this metadata by default: `AVAssetExportSession`
  writes the location into the MP4 as `loci` boxes, and Media3 Transformer passes every metadata
  entry of the input format (`Mp4LocationData`, `MdtaMetadataEntry`, `Mp4TimestampData`, `XmpData`)
  to the muxer, which writes them. The export therefore sets the metadata explicitly. iOS sets
  `metadataItemFilter` to `AVMetadataItemFilter.metadataItemFilterForSharing()` (the system filter
  that removes location and other user-identifying items) and replaces the asset's metadata with a
  single software item ("LogIt"), so that nothing from the source is copied. Android uses the
  in-app MP4 muxer (`InAppMp4Muxer.Factory`) with a `MetadataProvider` that keeps only
  `Mp4OrientationData`. The JPEG thumbnails are encoded from decoded frames (`UIImageJPEGRepresentation`,
  `Bitmap.compress`) and carry no GPS data. Android's media provider already blanks the `©xyz` box
  for apps without `ACCESS_MEDIA_LOCATION`, but not the QuickTime key, so an iPhone recording picked
  from an Android gallery kept its location before this change. Checked with a test movie carrying
  both forms of the location (SC-005): `IosVideoReducerTest` on the iOS simulator and an upload from
  the Android emulator.
- **Rationale**: a 3-minute 1080p/4K phone video is 200–600 MB; the reduced one is about 60 MB, which
  uploads over mobile data and keeps the movement recognizable. Reducing on the device saves the
  upload, and the server needs no transcoder.
- **Alternatives considered**: transcoding on the server with FFmpeg (the full file is uploaded
  first and the container needs FFmpeg); uploading the original (too large); stripping the metadata
  on the server (the location would still leave the device).

## R3. A video is uploaded before the log exists and attached when the workout is saved (FR-004)

- **Decision**: adding a video creates it with `POST /me/videos` (client-generated id, set number,
  duration) in state `PENDING`, then uploads the file and the thumbnail with
  `PUT /me/videos/{id}/content` (state `UPLOADED`). The saved log (`006` `POST …/logs`) lists the
  video ids of each exercise; the backend attaches them to the logged exercise. Only attached and
  uploaded videos are visible to the coach. A removed video is deleted with `DELETE /me/videos/{id}`
  (5a); discarding a workout deletes its videos the same way (FR-019). Videos never attached are
  deleted after 24 hours by the cleanup job.
- **Rationale**: UC08 uploads during the workout, while `007` shows the coach nothing before the
  workout is saved; idempotent ids make retries safe (constitution IV).
- **Alternatives considered**: uploading after the save (the client waits at the end of the workout
  and loses the progress shown in UC08 step 4); attaching on upload to a draft log (`006` has no
  draft on the server).

## R4. Unfinished uploads when the workout is finished (US1 scenario 7)

- **Decision**: the log may reference a `PENDING` video; the app keeps the upload queue of the session
  and continues the upload after the save. The workout summary shows such a video as uploading or
  failed with "Retry". A video that is still `PENDING` 24 hours after the save is deleted and its row
  is no longer shown. The queue lives in memory; a restarted app shows the failed video for retry
  only while the file is still in its cache.
- **Rationale**: finishing the workout never waits for a slow upload, and nothing logged is lost.
- **Alternatives considered**: blocking the finish until all uploads end (contradicts `006` 8a's
  "keep the values, retry later").

## R5. Playback through short-lived signed URLs (FR-008, SC-004)

- **Decision**: responses that list videos include `streamUrl` and `thumbnailUrl` of the form
  `/api/v1/videos/{id}/stream?token=…` with an HMAC token of the video id, the viewer and an expiry of
  one hour, signed with `logit.videos.secret`. The stream endpoint checks the token and that the
  video still exists, and serves HTTP range requests (`206`). Only the client and their active coach
  ever get such URLs.
- **Rationale**: the platform players (Media3 ExoPlayer, AVPlayer) play a URL without custom headers;
  a token per viewer and hour limits a leaked URL.
- **Alternatives considered**: bearer headers in the player (not supported by `AVPlayer` without
  private API); public links (personal data).

## R6. The video review is stored with the video (FR-012 – FR-014, FR-016)

- **Decision**: `exercise_video` keeps the review (`review_text`, `reviewed_by`, `reviewed_at`,
  `review_seen_at`). `POST /coach/videos/{id}/review` with a client-generated review id is idempotent
  like the comments of `007`; a second review of a reviewed video is refused. The review text is
  masked in logs. The overall feedback of `007` is not blocked by unreviewed videos.
- **Rationale**: one comment per video (`deferred.md`); no separate table for a 1:1 value.
- **Alternatives considered**: reusing `exercise_comment` of `007` (one per exercise, not per video).

## R7. Retention (FR-022)

- **Decision**: a daily job deletes the files of videos reviewed more than 90 days ago, or not
  reviewed and attached to a log saved more than 90 days ago, and sets `deleted_at`; the row stays,
  so the label and the comments are still shown with "Video no longer available".
- **Rationale**: data minimisation of personal data (constitution III) with the context kept.

## R8. Changes of earlier features

- `007`: a log awaits review also when an exercise has an uploaded video (FR-009); the inbox and the
  home card count videos; the review lists the videos of each exercise; the client's coach feedback
  shows them; the client's recent activity gets "reviewed your video".
- `008`: `CoachProgress.videosReviewed` (reviews sent in the month) and the activity item `UPLOADED`
  ("{client} uploaded {n} videos", one per log).
- `006`: `LoggedExerciseInput.videos` and the summary listing the videos of each exercise.

## R9. Tests (constitution VII)

- **Decision**: authorization tests for every new endpoint (another client, another coach, a former
  client, an invalid or expired token); integration tests of the upload, attach, remove, review and
  retention; unit tests of the token and the duration rule; app tests of the upload queue (failure
  and retry keep the feedback) and the set preselection.
