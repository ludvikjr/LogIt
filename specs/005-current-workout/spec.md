# Feature Specification: Viewing the Current Workout

**Feature ID**: `005-current-workout`

**Created**: 2026-11-26

**Status**: Draft

**Input**: Viewing the current workout according to use case UC03 (full text in `docs/use-cases/UC03.md`). The client opens the app and the home screen shows the current week's completion (number of completed workouts, block name, week calendar), the upcoming workout and recent activity. The client chooses the upcoming workout, or goes to the Workouts tab, opens the current block and selects a workout not yet completed in the current week (3a); the block detail shows the workouts of the current week with their status (completed / not completed) and a list of past weeks. The workout preview shows the name, week, estimated duration, number of exercises and supersets, and the list of exercises with the prescribed sets, reps or other unit, RPE, weight target or cap and the coach's notes; superset exercises are performed in every round. The preview records nothing; starting the workout is UC04. Without a scheduled block the home screen says the coach has not yet scheduled the next block (2a). If the workout cannot be loaded, the app reports it and offers a retry (4a). The same views apply to the coach in client mode (own training, `003`). Exercise alternation within supersets is deferred (`docs/use-cases/deferred.md`). Logging (UC04), the exercise progress icon's content and past blocks (UC06) and coach feedback (UC05) are other use cases. Builds on `001` (accounts), `002` (client activation), `003` (client mode) and `004` (training blocks).

**Use cases**: UC03 (with an addition to UC02 step 6)

## Clarifications

### Session 2026-11-26

- Q: How is the workout duration ("About 45 min") determined when UC02 has no duration? → A: The coach enters the expected duration of each workout in the workout editor (an addition to UC02 step 6 and to `004`); the client sees the value the coach entered.
- Q: Can the client open the workouts of a block that is planned but has not started yet? → A: Yes. The "Next block" card opens the block detail of the upcoming block and from there the workout previews, without starting a workout.

## Use Case Coverage *(mandatory)*

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC03 | Trigger – the upcoming workout on the home screen | US1 | FR-005, FR-006 |
| UC03 | Trigger – a workout selected in the workout overview | US2 | FR-009 – FR-013 |
| UC03 | Preconditions – logged-in client with a coach and a current block | US1 | FR-001, FR-002 |
| UC03 | Main success scenario, steps 1–2 – home screen with the current week's completion, block name, week calendar and the upcoming workout | US1 | FR-003 – FR-005 |
| UC03 | Main success scenario, steps 3–4 – workout preview with name, week, duration, counts and the prescribed exercises with the coach's notes | US1 | FR-014 – FR-020 |
| UC03 | Main success scenario, step 5 – the preview records nothing | US1 | FR-021 |
| UC02 | Step 6 (addition) – the coach enters the expected duration of a workout | US5 | FR-026 – FR-028 |
| UC03 | 2a – no workout scheduled | US3 | FR-022 – FR-023b |
| UC03 | 3a – selecting a workout from the block overview | US2 | FR-009 – FR-013 |
| UC03 | 4a – the workout could not be loaded | US4 | FR-024, FR-025 |
| UC03 | Postconditions – the client sees the workout; neither the plan nor the log entries change | US1 | FR-021 |

### Out of Scope

- Exercise alternation within a superset (UC03 step 4, "which exercise they alternate with and in which rounds") – deferred (`docs/use-cases/deferred.md`).
- Starting the workout: the "Start workout" button of the preview and logging (UC03 step 5) – UC04. Until UC04 exists, the preview has no start button.
- Completion of workouts: completed workouts on the home screen, in the week calendar and in the block detail, opening a completed workout (the workout summary) – the data and the summary come from UC04. Until UC04 exists, every workout counts as not completed.
- The progress icon of each exercise in the preview (UC03 step 4) – its content is the exercise progress of UC06; the icon is added together with UC06.
- Recent activity on the home screen (logged workouts, coach comments and video reviews) and the notification bell – UC04, UC05, UC08.
- "Past blocks" in the Workouts tab, the Progress tab – UC06.
- The calendar button in the Workouts tab and the "more" menus of the block detail and the preview – not described in UC03.
- The coach's view of a client's block – UC02 (`004`).

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP04 | Multi-week training plan with prescribed sets and supersets | FR-026, FR-027, FR-028 |
| FP06 | Viewing the planned workout | FR-002, FR-003, FR-005, FR-006, FR-007, FR-009, FR-010, FR-011, FR-012, FR-014, FR-015, FR-016, FR-017, FR-018, FR-019, FR-020, FR-021, FR-022, FR-023, FR-023a, FR-023b, FR-024, FR-025, SC-002 |
| FP13 | History, plan completion, exercise progress, recent activity | FR-004, FR-013 |
| FP15 | Coach's own training | FR-008 |
| NP02 | Access only to own data / own clients, checked on the server | FR-001, SC-004 |
| NP14 | Automated tests of domain rules and authorization | SC-004 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - See the upcoming workout on the home screen and preview it (Priority: P1)

A client with a current block opens the app. The home screen shows "This week · Week N of M", how many of the week's workouts are completed, the block name, a calendar of the seven days of the current block week with today marked, and "Up next" with the upcoming workout, its duration and number of exercises. The client opens the upcoming workout and sees the workout preview: the workout name, the week, the duration, the number of exercises and supersets, a note that nothing is logged until the workout is started, and the exercises in order with the prescribed sets and reps or another unit, RPE, weight goal or cap and the coach's note. Superset exercises are grouped under "Superset · N rounds" and numbered 1a, 1b. Nothing is recorded by viewing.

**Why this priority**: This is the main success scenario of UC03; it brings the plan from UC02 to the client's phone, which the interviews identified as the missing link to logging.

**Independent Test**: As a client whose coach created a block with a superset, notes and both weight goals and caps, open the app, check the home card against the block and open the upcoming workout; compare every exercise in the preview with the block in the coach's editor.

**Acceptance Scenarios**:

1. **Given** a client in week 3 of the 6-week block "Strength Foundations" with 4 workouts, **When** they open the app, **Then** the home screen shows "This week · Week 3 of 6", "0 of 4 workouts", "Strength Foundations", the seven days of the current block week with today marked, and "Up next" with the first workout of the block, its duration and its number of exercises.
2. **Given** the home screen, **When** the client chooses "Up next", **Then** the preview of that workout opens.
3. **Given** a workout "Full body strength" with a duration of 45 minutes, a superset of 3 exercises × 4 rounds and 4 other exercises, **When** the preview opens, **Then** it shows "Full body strength", "Week 3 · not done yet", "About 45 min", "7 exercises" and "1 superset".
4. **Given** an exercise with 3 sets × 1–3 reps, RPE 7–9, a cap of 180 kg and a note, **When** the preview shows it, **Then** it shows "3 × 1–3", "Cap 180 kg", "RPE 7–9" and the note under "Coach note".
5. **Given** an exercise with 3 sets × 45 seconds and no RPE, weight or note, **When** the preview shows it, **Then** it shows only "3 × 45 s".
6. **Given** a superset of Barbell back squat, Romanian deadlift and Pull-up with 4 rounds, **When** the preview shows it, **Then** they are grouped under "Superset · 4 rounds" and numbered 1a, 1b, 1c, and the next exercise is numbered 2.
7. **Given** the preview, **When** the client goes back, **Then** they return to where they opened it and nothing was recorded.
8. **Given** the coach changes the block, **When** the client opens the home screen or the preview again, **Then** the changed prescription is shown.

---

### User Story 2 - Select a workout from the block overview (Priority: P2)

The client goes to the Workouts tab. It shows the current block with its name, the current week, the date range, the weeks progress and "This week" with the dates and how many workouts are completed. The client opens the block. The block detail shows the block name, "Week N of M", the date range, the number of workouts per week, the current week with each workout and its status (completed / not completed), and the past weeks. The client selects a workout they have not yet completed this week and the preview opens.

**Why this priority**: Alternative flow 3a; it lets the client choose any workout of the week, but US1 already leads to a workout.

**Independent Test**: As a client in week 2 of a 4-workout block, open the Workouts tab, open the block, check the current week and the past week, and open the preview of the third workout.

**Acceptance Scenarios**:

1. **Given** a client in week 3 of "Strength Foundations" (Nov 2 – Dec 13) with 4 workouts per week, **When** they open the Workouts tab, **Then** it shows the "Current block" card with "Strength Foundations", "Week 3 of 6 · Nov 2 – Dec 13", the weeks progress, and "This week" "Nov 16 – 22" with "0 of 4".
2. **Given** the Workouts tab, **When** the client opens the current block, **Then** the block detail shows "Week 3 of 6", "Nov 2 – Dec 13", "4 workouts / week", the weeks progress and "Current week" "Week 3 · Nov 16 – 22" with "0/4".
3. **Given** the block detail, **When** the current week is shown, **Then** each workout of the block is listed in the block's order with its duration, its number of exercises and "Start".
4. **Given** the block detail, **When** the client chooses a workout that is not completed (its row or "Start"), **Then** the preview of that workout opens.
5. **Given** a block in week 3, **When** the block detail is shown, **Then** "Past weeks" lists weeks 2 and 1 (latest first), each with its dates, "N of M" completed workouts and a progress bar, and the note "Past weeks are closed. Workouts can no longer be logged."
6. **Given** a past week, **When** the client expands it, **Then** each workout of the week is listed with its status.
7. **Given** a block in its first week, **When** the block detail is shown, **Then** there is no "Past weeks" section.

---

### User Story 3 - No workout scheduled (Priority: P3)

A client without a current block opens the app. Instead of the week and the upcoming workout, the home screen says that the coach has not yet scheduled the next block. If the coach has already planned a block that starts later, the home screen shows when it starts, and the client can open that block and preview its workouts.

**Why this priority**: Alternative flow 2a; it covers every client between blocks and every newly activated client.

**Independent Test**: Check the home screen and the Workouts tab of a new client without a block, of a client whose block has ended, and of a client with a block that starts next week.

**Acceptance Scenarios**:

1. **Given** a client without any block, **When** they open the app, **Then** the home screen shows "No block scheduled" and "Your coach hasn't scheduled your next block yet." and no upcoming workout (2a).
2. **Given** a client whose block ended and who has no later block, **When** they open the app, **Then** the home screen shows the same state.
3. **Given** a client whose next block "Hypertrophy" (4 weeks) starts on Dec 14 and who has no current block, **When** they open the app, **Then** the home screen shows "Next block" "Hypertrophy" "Starts Dec 14 · 4 weeks" and no upcoming workout.
4. **Given** the "Next block" card, **When** the client opens it, **Then** the block detail shows the block name, "Starts Dec 14", the date range, "N workouts / week" and "Week 1 · {dates}" with each workout, its duration and number of exercises, without "Start" and without past weeks.
5. **Given** the block detail of the next block, **When** the client chooses a workout, **Then** its preview opens with the chip "Starts Dec 14" instead of the week, and nothing can be started or logged.
6. **Given** a client without a current block, **When** they open the Workouts tab, **Then** it shows the same state as the home screen instead of the current block card.
7. **Given** a client with a current block and a planned next block, **When** they open the Workouts tab, **Then** the "Next block" card is shown below the current block card; the home screen shows only the current week.
8. **Given** a coach in client mode without a current own block, **When** they open the home screen, **Then** it shows the own-plan card "No block scheduled" with "Switch to Coaching to create a block for yourself." (`003`).

---

### User Story 4 - The workout cannot be loaded (Priority: P4)

The client opens a workout without an internet connection. The app reports that the workout cannot be loaded and offers a retry; the client retries or goes back.

**Why this priority**: Error flow 4a; clients often open the workout in the gym with a weak signal.

**Independent Test**: With the backend unreachable, open a workout from the home screen, check the message, restore the connection and retry.

**Acceptance Scenarios**:

1. **Given** no connection, **When** the client opens a workout, **Then** the preview shows "Can't load this workout. Check your connection and try again." with "Try again" (4a).
2. **Given** the error, **When** the connection is back and the client chooses "Try again", **Then** the preview shows the workout.
3. **Given** the error, **When** the client goes back, **Then** they return to the home screen or the block detail.
4. **Given** no connection, **When** the client opens the home screen or the Workouts tab, **Then** it shows "Can't load your plan. Check your connection and try again." with "Try again".

---

### User Story 5 - The coach sets the expected duration of a workout (Priority: P5)

In the workout editor of a block (`004`), the coach enters the expected duration of the workout in minutes below its name. The client sees it on the home screen, in the block detail and in the preview.

**Why this priority**: The duration is shown in all three client views of UC03 and only the coach can judge it; without it the views still work, only without the duration.

**Independent Test**: As a coach, set 45 minutes for one workout and leave another without a duration; as the client, check both workouts on the home screen, in the block detail and in the preview.

**Acceptance Scenarios**:

1. **Given** the workout editor, **When** the coach enters 45 in "Duration (min)" and confirms the workout and the block, **Then** the duration is saved with the workout.
2. **Given** a workout with 45 minutes, **When** the client views it, **Then** the home screen and the block detail show "45 min · N exercises" and the preview shows "About 45 min".
3. **Given** a workout without a duration, **When** the client views it, **Then** no duration is shown.
4. **Given** the workout editor, **When** the coach enters 0, a value above 300 or a non-whole number, **Then** the value is not accepted.
5. **Given** a copied block (`004` US5), **When** it is created, **Then** each workout keeps the duration of the copied workout.

---

### Edge Cases

- The client has completed all workouts of the current week. Covered with UC04; until UC04 exists no workout is completed, so "Up next" always shows a workout.
- The current block ends today. Today belongs to the last week; from tomorrow the client has no current block (US3).
- The current week is the first week. "Past weeks" is not shown.
- A workout has no superset. The preview shows no superset count; the counts line shows only the duration and the number of exercises.
- A workout has one superset. The preview shows "1 superset"; with more, "N supersets".
- The block starts on a day other than Monday. The week calendar starts with the weekday of the block's start date, because block weeks are counted from the start date (`004`).
- The coach changes the block while the client has the preview open. The open preview stays as loaded; it is updated when opened again.
- The coach deletes or replaces an exercise in a workout the client opened. The next load shows the current prescription.
- A client opens a workout of another client or of another coach's client (e.g., by an old link). The system refuses it.
- A coach account in coach mode does not see the client home screen; a coach in client mode sees only their own block (`003`).
- An exercise note is long (up to 500 characters). The note is shown in full and wraps.

## Requirements *(mandatory)*

### Functional Requirements

**Access**

- **FR-001**: A client MUST see only their own blocks and workouts; a coach in client mode MUST see only their own block as a client (`003`). The system MUST refuse a request for a block or workout of another user.
- **FR-002**: The "current block" MUST be the user's block whose date range contains today; the "current week" MUST be the week of that block containing today, counted from the block's start date in 7-day weeks (`004` FR-009).

**Home screen**

- **FR-003**: With a current block, the home screen MUST show the "This week · Week N of M" card with the number of completed workouts of the current week out of the block's workouts ("N of M workouts"), the completion percentage, the block name and a calendar of the seven days of the current week (weekday initial and day of month), with today marked.
- **FR-004**: Completion MUST count the workouts completed in the current week; until UC04 exists, no workout is completed (Out of Scope).
- **FR-005**: The card MUST show "Up next" with the first workout in the block's order that is not completed in the current week, with its duration (FR-016) and number of exercises ("45 min · 7 exercises").
- **FR-006**: Choosing "Up next" MUST open the preview of that workout.
- **FR-007**: The home screen and the Workouts tab MUST load the plan each time they are shown, so changes the coach made to the block are visible.
- **FR-008**: For a coach in client mode, the same content MUST replace the own-plan card of `003` when they have a current or next own block.

**Workouts tab and block detail**

- **FR-009**: The Workouts tab MUST be available to clients and to coaches in client mode. With a current block it MUST show the "Current block" card with the block name, "Week N of M · {start} – {end}", the weeks progress (past, current, upcoming weeks) and "This week" with the dates of the current week and "N of M" completed workouts; choosing the card MUST open the block detail.
- **FR-010**: The block detail MUST show the block name, "Week N of M", the date range, "{N} workouts / week" and the weeks progress.
- **FR-011**: The block detail MUST show "Current week" with "Week N · {dates}", "done/total" and each workout of the block in the block's order with its icon, name and status: a not completed workout with its duration, number of exercises and "Start"; a completed workout with when it was completed (UC04).
- **FR-012**: Choosing a not completed workout of the current week (the row or "Start") MUST open its preview.
- **FR-013**: The block detail MUST list the past weeks of the block, latest first, each with "W{N}", "Week N", its dates, "N of M" completed workouts and a progress bar; expanding a past week MUST list its workouts with their status ("Not completed" until UC04). Below them the note "Past weeks are closed. Workouts can no longer be logged." MUST be shown. Without past weeks, the section MUST NOT be shown.

**Workout preview**

- **FR-014**: The preview MUST show the workout name, "Week N · not done yet", "About {duration}", "{N} exercises" and, if the workout has supersets, "{N} superset(s)".
- **FR-015**: The number of exercises MUST count every planned exercise, including each exercise of a superset.
- **FR-016**: The duration shown for a workout MUST be the expected duration the coach entered for it (FR-026). A workout without a duration MUST show no duration: the preview omits the "About …" chip, and the home screen and the block detail show only the number of exercises.
- **FR-017**: The preview MUST show the note "You're only viewing this workout. Nothing is logged until you start it."
- **FR-018**: The preview MUST list the exercises in the workout's order. Each exercise MUST show its number (1, 2 … or 1a, 1b … in a superset, as in `004` FR-021), its name, "sets × amount unit" (unit omitted for repetitions, e.g. "4 × 6", "3 × 45 s", "3 × 1–3"), the weight as "Goal N kg" or "Cap N kg" if set, the RPE as "RPE N" or "RPE N–M" if set, and the coach's note under "Coach note" if set.
- **FR-019**: Exercises of a superset MUST be grouped under "Superset · N rounds"; every exercise of the superset is performed in each round.
- **FR-020**: The coach's note MUST show the coach's avatar; for a coach in client mode it is their own avatar.
- **FR-021**: Viewing the home screen, the Workouts tab, the block detail or the preview MUST NOT change the plan or create any log entry.

**No workout scheduled**

- **FR-022**: Without a current block and without a later block, the home screen and the Workouts tab MUST show "No block scheduled" with "Your coach hasn't scheduled your next block yet." (2a). For a coach in client mode, the own-plan card of `003` MUST be shown instead.
- **FR-023**: Without a current block but with a later block, the home screen and the Workouts tab MUST show the "Next block" card with its name and "Starts {date} · N weeks". With a current block, the Workouts tab MUST show the "Next block" card below the current block card. The next block is the user's block with the earliest start date after today.
- **FR-023a**: Choosing the "Next block" card MUST open the block detail of that block with its name, "Starts {date}", the date range, "{N} workouts / week" and "Week 1 · {dates}" listing each workout with its icon, name, duration and number of exercises, without "Start", completion and past weeks.
- **FR-023b**: Choosing a workout of the next block MUST open its preview with the chip "Starts {date}" instead of "Week N · not done yet"; the workout cannot be started or logged before the block starts (UC04).

**Errors**

- **FR-024**: If the workout cannot be loaded, the preview MUST show "Can't load this workout. Check your connection and try again." with "Try again"; going back MUST return to the screen the preview was opened from (4a).
- **FR-025**: If the plan cannot be loaded on the home screen, the Workouts tab or the block detail, the screen MUST show "Can't load your plan. Check your connection and try again." with "Try again".

**Workout duration (UC02 addition)**

- **FR-026**: The workout editor (`004`) MUST have an optional field "Duration (min)" for the expected duration of the workout, a whole number of minutes from 5 to 300.
- **FR-027**: The duration MUST be saved with the workout and copied with the block (`004` FR-035); changing it follows the rules for changing a block (`004` FR-031, FR-032).
- **FR-028**: The block editor (`004` FR-028) MUST show the duration of each workout that has one, together with its number of exercises and supersets.

### Key Entities

- **Block (client view)**: the client's block from `004` as the client sees it: name, start and end date, length in weeks, status (upcoming, current, finished) following from the dates, and its workouts. Read-only for the client.
- **Week**: a 7-day period of a block counted from its start date, with its number and dates; each week contains every workout of the block once.
- **Workout (client view)**: a named workout of the block with its planned exercises and supersets, the expected duration entered by the coach (optional) and, per week, its completion status (from UC04).
- **Planned exercise**: as in `004`: exercise, sets, amount and unit, RPE, weight goal or cap, coach's note, superset.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Client – Home screen | 128:9299 | US1 | "{WEEKDAY, MON D}", "Welcome back, {name}!"; card "THIS WEEK · WEEK N OF M", "N of M workouts", block name, completion ring "N%", week calendar (weekday initial, day, today ringed, completed days checked); "Up next" "{workout}" "{N} min · {N} exercises" with the play button. "Recent activity" and the bell belong to other UCs. |
| Client – My training (coach) | 184:12152 | US1 | Training mode bar above the same home content (`003`). |
| Client – My training (coach) – no block | 330:13132 | US3 | Own-plan card "YOUR OWN PLAN" / "No block scheduled" / "Switch to Coaching to create a block for yourself." (`003`). |
| Client – Workouts | 131:9538 | US2 | "YOUR TRAINING", "Workouts"; card "Current block" with chevron, "{block}", "Week N of M · {dates}", weeks progress; "This week" "{dates}" with dots and "N of M". The calendar button and "Past blocks" belong to other UCs. |
| Client – Block detail | 132:9538 | US2 | Back, "{block}"; "{BLOCK}", "Week N of M"; chips "{dates}", "N workouts / week"; weeks progress; "CURRENT WEEK" "Week N · {dates}" with ring "N/M"; rows with workout icon, name, "{N} min · {N} exercises" and "Start", or "Completed {when}" with a check; "Past weeks" rows "W{N}" "Week N" "{dates}" "N of M" with chevron and progress; "Past weeks are closed. Workouts can no longer be logged." The "more" button belongs to no UC. |
| Client – Block detail – past weeks expanded | 132:9719 | US2 | Expanded past week with its workouts, "{weekday, date}" or "Not completed" with a cross. |
| Client – Workout preview | 261:12903 | US1 | Back, "{workout}"; chip "Week N · not done yet"; "{workout}"; chips "About N min", "N exercises", "N supersets"; info "You're only viewing this workout. Nothing is logged until you start it."; "Exercises"; superset card "Superset · N rounds" with rail and 1a, 1b…; exercise "{name}", "sets × amount", "Goal|Cap N kg" chip, "RPE …" chip, "Coach note" with avatar and text. The progress icon (UC06), "Start workout" (UC04) and the "more" button are not part of this feature. |
| Client – Home – no block | 345:13681 | US3 | Card "YOUR PLAN" / "No block scheduled" / "Your coach hasn't scheduled your next block yet." in the style of the own-plan card (330:13132). |
| Client – Home – next block | 345:13725 | US3 | Card "NEXT BLOCK" / "{block}" / "Starts {date} · N weeks" with a chevron, opens the block detail. |
| Client – Workouts – no block, next block | 345:13809, 345:13917 | US3 | The same cards under the Workouts header. |
| Client – Workouts – current and next block | 345:14027 | US3 | Below the "Current block" card a "Next block" card: chip "Next block", "{block}", "Starts {date} · N weeks" with a chevron (as `004` 333:13415). |
| Client – Block detail – next block | 345:14691 | US3 | "{BLOCK}", "Starts {date}"; chips "{dates}", "N workouts / week"; "FIRST WEEK" "Week 1 · {dates}" with workout rows "{N} min · {N} exercises" and a chevron. |
| Client – Workout preview – next block | 345:14855 | US3 | Chip "Starts {date}" instead of "Week N · not done yet"; no "Start workout" button; otherwise as the preview. |
| Coach – Add workout / Workout builder – duration | 153:11462, 259:12579 | US5 | Field "Duration (min)" with the clock icon below the workout name and its chip, placeholder "e.g. 45". |
| Coach – Block builder – workout duration | 153:11525 | US5 | Workout rows "N min · N exercises · N supersets". |
| Client – Workout preview – can't load | 345:15102 | US4 | "Can't load this workout. Check your connection and try again." with "Try again". |
| Client – Home / Workouts / Block detail – can't load | 345:13764 | US4 | "Can't load your plan. Check your connection and try again." with "Try again". |

**Figma components used**: Tab bar (Client), Training mode bar and own-plan card from `003`, chips, info banner, cards, avatar, `icon/*`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A client gets from opening the app to the preview of their upcoming workout in one tap.
- **SC-002**: Every value of every exercise in the preview matches the block the coach saved; verified on a block with a superset, all units, RPE values and ranges, goals, caps and notes.
- **SC-003**: The home screen shows the current week and the upcoming workout within 2 seconds of opening the app on a normal mobile connection.
- **SC-004**: Every request for a block or workout of another user is refused; verified by tests for a client, another client and a coach.
- **SC-005**: 4 of 5 test participants who are clients find their upcoming workout and the coach's note on an exercise without help.

## Assumptions

- The order of workouts in a block (as the coach created them) is the order in which "Up next" and the block detail list them; the client may still complete them in any order (`004` FR-025).
- Workouts of blocks created before this feature have no duration until the coach enters one.
- The workout icon in the block detail is chosen from a fixed set of icons by the workout's position in the block, as UC02 does not let the coach choose one.
- Dates and "today" follow the device's time zone.
- A client sees their plan only while online; offline access to the plan is not described in UC03.
- Until UC04 exists, every workout counts as not completed, so the week calendar has no checked days and every past workout shows "Not completed".
