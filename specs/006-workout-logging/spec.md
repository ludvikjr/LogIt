# Feature Specification: Logging Workout Progress

**Feature ID**: `006-workout-logging`

**Created**: 2026-11-26

**Status**: Draft

**Input**: Logging workout progress according to use case UC04 (full text in `docs/use-cases/UC04.md`). From the workout preview (UC03) the client starts a not yet completed workout of the current week; the pre-workout check-in asks for hours of sleep and optionally pain and other factors (stress, travel, illness, alcohol, nutrition), which are health data. The workout detail shows a running timer and the exercises: superset exercises collapsed with name, sets, prescribed values and filled-in set count, other exercises expanded with the coach's note and set rows; any exercise collapses and expands (4a). The client logs the achieved reps or time and the weight in any set in any order; completed exercises are marked; logging a set takes at most two taps (constitution IV). Exercise feedback: a comment for the coach and a difficulty rating 1–10 (the video is UC08); an exercise with feedback is marked. Exercise swap (5a): search and filter the library, sets, reps and RPE carried over but not weight targets, marked as swapped and visible to the coach. Discarding a workout started by mistake (5b) with a confirmation saves nothing. Change request (6a): the client proposes another exercise with a reason, the request is sent to the coach and awaits a response; the plan does not change. Finishing saves the log entry, marks the workout completed in the current week and shows the summary (duration, total volume, completed sets and exercises, weekly completion, check-in answers, best set per exercise); if saving fails (8a) the values are kept and the client retries. The coach can log a workout on behalf of the client from the client detail (1a) with a date and a warning, marked as logged by the coach. The log entry is available to the coach. Completion states left for UC04 by 005 (completed workouts on the home screen, week calendar, block detail and past weeks, opening a completed workout's summary) are filled in here. Plan and actual are separate data (constitution II); a log keeps a copy of the prescription it was logged against (004 research R6). Exercise alternation is deferred. Video upload (UC08), coach feedback and the coach's response to change requests (UC05), and exercise progress (UC06) are other use cases. Builds on 001–005.

**Use cases**: UC04

## Clarifications

### Session 2026-11-26

- Q: How does the client fill in a set, and what happens to sets left empty? → A: Set fields start empty with the prescribed values as hints, and the client types what they did. Once the first set of an exercise is filled in, a button fills all remaining empty sets of the exercise with the values of the first set. Sets left empty are skipped: they are not saved and do not count.
- Q: What is saved for the weight of a set when the client enters none? → A: No weight.
- Q: What happens to a workout in progress when the app is closed? → A: It stays on the phone and continues with all values and the original start time until it is finished or discarded. The client can also enter the workout time by hand, e.g. when they forgot to finish the workout or log it afterwards.
- Q: Which date can a log entry have? → A: Today by default, or any day of the current week of the block that is not in the future.
- Q: When is a change request sent? → A: Immediately after "Send request", together with the workout it was made in, so that the coach knows where to change it; it stays sent when the workout is discarded. *Changed by `007` (FR-034, FR-035): a change request is sent with the saved workout, and a discarded workout sends none.*
- Q: What can the coach do when logging a workout for the client? → A: The same as the client (check-in, sets, swap, feedback), and the log entry is marked as filled in by the coach.
- Q: Which set is the "top set" in the summary? → A: The set with the highest weight (ties: more reps); "0 kg" without weight, "Done" for timed and distance sets. Tapping an exercise opens its results with every set, the plan
  and the feedback (changed by `013` FR-001).
- Q: Can the client skip the pre-workout check-in? → A: Yes. Every check-in answer is optional and "Start workout" is always possible; the summary shows only the answers given.
- Q: What happens in the request sheet after the client chooses the proposed exercise? → A: The search and its results close and the chosen exercise is shown under "Suggest instead", so that the reason follows right below it; the client can choose another exercise.
- Q: What does tapping the coach's own "(you)" item in the client list do? → A: It opens the coach's own client detail like any other client, so the item no longer needs the "Plan" action; switching to client mode stays in the profile. This replaces `003` FR-004 and `004` FR-042 for the item.
- Q: How is the rating in the exercise feedback named and described? → A: "Actual RPE" 1–10 (to distinguish it from the prescribed RPE), described in four bands: 1–3 Easy, 4–6 Moderate, 7–8 Hard, 9–10 Very hard.

## Use Case Coverage *(mandatory)*

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC04 | Trigger – "Start workout" in the workout preview | US1 | FR-001, FR-002 |
| UC04 | Preconditions – current block, workout not yet completed this week, past weeks closed | US1 | FR-002, FR-003 |
| UC04 | Main success scenario, steps 1–3 – pre-workout check-in with date, sleep, pain and other factors | US1 | FR-004 – FR-007 |
| UC04 | Main success scenario, step 4 – timer and exercise list, supersets collapsed | US1 | FR-008 – FR-011 |
| UC04 | Main success scenario, step 5 – logging sets in any order, completed exercises marked | US1 | FR-012 – FR-016a |
| UC04 | Main success scenario, step 6 – feedback: comment and actual RPE | US3 | FR-025 – FR-027 |
| UC04 | Main success scenario, steps 7–9 – finishing, saving, summary, available to the coach | US1, US2 | FR-017 – FR-024 |
| UC04 | 1a – workout logged by the coach | US7 | FR-037 – FR-040 |
| UC04 | 4a – expanding and collapsing an exercise | US1 | FR-010 |
| UC04 | 5a – exercise swap | US4 | FR-028 – FR-031 |
| UC04 | 5b – discarding a workout started by mistake | US5 | FR-032 |
| UC04 | 6a – change request for an exercise in the plan | US6 | FR-033 – FR-036 |
| UC04 | 5c – entering the workout time by hand (Clarifications) | US1 | FR-016a |
| UC04 | 8a – the log entry could not be saved | US1 | FR-019, FR-020 |
| UC04 | Postconditions – saved as completed with values, check-in, feedback and swaps; visible to client and coach; nothing saved when discarded | US1, US2, US5 | FR-018, FR-021 – FR-024, FR-032 |
| UC03 | Completion left by `005`: home, week calendar, block detail, past weeks, completed workout opens its summary | US2 | FR-021 – FR-024 |

### Out of Scope

- Exercise alternation within a superset – deferred (`docs/use-cases/deferred.md`).
- Videos in the exercise feedback ("Videos", "Add video", Figma 147:10461) – UC08.
- The coach's response to change requests, the coach's feedback on a workout and the review of logged workouts (Figma 261:13761, the review card and recent activity on the coach home) – UC05.
- The progress icon of an exercise and the exercise progress sheet opened from the workout or the summary – UC06.
- "Past blocks" in the Workouts tab and the client detail – UC06.
- Editing or deleting a saved log entry – not in UC04.
- Logging a workout of a past week or of a finished block (constitution II; UC04 preconditions).

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP07 | Logging actual values against the plan | FR-001, FR-002, FR-003, FR-008, FR-009, FR-010, FR-011, FR-012, FR-014, FR-015, FR-016, FR-016a, FR-018, FR-021, FR-022, FR-023, FR-024, FR-032, SC-004 |
| FP08 | Exercise swap and change request | FR-028, FR-029, FR-030, FR-031, FR-033, FR-034, FR-035 |
| FP09 | Pre-workout check-in visible to the coach | FR-004, FR-005 |
| FP10 | Coach logs a workout on behalf of the client | FR-007, FR-037, FR-038, FR-039 |
| FP11 | Comment, video and actual RPE on an exercise | FR-025, FR-026, FR-027 |
| FP15 | Coach's own training | FR-040a |
| NP02 | Access only to own data / own clients, checked on the server | FR-040, SC-005 |
| NP10 | Health data, explicit consent, no health data in logs | FR-006 |
| NP12 | No loss of entered values on failure, retry | FR-017, FR-017a, FR-019, FR-020, SC-003 |
| NP13 | At most two taps per set | FR-013, SC-001 |
| NP14 | Automated tests of domain rules and authorization | SC-003, SC-004, SC-005 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Log a workout (Priority: P1)

The client opens the upcoming workout and chooses "Start workout". The pre-workout check-in asks for the date (today) and, optionally, the hours of sleep, pain or soreness and anything else affecting today; the client can also start the workout without answering. After "Start workout" the workout detail shows the running workout time and the exercises: superset exercises collapsed with their prescription and the number of filled-in sets, other exercises expanded with the prescription, the coach's note and one row per set. The client fills in sets in any order by typing the reps (or time) and the weight; once the first set of an exercise is filled in, one button fills the remaining sets with the same values. Sets left empty are skipped. An exercise with all sets filled in is marked as completed. If the client forgets to finish the workout or logs it afterwards, they enter the workout time by hand. When done, the client chooses "Finish workout"; the workout is saved and the summary shows the duration, total volume, completed sets and exercises, the week's completion, the check-in answers and the best set of each exercise.

**Why this priority**: The main success scenario of UC04 and the core of the application: without it the plan has no results, and nothing for the coach to review.

**Independent Test**: As a client with a current block, start a workout with a superset and a timed exercise, fill in sets in mixed order (one by the set number, one by typing), finish it and check the summary, the completion on the home screen and that the coach's client detail shows the workout as completed.

**Acceptance Scenarios**:

1. **Given** the preview of a not yet completed workout of the current week, **When** the client chooses "Start workout", **Then** the check-in shows "Before you start", the workout name, the date (today), "Sleep last night" in hours 0–24 and the optional "Pain or soreness" and "Anything else affecting today?".
2. **Given** the check-in, **When** nothing is filled in, **Then** "Start workout" is still possible and the summary later shows no "Before the workout"; **When** the client enters 7.5 h and chooses "Start workout", **Then** the workout detail opens with the workout time running from 0:00 and "Started at {time}".
3. **Given** a workout with a superset of three exercises and three single exercises, **When** the workout detail opens, **Then** the superset exercises are collapsed showing "N sets · prescription" and "0/N", and the single exercises are expanded with the prescription, the coach's note and N set rows.
4. **Given** an expanded exercise with 3 × 1–3 reps, Cap 180 kg, **When** it is shown, **Then** its set fields are empty with the hints "1–3" and "180", and "Fill remaining sets" is not available.
5. **Given** the exercise, **When** the client enters 3 reps and 170 kg in set 1, **Then** the set is filled, the counter shows "1/3" and "Fill remaining sets" becomes available; **When** they choose it, **Then** sets 2 and 3 get 3 reps and 170 kg and the counter shows "3/3".
5a. **Given** an exercise with sets 1 and 2 filled and set 3 empty, **When** the workout is finished, **Then** set 3 is skipped: it is not saved and the summary counts 2 of its 3 sets.
5b. **Given** a set filled without a weight, **When** it is saved, **Then** it has no weight.
6. **Given** an exercise with every set filled, **When** the list is shown, **Then** the exercise is marked as completed with "N/N", also when collapsed.
7. **Given** a timed exercise 3 × 45 s, **When** the client logs a set, **Then** the set holds the time in seconds and an optional weight.
7a. **Given** a workout in progress, **When** the client taps the workout time and enters 52 minutes, **Then** the workout time shows 52:00 and stops running, and the summary and the log entry use 52 minutes.
8. **Given** at least one filled set, **When** the client chooses "Finish workout", **Then** the log entry is saved and the summary "Workout complete" shows the workout name and date, the duration, total volume, "N of M" sets completed, "N of M" exercises, "This week" with the week's completion, the check-in answers and the best set of each exercise.
9. **Given** no connection, **When** the client finishes the workout, **Then** the app reports that the workout cannot be saved, keeps every value and offers a retry; after the connection returns, the retry saves it (8a).
10. **Given** a workout in progress, **When** the app is closed and opened again, **Then** the workout continues with all values entered so far and the original start time.

---

### User Story 2 - Completed workouts everywhere (Priority: P2)

A completed workout counts for its week: the home screen shows the week's completion, the ring, checked days in the week calendar and "Up next" with the next not completed workout; the block detail shows the completed workout with "Completed today" or "Completed N days ago", the past weeks list their completed workouts with the date, and opening a completed workout shows its summary. The home screen lists the client's recently logged workouts. The coach sees the same completion in the client detail ("This week"), the client list and "Needs attention".

**Why this priority**: Completion closes the loop of UC03 and is how the client and the coach see progress, but it depends on US1.

**Independent Test**: After logging two of four workouts, check the home card ("2 of 4 workouts", 50 %, two checked days), "Up next", the block detail, the client detail and the coach home's "workouts left".

**Acceptance Scenarios**:

1. **Given** a block with 4 workouts and 2 completed this week, **When** the client opens the home screen, **Then** it shows "2 of 4 workouts", 50 %, the days with a completed workout checked and "Up next" with the first workout not completed this week.
2. **Given** all workouts of the week completed, **When** the client opens the home screen, **Then** "Up next" says that all workouts of the week are done.
3. **Given** a completed workout, **When** the client opens the block detail, **Then** its row shows "Completed today" (or "Completed yesterday", "Completed N days ago") with a check and opens the workout summary.
4. **Given** a past week, **When** the client expands it, **Then** each workout shows the date it was completed with a check, or "Not completed".
5. **Given** logged workouts, **When** the client opens the home screen, **Then** "Recent activity" lists the latest logged workouts with "You logged a workout", the date and chips with the workout name, duration and number of exercises; a workout logged by the coach says "{coach} logged a workout for you".
6. **Given** a client's completed workout, **When** the coach opens the client detail, **Then** "This week" shows the week's dates and "N of M", each workout with "Completed {date}" or "Not done yet", and opening a completed workout shows its summary.
7. **Given** completed workouts, **When** the coach opens the client list and the home screen, **Then** the number of workouts left counts only workouts not completed.

---

### User Story 3 - Give feedback on an exercise (Priority: P3)

During the workout the client opens "Add feedback" on an exercise and writes a comment for the coach and rates how hard it actually was as "Actual RPE" 1–10 (next to the prescribed RPE). The exercise is marked as having feedback; when collapsed it shows only "Your feedback", which opens the content.

**Why this priority**: Step 6 of UC04 and input for UC05, but a workout can be logged without it.

**Independent Test**: Add a comment and actual RPE 8 to one exercise, collapse it, open "Your feedback", change the rating, finish the workout and check that the feedback was saved with the log.

**Acceptance Scenarios**:

1. **Given** an expanded exercise, **When** the client chooses "Add feedback", **Then** a sheet "Feedback" shows the exercise, "Comment for {coach}", "How hard was it?" with "Actual RPE" 1–10 and "Not working for you? Request change".
2. **Given** the sheet, **When** the client writes a comment and selects 8, **Then** the actual RPE shows "RPE 8 · Hard" and the exercise is marked as having feedback.
3. **Given** an exercise with feedback, **When** it is collapsed, **Then** it shows "Your feedback", which opens the feedback sheet.
4. **Given** an expanded exercise with feedback, **When** it is shown, **Then** it shows the summary of the feedback (e.g., "Comment · RPE 8") instead of "Add feedback".
5. **Given** a workout with feedback, **When** it is finished, **Then** the comment and the actual RPE are saved with the exercise in the log entry.

---

### User Story 4 - Swap an exercise (Priority: P4)

On an expanded exercise the client chooses to swap it (e.g., because of pain or missing equipment), searches or filters the exercise library and picks an alternative. The new exercise takes the place of the original in today's workout with the same sets, reps and RPE but without the weight target, and is marked as swapped; the coach sees the swap.

**Why this priority**: Alternative flow 5a, needed in practice in the gym, but a workout can be logged without it.

**Independent Test**: Swap Barbell back squat for Front squat in a superset, check the carried values and the "Swapped from" note, finish the workout and check that the log entry contains the swap and the plan is unchanged.

**Acceptance Scenarios**:

1. **Given** an expanded exercise, **When** the client chooses swap, **Then** the sheet "Swap exercise" shows "Replacing" with the exercise and its prescription, the search, the filter and the note "Sets, reps and RPE carry over to the new exercise. Weight targets don't, because your coach set them for the original one. Your coach will see the swap."
2. **Given** the swap sheet, **When** the client searches "front" with the filter Compound + Quads and picks Front squat, **Then** Front squat replaces the exercise in today's workout with the same sets, amount and RPE, no weight target, the same label (e.g., 1a) and "Swapped from Barbell back squat".
3. **Given** a swapped exercise with already filled sets, **When** it is swapped, **Then** the filled sets are cleared.
4. **Given** a finished workout with a swap, **When** the coach opens its summary, **Then** the exercise is shown as swapped from the original; the block's plan is unchanged.

---

### User Story 5 - Discard a workout started by mistake (Priority: P5)

The client started a workout by mistake and chooses "Discard workout". After confirming, nothing from the workout is saved and it does not count as completed.

**Why this priority**: Alternative flow 5b; it prevents false completion, but is a rare case.

**Independent Test**: Start a workout, fill a set, discard it, cancel once and confirm once; check that the workout is not completed and nothing was saved.

**Acceptance Scenarios**:

1. **Given** a workout in progress, **When** the client chooses "Discard workout", **Then** the dialog "Discard workout?" says "Started by mistake? Nothing from this workout will be saved and it won't count as done." with "Discard workout" and "Keep training".
2. **Given** the dialog, **When** the client chooses "Keep training", **Then** the workout continues unchanged; **When** they choose "Discard workout", **Then** the workout ends, nothing is saved and the workout remains not completed.
3. **Given** a workout in progress, **When** the client leaves it with back, **Then** the same dialog is shown.

---

### User Story 6 - Request a change of an exercise in the plan (Priority: P6)

In the feedback of an exercise the client chooses "Request change", picks the exercise they would prefer and writes why. The request is sent to the coach together with the workout it was made in, and shown as waiting for a reply; today's workout and the plan stay the same.

**Why this priority**: Alternative flow 6a; it gives the coach input for the next plan, but the coach's response is UC05.

**Independent Test**: Request Front squat instead of Barbell back squat with a reason, check the "Pending" state in the feedback sheet, and check that the plan and today's workout did not change.

**Acceptance Scenarios**:

1. **Given** the feedback sheet, **When** the client chooses "Request change", **Then** the sheet "Request change" shows "In your plan" with the exercise, "Suggest instead" with the library search, "Why?" and the note "This only sends a request to {coach}. Today's workout and your plan stay the same."
2. **Given** a selected exercise and a reason, **When** the client chooses "Send request", **Then** the request is sent and the feedback sheet shows "Change request" / "{exercise} instead" / "Sent to {coach} · waiting for reply" with "Pending".
3. **Given** a request without a selected exercise or without a reason, **When** the client tries to send it, **Then** it cannot be sent.
4. **Given** a sent request, **When** the client discards the workout, **Then** the request stays sent.
5. **Given** no connection, **When** the client sends the request, **Then** the app reports that the request cannot be sent and keeps the entered values for a retry.

---

### User Story 7 - The coach logs a workout for a client (Priority: P7)

In the client detail the coach sees "This week" with the workouts of the current week and chooses "Log" on a not completed workout (e.g., after a personal session). The workout opens in the mode of logging on behalf of the client with the warning that the client will see who logged it; the coach sets the date and logs the workout like the client, including the check-in and the feedback, and saves it. The log entry is marked as filled in by the coach.

**Why this priority**: Alternative flow 1a; useful for personal sessions, but the main flow is logging by the client.

**Independent Test**: As a coach, log a workout for a client with yesterday's date, save it, and check as the client that the workout is completed and marked as logged by the coach.

**Acceptance Scenarios**:

1. **Given** the client detail of a client with a current block, **When** the coach opens it, **Then** "This week" shows the week's dates, "N of M" and each workout with "Completed {date}" or "Not done yet" and "Log" for a not completed workout, with the note "Tap a workout to log it for {client}, e.g. when you trained together."
2. **Given** "Log", **When** the coach chooses it, **Then** the check-in and the workout open with "Logging for {client}", "Week N · {client} will see this was logged by {coach}.", the date and the exercises displayed as for the client, including collapsed superset exercises.
3. **Given** the coach logging, **When** they fill sets and choose "Save workout for {client}", **Then** the log entry is saved with the chosen date, marked as logged by the coach, and the client detail shows the workout as completed.
4. **Given** a workout logged by the coach, **When** the client opens it or the home screen, **Then** it is completed and marked "Logged by {coach}".
5. **Given** a workout already completed this week, **When** the coach opens the client detail, **Then** it has no "Log" action.

---

### Edge Cases

- The client starts a workout that was completed this week in the meantime (e.g., logged by the coach). The start is refused and the preview shows it as completed. If it was completed while the client's workout was in progress, saving is refused and only discarding is offered (FR-017a).
- The client opens the app with a workout in progress after its week has closed. Only discarding is offered (FR-017a).
- A workout is finished with some sets empty. Only filled sets are saved; the summary shows "N of M" sets.
- "Finish workout" with no filled set. It is not possible; the client can discard the workout instead.
- A whole exercise is left empty. It is skipped: it is saved as not performed and counts as not completed in the summary.
- The current week ends while a workout is in progress (after midnight on the last day of the week). The workout is saved into the week of its date if it is saved on the first day of the next week (FR-003).
- The coach changes the plan during a workout. The workout in progress keeps the prescription it was started with; the log entry stores that prescription (constitution II).
- A set is filled by mistake. The client clears its values; an empty set is skipped.
- The first set of an exercise is cleared after "Fill remaining sets" was used. The other sets keep their values.
- Two devices: the client starts the same workout on another phone. The second save of the same workout in the same week is refused with a message; the first one counts.
- The check-in pain or other text is long. Each text is limited to 500 characters.
- A superset with an exercise swapped. The swapped exercise keeps its place and label in the superset.
- Logging is attempted for another user's workout. The system refuses it.
- The coach of the client logs a workout of a client who is no longer active, or another coach's client. The system refuses it.

## Requirements *(mandatory)*

### Functional Requirements

**Starting a workout**

- **FR-001**: The workout preview of a not yet completed workout of the current block's current week MUST offer "Start workout"; the preview of a completed workout, of a past week or of the next block MUST NOT.
- **FR-002**: A workout MUST be logged at most once per week of its block; a second log of the same workout in the same week MUST be refused.
- **FR-003**: A log entry's date MUST be a day of the current week of the block that is not in the future; past weeks and finished blocks MUST NOT accept log entries. A workout of the previous week can still be saved on the first day of the next week (a workout finished after midnight), including on the day after the block's last day.
- **FR-004**: The pre-workout check-in MUST show the workout name, the date (defaulting to today, changeable within FR-003), "Sleep last night" in hours (0–24, step 0.5, optional), "Pain or soreness" (optional, at most 500 characters) and "Anything else affecting today?" (optional, at most 500 characters, e.g., stress, travel, illness, alcohol or nutrition).
- **FR-005**: "Start workout" in the check-in MUST be possible with any answers, including none (the check-in can be skipped); it starts the workout time.
- **FR-006**: The check-in answers are health data: they MUST be visible only to the client and their coach and MUST NOT appear in application logs (constitution III).
- **FR-007**: A workout logged by the coach MUST have the same check-in, filled in by the coach (Clarifications).

**The workout in progress**

- **FR-008**: The workout detail MUST show the workout name, the running workout time with "Started at {time}", "Started by mistake? Discard workout", the exercises in workout order and "Finish workout". While the keyboard is open, "Finish workout" is hidden, so that a tap meant for a set field cannot finish the workout.
- **FR-009**: Exercises of a superset MUST be grouped under "Superset · N rounds" and collapsed when the workout starts; other exercises MUST be expanded.
- **FR-010**: Every exercise MUST be collapsible and expandable at any time (4a). A collapsed exercise MUST show its label, name, "N sets · prescription", the number of filled sets ("2/4") and, if it has feedback, "Your feedback". An expanded exercise MUST show the prescription (amount, weight goal or cap, RPE), the coach's note, one row per set, the swap action and the feedback action.
- **FR-011**: The workout MUST log against the prescription of the plan at the moment the workout was started; plan changes made during the workout do not change it.
- **FR-012**: Each set row MUST have the set number, the achieved amount in the exercise's unit (reps, seconds, minutes, meters, kilometers or calories) and the weight in kg (optional, e.g., bodyweight). The fields MUST start empty with the prescribed amount and weight shown as hints; a set is filled when its amount is entered. A set without a weight is saved without a weight.
- **FR-013**: Once the first set of an exercise is filled, the exercise MUST offer "Fill remaining sets", which fills every empty set of the exercise with the amount and weight of the first set in one tap (constitution IV). Filled sets stay unchanged.
- **FR-014**: Sets MUST be fillable and clearable in any order and at any time during the workout; a set left empty when the workout is finished is skipped: it is not saved and does not count.
- **FR-015**: An exercise with every set filled MUST be marked as completed ("N/N" with a check), also when collapsed; an exercise in progress MUST show the number of filled sets.
- **FR-016**: Values MUST be within: amount greater than 0 and at most 99 999.99 (whole numbers for reps, seconds and calories), weight 0–999.9 kg.
- **FR-016a**: Tapping the workout time MUST allow entering it by hand in hours and minutes (1 minute – 12 hours), e.g. when the client forgot to finish the workout or logs it afterwards; the time then stops running and the entered value is saved as the duration.
- **FR-017**: A workout in progress MUST be kept on the device, including after the app is closed, with all values and the original start time until it is finished and saved or discarded. Opening the app with a workout in progress MUST open it directly. Logging out deletes it (it contains health data).
- **FR-017a**: If a workout in progress can no longer be saved (its week has closed, FR-003, or the workout was logged in the meantime, FR-002), the app MUST say so ("This workout can no longer be saved. Its week has ended." / "This workout has already been logged this week.") and offer only discarding it.

**Finishing and the summary**

- **FR-018**: "Finish workout" MUST be possible with at least one filled set; it MUST save the log entry with the date, start and finish time, the check-in, the prescription the workout was logged against, the filled sets, the feedback and the swaps, and mark the workout as completed in the week of its date.
- **FR-019**: If saving fails, the app MUST report "Can't save the workout. Check your connection and try again.", keep all values and offer a retry (8a; constitution IV).
- **FR-020**: Saving MUST be idempotent: a retry after a save whose answer was lost MUST NOT create a second log entry.
- **FR-021**: The summary MUST show "Workout complete", the workout name and date, the duration (finish minus start, or the time entered by hand, FR-016a), the total volume (sum of reps × weight over filled sets with reps and weight), "N of M" sets completed, "N of M" exercises completed, "This week" with the week and its completion, the check-in answers given ("Before the workout", hidden when none was given) and, under "Exercises · top set", each exercise with its label and the best set: the set with the highest weight (ties: more reps), "0 kg" for sets without weight, "Done" for timed and distance sets.

**Completion**

- **FR-022**: Completion in the client's views (`005`) MUST come from the log entries: the home card's count, percentage and checked days, "Up next" (the first workout not completed this week; with all done, "All workouts done this week"), the block detail rows ("Completed today", "Completed yesterday", "Completed N days ago" with a check), the past weeks' rows (the weekday and date with a check, or "Not completed") and the week counts.
- **FR-023**: Opening a completed workout (from the block detail or the past weeks) MUST show its summary; a workout logged by the coach MUST be marked "Logged by {coach}".
- **FR-024**: The home screen MUST show "Recent activity" with the client's latest logged workouts (at most 5): "You logged a workout" or "{coach} logged a workout for you", the date, and chips with the workout name, duration and number of exercises; opening one shows its summary. Coach comments and video reviews in "Recent activity" belong to UC05 and UC08.

**Feedback**

- **FR-025**: "Add feedback" MUST open the feedback sheet with the exercise, "Comment for {coach}" (at most 1 000 characters) and "How hard was it?" with "Actual RPE" 1–10 shown with its band ("RPE 8 · Hard"; 1–3 Easy, 4–6 Moderate, 7–8 Hard, 9–10 Very hard).
- **FR-026**: An exercise with a comment or an actual RPE MUST be marked as having feedback; the expanded exercise MUST show a summary of it, the collapsed one "Your feedback" that opens the sheet.
- **FR-027**: Feedback MUST be saved with the exercise in the log entry and be visible to the coach.

**Swap**

- **FR-028**: An expanded exercise MUST offer swap; the swap sheet MUST show "Replacing" with the exercise, the library search and filter of `004` and the note about carried values.
- **FR-029**: The chosen exercise MUST replace the original in today's workout only, with the same sets, amount, unit, RPE and coach's note, no weight target, the same position and superset, and "Swapped from {original}"; filled sets of the original MUST be cleared. Choosing the original exercise again restores it with its weight target.
- **FR-030**: A swapped exercise MUST be stored in the log entry with the original exercise, so that the coach sees the swap (constitution II).
- **FR-031**: A swap MUST NOT change the plan.

**Discard**

- **FR-032**: "Discard workout" and leaving the workout MUST ask "Discard workout?"; confirming MUST end the workout without saving anything (except change requests already sent, FR-035), and the workout remains not completed. *The exception for sent change requests is removed by `007` FR-035.*

**Change requests**

- **FR-033**: The feedback sheet MUST offer "Request change" for an exercise of the plan (not for a swapped one); the request sheet MUST show the exercise "In your plan", "Suggest instead" with the library search, "Why?" (required, at most 500 characters) and "Send request", enabled with an exercise and a reason. Once an exercise is chosen, the search and its results MUST close and the chosen exercise MUST be shown under "Suggest instead" with the option to choose another one.
- **FR-034**: Sending MUST immediately store the request for the coach with the workout and block it was made in, the planned exercise, the proposed exercise, the reason and the state "Pending"; the feedback sheet MUST then show "Change request" / "{exercise} instead" / "Sent to {coach} · waiting for reply" / "Pending". *Replaced by `007` FR-034 and FR-035.*
- **FR-035**: A sent request MUST stay sent when the workout is discarded; it MUST NOT change the plan or today's workout. *Replaced by `007` FR-035.*
- **FR-036**: If sending fails, the app MUST report "Can't send the request. Check your connection and try again." and keep the values. *Removed by `007` FR-034; a failed save keeps the requests (FR-019).*

**Logging by the coach**

- **FR-037**: The client detail (`004`) MUST show "This week" for a client with a current block: the week's dates, "N of M", each workout with "Completed {date}" or "Not done yet", "Log" for a not completed workout and, while a workout is not completed, the note "Tap a workout to log it for {client}, e.g. when you trained together." ("Tap a workout to log it." in the coach's own training); opening a completed workout shows its summary.
- **FR-038**: "Log" MUST open the workout in the mode of logging on behalf of the client: "Logging for {client}", "Week N · {client} will see this was logged by {coach}.", the date (FR-003), the check-in (FR-004), the workout time, the exercises as in FR-008 – FR-016a with the swap and the feedback, and "Save workout for {client}". Change requests are not offered, because the coach changes the plan directly (`004`). In the coach's own training, "Log" opens the workout as the coach's own workout, as in US1.
- **FR-039**: A log entry saved by the coach MUST be marked as filled in by the coach and shown as such to the client and the coach (summary, recent activity, client detail; FR-023, FR-024).
- **FR-040**: Only the client and the coach of an active client (and a coach with own training for themselves) MUST be able to log a workout of the client; every other request MUST be refused.
- **FR-040a**: Tapping the coach's own "(you)" item in the client list MUST open the coach's own client detail like any other client; switching to client mode stays in the profile. The item no longer has the "Plan" action (Clarifications; replaces `003` FR-004 and `004` FR-042 for the item).

### Key Entities

- **Workout log (log entry)**: one performed workout of a block in a week: client, workout, week, date, start and finish time, duration (measured or entered by hand), who logged it (client or coach), the check-in, the logged exercises. Separate from the plan; never changed by plan edits.
- **Check-in**: hours of sleep, pain or soreness, other factors, each optional; health data.
- **Logged exercise**: an exercise performed in a log entry with the copy of its prescription, the exercise performed (the swapped one) and the original planned exercise, its position and superset, the feedback (comment, actual RPE).
- **Logged set**: number, achieved amount in the unit, weight.
- **Change request**: client, the workout and block it was made in, planned exercise, proposed exercise, reason, state (Pending; the response is UC05), creation time.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Pre-workout check-in | 146:10494 | US1 | "Before you start", "{workout}", "A quick check-in for {name} before the workout starts."; "Date"; "Sleep last night" "Hours, 0–24" with "h"; "Pain or soreness" with hint "Optional · say where it hurts and what bothers you most."; "Anything else affecting today?" with hint "Optional · e.g. stress, travel, illness, alcohol or nutrition."; "Start workout". |
| Workout detail | 259:12993 | US1, US3, US4 | Hero "Workout time" "mm:ss", "Started at {time}", "Started by mistake? Discard workout"; "Exercises"; superset cards with collapsed rows "N sets · prescription", "n/N", completed check, "Your feedback"; expanded exercise with "N/N", swap and collapse buttons, amount, Goal/Cap and RPE chips, "Coach note", "Set | Reps | Weight" (or "Time") rows with hints, "Add feedback"; "Finish workout". The progress chip and the "more" button belong to UC06 / no UC. |
| Workout detail – 1a / 1b expanded | 269:13789, 265:13328 | US1, US3 | Expanded superset exercise; feedback summary "Comment · RPE 8" (the video part belongs to UC08). |
| Workout detail – exercise swapped | 269:14069 | US4 | "Front squat" / "Swapped from Barbell back squat · 4 sets · 4 × 6 · RPE 7–8". |
| Swap exercise sheet (+ search results, filters) | 147:10802, 147:10852, 225:12636 | US4 | "Swap exercise", "Replacing" with label, name and prescription; search; filter chips; results; the carry-over note; filter sheet as in `004`. |
| Exercise feedback sheet | 147:10461 | US3, US6 | "Feedback", exercise; "Comment for {coach}"; "How hard was it?" "Actual RPE" "RPE 8 · Hard"; "Not working for you?" "Request change" "Suggest a different exercise to {coach}. Your current plan stays the same until {coach} updates it." "Videos" belongs to UC08. |
| Exercise feedback sheet – change requested | 147:10576 | US6 | "Change request" "{exercise} instead" "Sent to {coach} · waiting for reply" "Pending"; "Your current plan stays the same until {coach} updates it." |
| Request change sheet | 147:10696 | US6 | "Request change", "In your plan", "Suggest instead" with search and results, "Why?", "This only sends a request to {coach}. Today's workout and your plan stay the same.", "Send request". |
| Discard workout alert | 146:10576 | US5 | "Discard workout?", "Started by mistake? Nothing from this workout will be saved and it won't count as done.", "Discard workout", "Keep training". |
| Workout summary | 261:13140 | US1, US2 | "Workout complete", "{workout} · {weekday, date}"; tiles "Duration", "Total volume", "Sets completed", "Exercises"; "This week" "Week N · {dates}" "N of M"; "Before the workout" with the check-in answers; "Exercises · top set" with label, name, prescription and best set. Opening the progress (UC06) is not part of this feature. |
| Coach – Log workout for client | 261:13316 | US7 | "Logging for {client}", "Week N · {client} will see this was logged by {coach}.", "Workout time", date, exercises, "Save workout for {client}". |
| Coach – Client detail ("This week") | 421:16312 | US2, US7 | "This week" "{dates}" "N of M"; rows "{workout}" / "Completed {date}" or "Not done yet" with "Log"; "Tap a workout to log it for {client}, e.g. when you trained together." |
| Client – Home (recent activity, completion) | 128:9299 | US2 | Week card with completion and checked days; "Recent activity" card "You logged a workout" / date / chips. Coach comments and video reviews belong to UC05, UC08. |
| Client – Block detail (completed rows), past weeks expanded | 132:9538, 132:9719 | US2 | "Completed today" / "Completed 3 days ago" with a check; past week rows "{weekday, date}" with a check or "Not completed". |
| Workout detail – fill remaining sets | 354:14084 | US1 | First set filled ("45 s", weight "–"), "1/3", "Fill remaining sets" above "Add feedback". |
| Workout detail – time entered by hand, workout time dialog | 354:15237, 354:15379 | US1 | Hero "52:00" / "Entered by hand · tap to change"; dialog "Workout time" / "Hours and minutes", "Hours" : "Minutes", "Enter the time if you forgot to finish the workout or log it later.", "Cancel", "Save". |
| Workout detail – save failed | 354:14381 | US1 | "Can't save the workout. Check your connection and try again." above "Finish workout". |
| Pre-workout check-in – coach | 354:14667 | US7 | The "Logging for {client}" banner above the check-in fields; "A quick check-in for {client} before the workout starts." |
| Request change sheet – send failed | 354:14743 | US6 | "Can't send the request. Check your connection and try again." above "Send request". Frame removed by `007` (requests are sent with the workout). |
| Workout summary – logged by coach | 354:14849 | US2, US7 | Chip "Logged by {coach}" under the title. |
| Client – Home – all workouts done | 354:14989 | US2 | "4 of 4 workouts", 100 %; "This week" / "All workouts done" / "Next week starts {date}" without the play button. In recent activity a coach-logged workout reads "{coach} logged a workout for you". |

**Figma components used**: Button (Primary, Secondary, Destructive), sheet, chips, filter chips, search field, dialog, `icon/*` and the components of `004` and `005`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: After the first set of an exercise is entered, the remaining sets with the same values are logged with one tap.
- **SC-002**: A client logs a workout of 6 exercises and 20 sets in the gym with no more than 2 minutes of total time spent in the app outside the sets.
- **SC-003**: No logged value is lost when saving fails or when the app is closed during a workout; verified by tests of the retry and of restoring a workout in progress.
- **SC-004**: Every log entry keeps the prescription it was logged against; verified by a test that changes the plan after logging.
- **SC-005**: Every request to log, read or change another user's workout data is refused; verified by authorization tests for each endpoint.
- **SC-006**: 4 of 5 test participants who are clients log a whole workout, including a swap and a feedback, without help.

## Assumptions

- The workout time is the time from "Start workout" to "Finish workout", including pauses; there is no pause function in UC04.
- Total volume counts only sets with reps and a weight; timed, distance and calorie sets and sets without weight do not add to it.
- A workout counts as completed when it is saved, whatever number of sets was filled; skipped sets and exercises stay visible to the coach as not performed.
- Recent activity shows only the client's logged workouts in this feature.
- The coach reads the log entries of a client through the summary in this feature; the review with comments is UC05.
- Change requests are stored for the coach; how the coach sees and answers them is UC05.
- Weights are in kilograms (as in `004`).
