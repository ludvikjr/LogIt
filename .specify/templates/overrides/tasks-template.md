---

description: "Task list template for feature implementation"
---

# Tasks: [FEATURE NAME]

**Input**: Design documents from `/specs/[###-feature-name]/`

**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/

**Tests**: Required by constitution principle VII: unit tests for domain rules (block and
superset validation, exercise alternation, week and block completion, 1RM and personal
records), an authorization test for every endpoint that reads or changes user data
(principle III), and a UI test only for the UC04 main flow. Full TDD is not required; a test
task belongs to the same story as the code it tests and is done together with it.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

<!--
  LogIt rules for tasks:
  - The whole repository is in English, including this file.
  - The section added by /speckit-converge is named "Phase N: Convergence".
-->

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story the task belongs to, e.g., [US1], [US2]
- **[Figma: node-id]**: REQUIRED on every task that builds or changes UI; take the node ID
  from "Design Mapping" in plan.md. Before writing UI code, load the `figma-design-to-code`
  skill and fetch the node; its output is a reference to translate into Compose through the
  shared theme, never code to copy.
- Include exact file paths in descriptions.

## Path Conventions

- **Backend**: `backend/src/main/kotlin/`, tests in `backend/src/test/kotlin/`
- **Database**: one Liquibase formatted SQL changelog per feature in
  `backend/src/main/resources/db/changelog/sql/[###-feature-name].sql`, picked up by the master
  changelog automatically
- **Mobile (shared code)**: `mobile/composeApp/src/commonMain/kotlin/`, tests in
  `mobile/composeApp/src/commonTest/kotlin/`
- **Design system**: `mobile/composeApp/src/commonMain/kotlin/[base package]/designsystem/`
- **Platform-specific code**: `mobile/composeApp/src/androidMain/`, `mobile/composeApp/src/iosMain/`, `mobile/iosApp/`
- The exact structure from plan.md applies; the paths above are defaults.

<!--
  ============================================================================
  IMPORTANT: The tasks below are SAMPLE tasks for illustration only.

  /speckit-tasks MUST replace them with real tasks based on:
  - user stories from spec.md (with priorities P1, P2, P3, …),
  - requirements and structure from plan.md,
  - entities from data-model.md,
  - endpoints from contracts/.

  Tasks MUST be grouped by story so that each story can be implemented, tested and delivered
  independently as an increment.

  DO NOT keep the sample tasks in the generated tasks.md.
  ============================================================================
-->

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and basic structure

- [ ] T001 Create project structure per plan
- [ ] T002 Initialize [project] with [framework] dependencies
- [ ] T003 [P] Configure linting and formatting

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Infrastructure that MUST be complete before ANY user story can start

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

Examples of foundational tasks (adjust to the project):

- [ ] T004 Set up database schema and migrations
- [ ] T005 [P] Implement authentication and authorization
- [ ] T006 [P] Set up API structure and middleware
- [ ] T007 Create base entities all stories depend on
- [ ] T008 Configure error handling and logging (no health data or passwords in logs)
- [ ] T009 [P] Design system: Compose theme from Figma tokens and shared components the feature uses [Figma: 173:11771]
- [ ] T010 Configure environment configuration management (sensitive values only via environment variables)

**Checkpoint**: Foundation ready – user story work can begin

---

## Phase 3: User Story 1 - [Title] (Priority: P1) 🎯 MVP

**Goal**: [What the story delivers]

**Independent Test**: [How to verify the story works on its own]

### Tests for User Story 1 (required by principle VII)

- [ ] T011 [P] [US1] Unit test for [domain rule] in backend/src/test/kotlin/[...]/[Name]Test.kt
- [ ] T012 [P] [US1] Authorization test for [endpoint]: another user gets 403/404, in backend/src/test/kotlin/[...]/[Name]AuthorizationTest.kt

### Backend for User Story 1

- [ ] T013 [P] [US1] Changeset for [entity] in backend/src/main/resources/db/changelog/sql/[###-feature-name].sql
- [ ] T014 [US1] Implement [service] in backend/src/main/kotlin/[...]/[Service].kt (depends on T013)
- [ ] T015 [US1] Implement [endpoint] per contracts/[file] in backend/src/main/kotlin/[...]/[Controller].kt

### Mobile for User Story 1

- [ ] T016 [P] [US1] API client for [endpoint] in mobile/composeApp/src/commonMain/kotlin/[...]/[Name]Api.kt
- [ ] T017 [US1] [Name] screen in mobile/composeApp/src/commonMain/kotlin/[...]/[Name]Screen.kt [Figma: 180:11781]
- [ ] T018 [US1] Error and retry states for [screen] (principle IV) [Figma: node-id of the error state]
- [ ] T019 [US1] Design check: compare [screen] with the screenshot of each frame above and fix differences

**Checkpoint**: User Story 1 is fully functional and independently tested

---

## Phase 4: User Story 2 - [Title] (Priority: P2)

**Goal**: [What the story delivers]

**Independent Test**: [How to verify the story works on its own]

### Tests for User Story 2 (required by principle VII)

- [ ] T020 [P] [US2] Unit test for [domain rule] in backend/src/test/kotlin/[...]/[Name]Test.kt
- [ ] T021 [P] [US2] Authorization test for [endpoint] in backend/src/test/kotlin/[...]/[Name]AuthorizationTest.kt

### Implementation for User Story 2

- [ ] T022 [US2] Implement [service] in backend/src/main/kotlin/[...]/[Service].kt
- [ ] T023 [US2] [Name] screen in mobile/composeApp/src/commonMain/kotlin/[...]/[Name]Screen.kt [Figma: node-id]
- [ ] T024 [US2] Integrate with User Story 1 components (if needed)

**Checkpoint**: User Stories 1 and 2 both work independently

---

[Add more phases for further stories following the same pattern]

---

## Phase N: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple stories

- [ ] TXXX [P] Documentation updates in docs/
- [ ] TXXX Code cleanup and refactoring
- [ ] TXXX [P] Missing unit or authorization tests per principle VII
- [ ] TXXX Security review (sensitive data, logs, .gitignore)
- [ ] TXXX Run quickstart.md validation

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies – can start immediately
- **Foundational (Phase 2)**: Depends on Setup – BLOCKS all user stories
- **User Stories (Phase 3+)**: All depend on Foundational; done sequentially by priority (P1 → P2 → P3)
- **Polish (final phase)**: Depends on all intended user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational – no dependencies on other stories
- **User Story 2 (P2)**: Can start after Foundational – may reuse parts of US1 but must be independently testable

### Within Each User Story

- Tests belong to the story they test (principle VII); a story is not done until they pass.
- Migrations and entities before services, services before endpoints, endpoints before screens.
- UI tasks carry [Figma: node-id] and every story ends with a design check against Figma.
- Complete the story before moving to the next priority.

### Parallel Opportunities

- Tasks marked [P] within the same phase can run in parallel.
- A story's tests marked [P] can be written in parallel.

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (blocks all stories)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: Test User Story 1 independently
5. Demo if ready

### Incremental Delivery

1. Setup + Foundational → foundation ready
2. Add User Story 1 → test independently → demo (MVP)
3. Add User Story 2 → test independently → demo
4. Each story adds value without breaking previous stories

---

## Notes

- [P] tasks = different files, no dependencies
- The [USn] story label maps a task to its story for traceability
- Commits are made only with the thesis author's approval (see CLAUDE.md)
- Stop at any checkpoint to validate the story independently
- Avoid: vague tasks, same-file conflicts, cross-story dependencies that break independence
