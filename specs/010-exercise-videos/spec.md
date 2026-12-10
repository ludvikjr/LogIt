# Feature Specification: Exercise Videos

**Feature ID**: `010-exercise-videos`

**Created**: 2026-11-27

**Status**: Draft

**Input**: Uploading an exercise video according to use case UC08 (`docs/use-cases/UC08.md`) and the
video parts of UC05 and UC06 that `007` and `008` left for it: the client attaches videos to the
feedback of an exercise in an ongoing workout (gallery or camera), sees their upload status, removes
them or retries a failed upload; after the workout is saved the coach sees the videos among the
workouts awaiting review, plays a video and sends a review (one comment per video, marking it as
reviewed); the client sees the reviewed videos with the coach's comments. The coach's Progress tab
gets "Videos reviewed" and recent activity the video items. Figma: Exercise feedback sheet
147:10461, Coach – Video feedback 190:12239, the video parts of 195:12147, 261:13761, 195:12278,
202:12288, 148:10660, 148:10875. Builds on 001–009.

**Use cases**: UC08; UC05 (video parts of steps 2, 4, 5, 6, 9); UC06 (videos in 1a.2 and 1b.2);
UC04 (step 6, the video in the exercise feedback)

## Clarifications

### Session 2026-11-27

- Q: What is the limit for one video and per exercise? → A: At most 3 minutes per video, no limit on the number of videos; every video is reduced to a lower quality before it is stored, still clearly recognizable (at most 720p).
- Q: How long are videos kept? → A: A video is deleted 90 days after it was reviewed (a video never reviewed 90 days after the workout was saved); the comments stay.
- Q: How is a video linked to a set? → A: The client picks the set when adding the video ("Set 2 video"); the last filled set is preselected.

## Use Case Coverage *(mandatory)*

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC08 | Main success scenario 1–6 – a video in the exercise feedback | US1 | FR-001 – FR-008, FR-024 |
| UC08 | 3a – another video | US1 | FR-002 |
| UC08 | 5a – removing a video | US1 | FR-005 |
| UC08 | 4a – the upload fails | US1 | FR-006 |
| UC08 | 7 – the coach sees the video among the workouts awaiting review | US2 | FR-009, FR-010 |
| UC04 | 6 – feedback with a video | US1 | FR-001, FR-007 |
| UC05 | 2 – the number of videos in the overview | US2 | FR-010 |
| UC05 | 4 – the exercises awaiting feedback with the video | US2 | FR-011 |
| UC05 | 5–6 – the coach plays the video, writes and sends a comment; the video is reviewed | US2 | FR-012 – FR-014 |
| UC05 | 9 – the client views the comments on the videos | US3 | FR-015, FR-016 |
| UC06 | 1a.2 – reviewed videos in the coach's month | US4 | FR-017 |
| UC06 | 1b.2 – videos in the overview of activities | US4 | FR-018 |

### Out of Scope

- Comments on the video timeline with time stamps – deferred (`docs/use-cases/deferred.md`); one
  comment per video replaces them.
- The client's reply to the review – deferred (`docs/use-cases/deferred.md`).
- Video links in the export – exporting results (UC07, `011`).
- Editing or trimming a video in the app – not in UC08; the system picker or camera is used as is.

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP11 | Comment, video and actual RPE on an exercise | FR-001, FR-002, FR-003, FR-004, FR-005, FR-007, FR-008, FR-020, FR-021, FR-023, SC-001 |
| FP12 | Overview of workouts awaiting review; feedback | FR-009, FR-010, FR-011, FR-012, FR-013, FR-015, FR-016, SC-003 |
| FP13 | History, plan completion, exercise progress, recent activity | FR-017, FR-018 |
| NP01 | iOS and Android with the same features | SC-005 |
| NP09 | Videos only for the client and coach, time-limited links | FR-008, SC-004, implementation plan (`research.md`) |
| NP10 | Health data, explicit consent, no health data in logs | FR-024, SC-005 |
| NP11 | Retention periods | FR-019, FR-022 |
| NP12 | No loss of entered values on failure, retry | FR-006, FR-014, SC-002 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - The client adds videos to an exercise (Priority: P1)

During a workout the client opens the feedback of an exercise, adds a video from the gallery or
records one, sees it upload and saves the feedback; the workout keeps all logged values whatever
happens to the upload.

**Why this priority**: the main scenario of UC08; respondents send videos through other channels
today.

**Independent Test**: during a workout, add two videos to an exercise (one from the gallery, one
recorded), remove one, let an upload fail and retry it, save the feedback and the workout.

**Acceptance Scenarios**:

1. **Given** an expanded exercise, **When** the client opens its feedback, **Then** the sheet shows
   "Comment for {coach}", "Videos" with "Add video", "How hard was it?" and "Not working for you?"
   (UC08 1–2).
2. **Given** the feedback sheet, **When** the client taps "Add video" and picks or records a video,
   **Then** the video appears with its thumbnail, "{label}" and "{duration} · uploading" and then
   "{duration} · uploaded" (UC08 3–4).
3. **Given** an uploaded video, **When** the client adds another one, **Then** both are listed (3a).
4. **Given** a video in the sheet, **When** the client removes it before confirming, **Then** it
   disappears and is not saved (5a).
5. **Given** a lost connection during an upload, **When** the upload fails, **Then** the video shows
   the failure with "Retry", and the comment, the actual RPE and the logged values are kept (4a).
6. **Given** the confirmed feedback, **When** the client looks at the exercise, **Then** the
   feedback summary shows the comment, the number of videos and the actual RPE (UC08 6).
7. **Given** a workout with an unfinished upload, **When** the client finishes the workout, **Then**
   the workout is saved and the upload continues; a video that never uploads is not saved and the
   client is told so.

---

### User Story 2 - The coach reviews a video (Priority: P1)

After the client saves the workout, the coach sees the videos in the workouts to review, plays a
video next to the client's comment, writes a comment and sends the review; the video becomes
reviewed.

**Why this priority**: UC05 steps 5–6 left for UC08; without the review a video has no purpose.

**Independent Test**: as the coach of the client of US1, open "To review", the workout and a video;
send a review and check the video is reviewed.

**Acceptance Scenarios**:

1. **Given** a saved workout whose only feedback is a video, **When** the coach opens "To review",
   **Then** the workout is waiting with "{n} videos" (UC05 2, UC08 7).
2. **Given** the workout review, **When** the coach looks at an exercise awaiting feedback, **Then**
   each video shows "Set {n} video", its duration and when it was uploaded, with "Review video"
   (UC05 4).
3. **Given** "Review video", **When** the coach opens it, **Then** the video plays full width with
   its label ("Set 2 · 80 kg × 6"), the client's comment and a field for the review (UC05 5).
4. **Given** a written review, **When** the coach taps "Send review", **Then** the comment is
   delivered to the client and the video is marked as reviewed (UC05 6).
5. **Given** sending fails, **When** the coach is told, **Then** the text is kept and the coach can
   retry (`007` 6a).
6. **Given** all videos and comments of the workout answered, **When** the coach sends the overall
   feedback, **Then** the workout moves to the reviewed ones (`007`).

---

### User Story 3 - The client sees the reviews of their videos (Priority: P2)

The client opens the coach's feedback on a workout and sees each video with the coach's comment;
recent activity tells the client that a video was reviewed.

**Why this priority**: UC05 step 9; closes the loop of US2.

**Independent Test**: after US2, as the client open recent activity and the coach feedback of the
workout and play the reviewed video.

**Acceptance Scenarios**:

1. **Given** a reviewed video, **When** the client opens the coach feedback of the workout, **Then**
   the exercise shows the video with the coach's comment (UC05 9).
2. **Given** a reviewed video, **When** the client opens the home screen, **Then** recent activity
   shows "{coach} reviewed your video" (`006` FR-024).
3. **Given** a video not yet reviewed, **When** the client opens the summary of the workout, **Then**
   the video can be played and shows "Waiting for review".

---

### User Story 4 - Videos in the coach's overview (Priority: P3)

The coach's Progress tab shows how many videos were reviewed this month, and recent activity lists
uploaded videos.

**Why this priority**: UC06 1a.2 and 1b.2 parts left for UC08; informative only.

**Independent Test**: after US1 and US2, the coach's Progress tab and the activity overview.

**Acceptance Scenarios**:

1. **Given** 18 videos reviewed by the coach this month, **When** the coach opens Progress, **Then**
   the hero shows the tile "Videos reviewed" 18 (UC06 1a.2).
2. **Given** a saved workout with 2 videos, **When** the coach opens recent activity, **Then** it
   shows "{client} uploaded 2 videos" with the workout and the time; the item opens the review
   (UC06 1b.2).

### Edge Cases

- A video longer than 3 minutes: it is not added and the client is told "Videos can be at most 3
  minutes long." (FR-020).
- The workout is discarded (`006` 5b): its uploaded videos are deleted.
- The coach logs a workout for the client (`006` 1a): no videos can be added; the coach does not
  review their own logging.
- The coach's own training: videos can be added, but they await nobody's review.
- A client stops being an active client: the coach can no longer play their videos (`004` research
  R9).
- A video older than the retention period (FR-022): its row says "Video no longer available"; the
  label, the client's comment and the coach's comment stay.
- A video still uploading when the workout is saved: in the workout summary its row shows the
  dimmed thumbnail and "{duration} · uploading" and cannot be played until the upload finishes;
  only a deleted video says "Video no longer available".
- An exercise without filled sets: the set of a video can still be picked from the prescribed sets.
- Videos show people's bodies: they are personal data available only to the client and their coach,
  never public links, and never written to logs.
- A video recorded with location enabled (the phone camera stores GPS coordinates in the file): the
  location is removed before the upload (FR-024).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The exercise feedback of an ongoing workout MUST offer "Videos" with "Add video" for a
  video from the gallery or recorded with the camera (UC08 3).
- **FR-002**: An exercise MUST accept more than one video (3a) up to the limit of the edge cases.
- **FR-003**: Each video MUST show its thumbnail, label, duration and status ("uploading" with
  progress, "uploaded", failed with "Retry").
- **FR-004**: A video MUST upload as soon as it is added, during the workout; the coach MUST NOT see
  it before the workout is saved (`007`: no feedback before the client finishes).
- **FR-005**: The client MUST be able to remove a video before confirming the feedback; a removed
  video is not saved (5a).
- **FR-006**: A failed upload MUST keep the comment, the actual RPE and the logged values and offer a
  retry (4a, constitution IV).
- **FR-007**: The feedback summary of an exercise MUST show the comment, the number of videos and the
  actual RPE (UC08 6).
- **FR-008**: A video MUST be saved with the exercise and workout of the log and be available to the
  client and their coach only (UC08 postconditions, constitution III).
- **FR-009**: A saved workout MUST await review also when an exercise has a video (extends `007`
  FR-001).
- **FR-010**: The overview "To review" and the home card MUST show the number of videos of a waiting
  workout ("{n} videos").
- **FR-011**: The workout review MUST show each video of an exercise awaiting feedback with "Set {n}
  video", the duration, the upload time and "Review video".
- **FR-012**: "Review video" MUST play the video with the label of its set, the client's comment and
  a field for the coach's comment.
- **FR-013**: "Send review" MUST deliver the comment to the client and mark the video reviewed; a
  reviewed video shows the sent comment instead of the field (UC05 6).
- **FR-014**: When sending a review fails, the text MUST be kept with a retry (`007` 6a).
- **FR-015**: The client's coach feedback of a workout MUST show each video with the coach's comment
  (UC05 9); the summary of the workout MUST let the client play their videos.
- **FR-016**: The client's recent activity MUST show "{coach} reviewed your video".
- **FR-017**: The coach's Progress tab MUST show "Videos reviewed" – the videos reviewed by the coach
  in the current month (UC06 1a.2).
- **FR-018**: The coach's activity MUST include "{client} uploaded {n} video(s)" for saved workouts
  with videos (UC06 1b.2).
- **FR-019**: Discarding a workout MUST delete its uploaded videos. Videos of a workout that is
  never saved MUST be deleted after 24 hours.
- **FR-020**: A video MUST be at most 3 minutes long; a longer one is refused with "Videos can be at
  most 3 minutes long." The number of videos per exercise is not limited.
- **FR-021**: Every video MUST be reduced to a lower quality (at most 720p) before it is stored,
  keeping the movement clearly recognizable.
- **FR-022**: A video MUST be deleted 90 days after its review was sent, or 90 days after the workout
  was saved when it was never reviewed; the comments stay.
- **FR-023**: When adding a video the client MUST pick the set it shows ("Set {n} video"), with the
  last filled set preselected; the label of the coach's player adds the set's values ("Set 2 · 80
  kg × 6").
- **FR-024**: An uploaded video and its thumbnail MUST NOT contain the location where the video was
  recorded or other metadata about the recording (device, recording date); only what playback needs,
  such as the orientation, is kept. The Privacy Policy (`009`) does not cover location data.

### Key Entities

- **Exercise video**: belongs to a logged exercise of a workout log; the set it shows, the duration,
  the upload time and status; the coach's review (comment, sent time) or none.
- **Video review**: the coach's comment on one video; marks the video reviewed.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Exercise feedback sheet | 147:10461 | US1 | "Videos": the video row with the thumbnail and play icon, "Set 2 video", "0:24 · uploaded", remove; "Add video" |
| Upload in progress / failed | 395:15900 | US1 | "{duration} · uploading {n}%" with the progress bar; "Upload failed" with "Retry" and the dimmed thumbnail |
| Set of a new video | 395:16026 | US1 | sheet "Add video", "Which set is in the video?", "Set {n}" with "{kg} kg × {reps}", "· last filled" or "Not filled yet"; "Add video"; "The video uploads as soon as you add it." |
| Video no longer available | 395:16236 | US2, US3 | dimmed thumbnail, "Video no longer available", "Videos are kept for 90 days after the review." |
| Workout summary – videos | 425:16470 | US3 | "Videos": "Set 2 video" with "{exercise} · Waiting for review"; a video still uploading with the dimmed thumbnail and "{duration} · uploading", not playable |
| Workout detail – feedback summary | 269:13789 | US1 | "Your feedback" with the number of videos |
| Coach – Feedback inbox | 195:12147 | US2 | "{n} videos" on the waiting rows |
| Coach – Workout review | 261:13761 | US2 | "Set 3 video", "0:18 · uploaded today", "Review video", "Reply" |
| Coach – Video feedback | 190:12239 | US2 | exercise name; the player with "Set 2 · 80 kg × 6", the time line; the client's comment; the review field; "Send review"; "{client} gets your comment and the video is marked as reviewed." |
| Coach – Video reviewed | 395:16161 | US2 | chip "Reviewed" on the player; the coach's comment with "Sent · {day}, {time}" instead of the field and "Send review" |
| Client – Coach feedback | 195:12278 | US3 | "Set 2 video · 1 comment from {coach}", "Watch video" with the duration, the coach's comment |
| Client – Home recent activity | 128:9299 | US3 | "{coach} reviewed your video" |
| Coach – Progress | 202:12288 | US4 | tile "Videos reviewed" |
| Coach – Home / All activity | 148:10660, 148:10875 | US4 | "{client} uploaded {n} videos" with the video icon tile |

**Figma components used**: Video row, Add video button (dashed), Player, Comment bubble, Text area,
Button (Primary), Activity item, Stat tile.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A client adds a video to an exercise in at most 3 taps from the expanded exercise.
- **SC-002**: A failed upload never loses the logged values or the comment (100 % of checked
  failures), and a retry succeeds once the connection is back.
- **SC-003**: The coach sends a review of a video within 1 minute of opening the workout review.
- **SC-004**: No video is ever playable by a user other than the client and their active coach.
- **SC-005**: A test video carrying a GPS location yields an uploaded video and thumbnail without any
  location metadata on both platforms.

## Assumptions

- The device's gallery and camera are used through the system pickers; the app asks for access when
  the client first adds a video (UC08 preconditions).
- Uploads need a connection; the workout itself can still be finished and retried as in `006`.
- Video files are stored by the backend's file storage; streaming quality matches the uploaded file.
