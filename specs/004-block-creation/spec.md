# Feature Specification: Creating and Editing a Training Block

**Feature ID**: `004-block-creation`

**Created**: 2026-11-26

**Status**: Draft

**Input**: Creating and editing a training block according to use case UC02 (full text in `docs/use-cases/UC02.md`). From the client detail, the coach creates a new block for an active client, either empty or as a copy of the client's previous block, sets the block name, start date (after the current block ends) and length in weeks, adds the workouts the client repeats every week and fills each workout with exercises from the exercise library (search, browse by type, filter by type and muscle group). Each exercise has sets and reps or another unit (seconds, minutes, meters, kilometers, calories), an RPE value or range, a target or maximum weight, and a note for the client; exercises can be linked into supersets with a number of rounds and every exercise is performed in each round; exercises collapse to a summary, supersets are collapsed by default. The coach edits an existing block (block data, workouts, weeks overview with completion), replaces or deletes exercises (7a), and, when copying, adjusts the copied values in an adjustment overview (3a). Errors: a block without a name or without a workout is not saved (9a); an exercise in a superset must have one set per round (9b). The block can also be created from the coach home for a client whose block is ending. Exercise alternation within supersets is deferred (`docs/use-cases/deferred.md`). Viewing exercise progress (UC06), logging (UC04) and the client's view of the block (UC03) are other use cases. Builds on `001` (accounts), `002` (client list, active clients) and `003` (own training: the coach can be their own client).

**Use cases**: UC02

## Clarifications

### Session 2026-11-26

- Q: Where does the content of the exercise library come from? → A: A curated list of exercises prepared for the application, matching the types and muscle groups in Figma. It is a data insert kept apart from the schema scripts and run only when explicitly enabled (the `dev` profile); constitution 1.5.0, Technical Constraints.
- Q: From where does a coach with own training open their own client detail, given that the "(you)" item switches to client mode (UC09 1a)? → A: The "(you)" row gets a "Plan" action that opens the coach's own client detail; tapping the row itself keeps switching to client mode.
- Q: How are the states missing in Figma handled? → A: They are designed in Figma from the existing components and tokens and referenced in the UI Reference.
- Q: What happens when the coach leaves the new block form or the block editor with unsaved changes? → A: A confirmation dialog asks whether to discard the changes (in the style of the discard workout alert, Figma 146:10576); without changes the coach leaves directly.
- Q: How is the number of workouts left colored in "Needs attention"? → A: Red (`status/danger`) for 2 or fewer workouts left, orange (`status/warning`) for 3 or 4; the Figma badges with 2 left were changed to red accordingly.
- Q: What happens to the sets of superset exercises when the coach changes the number of rounds? → A: All exercises of the superset get the new number of sets; a mismatch (9b) can only arise when the coach changes the sets of a single exercise or in the adjustment overview of a copy.

## Use Case Coverage *(mandatory)*

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC02 | Trigger – new block from the client detail | US1 | FR-001, FR-002, FR-003 |
| UC02 | Trigger – new block from the home screen for a client whose block is ending | US6 | FR-040, FR-041 |
| UC02 | Preconditions – logged-in coach, collaboration established, exercises in the library | US1 | FR-001, FR-004, FR-010 |
| UC02 | Main success scenario, steps 1–3 – new block, choice between copy and empty block | US1, US5 | FR-005, FR-006 |
| UC02 | Main success scenario, steps 4–5 – block form with the client and the start date prefilled; name, start date, length | US1 | FR-007, FR-008, FR-009 |
| UC02 | Main success scenario, step 6 – workout name, exercises from the library by search, type or filter | US1 | FR-010 – FR-014 |
| UC02 | Main success scenario, step 7 – sets and reps or another unit, RPE, weight target, note; collapsing exercises | US1 | FR-015 – FR-020 |
| UC02 | Main success scenario, step 7 – supersets with a number of rounds, collapsed by default | US2 | FR-021 – FR-024 |
| UC02 | Main success scenario, steps 8–10 – all workouts, confirmation, saving and assignment | US1 | FR-025, FR-026, FR-027 |
| UC02 | 1a – editing an existing block, overview of weeks with completion | US3 | FR-028 – FR-032 |
| UC02 | 3a – copying the previous block and the adjustment overview | US5 | FR-035 – FR-039 |
| UC02 | 7a – replacing or deleting an exercise | US4 | FR-033, FR-034 |
| UC02 | 9a – block without a name or without a workout | US1 | FR-026 |
| UC02 | 9b – number of sets does not match the number of superset rounds | US2 | FR-024 |
| UC02 | Postconditions – block saved and assigned to the client; on failure no block is created and an existing block stays unchanged | US1, US3 | FR-027, FR-032 |

### Out of Scope

- Exercise alternation within a superset (two-level superset, former 7b) – deferred (`docs/use-cases/deferred.md`).
- Viewing the client's progress of results in an exercise (UC02 step 7, the "Last: …" line and the progress chip in Figma) – UC06.
- Showing the block to the client: the client's home screen, workout overview and workout preview (UC02 postcondition "displayed in the client's workout overview") – UC03. Until UC03 exists, the client's home stays in the state without a scheduled block, also for a coach in client mode (`003`).
- Weekly completion based on logged workouts (UC02 1a.2) – the data comes from UC04. Until UC04 exists, every workout is counted as not completed.
- In the client detail: "This week" with workout completion and the "Log" action (UC04, UC06), "Past blocks" (UC06), the message and export buttons (UC05, UC07), the "more" menu.
- On the coach home: the review card, recent activity, the notification bell (UC05, UC06, UC08).
- Deleting a workout from a block, reordering workouts or exercises, deleting a block – not in UC02.
- Editing a finished block – finished blocks are read-only (constitution, principle II).
- Creating, editing or deleting exercises in the library, and the exercise library screen in the coach profile – not in any use case.
- Units other than kilograms for weight (the unit setting in the profile) – not in any use case.

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP04 | Multi-week training plan with prescribed sets and supersets | FR-001, FR-002, FR-007, FR-008, FR-009, FR-010, FR-011, FR-011a, FR-012, FR-013, FR-014, FR-015, FR-016, FR-017, FR-018, FR-019, FR-020, FR-021, FR-022, FR-023, FR-024, FR-025, FR-026, FR-027, FR-028 |
| FP05 | Changing a plan at any time; new plan from a copy | FR-003, FR-005, FR-006, FR-029, FR-030, FR-031, FR-032, FR-032a, FR-033, FR-034, FR-035, FR-036, FR-037, FR-038, FR-039, FR-040, FR-040a, FR-041 |
| FP15 | Coach's own training | FR-042, FR-043 |
| NP02 | Access only to own data / own clients, checked on the server | FR-004 |
| NP12 | No loss of entered values on failure, retry | FR-027 |
| NP14 | Automated tests of domain rules and authorization | SC-004 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Create an empty block with workouts and exercises (Priority: P1)

The coach opens an active client from the client list and sees the client detail with the client's current block (if any) and the "New block" button. They choose "New block", then "Start from scratch". The block form shows the client, the start date the day after the client's last block ends (or today if the client has no block) and a length of 4 weeks. The coach names the block, adjusts the start date and the length, and adds a workout: a name and exercises chosen from the library by searching, by browsing by exercise type, or with a filter by type and muscle group. For each exercise they set the number of sets, the reps or another unit (seconds, minutes, meters, kilometers, calories), an RPE value or range in a small window, a goal or maximum weight and a note for the client. Exercises can be collapsed to a one-line summary. The coach adds all the workouts the client repeats every week and confirms "Create block". The block is saved and assigned to the client.

**Why this priority**: This is the main success scenario of UC02; without it no client can be given a plan and the rest of the application has nothing to show.

**Independent Test**: As a coach with an active client, create a block with two workouts and several exercises using search, type browsing and the filter, confirm it, and check that the client detail shows it as the current or upcoming block with the entered values.

**Acceptance Scenarios**:

1. **Given** a coach with an active client, **When** they open the client from the client list, **Then** the client detail shows the client's name, the current block (or that none is planned) and the "New block" button.
2. **Given** a client without any block, **When** the coach chooses "New block", **Then** the block form opens directly in the empty state, with the client, today as the start date and 4 weeks as the length.
3. **Given** a client whose last block ends on Dec 13, **When** the coach starts an empty block, **Then** the start date is Dec 14 and an earlier date cannot be chosen.
4. **Given** the block form, **When** the coach adds a workout, enters "Full body strength" and adds exercises from a search for "dead", from the "Compound" type and from a filter "Compound" + "Hamstrings, Glutes", **Then** the workout lists the chosen exercises in the order they were added.
5. **Given** an exercise in a workout, **When** the coach sets 3 sets × 1–3 reps, RPE 7–9, a maximum weight of 180 kg and a note, **Then** the collapsed exercise shows "3 × 1–3 reps · RPE 7–9 · Cap 180 kg · note".
6. **Given** an exercise, **When** the coach changes the unit to seconds and enters 45, **Then** the summary shows "3 × 45 s".
7. **Given** the RPE window, **When** the coach enters 8 in "From" and leaves "To" empty, **Then** the exercise shows "RPE 8".
8. **Given** a block without a name or without any workout, **When** the coach confirms it, **Then** the block is not saved and the missing data is pointed out (9a).
9. **Given** a complete block, **When** the coach confirms "Create block", **Then** the block is saved, assigned to the client and shown in the client detail; the client's other blocks are unchanged.
10. **Given** saving fails (e.g., no connection), **When** the coach confirms, **Then** no block is created, everything entered stays in the form and the coach can try again.

---

### User Story 2 - Link exercises into supersets (Priority: P2)

In a workout, the coach links adjacent exercises into a superset with a number of rounds. Every exercise of the superset is performed in each round, so each must have exactly one set per round. Superset exercises are numbered 1a, 1b, 1c and collapsed by default; the coach can expand any of them, change the number of rounds, or unlink the superset.

**Why this priority**: Supersets are part of step 7 and of most strength programs in the interviews, but a block without them is already usable.

**Independent Test**: In a new workout, link three exercises into a superset with 4 rounds, give them 4 sets each, save the block and check the numbering, the collapsed state and that a mismatch in sets is refused.

**Acceptance Scenarios**:

1. **Given** two adjacent exercises, **When** the coach chooses "Link as superset" between them, **Then** they form one superset labeled "Superset · N rounds" and are numbered 1a, 1b; the following exercises are renumbered.
2. **Given** a superset, **When** the coach adds the next adjacent exercise to it, **Then** it becomes 1c of the same superset.
3. **Given** a workout opened in the editor, **When** it contains supersets, **Then** the superset exercises are collapsed and the other exercises are expanded.
4. **Given** a superset with 4 rounds, **When** the coach changes the number of rounds to 3, **Then** the label shows "Superset · 3 rounds" and every exercise of the superset has 3 sets.
5. **Given** a superset with 4 rounds and an exercise in it with 3 sets, **When** the coach confirms the block, **Then** the block is not saved and the exercise is pointed out with the mismatch (9b).
6. **Given** a superset, **When** the coach chooses "Unlink", **Then** its exercises become separate exercises with their values unchanged.

---

### User Story 3 - Edit an existing block (Priority: P3)

From the client detail, the coach opens the client's current or upcoming block. The block editor shows the block data, the workouts and an overview of the weeks with their dates and completion. The coach changes the block data or opens a workout and changes its exercises, then confirms the changes.

**Why this priority**: Alternative flow 1a; the interviews showed that plans are continuously adapted, but it builds on a block created in US1.

**Independent Test**: Open an existing block, rename it, extend it by one week, change the sets of one exercise and add an exercise, confirm, and check the client detail and the reopened block.

**Acceptance Scenarios**:

1. **Given** a client with a current block, **When** the coach opens it from the client detail, **Then** the editor shows the name, client, start date, length, the workouts with their exercise and superset counts, and one row per week with its dates and "done of planned" workouts; weeks after the current one are marked "Upcoming".
2. **Given** the editor, **When** the coach opens a workout, changes values and confirms the workout and then the block, **Then** the changes are saved.
3. **Given** the editor with unsaved changes, **When** the coach leaves it, **Then** a dialog asks whether to discard the changes; after discarding, the block stays unchanged, after cancelling the coach stays in the editor.
4. **Given** a current block in week 3, **When** the coach tries to shorten it to 2 weeks or to change its start date, **Then** this is not possible.
5. **Given** an upcoming block that has not started, **When** the coach changes its start date to a later day that does not overlap another block, **Then** the change is saved.
6. **Given** saving the changes fails, **When** the coach confirms, **Then** the block stays as it was before, the changes stay in the editor and the coach can try again.

---

### User Story 4 - Replace or delete an exercise (Priority: P4)

In the workout editor, the coach opens the menu of an exercise and replaces it with another exercise from the library, keeping its sets, reps, RPE and note, or deletes it after confirming a warning that its sets, RPE targets and note will be deleted too.

**Why this priority**: Alternative flow 7a; it saves the coach from re-entering values, but a coach can achieve the same by adding and removing exercises.

**Independent Test**: Replace a squat with a front squat and check that the values stayed; delete an exercise, first cancel and then confirm the dialog.

**Acceptance Scenarios**:

1. **Given** an exercise with values, **When** the coach chooses "Replace exercise" and picks another exercise, **Then** the new exercise takes its place with the same sets, reps, unit, RPE, weight target and note.
2. **Given** an exercise, **When** the coach chooses "Delete exercise", **Then** a dialog warns that the exercise will be removed including its sets, RPE targets and note.
3. **Given** the delete dialog, **When** the coach cancels, **Then** nothing changes; **When** they confirm, **Then** the exercise is removed and the remaining exercises are renumbered.
4. **Given** an exercise in a superset of two, **When** it is deleted, **Then** the remaining exercise is no longer a superset.

---

### User Story 5 - Copy the previous block and adjust it (Priority: P5)

When creating a new block for a client who already has a block, the coach chooses "Copy previous block". The new block contains all workouts, exercises, sets, RPE, weight targets and notes of the client's latest block, with the name suggested as a continuation. In the adjustment overview the coach goes through the workouts and, for each exercise, shifts the weight, RPE, sets or reps, replaces the exercise, removes it, or adds new exercises; the overview shows the new values and how many changes were made. The changes apply only to the new block.

**Why this priority**: Alternative flow 3a; it speeds up the most common case of progressing a client from block to block, but US1 already covers creating blocks.

**Independent Test**: For a client with a block, copy it, add 5 kg to one exercise, replace another, add a new one, create the block and check that the new block has the adjusted values and the previous block is unchanged.

**Acceptance Scenarios**:

1. **Given** a client with a block "Strength Foundations" of 6 weeks and 4 workouts, **When** the coach chooses "New block", **Then** the sheet offers "Copy previous block" with "Strength Foundations · 6 weeks · 4 workouts" and "Start from scratch".
2. **Given** the coach copies the block, **When** the new block form opens, **Then** it shows the note "Copied from Strength Foundations…", the name "Strength Foundations II", the start date after the latest block ends, 6 weeks and the 4 copied workouts.
3. **Given** the adjustment overview, **When** the coach adds +5 kg to Deadlift with a cap of 180 kg, **Then** the exercise shows "New: … · Cap 185 kg" and the change counter increases.
4. **Given** an exercise without changes, **When** the overview is shown, **Then** the exercise shows "No change".
5. **Given** the overview, **When** the coach replaces Pull-up with Chin-up, **Then** Chin-up shows "Replaces Pull-up" and keeps the copied values.
6. **Given** the overview, **When** the coach adds Hip thrust, **Then** it appears under "New in this block" with its own values.
7. **Given** the adjusted copy, **When** the coach creates the block, **Then** the new block has the adjusted values and the copied block is unchanged.

---

### User Story 6 - Create a block from the home screen for a client whose block is ending (Priority: P6)

On the coach home, the "Needs attention" section lists clients whose block has ended with nothing planned after it, or who have 4 or fewer workouts left in their block. Each row has a "Create plan" action that starts a new block for that client.

**Why this priority**: The second trigger of UC02; it helps the coach not to forget a client, but every block can also be created from the client detail.

**Independent Test**: With one client whose block ended and nothing is planned and one client in the last week of a block, open the coach home, check both rows and create a block from one of them.

**Acceptance Scenarios**:

1. **Given** a client whose block ended on Nov 15 and who has no later block, **When** the coach opens the home screen, **Then** the client is listed with "Block ended Nov 15 · nothing planned" and "0 left".
2. **Given** a client in the last week of a block ending Nov 22 with 2 workouts not completed, **When** the coach opens the home screen, **Then** the client is listed with "Last week · block ends Nov 22" and "2 left" in red (`status/danger`).
3. **Given** a client with 3 workouts left and no next block, **When** the coach opens the home screen, **Then** "3 left" is shown in orange (`status/warning`).
4. **Given** a listed client, **When** the coach chooses "Create plan", **Then** the new block flow starts for that client as from the client detail.
5. **Given** a client whose next block is already planned, **When** the coach opens the home screen, **Then** the client is not listed.

---

### Edge Cases

- The coach adds the same exercise twice to one workout. Both are kept as separate exercises.
- The library search finds nothing. The sheet shows that no exercise matches and keeps the search text.
- The filter is set so that no exercise matches. The confirm button shows "Show 0 exercises" and the list is empty.
- The coach links an exercise that is already in a superset with the next exercise. The next exercise joins that superset.
- A superset exercise is replaced. The replacement stays in the superset with the same values.
- The coach changes the unit of an exercise from reps to seconds. The reps value stays and is interpreted in the new unit.
- RPE "From" is greater than "To". The window does not accept it.
- A reps range is entered from high to low (e.g., 8–6). It is not accepted.
- The coach edits a block while it is running. Changes apply to the current and later weeks; workouts already completed keep what was prescribed when they were completed (constitution, principle II; recorded by UC04).
- The coach opens the client detail of a client whose invite is still pending. Invited clients are not active, so they have no client detail and no block can be created for them.
- Two blocks of one client would overlap. The start date cannot be set inside another block of the client.
- A client account tries to create or change a block. The system refuses it.
- The coach loses the connection while building a block. Nothing is saved until the coach confirms; the entered data stays in the form while the coach is on the block screens.

## Requirements *(mandatory)*

### Functional Requirements

**Client detail and starting a block**

- **FR-001**: Choosing an active client in the client list MUST open the client detail with the client's avatar and name, the current block (name, "Week N of M", date range and weeks progress) or that no block is planned, the upcoming block if one exists, and the "New block" button. Invited clients MUST NOT open a client detail.
- **FR-002**: The client list MUST show for each active client with a current block the block name and "Week N of M", and for a client without one that nothing is planned.
- **FR-003**: Choosing the current or upcoming block in the client detail MUST open it in the block editor (US3).
- **FR-004**: Blocks MUST be created and changed only by the coach of the client, for their own active clients (and for themselves with own training, see FR-042); a client account MUST NOT create or change blocks.
- **FR-005**: For a client who has at least one block, "New block" MUST offer "Copy previous block" (with the latest block's name, length and number of workouts) and "Start from scratch"; for a client without a block it MUST open the empty block form directly.
- **FR-006**: The "previous block" MUST be the client's block with the latest start date.

**Block form**

- **FR-007**: The block form MUST show the client (not editable), the name (placeholder "Untitled block"), the start date and the length in weeks with a stepper.
- **FR-008**: The start date MUST be prefilled with the day after the client's latest block ends, or today if the client has no block, and MUST NOT be set to a day inside another block of the client or to a day in the past.
- **FR-009**: The length MUST default to 4 weeks for an empty block and MUST be between 1 and 16 weeks. Week 1 starts on the start date and every week has 7 days.

**Exercise library**

- **FR-010**: The exercise library MUST contain exercises, each with a name, one exercise type (Compound, Isolation, Calisthenics, Conditioning, Power, Mobility), equipment, the target muscles and one or more muscle groups (Chest, Back, Shoulders, Biceps, Triceps, Quads, Hamstrings, Glutes, Calves, Core, Full body). The content is a curated list prepared for the application, loaded only where the data insert is enabled (Clarifications).
- **FR-011**: The "Add exercise" sheet MUST show a search field, a filter button and "Browse by type" with each type, its description and the number of its exercises.
- **FR-011a**: If the library cannot be loaded (e.g., no connection), the sheet MUST show "Can't load exercises. Check your connection and try again." and allow retrying.
- **FR-012**: Search MUST find exercises whose name contains the entered text, ignoring letter case, and show the number of results and, for each, its name, type, equipment and muscles.
- **FR-013**: The filter MUST allow selecting several types and several muscle groups; an exercise matches when it has any selected type (or no type is selected) and any selected muscle group (or no group is selected). The confirm button MUST show the number of matching exercises ("Show N exercises"); "Reset" clears the selection.
- **FR-014**: Choosing an exercise MUST add it to the end of the workout with default values (3 sets × 10 reps, no RPE, no weight, no note).

**Exercise values**

- **FR-015**: Each exercise MUST have a number of sets (1–20) and an amount per set in one unit: repetitions (reps), seconds (s), minutes (min), meters (m), kilometers (km) or calories (kcal). The amount MUST be a positive number or a range from–to with from lower than to.
- **FR-016**: Each exercise MAY have an RPE: a whole number 1–10 or a range from–to with from lower than to, entered in a window with "From", "To", "Clear" and "Done"; an empty "To" means a single value.
- **FR-017**: Each exercise MAY have a weight in kilograms, either as a goal ("Goal") or as a maximum ("Cap").
- **FR-018**: Each exercise MAY have a note for the client of at most 500 characters.
- **FR-019**: Each exercise in the editor MUST be collapsible and expandable; a collapsed exercise MUST show the summary "sets × amount unit · RPE · Goal|Cap N kg · note", omitting parts that are not set.
- **FR-020**: A workout MUST have a name (at most 100 characters) and at least one exercise before it can be confirmed.

**Supersets**

- **FR-021**: The coach MUST be able to link adjacent exercises into a superset and add the next adjacent exercise to an existing superset; an exercise joining a superset gets one set per round. Exercises of a superset are numbered with the same number and letters (1a, 1b, …), other exercises with numbers.
- **FR-022**: A superset MUST have a number of rounds (1–20) that the coach can change; when created, it MUST default to the number of sets of its first exercise. Changing the number of rounds MUST set the number of sets of every exercise of the superset to the new number of rounds.
- **FR-023**: Superset exercises MUST be collapsed by default; "Unlink" MUST turn the superset back into separate exercises with unchanged values.
- **FR-024**: A block MUST NOT be saved while any exercise of a superset has a number of sets different from the superset's rounds; the system MUST point out the exercise and the superset (9b).

**Saving**

- **FR-025**: A block MUST contain the workouts the client completes every week of the block, each once a week in any order.
- **FR-026**: A block MUST NOT be saved without a name (at most 100 characters) or without at least one workout; the system MUST point out what is missing (9a).
- **FR-027**: Confirming a valid new block MUST save it and assign it to the client in one step; if saving fails, no block MUST be created, all entered data MUST stay in the form and the coach MUST be able to retry.

**Editing a block**

- **FR-028**: The block editor MUST show the block data, the workouts (each with its number of exercises and supersets), "Add workout" and the weeks of the block, each with its number, date range and "done of planned" workouts; weeks after the current week MUST be shown as "Upcoming".
- **FR-029**: The coach MUST be able to change the name and the length of a current or upcoming block, and the start date only of an upcoming block; the length of a current block MUST NOT be shorter than its current week.
- **FR-030**: The coach MUST be able to add workouts and change the exercises of existing workouts (add, change values, supersets, replace, delete).
- **FR-031**: Changes to a block MUST apply to its current and later weeks; what a client logged in earlier weeks MUST NOT change.
- **FR-032**: Changes MUST be saved only when the coach confirms them; leaving the editor without confirming, or a failed save, MUST leave the block unchanged.
- **FR-032a**: Leaving the new block form, the block editor or the workout editor with unsaved changes MUST ask for confirmation to discard them; cancelling keeps the coach in the form with the changes. Without changes, the coach leaves directly.

**Replacing and deleting exercises**

- **FR-033**: The exercise menu MUST offer "Replace exercise" and "Delete exercise". Replacing MUST keep the sets, amount and unit, RPE, weight and note and keep the exercise in its superset.
- **FR-034**: Deleting MUST ask for confirmation with the warning that the sets, RPE targets and note for the client will be deleted too; after deleting, a superset with a single remaining exercise MUST become a separate exercise.

**Copying a block**

- **FR-035**: Copying MUST create a new block form with all workouts, exercises, supersets, sets, amounts, units, RPE, weights and notes of the previous block, the same length, the start date by FR-008 and the name suggested as the previous name with " II" (or the next Roman numeral if it already ends with one).
- **FR-036**: The adjustment overview MUST show the exercises of one workout at a time with a switch between workouts, and for each exercise its copied values and controls to shift the weight (by 2.5 kg), RPE (by 1), sets (by 1) and the amount (by 1 unit step), to replace it and to remove it.
- **FR-037**: For each exercise, the overview MUST show the resulting values ("New: …") or "No change", a replaced exercise MUST show which exercise it replaces, and added exercises MUST be listed under "New in this block".
- **FR-038**: The copied block form MUST show the number of changes made in the overview.
- **FR-039**: Changes made to a copy MUST NOT change the previous block.

**Coach home**

- **FR-040**: The coach home MUST list, under "Needs attention", active clients whose latest block has ended ("Block ended {date} · nothing planned") and clients whose current block has 4 or fewer workouts left and no later block ("Last week · block ends {date}" in the last week of the block, otherwise "Block ends {date}"), each with the number of workouts left and the "Create plan" action. The coach's own training is not listed there; it is shown on the "(you)" row and in the profile (FR-043).
- **FR-040a**: The number of workouts left MUST be shown in `status/danger` when it is 2 or fewer (including a block that has ended) and in `status/warning` when it is 3 or 4.
- **FR-041**: "Create plan" MUST start the new block flow for that client (FR-005).

**Own training**

- **FR-042**: A coach with own training MUST be able to create and edit their own blocks in the same way as for a client. The "(you)" row in the client list MUST have a "Plan" action that opens the coach's own client detail; tapping the row itself keeps switching to client mode (`003`, UC09 1a).
- **FR-043**: The profile "Mode" item and the "(you)" item in the client list MUST show the coach's own block as "{block name} · Week N of M" when one is current, otherwise "No block scheduled".

### Key Entities

- **Exercise (library)**: a movement the coach can prescribe: name, type, equipment, target muscles, muscle groups. Shared by all coaches; read-only in this feature.
- **Block**: a multi-week plan of one client, created by their coach: name, client, start date, length in weeks. Its status (upcoming, current, finished) follows from the dates. Blocks of one client do not overlap.
- **Workout**: a named part of a block the client completes once in every week of the block; an ordered list of planned exercises.
- **Planned exercise**: an exercise from the library placed in a workout with its prescription: number of sets, amount per set and unit, RPE value or range, weight goal or cap, note for the client, and optionally its superset.
- **Superset**: a group of adjacent planned exercises of one workout with a number of rounds; every exercise of the group has one set per round.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Coach – Client detail | 150:11041 | US1, US3 | Back, "Client"; avatar, name, "{block} · Week N of M"; "Current block" card with name, "Week N of M · {dates}", weeks progress, opens the block editor; "New block" button. "This week", "Log", note on logging, "Past blocks", message, export and more buttons belong to other UCs. |
| Coach – Client detail – no block | 333:13264 | US1 | Subtitle "No block planned"; card "Current block" / "No block planned" / "Create a block to give {name} a plan."; "New block". |
| Coach – Client detail – upcoming block | 333:13415 | US1, US3 | Below the current block a "Next block" card: "{block}" / "Starts {date} · N weeks" with a chevron, opens the block editor. |
| Coach – Clients (active rows) | 148:11061 | US1 | Active client row with "{block} · Week N of M" and a chevron, opens the client detail; the weeks progress bar under the row belongs to UC04/UC06. |
| Coach – New block sheet | 150:11426 | US1, US5 | "New block"; "For {name} · starts after {block} ends on {date}."; "START FROM": "Copy previous block" / "{block} · N weeks · N workouts", "Start from scratch" / "Empty block, build it yourself"; note "A copy keeps all workouts, exercises, sets, RPE and weight targets. You can change anything before creating it." |
| Coach – New block (empty) | 153:11358 | US1 | "New block", confirm; "BLOCK": Name ("Untitled block"), Client, Start date, Length stepper "N weeks"; "WORKOUTS EACH WEEK" empty state "No workouts yet. Add the workouts {name} should repeat every week."; "Add workout"; "Create block". |
| Coach – New block – missing data | 333:13654 | US1 | Name row in `status/danger` with "Add a name for the block." below the BLOCK card; workouts empty state with a danger border and "Add at least one workout." (9a). |
| Coach – Add workout | 153:11462 | US1 | "New workout", confirm; "Workout name" placeholder "e.g. Mobility & core"; chip "{block} · repeats every week"; "EXERCISES" empty state "No exercises yet" / "Add exercises from the library. You can set sets × reps, RPE and weight targets for each one."; "Add exercise". |
| Coach – Workout builder | 259:12579, 270:12954, 269:13383 | US1, US2 | "Edit workout"; name field; superset card "Superset · N rounds", "Unlink", rows 1a, 1b… with menu and expand; expanded exercise: "Sets × reps" fields with unit dropdown, "RPE range", "Goal (kg)" or "Cap (kg)", "Note for client" (placeholder "Add a note, e.g. tempo or cues…"); "Link as superset"; "Add exercise". The "Last: …" line and the progress chip belong to UC06. |
| Coach – Workout builder – rounds and weight | 334:13445 | US1, US2 | Superset header with "Rounds" stepper (− N +); weight label with the "Goal | Cap" switch. |
| Coach – Workout builder – superset mismatch | 415:16007 | US2 | Banner under the superset header "Each exercise needs one set per round."; the mismatching exercise in `status/danger` with "Set N sets to match N rounds, or change the rounds." (9b). |
| Coach – Add exercise | 149:11073 | US1 | "Add exercise"; "Search exercises"; filter button; "BROWSE BY TYPE": Compound "Multi-joint lifts · squat, deadlift, press", Isolation "One muscle at a time · curls, raises", Calisthenics "Bodyweight · pull-ups, dips, push-ups", Conditioning "Heart rate up · rower, bike, intervals", Power "Explosive · jumps, throws, cleans", Mobility "Range of motion · stretches, drills", each with a count. |
| Coach – Add exercise – search results | 149:11107 | US1 | Search text with clear button; "N RESULTS"; rows "{name}" / "{type} · {equipment} · {muscles}" with an add button. |
| Coach – Add exercise – no results | 334:14315 | US1 | "0 RESULTS"; empty state "No exercises match “{text}”." / "Try another name or clear the filters." |
| Coach – Exercise filters | 225:12527 | US1 | "Filter exercises", "Reset"; "EXERCISE TYPE" "N selected" with type chips; "MUSCLE GROUP" "N selected" with 11 chips; note "Pick several to widen the search. An exercise shows up if it matches any selected type and any selected muscle group."; "Show N exercises". |
| Coach – Unit menu | 149:11237 | US1 | "Repetitions (reps)", "Seconds (s)", "Minutes (min)", "Meters (m)", "Kilometers (km)", "Calories (kcal)" with the selected one checked. |
| Coach – RPE range | 271:13034 | US1 | "RPE range", "Scale 1–10"; "From", "To"; "Leave “To” empty for a single value, e.g. RPE 8."; "Clear", "Done". |
| Coach – Block builder | 153:11525 | US3 | "Edit block", confirm; "BLOCK" rows; "WORKOUTS EACH WEEK" rows "{workout}" / "N exercises · N supersets", "Add workout"; "The client completes each workout once per week, in any order."; "WEEKS": "W1" "Week 1 · {dates}" with "N of M" or "Upcoming". |
| Coach – Exercise menu | 255:12517 | US4 | "Replace exercise", "Delete exercise". |
| Coach – Replace exercise | 255:12569 | US4 | "Replace exercise"; card "Replacing" / "{exercise}" / "Sets, reps, RPE and note stay the same"; search, filter, browse by type. |
| Coach – Delete exercise dialog | 255:12549 | US4 | "Delete exercise?"; "{exercise} will be removed from this workout, including its sets, RPE targets and note for client."; "Delete exercise", "Cancel". |
| Coach – New block (copied) | 153:11194 | US5 | Note "Copied from {block}. Change anything before creating the block."; block rows; copied workouts; "ADJUST COPIED VALUES": "Adjust exercises" / "Change values, replace, remove or add exercises" with the "N changes" chip; "Shift weight, RPE, sets or reps for individual exercises. Everything else stays as copied."; "Create block". |
| Coach – Adjust copied values | 154:11383 | US5 | "Adjust exercises"; workout switch; "{workout} · N exercises"; exercise cards with "Replace", delete, expand; steppers "Weight kg", "RPE", "Sets", "Reps"; "New: …" or "No change"; "Replaces {exercise}"; "NEW IN THIS BLOCK" with "New" chip; "Add exercise"; "Replace, remove or add exercises, or shift their values. Changes only apply to the new block." The "Last: …" lines and progress chips belong to UC06. |
| Coach – Clients – own training with Plan | 334:14425 | US1 | "(you)" row with the "Self" chip and the "Plan" action (opens the coach's own client detail); tapping the row switches to client mode (`003`). |
| Coach – Discard changes dialog | 336:13674 | US1, US3 | "Discard changes?"; "Your changes to this block won't be saved."; "Discard changes" (Destructive), "Keep editing" (Secondary). |
| Coach – Home, "Needs attention" | 148:10660 | US6 | Rows "{name}" / "Block ended {date} · nothing planned" or "Last week · block ends {date}" with the "N left" badge (`status/danger` for 2 or fewer, `status/warning` for 3–4) and "Create plan"; footnote "Clients with 4 or fewer workouts left in their block, and expired invites clients asked to resend." Review card, recent activity and bell belong to other UCs. |

**Figma components used**: Button (Primary, Secondary, Destructive), Tab bar (Coach), list section and rows, avatar, chips, sheet, date picker and info banner from `002`, `icon/*`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A coach creates a 4-week block with 3 workouts of 5 exercises each in under 10 minutes.
- **SC-002**: A coach creates a block for the next period by copying and adjusting the previous one in under 3 minutes.
- **SC-003**: Searching or filtering the library shows matching exercises within 1 second of typing or confirming the filter.
- **SC-004**: No block with a missing name, without a workout or with a superset set mismatch can be saved; this is verified by tests of every rule in FR-024 and FR-026.
- **SC-005**: 4 of 5 test participants who are coaches create a block with a superset without help.

## Assumptions

- The block form and the workout editor keep their data while the coach moves between them; leaving them after confirming the discard dialog (FR-032a) discards a new block or the changes to an existing one, as no draft saving is described in UC02.
- Weight is entered in kilograms; other units are out of scope.
- When the same block is changed from two devices, the last confirmed save wins; UC02 does not describe concurrent editing.
- The exercise library is filled by the data insert in development and test environments. An environment without it has an empty library, and the "Add exercise" sheet then shows no exercises; filling the library elsewhere is a deployment decision outside this feature.
- The amount step in the adjustment overview is 1 for reps, minutes and kilometers, 5 for seconds, 10 for meters and calories.
- The start date of a block may be any day; weeks are counted from it, not from calendar weeks.
- Until UC04 exists, "done of planned" and "workouts left" count every workout as not completed.
- The weeks progress in the client detail shows past, current and upcoming weeks by date; the fill of the current week by completed workouts comes with UC04.
