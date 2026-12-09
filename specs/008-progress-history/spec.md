# Feature Specification: Viewing History and Progress of Results

**Feature ID**: `008-progress-history`

**Created**: 2026-11-27

**Status**: Draft

**Input**: Viewing history and progress of results according to use case UC06 (full text in `docs/use-cases/UC06.md`), for the client and the coach. The client's Progress tab summarizes all finished blocks (workouts done, blocks finished, average completion) and lists the finished blocks with their completion; a finished block opens its detail with the overall completion and the weeks, closed for logging. The coach's Progress tab summarizes the current month for all clients (share of planned workouts done, active clients, new personal records), shows workouts per week, completion by client and the personal records of the month; a client opens the client detail with the current and past blocks. The coach's home shows recent activity of the clients with an overview of all activity. For an exercise, the user opens its progress: the top set over time with the coach's goal and the block starts, the estimated one-repetition maximum, the number of sessions, the difference to the goal and the recent sessions with personal records. The history of the current block (1c) was delivered by `005` and `006`. Reviewed videos and video items belong to UC08, the export icon to UC07. Builds on 001–007.

**Use cases**: UC06

## Use Case Coverage *(mandatory)*

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC06 | Trigger – the Progress tab, a past block, the progress of an exercise | US1 – US4 | FR-001, FR-008, FR-013, FR-021 |
| UC06 | Preconditions – the user is logged in; logged workouts exist | US1 – US4 | FR-001, FR-030 |
| UC06 | Main success scenario, steps 1–2 – the client's summary of finished blocks | US1 | FR-001 – FR-004 |
| UC06 | Main success scenario, steps 3–4 – the detail of a finished block, closed for logging | US1 | FR-005 – FR-007 |
| UC06 | 1a – the coach's overview of the current month and the client detail with past blocks | US3 | FR-013 – FR-020 |
| UC06 | 1b – the coach's recent activity | US4 | FR-021 – FR-026 |
| UC06 | 1c – history of the current block | – | Delivered by `005` (FR-010 – FR-013) and `006` (FR-022, FR-023) |
| UC06 | 1d – progress of results for an exercise, with the tap on a chart point | US2 | FR-008 – FR-012 |
| UC06 | 2a – no finished block yet | US1, US3 | FR-004, FR-020 |
| UC06 | 2b – the data could not be loaded | US1 – US4 | FR-029 |
| UC06 | Postconditions – the data does not change | US1 – US4 | FR-028 |

### Out of Scope

- Reviewed videos in the coach's summary and video items in recent activity (Figma 202:12288 "Videos reviewed", 148:10875 "uploaded … videos") – delivered with uploading videos (UC08).
- The export icon of the coach's Progress tab – UC07.
- The bell and notifications on the coach's home – no use case.
- Filtering recent activity (the filter icon of Figma 148:10875) – UC06 1b lists no filter; the overview is chronological.
- Exercise alternation within a superset – deferred (`docs/use-cases/deferred.md`).
- Editing logged workouts or feedback from the history – UC06 postconditions: the data does not change.
- Statistics of the coach's own training in the coach's overview – the overview covers the coach's clients; the coach sees their own results in client mode (`003`).

## Clarifications

### Session 2026-11-27

- Q: Which planned workouts count into the coach's current month? → A: The block weeks that start in the month, so that every block week belongs to exactly one month (FR-014).
- Q: When is a top set a personal record? → A: When its weight is higher than every earlier top set of the exercise; for exercises without weight a higher amount (FR-011).
- Q: Where does the client reach finished blocks? → A: Only in the Progress tab; the Workouts tab keeps the current and the next block (FR-003).

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP13 | History, plan completion, exercise progress, recent activity | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-007, FR-008, FR-009, FR-010, FR-011, FR-012, FR-013, FR-014, FR-015, FR-016, FR-017, FR-018, FR-019, FR-020, FR-021, FR-022, FR-023, FR-024, FR-025, FR-026, FR-028, FR-029 |
| NP02 | Access only to own data / own clients, checked on the server | FR-027, SC-004 |
| NP10 | Health data, explicit consent, no health data in logs | FR-030 |
| NP14 | Automated tests of domain rules and authorization | SC-003, SC-004 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - The client reviews finished blocks (Priority: P1)

The client opens the Progress tab and sees the summary of all finished blocks: how many workouts were done, how many blocks were finished and the average completion, and the list of finished blocks with their completion. The client opens a finished block and sees its overall completion and its weeks; a week expands to its workouts, and a workout opens its summary. A finished block cannot be logged into.

**Why this priority**: The main success scenario of UC06; it closes the gap left by `005` and `006`, which show only the current and the next block, and it is usable on its own.

**Independent Test**: With a client who finished two blocks with known numbers of logs, open the Progress tab, check the totals and the list, open a block, expand a week and open a workout.

**Acceptance Scenarios**:

1. **Given** a client with finished blocks of 24, 24 and 12 planned workouts and 21, 19 and 11 logs, **When** the client opens the Progress tab, **Then** it shows "51" workouts done, "3" blocks finished and "85%" average completion, and the blocks newest first with "88%" / "21 of 24 workouts completed", their dates and length.
2. **Given** the list, **When** the client opens a block, **Then** the block detail shows "Completed", the name, the dates and weeks, the completion ring "88%" with "21 / 24", and the weeks newest first with "N of M" and a check when all workouts of the week were done.
3. **Given** the block detail, **When** the client expands a week, **Then** its workouts are listed with the day they were completed or "Not completed", and a completed workout opens its summary (`006` FR-021).
4. **Given** a finished block, **When** the client looks for a way to log a workout in it, **Then** there is none and the note "This block is finished. Workouts can no longer be logged." is shown.
5. **Given** a client without a finished block, **When** the client opens the Progress tab, **Then** it says that no results are available yet (2a).
6. **Given** no connection, **When** the client opens the Progress tab, **Then** the app reports that the overview cannot be loaded and offers a retry (2b).

---

### User Story 2 - Progress of an exercise (Priority: P2)

From an exercise the user opens its progress: the exercise with its prescription, a chart of the top set of each workout over 1 month, 3 months, 6 months or all, with the coach's goal weight and the starts of blocks, the estimated one-repetition maximum, the number of sessions, the difference to the goal and the recent sessions with personal records. Tapping a point shows that session. The client opens it from the workout preview, the workout in progress and the summary; the coach from the workout editor, the adjustment of a copied block, logging for a client and the workout review.

**Why this priority**: Alternative flow 1d; it gives the client and the coach the trend of a lift at the moment they plan or log it, but the history of US1 works without it.

**Independent Test**: For a client with six logs of the barbell back squat across two blocks, open the progress from the summary, switch the periods, tap a point, and check the 1RM, the sessions, the difference to the goal and the PR marks.

**Acceptance Scenarios**:

1. **Given** logs of an exercise, **When** the user opens its progress, **Then** the sheet shows the exercise with its label and prescription and "3M" selected, the latest top set ("77.5 kg", the date and "2 × 6") with the change over the period ("+17.5 kg"), the chart with the goal line and the block starts, "Est. 1RM", "Sessions", "To goal" and "Recent sessions".
2. **Given** the chart, **When** the user selects "1M", "6M" or "All", **Then** the chart, the change and the sessions cover that period.
3. **Given** the chart, **When** the user taps a point, **Then** the header shows that session's top set, date and sets.
4. **Given** a session whose top set is heavier than every earlier top set of the exercise, **When** the recent sessions are shown, **Then** it is marked "PR".
5. **Given** an exercise without logs, **When** the user opens its progress, **Then** the sheet says that there are no sessions yet.
6. **Given** a coach, **When** the coach opens the progress of a client's exercise, **Then** it shows the client's sessions; another coach's client is refused.

---

### User Story 3 - The coach's overview of the month (Priority: P3)

The coach opens the Progress tab and sees for the current month: the share of planned workouts done across all clients, the active clients and the new personal records; the workouts per week of the last weeks; the completion by client; and the personal records of the month. A client opens the client detail, which also lists the client's past blocks; a past block opens its detail as in US1.

**Why this priority**: Alternative flow 1a; it is the coach's basis for check-ups, building on the client data of US1.

**Independent Test**: With two active clients with logs in the current month and one personal record, open the Progress tab, check the totals, the chart, the completion by client and the record, open a client and a past block.

**Acceptance Scenarios**:

1. **Given** active clients with 56 planned and 46 done workouts in the month, **When** the coach opens the Progress tab, **Then** it shows "82%" with "46 of 56 planned workouts this month", the number of active clients and the number of new PRs.
2. **Given** the overview, **When** it shows "Workouts per week", **Then** it has the workouts done by all clients in each of the last six weeks, the current week marked as in progress with "This week is still in progress.".
3. **Given** the overview, **When** it shows "Completion by client", **Then** each active client with a block in the month is listed with "N of M workouts · W weeks" and the percentage, the lowest completion last.
4. **Given** a personal record set in the month, **When** the coach opens the overview, **Then** "Personal records this month" lists the client, the exercise, the top set and the gain ("+5 kg").
5. **Given** the overview, **When** the coach taps a client, **Then** the client detail opens; its "Past blocks" lists the finished blocks with "N of M workouts", and a block opens its detail with "{client} finished this block. Workouts can no longer be logged.".
6. **Given** a coach without active clients or without logs in the month, **When** the coach opens the Progress tab, **Then** it says that no results are available yet.

---

### User Story 4 - The coach's recent activity (Priority: P4)

The coach's home shows the latest activities of the clients – logged workouts, comments on exercises, actual RPE ratings and exercise swaps – and opens the overview of all activity, newest first and grouped by period. An item opens the workout it belongs to.

**Why this priority**: Alternative flow 1b; it helps the coach follow the clients between check-ups, while the review card of `007` already leads to the workouts that need an answer.

**Independent Test**: As a client, log a workout with a comment, an actual RPE and a swap; as the coach, check the items on the home screen and in the overview and open one.

**Acceptance Scenarios**:

1. **Given** a client logged a workout with a comment on Deadlift, actual RPE 9 on another exercise and a swap, **When** the coach opens the home screen, **Then** "Recent activity" shows the latest items, e.g. "{client} commented on Deadlift" with the quoted comment, "{client} rated {exercise} RPE 9", "{client} swapped {exercise}" / "did {exercise} instead" and "{client} logged {workout}", each with the workout and the time.
2. **Given** the home screen, **When** the coach taps "See all" or "Show all activity (N)", **Then** the overview "Activity" lists all items of the last 30 days, newest first, under "This week", "Last week" and "Earlier".
3. **Given** an item, **When** the coach taps it, **Then** the review of the workout opens if it awaits or had a review (`007` FR-029), otherwise its summary.
4. **Given** no activity of any client in the last 30 days, **When** the coach opens the home screen, **Then** "Recent activity" is not shown.

---

### Edge Cases

- A block ends while the client is in its last week. It becomes finished on the day after its last day and moves to the Progress tab; the current block of `005` is the next one.
- A finished block without any log. It is listed with "0%" and "0 of N workouts completed".
- The coach edited a finished block's plan before it ended. The completion uses the workouts of the block as they are; logs of deleted workouts are not counted (`004` research R6).
- An exercise was swapped in some workouts. Its progress counts the sessions where it was performed, including swaps to it; the planned exercise that was swapped away has no session that day.
- An exercise is logged without weight or in time, distance or calories. The top set is the highest amount ("12 reps", "45 s"); the 1RM and "To goal" are not shown.
- An exercise is logged sometimes with and sometimes without weight (e.g. a pull-up with added weight). A top set with weight is compared with the earlier top sets with weight, one without weight with the earlier ones without weight; the gain of a record and the change of the period are shown only between top sets of the same kind. The chart and its header show the kind with more sessions in the period (with weight on a tie); every session stays in "Recent sessions" and in the count.
- An exercise has sets with more than 12 reps only. The 1RM is not shown, because the estimate is unreliable above 12 reps.
- The coach's goal is a cap instead of a goal weight. The line is "Cap {kg}" and "To goal" is not shown.
- Two sessions on the same day. Both are points; the chart keeps their order.
- A workout logged by the coach for the client. It counts as the client's workout in every statistic but creates no activity for the coach (FR-024).
- A client stops being an active client. The client disappears from the coach's overview and activity; their past data is refused to the coach (`004` research R9).
- The coach's own training. It is not part of the coach's overview, the completion by client or the activity.
- Another coach or another client asks for the history or the progress. The system refuses it.

## Requirements *(mandatory)*

### Functional Requirements

**The client's Progress tab and finished blocks**

- **FR-001**: The client's Progress tab MUST show "All completed plans" with the number of workouts done in finished blocks, the number of finished blocks and the average completion, and "Since {month year}" of the first finished block.
- **FR-002**: A block MUST count as finished from the day after its last day (`004` research R4); the completion of a block is its logged workouts divided by its planned workouts (workouts per week × weeks), rounded to whole percent; the average completion is the sum of logged divided by the sum of planned workouts of all finished blocks.
- **FR-003**: The Progress tab, the only place where the client reaches finished blocks, MUST list them, the newest first, each with its name, "{start} – {end} · N weeks", the completion in percent with a bar and "N of M workouts completed".
- **FR-004**: Without a finished block, the Progress tab MUST say that no results are available yet (2a).
- **FR-005**: The detail of a finished block MUST show "Completed", the name, the dates and weeks, the completion ring with "{done} / {planned}", and the weeks newest first, each with "Week N", its dates, "N of M" and a check when every workout of the week was done.
- **FR-006**: A week of a finished block MUST expand to its workouts with the day they were completed or "Not completed"; a completed workout MUST open its summary (`006` FR-021, including the check-in) and, for the coach, its review when it awaits or had one (`007` FR-029).
- **FR-007**: A finished block MUST be read-only: no workout can be started, logged or logged by the coach, and the block detail MUST say "This block is finished. Workouts can no longer be logged." (for the coach "{client} finished this block. Workouts can no longer be logged.").

**Progress of an exercise**

- **FR-008**: The progress of an exercise MUST be offered from the trend icon of an exercise in the client's workout preview (`005`) and workout in progress (`006`), from the exercise results opened from the summary (`006`, changed by `013` FR-006), and for the coach in the workout editor and the adjustment of a copied block (`004`), when logging for a client (`006`) and from the exercise results opened in the workout review (`007`, changed by `013` FR-006).
- **FR-009**: The progress MUST show the exercise with its label and prescription, the period switch "1M", "3M", "6M", "All" (3M selected), the latest top set with its date and sets and the change since the first session of the period, and a chart of the top set of each session in the period with the coach's goal or cap of the current plan and the starts of blocks.
- **FR-010**: The top set of a session MUST be the set with the highest weight, ties by more repetitions; without weights, or for time, distance and calories, the set with the highest amount. The estimated 1RM MUST be computed from the heaviest set with weight and at most 12 repetitions as weight × (1 + repetitions / 30), rounded to whole kilograms; "To goal" MUST be the goal weight minus the latest top set weight; when the latest top set is above the goal, the tile MUST show the difference as "Over goal" instead; neither is shown for a cap or without a goal.
- **FR-011**: The progress MUST show the number of sessions in the period and "Recent sessions" with the date, the sets and actual RPE and the top set, a personal record marked "PR": a top set heavier than every earlier top set of the exercise of that client (for exercises without weight, a higher amount).
- **FR-012**: Tapping a point MUST show that session's top set, date and sets in the header; without sessions the sheet MUST say that there are no sessions yet. The progress counts the sessions in which the exercise was performed, including swaps to it.

**The coach's overview**

- **FR-013**: The coach's Progress tab MUST show for the current calendar month "Workouts done" in percent with "{done} of {planned} planned workouts this month", "Active clients" and "New PRs".
- **FR-014**: The planned workouts of the month MUST be the workouts of the block weeks that start in the month for each active client; the done workouts the logs in those weeks.
- **FR-015**: "Workouts per week" MUST show the number of workouts logged by all active clients in each of the last six calendar weeks (Monday to Sunday), the current week marked as in progress, with "This week is still in progress.".
- **FR-016**: "Completion by client" MUST list every active client with planned workouts in the month with "{done} of {planned} workouts · {weeks} weeks" and the percentage, ordered from the highest completion; the bar is `accent/primary` from 80 %, `status/warning` from 50 % and `status/danger` below 50 % (Figma 202:12288).
- **FR-017**: "Personal records this month" MUST list the personal records (FR-011) set in the month by active clients, the newest first, with the client, "{exercise} · {weight} kg × {reps}" or "{reps} reps", and the gain over the previous record.
- **FR-018**: Tapping a client in the overview MUST open the client detail (`004`); the client detail MUST list "Past blocks" with the name, "{start} – {end} · {done} of {planned} workouts", newest first, and a past block MUST open its detail (FR-005 – FR-007).
- **FR-019**: The coach's overview MUST cover only the coach's active clients, not the coach's own training.
- **FR-020**: Without active clients or without planned workouts in the month, the coach's Progress tab MUST say that no results are available yet.

**Recent activity of the coach**

- **FR-021**: The coach's home MUST show "Recent activity" with the latest four activities of the active clients and "Show all activity (N)" when there are more; "See all" and the button MUST open the overview "Activity".
- **FR-022**: Activities MUST be: a logged workout ("{client} logged {workout}"), a comment on an exercise ("{client} commented on {exercise}" with the quoted comment), an actual RPE ("{client} rated {exercise} RPE {n}") and a swap ("{client} swapped {exercise}" / "did {exercise} instead"), each with the workout name and the day and time the workout was saved.
- **FR-023**: The overview "Activity" MUST list the activities of the last 30 days, newest first, under "This week", "Last week" and "Earlier".
- **FR-024**: Workouts logged by the coach and the coach's own training MUST NOT create activities for the coach.
- **FR-025**: Tapping an activity MUST open the workout review when the workout awaits or had a review (`007` FR-029), otherwise the workout summary.
- **FR-026**: Without an activity in the last 30 days the home MUST NOT show "Recent activity".

**Access, data and errors**

- **FR-027**: A client MUST read only their own history and progress; a coach MUST read only the history and progress of their active clients. Every other request MUST be refused (constitution III).
- **FR-028**: Viewing the history and progress MUST NOT change any data (UC06 postconditions).
- **FR-029**: If an overview, a block or the progress of an exercise cannot be loaded, the app MUST report it and offer a retry (2b).
- **FR-030**: Check-in answers shown in the summaries of past workouts are health data and MUST NOT appear in application logs (constitution III).

### Key Entities

- **Finished block** (`004`): a training block after its last day, with its planned and logged workouts.
- **Session of an exercise**: a logged exercise of a workout log (`006`) with its date, sets, actual RPE and top set.
- **Personal record**: a session whose top set is heavier (or higher) than every earlier top set of the same exercise of the client.
- **Activity**: a logged workout, a comment, an actual RPE or a swap of a client's log entry, derived from the logs of `006`; not stored separately.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Client – Progress | 131:9679 | US1 | "Since {month year}" / "Progress"; hero "All completed plans" with "workouts done", "blocks finished", "avg. completion"; "Completed plans" cards with the icon, name, "{dates} · N weeks", percent, bar and "N of M workouts completed". |
| Client – Progress – empty | 384:15337 | US1 | "Your results" / "Progress"; "No results yet" / "Your progress shows up here once you finish your first block." |
| Block detail – past block | 132:9991 | US1 | "Completed", name, "{dates} · N weeks", ring "88%" / "21 / 24"; "Weeks" with "W6", "Week 6", dates, "4 of 4" with a check or "3 of 4"; "This block is finished. Workouts can no longer be logged.". |
| Block detail – past block, week expanded | 384:15619 | US1 | The week card expanded to its workouts with "Mon, Oct 19" or "Not completed", as the past weeks of the current block (132:9719). |
| Exercise progress sheet | 278:13038 | US2 | "Progress"; exercise with label and prescription; "1M" "3M" "6M" "All"; "Top set weight" "{kg} kg", "{date} · {sets}", "+17.5 kg"; chart with "Goal", block starts, legend "Top set" "Goal 80 kg" "New block"; tiles "Est. 1RM", "Sessions", "To goal" (or "Over goal" above the goal, FR-010); "Recent sessions" with "PR"; "Heaviest completed set per workout. Tap a point on the chart to see that session.". |
| Exercise progress – no sessions | 384:15914 | US2 | The exercise card; "No sessions yet" / "The progress shows up after the first workout with this exercise." |
| Exercise progress – without weight | 384:16056 | US2 | "Top set" "10 reps", "+2 reps", the amount on the axis, no goal line, only "Sessions"; "Best completed set per workout. Tap a point on the chart to see that session." |
| Entry points (trend icon, exercise rows) | 261:12903, 259:12993, 261:13140, 259:12579, 154:11383, 261:13316, 261:13761 | US2 | The trend icon of an exercise; the chevrons of the summary's top sets and the review's other exercises. |
| Coach – Progress | 202:12288 | US3 | "Your clients · {month}" / "Progress"; hero "Workouts done" "82%" "46 of 56 planned workouts this month" with the ring; tiles "Active clients", "New PRs" ("Videos reviewed" belongs to UC08); "Workouts per week" bars with the dates and "This week is still in progress."; "Completion by client"; "Personal records this month". The export icon belongs to UC07. |
| Coach – Progress – empty | 384:15431 | US3 | "No results yet" / "Results show up here once your clients have workouts planned this month." |
| Coach – Client detail – past blocks | 421:16312 | US3 | "Past blocks" with the name and "{dates} · N of M workouts". |
| Coach – Past block | 150:11230 | US3 | As 132:9991 with "{client} finished this block. Workouts can no longer be logged." and "{dates} · N of M workouts". |
| Coach – Home (recent activity) | 148:10660 | US4 | "Recent activity", "See all", four items, "Show all activity (N)". |
| Coach – All activity | 148:10875 | US4 | "Activity"; "This week" with items: icon tile, "{client} commented on {exercise}" with the quoted comment, "{client} rated {exercise} RPE {n}", "{client} swapped {exercise}" / "did {exercise} instead". The video items and the filter belong to UC08 and Out of Scope. |
| Coach – activity "logged a workout" | 384:16366 | US4 | "{client} logged {workout}" / "{day, time} · N exercises" with the check icon. |

**Figma components used**: Tab bar (Progress), Button (Secondary), chips, Set row, `icon/*` and the components of `004`–`007`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A client finds the completion of their last finished block from the home screen in under 15 seconds.
- **SC-002**: A user opens the progress of an exercise from the summary in one tap and reads the latest top set and the 1RM within 10 seconds.
- **SC-003**: The completion, the 1RM and the personal records are exactly as defined in FR-002, FR-010 and FR-011; verified by unit tests with known values (constitution VII).
- **SC-004**: Every request for another client's or another coach's client's history or progress is refused; verified by authorization tests for each endpoint.
- **SC-005**: 4 of 5 test participants who are coaches find which client completed the fewest planned workouts this month without help.

## Assumptions

- The Progress tab of the client is the entry to finished blocks; the Workouts tab keeps showing the current and the next block (`005`).
- The completion counts logs per workout and week as in `005`/`006` (one log per workout and week).
- The estimate of the one-repetition maximum uses the Epley formula, a common estimate for sets of up to about 12 repetitions.
- A personal record compares top sets of the same library exercise across all blocks of the client; the first session of an exercise is not a record.
- The chart of the exercise progress uses the coach's goal or cap of the plan from which the progress was opened; without a plan context (e.g. from the summary of a past block) it uses the latest prescription of the exercise in the client's blocks.
- "Workouts per week" uses calendar weeks from Monday, independent of the individual block weeks.
- The coach's overview of the month counts block weeks that start in the month, so that every block week belongs to exactly one month.
- Recent activity is derived from the logs; ratings mean the actual RPE of `006`.
