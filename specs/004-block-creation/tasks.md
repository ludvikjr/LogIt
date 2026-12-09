---

description: "Task list for 004-block-creation"
---

# Tasks: Creating and Editing a Training Block

**Input**: Design documents from `/specs/004-block-creation/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII: unit tests for block and superset validation
(9a, 9b) on the backend and in the app, unit tests of the plan status and the draft operations,
an authorization test for every endpoint (principle III), integration tests of saving. No UI
tests. A test task belongs to the same story as the code it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] empty block, [US2] supersets, [US3] editing, [US4] replace/delete,
  [US5] copy and adjust, [US6] "Needs attention"
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- Changelogs: `backend/src/main/resources/db/changelog/sql/004-block-creation.sql` (`schema 004`)
  and `backend/src/main/resources/db/changelog/data/004-block-creation.sql` (`data 004`)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`)

---

## Phase 1: Setup

**Purpose**: data context, time zone and icons

- [X] T001 [P] Data context (research R1): in `backend/src/main/resources/application.yml` set `spring.liquibase.contexts: ${LIQUIBASE_CONTEXTS:default}` and add a `dev` profile document with `default,data`; in `backend/src/main/resources/db/changelog/db.changelog-master.yaml` add a second `includeAll` of `data/` with `contextFilter: data` and `errorIfMissingOrEmpty: false` and update its comment (the data changelog itself is T006)
- [X] T002 [P] Tests use the data context: in `be-test/support/IntegrationTest.kt` register `spring.liquibase.contexts=default,data` and keep the tables `exercise` and `exercise_muscle_group` in the cleanup exclusion list next to `user_role`
- [X] T003 [P] Time zone for date rules (research R4): `logit.time-zone` (default `Europe/Prague`) in `be/common/config/LogItProperties.kt` and `application.yml`
- [X] T004 [P] Export the icons listed in plan.md (Design Mapping → Tokens) from the frames into `mobile/shared/src/commonMain/composeResources/drawable/` with the converter used in 001 [Figma: 153:11358, 421:16679, 154:11383, 259:12579, 149:11073, 149:11237, 255:12517]

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: schema, library, entities, scoping, block calendar, app models, draft core and shared
components that every story needs

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

### Backend

- [X] T005 Create `schema 004` with formatted-SQL changesets and rollbacks: `CREATE EXTENSION IF NOT EXISTS btree_gist`; table `exercise` with data-model.md `exercise.id`, `exercise.name`, `exercise.type`, `exercise.equipment`, `exercise.muscles`; table `exercise_muscle_group` with data-model.md `exercise_muscle_group.exercise_id`, `exercise_muscle_group.muscle_group`; table `training_block` with data-model.md `training_block.id`, `training_block.client_id`, `training_block.coach_id`, `training_block.name`, `training_block.start_date`, `training_block.weeks`, `training_block.end_date`, `training_block.created_at`, `training_block.updated_at`, the exclusion constraint and the index; table `workout` with data-model.md `workout.id`, `workout.block_id`, `workout.name`, `workout.position`; table `superset` with data-model.md `superset.id`, `superset.workout_id`, `superset.rounds`; table `planned_exercise` with data-model.md `planned_exercise.id`, `planned_exercise.workout_id`, `planned_exercise.exercise_id`, `planned_exercise.position`, `planned_exercise.superset_id`, `planned_exercise.sets`, `planned_exercise.unit`, `planned_exercise.amount_min`, `planned_exercise.amount_max`, `planned_exercise.rpe_min`, `planned_exercise.rpe_max`, `planned_exercise.weight_kg`, `planned_exercise.weight_mode`, `planned_exercise.note`
- [X] T006 Create `data 004` (every changeset `--changeset logit:004-block-creation-data-<n> context:data`, with rollbacks): the curated library of about 150 exercises with fixed UUIDs, English names, the six types (Compound ≈ 48, Isolation ≈ 36, Calisthenics ≈ 22, Conditioning ≈ 18, Power ≈ 12, Mobility ≈ 16), equipment, target muscles and at least one muscle group each, so that the Figma examples exist (Deadlift, Romanian deadlift, Sumo deadlift, Trap bar deadlift, Dead bug, Single-leg Romanian deadlift, Barbell back squat, Front squat, Pull-up, Chin-up, Dumbbell bench press, Bent-over row, Plank, Hip thrust)
- [X] T007 [P] Entities and repositories in `be/block/persistence/`: `Exercise` (with muscle groups as an element collection), `TrainingBlock` (`end_date` read-only), `Workout`, `Superset`, `PlannedExercise` per data-model.md, extending `AssignedIdEntity`, plain UUID columns for references (001 research R18), new rows via `insert()`; queries: blocks of a client by start date, a block with its workouts, supersets and exercises
- [X] T008 [P] Test of the data changelog in `be-test/block/api/BlockApiIntegrationTest.kt`: the library loads under the data context, names are unique, every exercise has a muscle group, every type has exercises, and the Figma examples from T006 exist
- [X] T009 [P] `BlockCalendar` in `be/block/domain/BlockCalendar.kt` (research R4, data-model.md `training_block.end_date`): today in `logit.time-zone`, block status, current week, week date ranges; unit tests in `be-test/block/domain/PlanStatusTest.kt` (week boundaries, last day, before start, after end)
- [X] T010 [P] `CoachClientAccess` in `be/block/domain/CoachClientAccess.kt` (research R9): loads a client that is an `ACTIVE` client of the caller or the caller with own training, otherwise `404 NOT_FOUND`; loads a block and checks its client the same way
- [X] T011 `GET /api/v1/coach/exercises` per contracts/blocks-api.yaml in `be/block/api/ExerciseController.kt` (sorted by name); authorization test (no session 401, client 403) and content test in `be-test/block/api/BlockApiIntegrationTest.kt`

### Mobile

- [X] T012 [P] Design-system components in `app/designsystem/components/` (`Choices.kt`, `Overlays.kt`, `Inputs.kt`, `EmptyState.kt`): `LogItDialog` (icon tile, title, text, two buttons; the 002 logout dialog moved onto it), `Stepper`, `SegmentedControl`, `FilterChip`, `PopoverMenu`, `EmptyState` (dashed), `SearchField` (clear and filter button), `NumberField`, `ValueBox`, `LabeledField`; the exercise and superset cards are block-specific and live in `app/block/WorkoutEditorScreen.kt` [Figma: 153:11358, 154:11383, 225:12527, 255:12517, 255:12549, 149:11107]
- [X] T013 [P] Extend existing components: `LogItTopBar` with an optional trailing confirm button, `DetailsRow`/`DetailsPickerRow` with an error state, `PlatformDatePicker` with a minimum date (both platforms) [Figma: 153:11358, 333:13654]
- [X] T014 [P] `BlockApi` in `app/block/BlockApi.kt` with the serializable models of contracts/blocks-api.yaml (`Exercise`, `PlanStatus`, `BlockSummary`, `ClientDetail`, `BlockInput`, `Block`, `WeekStatus`), calls through `authorized` like `CoachApi`, and `FakeBlockApi` in `app-test/testing/Fakes.kt`
- [X] T015 [P] `ExerciseLibrary` in `app/block/ExerciseLibrary.kt` (research R2): loads once per session, search by name ignoring case and diacritics, filter by types and muscle groups (any type AND any group), counts per type; tests in `app-test/block/ExerciseLibraryTest.kt` ("dead" finds the deadlift family and Dead bug, Compound + Hamstrings/Glutes, empty selection matches all, diacritics)
- [X] T016 `BlockDraft` core in `app/block/BlockDraft.kt` (research R10): block data, workouts, planned exercises with app-generated ids, adding a workout and an exercise with defaults (FR-014), numbering, the collapsed summary text (FR-019), conversion to `BlockInput` and from `Block`; tests in `app-test/block/BlockDraftTest.kt`
- [X] T017 `BlockRules` in `app/block/BlockRules.kt` mirroring the backend validation (9a, FR-020, value ranges of data-model.md `planned_exercise.sets`, `planned_exercise.amount_min`, `planned_exercise.amount_max`, `planned_exercise.rpe_min`, `planned_exercise.rpe_max`, `planned_exercise.weight_kg`, `planned_exercise.note`, `training_block.weeks`, `training_block.name`, `workout.name`); tests in `app-test/block/BlockRulesTest.kt`
- [X] T018 Navigation in `app/navigation/Route.kt` and `app/App.kt`: `Route.ClientDetail(clientId)`, `Route.NewBlock(clientId)` and the `Route.BlockFlow` graph whose entry owns one `BlockEditorViewModel` shared by its screens (research R10); the graph destinations require a session

**Checkpoint**: library, schema and app foundations ready

---

## Phase 3: User Story 1 - Create an empty block with workouts and exercises (Priority: P1) 🎯 MVP

**Goal**: The coach opens an active client (or themselves via "Plan"), creates an empty block with
workouts and exercises from the library and saves it.

**Independent Test**: quickstart scenarios 1–8 and 23.

### Tests for User Story 1 (required by principle VII)

- [X] T019 [P] [US1] Validator unit tests in `be-test/block/domain/BlockValidatorTest.kt`: 9a (`BLOCK_NAME_REQUIRED`, `BLOCK_WORKOUT_REQUIRED`), FR-020 (`WORKOUT_NAME_REQUIRED`, `WORKOUT_EXERCISE_REQUIRED`), `START_DATE_IN_PAST`, `WEEKS_OUT_OF_RANGE`, `VALUE_OUT_OF_RANGE` for every constrained field of data-model.md `planned_exercise`, whole numbers per unit, `EXERCISE_UNKNOWN`
- [X] T020 [P] [US1] Plan status unit tests in `be-test/block/domain/PlanStatusTest.kt`: no block, current block week N of M and workouts left, next block, latest block, suggested start date (today or the day after the latest block)
- [X] T021 [P] [US1] Authorization tests in `be-test/block/api/BlockApiIntegrationTest.kt` for `GET /coach/clients/{id}`, `POST /coach/clients/{id}/blocks` and `GET /coach/blocks/{id}`: no session 401, client 403, another coach's client 404, an invited client 404, own training allowed, a coach without own training on their own id 404
- [X] T022 [P] [US1] Integration tests in `be-test/block/api/BlockApiIntegrationTest.kt`: a valid block is stored with all children in order and returned by GET; an invalid block stores nothing; an overlapping block answers `START_DATE_OVERLAP` (also when the database constraint is hit); a repeated POST with the same id answers `409 BLOCK_EXISTS`; `/coach/clients` shows the plan status

### Backend for User Story 1

- [X] T023 [US1] `BlockValidator` in `be/block/domain/BlockValidator.kt` (contracts/blocks-api.yaml `ValidationFailed`): rules of data-model.md `training_block.name`, `training_block.weeks`, `training_block.start_date`, `workout.name`, `planned_exercise.sets`, `planned_exercise.unit`, `planned_exercise.amount_min`, `planned_exercise.amount_max`, `planned_exercise.rpe_min`, `planned_exercise.rpe_max`, `planned_exercise.weight_kg`, `planned_exercise.weight_mode`, `planned_exercise.note`, `planned_exercise.exercise_id`, field paths as in the contract
- [X] T024 [US1] `PlanStatusService` in `be/block/domain/PlanStatusService.kt` (research R8, data-model.md PlanStatus): current, next and latest block, suggested start date, workouts left (no completion until UC04), attention
- [X] T025 [US1] `BlockService.create` in `be/block/domain/BlockService.kt` and `BlockController` (`POST /coach/clients/{clientId}/blocks`, `GET /coach/blocks/{blockId}` with `weekOverview`) in `be/block/api/BlockController.kt`: validation, overlap check before insert and mapping of the constraint violation to `START_DATE_OVERLAP`, one transaction
- [X] T026 [US1] `GET /coach/clients/{clientId}` in `be/block/api/ClientDetailController.kt` and the plan status in `GET /coach/clients` (`plan` per active client, `ownTraining`) in `be/invite/api/CoachClientsController.kt` and `CoachDtos.kt`; the plan status and `ownTraining` are checked in `be-test/block/api/BlockApiIntegrationTest.kt`

### Mobile for User Story 1

- [X] T027 [US1] Client list in `app/coach/ClientsScreen.kt` and `app/coach/CoachApi.kt`: `PlanStatus` in `ActiveClient` and `ownTraining`; active rows with "{block} · Week N of M" or "No block planned" and a chevron opening the client detail (FR-001, FR-002); the "(you)" row with the "Plan" action opening the coach's own client detail and the own block subtitle (FR-042, FR-043); profile "Mode" subtitle in `app/home/RoleShell.kt` [Figma: 148:11061, 334:14425, 202:12513]
- [X] T028 [US1] `ClientDetailViewModel` and `ClientDetailScreen` in `app/block/`: header with avatar, name and subtitle; current block card with "Week N of M · {dates}" and `WeeksProgress`; "No block planned" state; "Next block" card; "New block" button; loading error with retry (FR-001, FR-003) [Figma: 421:16312, 333:13264, 333:13415]
- [X] T029 [US1] `BlockEditorViewModel` in `app/block/BlockEditorViewModel.kt` (new mode): draft from the client detail (start date = suggested, 4 weeks), library loading, validation through `BlockRules` before saving, save with retry keeping the draft (FR-027), server field errors mapped onto the draft, unsaved-changes flag for FR-032a; tests in `app-test/block/BlockEditorViewModelTest.kt`
- [X] T030 [US1] `BlockFormScreen` (new mode) in `app/block/BlockFormScreen.kt`: name, client, start date (date picker with the suggested date as minimum), length stepper 1–16, "WORKOUTS EACH WEEK" with empty state and rows "{workout}" / "N exercises · N supersets", "Add workout", "Create block"; 9a errors; `DiscardChangesDialog` on back with changes [Figma: 153:11358, 333:13654, 336:13674]
- [X] T031 [US1] `WorkoutEditorScreen` in `app/block/WorkoutEditorScreen.kt` for a new and an existing workout: name field, chip "{block} · repeats every week", exercise list with `ExerciseCard` collapsed/expanded (badge, name, summary, menu, expand), sets and amount fields with the unit dropdown and `UnitMenu`, `RpeDialog` (From/To, Clear, Done), weight field with the Goal/Cap switch, note (500 characters), empty state, "Add exercise"; confirm validates FR-020 [Figma: 153:11462, 259:12579, 270:12954, 334:13445, 149:11237, 271:13034]
- [X] T032 [US1] `ExercisePickerSheet` (mode Add) and `ExerciseFilterSheet` in `app/block/`: search field with clear, "BROWSE BY TYPE" with descriptions and counts, type list, "N RESULTS" rows with add button, no-results state, filter chips for types and muscle groups with "N selected", note, "Reset", "Show N exercises"; loading error with retry (FR-011a) [Figma: 149:11073, 149:11107, 334:14315, 225:12527]
- [X] T033 [US1] Design check: compare client list, client detail states, block form, workout editor, library sheets, unit menu, RPE window and the discard dialog with their frames and fix differences [Figma: 148:11061, 334:14425, 421:16312, 333:13264, 333:13415, 153:11358, 333:13654, 153:11462, 259:12579, 334:13445, 149:11073, 149:11107, 334:14315, 225:12527, 149:11237, 271:13034, 336:13674]

**Checkpoint**: US1 works on its own (MVP)

---

## Phase 4: User Story 2 - Link exercises into supersets (Priority: P2)

**Goal**: Supersets with rounds; 9b refused.

**Independent Test**: quickstart scenarios 9–12.

- [X] T034 [P] [US2] Superset rules in `be/block/domain/BlockValidator.kt` and their tests in `be-test/block/domain/BlockValidatorTest.kt`: `SUPERSET_SETS_MISMATCH` when data-model.md `planned_exercise.sets` differs from `superset.rounds`, `SUPERSET_INVALID` for fewer than two or non-adjacent exercises (data-model.md `planned_exercise.superset_id`, `planned_exercise.position`), rounds range of data-model.md `superset.rounds`; `BlockService` stores supersets; integration test of a block with a superset in `be-test/block/api/BlockApiIntegrationTest.kt` and `BlockUpdateIntegrationTest.kt`
- [X] T035 [P] [US2] Superset operations in `app/block/BlockDraft.kt` and `app/block/BlockRules.kt` with tests in `app-test/block/BlockDraftTest.kt` and `app-test/block/BlockRulesTest.kt`: link adjacent exercises (rounds = sets of the first), join the next exercise (its sets = rounds), change rounds sets all exercises (clarification), unlink keeps values, numbering 1a/1b/2, 9b detection on manual change of one exercise's sets
- [X] T036 [US2] `SupersetCard` in the workout editor: "Superset · N rounds" chip with the rounds stepper, "Unlink", rail, members collapsed by default, "Link as superset" between cards, 9b banner and exercise error [Figma: 259:12579, 270:12954, 334:13445, 415:16007]
- [X] T037 [US2] Design check of the superset states [Figma: 259:12579, 334:13445, 415:16007]

**Checkpoint**: US1 and US2 work

---

## Phase 5: User Story 3 - Edit an existing block (Priority: P3)

**Goal**: The coach opens the current or upcoming block, changes it and confirms.

**Independent Test**: quickstart scenarios 13–16.

- [X] T038 [P] [US3] Integration and authorization tests in `be-test/block/api/BlockUpdateIntegrationTest.kt`: rename and change values; insert, update and delete of planned exercises and supersets keeps ids of unchanged rows; a missing workout `WORKOUT_MISSING`; `START_DATE_LOCKED` for a current block; `WEEKS_BELOW_CURRENT`; `409 BLOCK_FINISHED`; a failed update leaves the block unchanged; PUT by another coach 404, by a client 403
- [X] T039 [US3] `BlockService.update` and `PUT /coach/blocks/{blockId}` in `be/block/domain/BlockService.kt` and `be/block/api/BlockController.kt` (research R5, R6): upsert by id in one transaction, deferred position uniqueness of data-model.md `workout.position` and `planned_exercise.position`, the start date and length rules of data-model.md `training_block.start_date` and `training_block.weeks`, `updated_at`
- [X] T040 [US3] Edit mode in `app/block/BlockEditorViewModel.kt` and `app/block/BlockFormScreen.kt`: load the block into the draft, "Edit block" with value rows, locked start date for a current block, length not below the current week, the "WEEKS" card with `WeekRow` ("W1", dates, "N of M" or "Upcoming"), helper text, save with PUT, discard dialog; tests in `app-test/block/BlockEditorViewModelTest.kt` [Figma: 153:11525, 336:13674]
- [X] T041 [US3] Design check of the block editor [Figma: 153:11525]

**Checkpoint**: US1–US3 work

---

## Phase 6: User Story 4 - Replace or delete an exercise (Priority: P4)

**Goal**: Exercise menu with replace and delete.

**Independent Test**: quickstart scenarios 17–18.

- [X] T042 [P] [US4] Replace and delete in `app/block/BlockDraft.kt` with tests in `app-test/block/BlockDraftTest.kt`: replace keeps sets, amount, unit, RPE, weight, note and the superset; delete renumbers; a superset left with one exercise is dissolved (FR-033, FR-034)
- [X] T043 [US4] `ExerciseMenu` popover, `ExercisePickerSheet` in mode Replace (card "Replacing" / "{exercise}" / "Sets, reps, RPE and note stay the same") and `DeleteExerciseDialog` in `app/block/` [Figma: 255:12517, 255:12569, 255:12549]
- [X] T044 [US4] Design check of the menu, replace sheet and delete dialog [Figma: 255:12517, 255:12569, 255:12549]

**Checkpoint**: US1–US4 work

---

## Phase 7: User Story 5 - Copy the previous block and adjust it (Priority: P5)

**Goal**: Copy with the adjustment overview.

**Independent Test**: quickstart scenarios 19–21.

- [X] T045 [P] [US5] Copy and adjustments in `app/block/BlockDraft.kt` with tests in `app-test/block/BlockDraftTest.kt` (research R7): new ids for every row, name with " II" or the next Roman numeral, same length, start date from the client detail, source snapshot, steps (weight 2.5 kg, RPE 1, sets 1, amount by unit per spec Assumptions), "New: …" / "No change", "Replaces …", "New in this block", change count; adjusting sets inside a superset is reported by 9b
- [X] T046 [US5] `NewBlockSheet` in `app/block/NewBlockSheet.kt`: "For {name} · starts after {block} ends on {date}.", "Copy previous block" / "{block} · N weeks · N workouts", "Start from scratch", note; shown only when the client has a block (FR-005) [Figma: 150:11426]
- [X] T047 [US5] Copy mode of `BlockFormScreen` (note "Copied from {block}…", "ADJUST COPIED VALUES" row with the "N changes" chip and helper) and `AdjustCopiedScreen` in `app/block/AdjustCopiedScreen.kt` (workout switch, exercise cards with Replace, delete, expand, steppers "Weight kg", "RPE", "Sets", "Reps", "New: …"/"No change", "NEW IN THIS BLOCK", "Add exercise", helper) without the UC06 "Last: …" lines [Figma: 421:16679, 154:11383]
- [X] T048 [US5] Design check of the sheet, the copied form and the adjustment overview [Figma: 150:11426, 421:16679, 154:11383]

**Checkpoint**: US1–US5 work

---

## Phase 8: User Story 6 - Create a block from the home screen (Priority: P6)

**Goal**: "Needs attention" with "Create plan".

**Independent Test**: quickstart scenario 22.

- [X] T049 [P] [US6] Attention tests in `be-test/block/domain/PlanStatusTest.kt` and `be-test/block/api/BlockApiIntegrationTest.kt`: `ENDED` for a finished latest block without a later one, `ENDING` for ≤ 4 workouts left without a next block, `NONE` when a next block exists, the threshold at 4 and 5; the coach's own training is never listed in "Needs attention" (FR-040)
- [X] T050 [US6] "Needs attention" on the coach home in `app/coach/NeedsAttention.kt` and `app/home/RoleShell.kt`: rows from `PlanStatus` ("Block ended {date} · nothing planned", "Last week · block ends {date}" or "Block ends {date}"), the "N left" badge in `status/danger` for ≤ 2 and `status/warning` for 3–4 (FR-040a), "Create plan" opening the new block flow; footnote; the existing invite request rows stay; shared test of the row texts and colors in `app-test/coach/NeedsAttentionTest.kt` [Figma: 148:10660]
- [X] T051 [US6] Design check of the home section [Figma: 148:10660]

**Checkpoint**: all stories work

---

## Phase 9: Polish & Cross-Cutting Concerns

- [X] T052 [P] Documentation: README section "Development Environment" mentions that the exercise library is loaded only with the `dev` profile (`LIQUIBASE_CONTEXTS`), `docs/design/figma-screens.md` updated if frames changed during the design checks, KDoc of `ClientsScreen` and `RoleShell` no longer listing UC02 parts as out of scope
- [X] T053 Security review: every new endpoint scoped (research R9), no personal data in logs (`be-test/common/LogSafetyTest.kt`), no secrets
- [X] T054 Run `cd backend && ./gradlew test` and `cd mobile && ./gradlew :shared:allTests`, then the quickstart.md validation on Android and iOS

---

## Dependencies & Execution Order

- **Setup (Phase 1)** → **Foundational (Phase 2)** → stories in priority order US1 → US2 → US3 →
  US4 → US5 → US6 → **Polish**.
- Within Phase 2: T005 before T006–T008 and T011; T007 before T010; T014 before T015 and T016;
  T016 before T017.
- **US2–US5** extend the draft, the validator and the editors of US1; **US3** needs the backend
  `GET` of US1; **US5** needs the replace sheet of US4 for "Replace" in the overview; **US6** needs
  the plan status of US1.
- Files changed by several stories (`BlockDraft.kt`, `BlockValidator.kt`, `BlockService.kt`,
  `BlockFormScreen.kt`, `WorkoutEditorScreen.kt`, `App.kt`) are edited sequentially.

### Parallel Opportunities

- Phase 1: all tasks.
- Phase 2: backend track (T007–T011 after T005) in parallel with the mobile track (T012–T015).
- US1: tests T019–T022 in parallel; backend T023–T026 in parallel with mobile T027–T029 once the
  contract is fixed.
- Later stories: the backend and the app tasks marked [P] in parallel.

---

## Implementation Strategy

1. Phases 1–2, then US1 → validate (quickstart 1–8, 23) → demo (MVP)
2. US2 → validate (9–12)
3. US3 → validate (13–16)
4. US4 → validate (17–18)
5. US5 → validate (19–21)
6. US6 → validate (22)
7. Polish → full quickstart run

---

## Notes

- Commits are made only with the thesis author's approval and without AI attribution (see CLAUDE.md)
- Stop at any checkpoint to validate the story independently
