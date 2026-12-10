# Feature Specification: Exercise results in a saved workout

**Feature ID**: `013-workout-detail`

**Created**: 2026-12-09

**Status**: Draft

**Input**: Workout detail in history. A finished workout log (the workout summary, opened after
finishing a workout, from the block detail and its past weeks, from recent activity and from past
blocks) shows for each exercise what was planned and what was done, for the client and their coach:
each set with its amount and weight (today only the top set and totals), the planned prescription
including the coach's note, planned weight (goal or cap) and planned RPE, the client's actual RPE and
the client's own comment on the exercise, and a change request the client sent with its status
(pending or answered), visible to the client right after saving the workout (today only after the
coach answers). The coach's feedback overview shows that a saved workout contains a change request
(today only the client comments and videos are counted). Read-only, no new use case.

**Use cases**: UC04, UC05, UC06

## Clarifications

### Session 2026-12-09

- Q: Should the full results of an exercise be shown by expanding its row in the summary, or in a
  separate sheet? → A: In a separate sheet "Exercise results", opened from the summary and from the
  coach's workout review. The summary keeps the overview of UC04 step 8 (constitution VI: simple
  basics, details on demand), and both sides get the same view.
- Q: How does the summary reach the progress of an exercise when tapping the row opens the results?
  → A: Through "Exercise progress" at the bottom of the sheet; the progress stays one tap further
  away. UC04 step 8 was changed: each exercise of the summary opens its results, and the progress is
  opened from them.
- Q: How does the summary row show that an exercise has the client's feedback? → A: With small icons
  before the top set: a message icon for a comment and the change request icon for a change request;
  the actual RPE alone gets no icon, it is part of the results.

## Use Case Coverage *(mandatory)*

UC04 step 8 and its postcondition make the saved log entry, "including the actual values, the
pre-workout form, the feedback and the swaps made", visible to the client and the coach. `006` shows
only the best set of each exercise and `007` shows the client's own feedback only inside the coach
feedback, after the coach replied. This feature makes the rest of the saved entry readable.

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC04 | Step 8 – the summary with the best set of each exercise; each exercise opens its results and from them its progress (changed by this feature) | US1 | FR-001 – FR-006 |
| UC04 | Postconditions – the log entry with the actual values, the feedback and the swaps is visible to the client and the coach | US1, US2, US3 | FR-001 – FR-010 |
| UC04 | 6a.2 – the change request awaits a response | US2 | FR-007, FR-008 |
| UC05 | Steps 1–2 – the feedback overview with the number of videos and comments | US4 | FR-011 |
| UC05 | Step 4 – the review with the achieved values of the exercises | US3 | FR-001, FR-009 |
| UC06 | 1c.4 – a completed workout opened from the block detail shows its summary | US1 | FR-001 |
| UC06 | 1d – the progress of an exercise opened from the summary | US1 | FR-006 |

### Out of Scope

- Editing a saved workout, a comment or a change request – not in UC04; the log entry is read-only.
- Exercise videos in the exercise results – the summary already lists the videos (`010`) and the
  coach reviews them in the workout review.
- The coach's reply in the exercise results – the client reads it in the coach feedback (`007`
  FR-023); the results show only whether the change request was answered.
- Change requests in the coach's home card and in recent activity – the feedback overview is where
  the coach finds workouts awaiting review (UC05 trigger).
- Exercise alternation in a superset – deferred (`docs/use-cases/deferred.md`).

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP07 | Logging actual values against the plan | FR-001, FR-002, FR-003, FR-004, FR-008, FR-009, SC-001 |
| FP08 | Exercise swap and change request | FR-005, FR-007, FR-011, SC-002, SC-003 |
| FP11 | Comment, video and actual RPE on an exercise | FR-005 |
| FP13 | History, plan completion, exercise progress, recent activity | FR-006 |
| NP02 | Access only to own data / own clients, checked on the server | FR-010, SC-004 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - The client sees every set of a saved workout (Priority: P1)

In the summary of a saved workout, the client taps an exercise and sees what the coach planned and
what they did in each set.

**Why this priority**: the client logs every set (UC04 step 5) but afterwards sees only the best one;
comparing the plan with the actual course is the core of the logging (UC04 goal).

**Independent Test**: as a client, finish a workout with several sets of different weights, open an
exercise in the summary and compare the sets with the values entered.

**Acceptance Scenarios**:

1. **Given** a saved workout in which the client logged Back squat 6 × 80 kg, 6 × 82.5 kg and
   5 × 82.5 kg against the plan "3 × 6 · RPE 7–8 · Goal 85 kg" with a coach note, **When** the
   client taps the exercise in the summary, **Then** the sheet "Exercise results" shows the plan
   "3 × 6", "RPE 7–8", "Goal 85 kg", the coach note, and the sets "Set 1 · 6 × 80 kg", "Set 2 ·
   6 × 82.5 kg" marked "Top set" and "Set 3 · 5 × 82.5 kg".
2. **Given** an exercise with four planned sets of which the client logged two, **When** the client
   opens it, **Then** sets 3 and 4 say "Not logged".
3. **Given** the sheet "Exercise results", **When** the client taps "Exercise progress", **Then** the
   progress of the exercise opens as from the summary today (UC06 1d).
4. **Given** a timed exercise (3 × 45 s), **When** the client opens it, **Then** each set shows its
   time ("45 s") and no weight.
5. **Given** the sheet "Exercise results", **When** the client closes it, **Then** the summary is
   shown again unchanged.

---

### User Story 2 - The client sees their own feedback and change request (Priority: P1)

The client sees the actual RPE, the comment and the change request they sent with the workout, and
whether the coach answered the request.

**Why this priority**: today a sent change request disappears until the coach answers, so the client
cannot check that the coach received it (UC04 6a.2).

**Independent Test**: as a client, save a workout with a comment, an actual RPE and a change request,
open the exercise in the summary and check the feedback and the request "Pending".

**Acceptance Scenarios**:

1. **Given** a workout saved with a comment "Knee felt fine", actual RPE 8 and a change request
   "Leg press instead" with a reason, **When** the client opens the summary, **Then** the exercise row
   marks the comment and the change request, and the sheet shows "RPE 8 · Hard", the comment and the
   request with "Pending".
2. **Given** the coach answered the request (`007` FR-031), **When** the client opens the exercise,
   **Then** the request shows "Answered".
3. **Given** an exercise without a comment, actual RPE or request, **When** the client opens it,
   **Then** the sheet has no feedback section.

---

### User Story 3 - The coach sees the same results (Priority: P2)

The coach opens an exercise of a client's saved workout from its summary or from the workout review
and sees the plan, every set and the client's feedback.

**Why this priority**: the coach evaluates the training from the actual values (UC05 step 4); today
the coach sees only the best set and the totals, the individual sets only in the export.

**Independent Test**: as a coach, open a client's workout from the client detail and from the
feedback overview, open an exercise and compare the sets with the client's log.

**Acceptance Scenarios**:

1. **Given** a client's saved workout, **When** the coach opens its summary and taps an exercise,
   **Then** the sheet shows the plan, the sets and the client's feedback as for the client.
2. **Given** the workout review, **When** the coach taps an exercise, among those awaiting feedback
   or the other ones, **Then** the same sheet opens; closing it returns to the review with any
   comment being written kept.

---

### User Story 4 - The coach sees change requests in the feedback overview (Priority: P3)

A workout waiting for review shows how many change requests it contains.

**Why this priority**: a change request alone puts the workout among those awaiting review (`007`
FR-001), but the overview row shows only comments and videos, so such a row explains nothing.

**Independent Test**: as a client, save a workout with a change request and no comment; as the coach,
open the feedback overview and check the row.

**Acceptance Scenarios**:

1. **Given** a workout awaiting review with one change request, **When** the coach opens the
   feedback overview, **Then** its row shows "1 change request".
2. **Given** a reviewed workout, **When** the coach opens the "Reviewed" tab, **Then** its row shows
   no count, as today.

### Edge Cases

- An exercise without any logged set shows all planned sets as "Not logged"; the summary still says
  "Skipped".
- More logged sets than planned (a superset with more rounds) are all shown, numbered in order.
- An exercise logged without a weight shows the reps alone; no set is marked "Top set".
- The top set is the one the summary uses (the highest weight, ties more reps); for timed, distance
  and calorie sets no set is marked.
- A swapped exercise says "Swapped from {original}" and its plan has no weight, because the weight
  goal is not carried over (UC04 5a.3).
- A workout logged by the coach shows the comment and actual RPE the coach entered on behalf of the
  client, under the same section.
- The sheet loads the saved workout itself: while loading it shows the loading indicator, and when
  loading fails the error with "Try again".
- A pending change request of a workout that was reviewed before change requests had to be
  answered stays "Pending".

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Tapping an exercise row in the workout summary (`006` FR-021) – for the client and for
  the coach – and an exercise in the coach's workout review (`007` FR-008, FR-009) MUST open the
  sheet "Exercise results" of that logged exercise.
- **FR-002**: The sheet MUST show the exercise label and name, and "Swapped from {original}" for a
  swapped exercise.
- **FR-003**: The sheet MUST show under "Plan" the plan of the exercise: "{sets} × {amount}" with the unit for
  non-rep units ("3 × 45 s"), the planned RPE ("RPE 7–8") and the planned weight ("Goal 85 kg" or
  "Cap 85 kg") when set, and the coach's note when present.
- **FR-004**: The sheet MUST show "Sets · {logged} of {planned}" and list the sets from 1 to the
  larger of the planned and logged number as "Set {n}" with "{amount} × {weight} kg" for reps with a
  weight ("6 × 82.5 kg"), the amount alone for reps without a weight ("8"), and the amount with the
  short unit for other units ("45 s"); a planned set that was not logged MUST say "Not logged". The
  top set, computed as in the summary (`006` FR-021), MUST be marked "Top set".
- **FR-005**: The sheet MUST show the section "Feedback" with the actual RPE as "RPE {n} · {band}"
  (`006` FR-025), the comment and the change request with the proposed exercise, the reason and
  "Pending" or "Answered"; parts without data are left out and without any data there is no section.
- **FR-006**: The sheet MUST offer "Exercise progress", which opens the progress of the exercise as
  the summary did before (`008` FR-008, FR-009).
- **FR-007**: The client MUST see a change request they sent from the moment the workout is saved,
  with "Pending" until the coach answers it and "Answered" after (`007` FR-031).
- **FR-008**: An exercise row of the summary MUST show a message icon when the exercise has a
  comment and the change request icon when it has a change request, before the top set; the actual
  RPE alone shows no icon.
- **FR-009**: The sheet MUST be read-only.
- **FR-010**: The results MUST be readable only by the client and the coach of an active
  collaboration (constitution III); comments and reasons MUST NOT appear in application logs (`007`
  FR-010).
- **FR-011**: A row of a workout awaiting review in the feedback overview MUST show "{n} change
  request" / "{n} change requests" when the workout contains change requests (`007` FR-002).

### Key Entities

- **Logged exercise** (`006`): the plan of the exercise at the time of logging, the logged sets, the
  actual RPE and the comment.
- **Change request** (`006`, `007`): the proposed exercise, the reason and the state Pending or
  Answered, linked to the logged exercise.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Workout summary – exercise feedback | 425:18001 | US1, US2 | exercise rows under "Exercises · top set" with the message icon (comment) and the send icon (change request) before the top set (FR-008); tapping a row opens "Exercise results" (FR-001) |
| Exercise results sheet | 425:17603 | US1, US2, US3 | sheet header "Exercise results"; card with the label, the name and "{workout} · {Ddd, Mon d}"; "Plan": "3 × 6", "Goal 85 kg", "RPE 7–8", the coach note; "Sets · {logged} of {planned}": "Set 1" … "6 × 80 kg", the chip "Top set"; "Feedback": "RPE 8 · Hard", the comment bubble, the change request card "{exercise} instead" with "Pending" or "Answered" and the reason; the row "Exercise progress" / "Top set over time and records" with a chevron (FR-002 – FR-006) |
| Exercise results sheet – coach, swapped exercise | 425:17870 | US1, US3 | card caption "Swapped from {original}", plan without weight, "Set 4" with "Not logged", feedback without a change request (FR-002 – FR-005, Edge Cases) |
| Coach – Feedback inbox – change request | 425:18201 | US4 | the chip "1 change request" with the send icon after the comment chip (FR-011) |
| Coach – Workout review | 261:13761 | US3 | exercise rows open the sheet (FR-001) |

**Figma components used**: the sheet of the exercise progress (278:13038: sheet header, exercise
card, section title with an icon tile, list card), the plan chips and the coach note of the workout
preview (261:12903), the comment bubble and the change request card of the coach feedback
(361:16411), the RPE chip of the workout review (261:13799), the row card with a chevron of the
summary (366:15180), the inbox chips (195:12147).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A client finds the weight of any set of a saved workout within two taps from its
  summary.
- **SC-002**: A client who sent a change request sees it with its state in 100 % of saved workouts
  that contain one.
- **SC-003**: Every workout in the feedback overview awaiting review because of a change request
  shows the request count in 100 % of cases.
- **SC-004**: Requests for the results by anyone other than the client and their active coach are
  denied in 100 % of checks.

## Assumptions

- The saved log entry already contains the plan, the sets, the comment and the actual RPE of each
  exercise (`006`); this feature adds the change request and the first name of the coach (for the
  avatar of the coach note) to it.
- Texts are in English like the rest of the app; localization is deferred.
- The progress of an exercise stays one tap away from the exercise results; UC04 step 8 and UC06 1d
  still hold, with the exercise results between the summary and the progress.
