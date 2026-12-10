---

description: "Task list for 003-coach-client-mode"
---

# Tasks: Switching Between Coach Mode and Client Mode

**Input**: Design documents from `/specs/003-coach-client-mode/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII: an authorization test for the new endpoint
(principle III), integration tests of turning own training on, and shared tests of the mode rules
and view models (research R7). No UI tests. A test task belongs to the same story as the code it
tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] switch from the profile and back, [US2] "(you)" item in the client list,
  [US3] own training after signup
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- No Liquibase changelog: the feature has no schema change (data-model.md)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`)

---

## Phase 1: Setup

**Purpose**: the icon of the new components

- [X] T001 Export `icon/swap` in 14 px (pill of the training mode bar) and 17 px (profile mode button) from the Figma nodes into `mobile/shared/src/commonMain/composeResources/drawable/ic_swap_14.xml` and `ic_swap_17.xml` with the converter used in 001 [Figma: 330:13132, 202:12513]

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: the app mode stored with the session and the shell that every story switches

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

- [X] T002 Add the app mode to the session in `app/core/session/SessionManager.kt` (research R1): enum `AppMode { COACH, CLIENT }`, data-model.md `StoredSession.mode` with default `COACH`; `signIn` stores `COACH`; new `setMode(mode)` saves the session with the new mode (no change when equal); new `updateUser(user)` saves the session with the returned user and keeps token and mode; `validate` keeps the mode; a derived `StoredSession.effectiveMode` is `CLIENT` only when the stored mode is `CLIENT` and the user is a coach with `ownTrainingEnabled` (data-model.md, Device rules)
- [X] T003 [P] Shared tests in `app-test/core/session/SessionModeTest.kt` with `InMemorySessionStore` from `app-test/testing/Fakes.kt`: sign-in starts in `COACH` also after a stored `CLIENT` session (FR-014); `setMode(CLIENT)` is stored and a new `SessionManager` on the same store restores it (FR-015); `validate` keeps the mode; logout and a `401` clear it; a stored JSON without `mode` decodes as `COACH`; `effectiveMode` is `COACH` for a client account and a coach without own training whatever is stored
- [X] T004 [P] Design-system component `TrainingModeBar(initials, onCoaching)` in `app/designsystem/components/TrainingModeBar.kt`: dark bar on `bg/hero`, avatar with initials, "Training mode" / "You're your own coach", the "Coaching" pill in `accent/secondary` with `ic_swap_14`; tokens only [Figma: 330:13132]
- [X] T005 Make `RoleShell` in `app/home/RoleShell.kt` take the effective mode and an `onSwitchMode(AppMode)` callback (research R3): the tab bar role is `Client` in client mode with the client's enabled tabs (FR-007); the selected tab is keyed by the mode so each switch opens Home; in client mode the `TrainingModeBar` is shown above every tab (FR-005) and "Coaching" calls `onSwitchMode(COACH)` (FR-009); `coachHome` and `clientsTab` are composed only in coach mode (FR-008); wire it in `app/App.kt` from `session.effectiveMode` and `container.sessions::setMode` [Figma: 330:13132]

**Checkpoint**: the mode can be set in code and the shell shows client mode with the bar

---

## Phase 3: User Story 1 - Switch to own training from the profile and back (Priority: P1) 🎯 MVP

**Goal**: The coach switches from the profile to client mode with the home screen in the state
without a block and returns with "Coaching".

**Independent Test**: quickstart scenarios 1–8: sign up a coach with own training, Profile →
"Switch to My training" → client home with the bar → "Coaching" → coach home; reopen and re-login
behaviour; no "Mode" section for a coach without own training or a client.

- [X] T006 [P] [US1] Design-system component `OwnPlanCard()` in `app/designsystem/components/OwnPlanCard.kt`: hero card on `bg/hero` with `drawHeroGlow`, overline "Your own plan" in `accent/secondary`, "No block scheduled" in `Redesign/Title 1`, caption "Switch to Coaching to create a block for yourself." (FR-006, 4a) [Figma: 330:13132]
- [X] T007 [P] [US1] Design-system component `ModeSwitchRow(title, subtitle, onClick)` in `app/designsystem/components/ModeSwitchRow.kt`: icon tile with `ic_dumbbell_22` on `accent/secondary-soft`, title, subtitle, round `accent/secondary` button with `ic_swap_17`; the whole row is one button (research R6) [Figma: 202:12513]
- [X] T008 [US1] Client-mode home in `app/home/RoleShell.kt`: in client mode `HomeContent` shows the date, "Welcome back, {first name}!" and `OwnPlanCard` with no upcoming workout (FR-006); the bell of the frame is not added (plan, Design Mapping) [Figma: 330:13132]
- [X] T009 [US1] Profile "Mode" section in `app/home/RoleShell.kt` `ProfileContent`: for a coach with `ownTrainingEnabled` in coach mode, `ListSection("Mode")` with `ModeSwitchRow("Switch to My training", "Your own plan")` between the header and "Log out", calling `onSwitchMode(CLIENT)` (FR-001, FR-004); no section for a client, a coach without own training or in client mode, where the profile stays header + "Log out" [Figma: 202:12513, 421:16140]
- [X] T010 [US1] Shared test in `app-test/home/ModeSwitchTest.kt`: switching to `CLIENT` and back through `SessionManager` leaves `FakeCoachApi` without calls (FR-008, FR-012) and a repeated switch to the same mode stores it once (spec, Edge Cases)
- [X] T011 [US1] Design check: run the app, compare client home, client-mode profile and coach profile with the screenshots of 330:13132, 421:16140 and the Mode section of 202:12513 and fix differences [Figma: 330:13132, 421:16140, 202:12513]

**Checkpoint**: US1 works on its own (MVP)

---

## Phase 4: User Story 2 - Switch from the "you" item in the client list (Priority: P2)

**Goal**: A coach with own training sees the "Your own training" section in the client list and
switches to client mode from it.

**Independent Test**: quickstart scenarios 9–10: Clients shows "{name} (you)", "No block
scheduled", "Self" and a chevron as the first section; tapping it opens client mode.

- [X] T012 [US2] "Your own training" section in `app/coach/ClientsScreen.kt` (research R5): new parameters `self: CurrentUser?` (non-null only for a coach with `ownTrainingEnabled`) and `onOpenOwnTraining`; first section above "Invites" with `PersonRow` (avatar with initials in `accent/secondary`, "{first name} {last name} (you)", caption "No block scheduled", trailing `StatusChip("Self")` in `accent/secondary-soft` / `accent/secondary` and `ic_chevron_right_18`), the whole row calls `onOpenOwnTraining` (FR-002, FR-004); the client count and "Active" stay without the coach; pass both from `app/App.kt` / `RoleShell` with `onSwitchMode(CLIENT)` [Figma: 330:13247]
- [X] T013 [P] [US2] Backend regression test in `be-test/auth/api/OwnTrainingIntegrationTest.kt`: after turning own training on (`coach_id = id`) the coach does not appear in `active` of `GET /api/v1/coach/clients` (data-model.md `user_account.coach_id`)
- [X] T014 [US2] Design check: compare the client list with the screenshot of 330:13247 (section "Your own training" only) and fix differences [Figma: 330:13247]

**Checkpoint**: US1 and US2 work independently

---

## Phase 5: User Story 3 - Plan own training right after signup (Priority: P3)

**Goal**: "Plan your own training" on the signup confirmation turns own training on when needed
and opens client mode; a failure keeps the coach on the screen with an error and a retry.

**Independent Test**: quickstart scenarios 11–12 and the API check.

### Tests for User Story 3 (required by principle VII)

- [X] T015 [P] [US3] Authorization test in `be-test/auth/api/OwnTrainingAuthorizationTest.kt`: `PUT /api/v1/coach/own-training` without a session → `401`, with a client session → `403` with code `FORBIDDEN`, and the client's data-model.md `user_account.coach_id` is unchanged (FR-013)
- [X] T016 [P] [US3] Integration test in `be-test/auth/api/OwnTrainingIntegrationTest.kt`: a coach without own training gets `200` with `ownTrainingEnabled = true` and `GET /api/v1/me` reports it; a repeated call returns `200` without change; data-model.md `user_account.coach_id` of other accounts (another coach, the coach's clients) is unchanged (FR-012)

### Backend for User Story 3

- [X] T017 [US3] `OwnTrainingService.enable(user)` in `be/auth/domain/OwnTrainingService.kt`: sets data-model.md `user_account.coach_id` to the caller's id when it is `NULL` and returns the account; no other row changes (research R2)
- [X] T018 [US3] `OwnTrainingController` with `PUT /api/v1/coach/own-training` per `contracts/own-training-api.yaml` in `be/auth/api/OwnTrainingController.kt`, returning `CurrentUserDto` of the updated account; the existing `/api/v1/coach/**` rule in `be/common/security/SecurityConfig.kt` covers the role check

### Mobile for User Story 3

- [X] T019 [US3] `enableOwnTraining(): ApiResult<CurrentUser>` in `app/coach/CoachApi.kt` (`PUT coach/own-training` through `authorized`) and in `FakeCoachApi` of `app-test/testing/Fakes.kt`
- [X] T020 [US3] `OwnTrainingViewModel` in `app/auth/signup/OwnTrainingViewModel.kt` (research R4): `planOwnTraining()` ignores taps while running; if the session user already has own training → `setMode(CLIENT)` and emits "open home" without a request; otherwise calls `enableOwnTraining`, on success `updateUser` + `setMode(CLIENT)` + "open home", on network or server error keeps `COACH` and exposes the error message from `app/auth/AuthMessages.kt` "Can't turn on your own training. Check your connection and try again." (FR-010, FR-011)
- [X] T021 [P] [US3] Shared tests in `app-test/auth/signup/OwnTrainingViewModelTest.kt`: already enabled → no API call and mode `CLIENT`; success → user updated with `ownTrainingEnabled` and mode `CLIENT`; network error → mode `COACH`, error shown, a second call succeeds; a second tap during the request makes no second call
- [X] T022 [US3] `AccountCreatedScreen` in `app/auth/signup/AccountCreatedScreen.kt`: "Plan your own training" calls `OwnTrainingViewModel.planOwnTraining()`; the error is shown below the card with `FieldMessage(isError = true)` in `status/danger`; on "open home" `app/App.kt` resets to `Route.Home`; update the KDoc that still says the step leads to the coach home [Figma: 180:11948, 330:13395]
- [X] T023 [US3] Design check: compare the signup confirmation and its error state with the screenshots of 180:11948 and 330:13395 and fix differences [Figma: 180:11948, 330:13395]

**Checkpoint**: all three stories work independently

---

## Phase 6: Polish & Cross-Cutting Concerns

- [X] T024 [P] Update `docs/design/figma-screens.md` if any frame changes during the design checks, and the KDoc of `RoleShell` and `ClientsScreen` that still lists UC09 parts as out of scope
- [X] T025 Security review: the endpoint takes no account id, client mode makes no client-data requests (FR-008), no token or user data in logs; run `be-test/common/LogSafetyTest.kt`
- [X] T026 Run `cd backend && ./gradlew test` and `cd mobile && ./gradlew :shared:allTests`, then the full quickstart.md validation on Android and iOS, including SC-004 (scenario 13)

---

## Dependencies & Execution Order

- **Setup (Phase 1)** → **Foundational (Phase 2)** → stories in priority order US1 → US2 → US3 → **Polish**.
- **US2** and **US3** use the mode and shell from Phase 2 only; they do not depend on the US1 screens.
- **US3**: backend (T017 → T018) and the mobile API client (T019) can go in parallel once the contract is fixed; T020 needs T019, T022 needs T020.
- `RoleShell.kt` is changed by T005, T008 and T009 and `App.kt` by T005, T012 and T022, so these run sequentially.

### Parallel Opportunities

- Phase 2: T003 and T004 in parallel with each other after T002 is written.
- US1: T006 and T007 in parallel.
- US3: T015 and T016 in parallel; the backend track (T017–T018) in parallel with the mobile track (T019–T021).

---

## Implementation Strategy

1. Phases 1–2, then US1 → validate (quickstart 1–8) → demo (MVP)
2. US2 → validate (9–10) → demo
3. US3 → validate (11–12, API check) → demo
4. Polish → full quickstart run

---

## Notes

- Commits are made only with the thesis author's approval and without AI attribution (see CLAUDE.md)
- Stop at any checkpoint to validate the story independently
