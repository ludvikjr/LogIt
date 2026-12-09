---

description: "Task list for 009-profiles"
---

# Tasks: Profile of the Client and the Coach

**Input**: Design documents from `/specs/009-profiles/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII (research R5): the counts of the coach's totals
and the "since" dates, an authorization test for both new endpoints (principle III), the view
models and the "Month Year" text. A test task belongs to the same story as the code it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] the client's profile, [US2] the coach's profile, [US3] the attention hero
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components. "Export
  all results" (UC07) is not implemented.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`)
- No changelog: the feature adds no schema (data-model.md).

---

## Phase 1: Setup

- [X] T001 [P] Export the icons of the profile rows and chips missing in code (plan.md, Tokens) into `mobile/shared/src/commonMain/composeResources/drawable/` with the converter used in 001 [Figma: 129:9625, 202:12513]

---

## Phase 2: Foundational (Blocking Prerequisites)

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

- [X] T002 [P] DTOs `ClientProfileDto` and `CoachProfileDto` in `be/profile/api/ProfileDtos.kt` per contracts/profile-api.yaml (data-model.md, Client profile, Coach profile)
- [X] T003 [P] `ProfileApi` (`myProfile()`, `coachProfile()`) with the models of contracts/profile-api.yaml in `app/profile/ProfileApi.kt`, `KtorProfileApi`, `AppContainer.profileApi`, `FakeProfileApi` in `app-test/testing/Fakes.kt`
- [X] T004 Shared profile components in `app/profile/ProfileComponents.kt`: `ProfileCard` (avatar with ring, name, "since" chip, optional content), `ProfileRow` (icon tile, title, optional subtitle and value, chevron), `ProfileStat`, the load error with "Try again", and the "Month Year" text (`ProfileTexts.since`) with tests in `app-test/profile/ProfileTextsTest.kt` [Figma: 129:9625, 202:12513, 391:17412]
- [X] T005 `RoleShell` in `app/home/RoleShell.kt`: the Profile tab renders a `profileTab` slot for the client and coach mode (`App.kt`); the client mode of a coach keeps "Log out" only (`003`); logout stays `ProfileViewModel.logout` (research R4)

**Checkpoint**: API models, components and the tab slot ready

---

## Phase 3: User Story 1 - The client sees their profile (Priority: P1) 🎯 MVP

**Goal**: the client's Profile tab with the card, the coach, the current plan and "Log out".

**Independent Test**: quickstart scenarios 1–3, 7 and 8 as a client.

- [X] T006 [US1] `GET /api/v1/me/profile` with `ProfileService.client` in `be/profile/domain/ProfileService.kt` and `ProfileController` in `be/profile/api/ProfileControllers.kt` (research R1, R2; data-model.md, Client profile): first name, `activated_at` else `created_at`, the coach's first name, the current block from `PlanStatusService`; tests in `be-test/profile/api/ProfileApiIntegrationTest.kt` (with and without a current block, the date fallback) and the no-session case in `be-test/profile/api/ProfileAuthorizationTest.kt`
- [X] T007 [US1] `ClientProfileViewModel` (`LoadingViewModel`) and `ClientProfileScreen` in `app/profile/ClientProfileScreen.kt`: header, `ProfileCard` with "Client since {Month Year}", "Coach" with the coach's avatar, name and "Your coach", "Training" with "Current plan" opening `Route.ClientBlock` or "No plan", "Log out" (Destructive) always available, the load error (FR-012); view model tests in `app-test/profile/ProfileViewModelsTest.kt` [Figma: 129:9625, 391:17412]
- [X] T008 [US1] Wiring in `app/App.kt`: the client's profile in the Profile tab, navigation to the block detail
- [X] T009 [US1] Design check [Figma: 129:9625, 391:17412]

**Checkpoint**: the client's profile works on its own

---

## Phase 4: User Story 2 - The coach sees their profile (Priority: P1)

**Goal**: the coach's Profile tab with the card and totals, "Mode", "Coaching" and "Log out".

**Independent Test**: quickstart scenarios 4–9 as the coach.

- [X] T010 [US2] `GET /api/v1/coach/profile` with `ProfileService.coach` and `CoachProfileController` (research R1 – R3; data-model.md, Coach profile): full name, `created_at`, active clients without the own training, those with a current block, feedback of the coach on their logs; tests in `be-test/profile/api/ProfileApiIntegrationTest.kt` (own training, an invited client, a client without a block, a log without feedback, a log with comments only) and in `be-test/profile/api/ProfileAuthorizationTest.kt` (a client gets `403`, no session `401`)
- [X] T011 [US2] `CoachProfileViewModel` and `CoachProfileScreen` in `app/profile/CoachProfileScreen.kt`: header, `ProfileCard` with the full name, "Coach since {Month Year}" and the tiles "Clients", "Blocks running", "Reviewed"; "Mode" with `ModeSwitchRow` and the own plan subtitle only with own training (FR-008); "Coaching" with "Invite client" opening `Route.InviteClient`; "Log out" (Secondary) always available; the load error; view model tests in `app-test/profile/ProfileViewModelsTest.kt` [Figma: 202:12513, 391:17498]
- [X] T012 [US2] Wiring in `app/App.kt`: the coach's profile in the Profile tab, the mode switch (UC09) and the invite sheet
- [X] T013 [US2] Design check [Figma: 202:12513, 391:17498]

**Checkpoint**: both profiles work

---

## Phase 5: User Story 3 - The coach sees at a glance what needs attention (Priority: P2)

**Goal**: the "Needs attention" hero on the coach home.

**Independent Test**: spec US3 on the emulator with clients whose blocks ended or end this week and
an invite request.

- [X] T017 [P] [US3] Export `icon/trophy` 14 and `icon/alert` 26 into `mobile/shared/src/commonMain/composeResources/drawable/` [Figma: 148:10671]
- [X] T018 [US3] `attentionSummary` in `app/coach/NeedsAttention.kt` (FR-013: clients of `attentionRows` plus invite requests, blocks ended, ending this week, invites expired) with tests in `app-test/coach/NeedsAttentionTest.kt`; `AttentionHero` on the coach home above "Needs attention", hidden without anything to show (FR-014) [Figma: 148:10671]
- [X] T019 [US3] Design check [Figma: 148:10671]

---

## Phase 6: Polish & Cross-Cutting Concerns

- [X] T014 [P] Documentation: KDoc of `RoleShell` and the profile of `001`/`003` updated; `docs/design/figma-screens.md` updated if frames change during the design checks
- [X] T015 Security review: both endpoints return the caller's data only, no identifier accepted, no secrets
- [X] T020 [P] Section "Privacy" with the row "Privacy policy" (lock icon, "How LogIt processes your data") above "Log out" in `ClientProfileScreen` and `CoachProfileScreen` (`app/profile/ProfileScreens.kt`), also while loading and on the load error; it opens `{API base URL}/legal/privacy` in the browser (FR-006a) [Figma: 425:16408, 425:16429, 425:16456]
- [X] T021 Design check of the "Privacy" section on both profiles against 421:16140 and 202:12513
- [ ] T016 Run the quickstart.md scenarios on the Android emulator (stop the emulator afterwards), the shared tests on the iOS simulator and build the iOS app

---

## Dependencies & Execution Order

- **Setup (T001)** and **Foundational (T002 – T005)** before the stories; T002, T003 and T001 in
  parallel, T004 after T003, T005 after T004.
- **US1** and **US2** are independent after Foundational and touch different files except
  `App.kt` (T008, T012) and `ProfileService` (T006, T010), so they run one after the other.
- **Polish** after both stories.

## Parallel Example

- T001, T002 and T003 together.
- Within US2: T010 (backend) in parallel with T011 (app) against `FakeProfileApi`.

## Implementation Strategy

- **MVP**: Setup, Foundational and US1 – the client's profile.
- Then US2, the design checks and the polish tasks; each story is demonstrable on the emulator.
