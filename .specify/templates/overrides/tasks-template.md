---

description: "Task list template for feature implementation"
---

# Tasks: [FEATURE NAME]

**Input**: Design documents from `/specs/[###-feature-name]/`

**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/

**Tests**: Required by constitution principle VII, not optional: unit tests for domain rules
(block/superset validation, alternation, completion rates, 1RM and PRs), an authorization test
for every endpoint that reads or changes user data (principle III), and a UI test only for the
UC04 main flow. Full TDD is not required; a test task belongs to the same story as the code it
covers and is done together with it.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- **[Figma: node-id]**: REQUIRED on every task that builds or changes UI; take the node ID
  from the Design Mapping in plan.md. Before writing UI code, load the `figma-design-to-code`
  skill and fetch that node; its output is a reference to translate into Compose using the
  shared theme, never code to paste.
- Include exact file paths in descriptions
- Write task descriptions in Czech; file paths and identifiers stay in English

## Path Conventions

- **Backend**: `backend/src/main/kotlin/`, tests in `backend/src/test/kotlin/`, migrations in
  `backend/src/main/resources/db/migration/`
- **Mobile (shared)**: `mobile/composeApp/src/commonMain/kotlin/`, tests in
  `mobile/composeApp/src/commonTest/kotlin/`
- **Design system**: `mobile/composeApp/src/commonMain/kotlin/[base package]/designsystem/`
- **Platform-specific**: `mobile/composeApp/src/androidMain/`, `mobile/composeApp/src/iosMain/`, `mobile/iosApp/`
- Use the exact structure from plan.md; the paths above are the default layout

<!--
  ============================================================================
  IMPORTANT: The tasks below are SAMPLE TASKS for illustration purposes only.

  The /speckit-tasks command MUST replace these with actual tasks based on:
  - User stories from spec.md (with their priorities P1, P2, P3...)
  - Feature requirements from plan.md
  - Entities from data-model.md
  - Endpoints from contracts/

  Tasks MUST be organized by user story so each story can be:
  - Implemented independently
  - Tested independently
  - Delivered as an MVP increment

  DO NOT keep these sample tasks in the generated tasks.md file.
  ============================================================================
-->

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and basic structure

- [ ] T001 Create project structure per implementation plan
- [ ] T002 Initialize [language] project with [framework] dependencies
- [ ] T003 [P] Configure linting and formatting tools

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

Examples of foundational tasks (adjust based on your project):

- [ ] T004 Setup database schema and migrations framework
- [ ] T005 [P] Implement authentication/authorization framework
- [ ] T006 [P] Setup API routing and middleware structure
- [ ] T007 Create base models/entities that all stories depend on
- [ ] T008 Configure error handling and logging infrastructure (health data never logged)
- [ ] T009a [P] Design system: Compose theme from Figma tokens and shared components used by this feature [Figma: 173:11771]
- [ ] T009 Setup environment configuration management

**Checkpoint**: Foundation ready - user story implementation can now begin in parallel

---

## Phase 3: User Story 1 - [Title] (Priority: P1) 🎯 MVP

**Goal**: [Brief description of what this story delivers]

**Independent Test**: [How to verify this story works on its own]

### Tests for User Story 1 (required per constitution VII)

- [ ] T010 [P] [US1] Unit test for [domain rule] in backend/src/test/kotlin/[...]/[Name]Test.kt
- [ ] T011 [P] [US1] Authorization test for [endpoint]: other user gets 403/404 in backend/src/test/kotlin/[...]/[Name]AuthorizationTest.kt

### Backend for User Story 1

- [ ] T012 [P] [US1] Migration for [Entity] in backend/src/main/resources/db/migration/[V__name].sql
- [ ] T013 [US1] Implement [Service] in backend/src/main/kotlin/[...]/[Service].kt (depends on T012)
- [ ] T014 [US1] Implement [endpoint] per contracts/[file] in backend/src/main/kotlin/[...]/[Controller].kt

### Mobile for User Story 1

- [ ] T015 [P] [US1] API client for [endpoint] in mobile/composeApp/src/commonMain/kotlin/[...]/[Name]Api.kt
- [ ] T016 [US1] [Screen] screen in mobile/composeApp/src/commonMain/kotlin/[...]/[Name]Screen.kt [Figma: 180:11781]
- [ ] T017 [US1] Error and retry states for [Screen] (principle IV) [Figma: node-id of the error state]
- [ ] T018 [US1] Design check: compare [Screen] with the Figma screenshot of each frame above and fix differences

**Checkpoint**: At this point, User Story 1 should be fully functional and testable independently

---

## Phase 4: User Story 2 - [Title] (Priority: P2)

**Goal**: [Brief description of what this story delivers]

**Independent Test**: [How to verify this story works on its own]

### Tests for User Story 2 (required per constitution VII)

- [ ] T018 [P] [US2] Unit test for [domain rule] in backend/src/test/kotlin/[...]/[Name]Test.kt
- [ ] T019 [P] [US2] Authorization test for [endpoint] in backend/src/test/kotlin/[...]/[Name]AuthorizationTest.kt

### Implementation for User Story 2

- [ ] T020 [P] [US2] Create [Entity] model in backend/src/main/resources/db/migration/[V__name].sql
- [ ] T021 [US2] Implement [Service] in backend/src/main/kotlin/[...]/[Service].kt
- [ ] T022 [US2] Implement [endpoint/feature] in backend/src/main/kotlin/[...]/[Controller].kt or mobile/composeApp/src/commonMain/kotlin/[...]/[Name]Screen.kt [Figma: node-id]
- [ ] T023 [US2] Integrate with User Story 1 components (if needed)

**Checkpoint**: At this point, User Stories 1 AND 2 should both work independently

---

## Phase 5: User Story 3 - [Title] (Priority: P3)

**Goal**: [Brief description of what this story delivers]

**Independent Test**: [How to verify this story works on its own]

### Tests for User Story 3 (required per constitution VII)

- [ ] T024 [P] [US3] Unit test for [domain rule] in backend/src/test/kotlin/[...]/[Name]Test.kt
- [ ] T025 [P] [US3] Authorization test for [endpoint] in backend/src/test/kotlin/[...]/[Name]AuthorizationTest.kt

### Implementation for User Story 3

- [ ] T026 [P] [US3] Create [Entity] model in backend/src/main/resources/db/migration/[V__name].sql
- [ ] T027 [US3] Implement [Service] in backend/src/main/kotlin/[...]/[Service].kt
- [ ] T028 [US3] Implement [endpoint/feature] in backend/src/main/kotlin/[...]/[Controller].kt or mobile/composeApp/src/commonMain/kotlin/[...]/[Name]Screen.kt [Figma: node-id]

**Checkpoint**: All user stories should now be independently functional

---

[Add more user story phases as needed, following the same pattern]

---

## Phase N: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

- [ ] TXXX [P] Documentation updates in docs/
- [ ] TXXX Code cleanup and refactoring
- [ ] TXXX Performance optimization across all stories
- [ ] TXXX [P] Missing unit or authorization tests required by constitution VII
- [ ] TXXX Security hardening
- [ ] TXXX Run quickstart.md validation

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3+)**: All depend on Foundational phase completion
  - User stories can then proceed in parallel (if staffed)
  - Or sequentially in priority order (P1 → P2 → P3)
- **Polish (Final Phase)**: Depends on all desired user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 2 (P2)**: Can start after Foundational (Phase 2) - May integrate with US1 but should be independently testable
- **User Story 3 (P3)**: Can start after Foundational (Phase 2) - May integrate with US1/US2 but should be independently testable

### Within Each User Story

- Tests are part of the story they cover (constitution VII); a story is not done until they pass
- Models before services
- Services before endpoints
- Core implementation before integration
- Story complete before moving to next priority

### Parallel Opportunities

- All Setup tasks marked [P] can run in parallel
- All Foundational tasks marked [P] can run in parallel (within Phase 2)
- Once Foundational phase completes, all user stories can start in parallel (if team capacity allows)
- All tests for a user story marked [P] can run in parallel
- Models within a story marked [P] can run in parallel
- Different user stories can be worked on in parallel by different team members

---

## Parallel Example: User Story 1

```bash
# Launch all tests for User Story 1 together (if tests requested):
Task: "Unit test for [domain rule] in backend/src/test/kotlin/[...]/[Name]Test.kt"
Task: "Authorization test for [endpoint] in backend/src/test/kotlin/[...]/[Name]AuthorizationTest.kt"

# Launch all models for User Story 1 together:
Task: "Create [Entity1] model in backend/src/main/resources/db/migration/[V__name].sql"
Task: "Create [Entity2] model in backend/src/main/resources/db/migration/[V__name].sql"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL - blocks all stories)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: Test User Story 1 independently
5. Deploy/demo if ready

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready
2. Add User Story 1 → Test independently → Deploy/Demo (MVP!)
3. Add User Story 2 → Test independently → Deploy/Demo
4. Add User Story 3 → Test independently → Deploy/Demo
5. Each story adds value without breaking previous stories

### Parallel Team Strategy

With multiple developers:

1. Team completes Setup + Foundational together
2. Once Foundational is done:
   - Developer A: User Story 1
   - Developer B: User Story 2
   - Developer C: User Story 3
3. Stories complete and integrate independently

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- UI tasks carry [Figma: node-id] and each story ends with a design check against Figma
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- Avoid: vague tasks, same file conflicts, cross-story dependencies that break independence
