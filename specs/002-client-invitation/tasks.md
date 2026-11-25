---

description: "Task list for 002-client-invitation"
---

# Tasks: Client Invitation and Account Activation

**Input**: Design documents from `/specs/002-client-invitation/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII: unit tests for the invite and activation rules,
an authorization test for every endpoint that reads or changes user data (principle III), shared
view-model tests. No UI tests. A test task belongs to the same story as the code it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] invite, [US2] activation, [US3] expired invite and resend
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- Changelog: `backend/src/main/resources/db/changelog/sql/002-client-invitation.sql`
  (abbreviated as `changelog 002`)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`)

---

## Phase 1: Setup

**Purpose**: CI change requested for this feature and the icons of the new screens

- [X] T001 [P] Publish artifacts only from `main` (research R12): in `.github/workflows/backend.yml` run the `image` job only for `push` to `main` with the tags `latest` and `sha-<commit>`; in `.github/workflows/mobile.yml` upload the APK artifact only for `push` to `main`; pull requests keep running tests and builds
- [X] T002 [P] Export the icons used by the new frames (`icon/plus`, `icon/x`, `icon/alert`, `icon/calendar`, `icon/cake`, `icon/ruler`, `icon/weight`, `icon/phone`, `icon/clock`, `icon/users`, `icon/check` in the sizes used) from the Figma nodes of plan Design Mapping into `mobile/shared/src/commonMain/composeResources/drawable/` with the converter used in 001 [Figma: 149:10835, 144:9862, 148:11061, 144:9973]

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: schema, account state, mail, link routing and shared components that every story needs

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

### Backend

- [X] T003 Create `changelog 002` with formatted-SQL changesets and rollbacks: add data-model.md `user_account.status` (default `ACTIVE`, CHECK), `user_account.invite_requested_at`, `user_account.activated_at`; make data-model.md `user_account.password_hash` and `user_account.password_changed_at` nullable with the check "NOT NULL when ACTIVE"; extend the CHECK of data-model.md `auth_token.type` with `INVITE` and of data-model.md `email_log.type` with `CLIENT_INVITE`; create `client_details` (data-model.md `client_details.user_id`, `client_details.date_of_birth`, `client_details.height_cm`, `client_details.weight_kg`, `client_details.phone`, `client_details.created_at`)
- [X] T004 Update the entities in `be/auth/persistence/UserAccountRepository.kt` (`status` enum, nullable `passwordHash`/`passwordChangedAt`, `inviteRequestedAt`, `activatedAt`), `be/auth/persistence/AuthTokenRepository.kt` (`TokenType.INVITE`) and `be/mail/EmailLogRepository.kt` (`EmailType.CLIENT_INVITE`) so that Hibernate validation passes against `changelog 002`
- [X] T005 Accept only `ACTIVE` accounts (research R2, data-model.md `user_account.status`) in `be/auth/domain/LoginService.kt`, `be/auth/domain/SessionService.kt` and `be/auth/domain/PasswordResetService.kt`; extend `be-test/auth/api/LoginIntegrationTest.kt` and `be-test/auth/domain/PasswordResetServiceTest.kt` with an invited account that cannot log in and gets no reset email
- [X] T006 [P] Multipart emails in `be/mail/MailService.kt` (`OutgoingEmail` with optional HTML body, `MimeMessageHelper` with text alternative); keep `be-test/support/TestBeans.kt` capturing both kinds
- [X] T007 [P] Generalize the landing page to `GET /r/{kind}` for `reset-password` and `invite` in `be/web/ResetLandingController.kt` (rename to `LandingController.kt`) with the custom scheme `logit://<kind>`; extend `be-test/auth/api/PasswordResetIntegrationTest.kt` landing test with `/r/invite`
- [X] T008 [P] Security for the new routes in `be/common/security/SecurityConfig.kt`: `/api/v1/coach/**` requires role `COACH` (403 problem code `FORBIDDEN`), `POST /api/v1/invites/**` public (research R11)

### Mobile

- [X] T009 [P] Invite links in `app/navigation/DeepLinks.kt` (`https://<host>/r/invite#token=…`, `logit://invite#token=…`, a typed pending link instead of the reset-only token) with cases in `app-test/auth/reset/PasswordResetTest.kt` or a new `app-test/navigation/DeepLinkParserTest.kt`; Android intent filters for `/r/invite` and `logit://invite` in `mobile/androidApp/src/main/AndroidManifest.xml`
- [X] T010 [P] Components `LogItSheet` (handle, close button), `TileTextField`, `InfoBanner` (primary and secondary tone), `ListSection`, `Avatar` (initials), `StatusChip` and `InviteRow` in `app/designsystem/components/` [Figma: 149:10835, 149:10956, 148:11061]
- [X] T011 [P] `DetailsRow` (text, number, date variants) in `app/designsystem/components/DetailsRow.kt` and `PlatformDatePicker` as `expect` in `app/designsystem/components/PlatformDatePicker.kt` with `actual` in `mobile/shared/src/androidMain/kotlin/com/logit/app/designsystem/components/PlatformDatePicker.android.kt` (design-system wheel picker `WheelDatePickerSheet`) and `mobile/shared/src/iosMain/kotlin/com/logit/app/designsystem/components/PlatformDatePicker.ios.kt` (UIDatePicker) per research R9 [Figma: 144:9862]
- [X] T012 Enable the Clients tab for coaches in `app/home/RoleShell.kt` (tab content provided by US1)

**Checkpoint**: backend starts with the new schema and all 001 tests pass; the app builds with the new components

---

## Phase 3: User Story 1 - Coach Invites a Client (Priority: P1) 🎯 MVP

**Goal**: A coach sends an invite and sees it as pending (UC01 1–2).

**Independent Test**: As a coach, send an invite to a new email; the email with the link arrives
in Mailpit and the invite is listed as pending (quickstart scenarios 1–4).

### Tests for User Story 1 (required by principle VII)

- [X] T013 [P] [US1] `be-test/invite/domain/InviteServiceTest.kt`: validation of names and email, `EMAIL_TAKEN` for an active account and for a pending invite, an expired invite replaced by a new one from the same or another coach (old token revoked, request cleared, coach changed), token expiry 7 days, invited account created with role `CLIENT` and the caller as coach
- [X] T014 [P] [US1] `be-test/invite/api/CoachInviteAuthorizationTest.kt`: `POST /coach/invites` and `GET /coach/clients` – no token 401, client token 403, another coach does not see the invite in the list
- [X] T015 [P] [US1] `be-test/invite/api/CoachInviteIntegrationTest.kt`: 201 with `expiresAt`; one email with the `/r/invite#token=` link, HTML and text parts, `email_log` row `CLIENT_INVITE` without link; client list shows the invite as `PENDING`; 409 and 422 cases
- [X] T016 [P] [US1] `app-test/coach/InviteClientViewModelTest.kt` and `app-test/coach/ClientsViewModelTest.kt`: validation, `EMAIL_TAKEN` at the email field, values kept on network error, list sections

### Backend for User Story 1

- [X] T017 [US1] `be/invite/domain/InviteService.kt`: create the invited account (data-model.md `user_account.status` = `INVITED`, `user_account.coach_id` = caller, no `user_account.password_hash`) or take over an `INVITED` account with an expired invite (research R1, FR-003), and an `INVITE` token (data-model.md `auth_token.type`, `auth_token.expires_at` = now + 7 days), send the email; `be/invite/mail/ClientInviteEmail.kt` with `backend/src/main/resources/templates/mail/client-invite.html` and `client-invite.txt` per contracts/invite-link.md [Figma: 144:9756]
- [X] T018 [US1] `be/invite/api/CoachInviteController.kt` (`POST /api/v1/coach/invites`) and `be/invite/api/CoachClientsController.kt` (`GET /api/v1/coach/clients` with invites in the derived states of data-model.md "Derived invite state" and active clients) per contracts/invites-api.yaml

### Mobile for User Story 1

- [X] T019 [P] [US1] `app/coach/CoachApi.kt`: `invite()`, `clients()` on `ApiClient`
- [X] T020 [US1] `app/coach/ClientsViewModel.kt` and `app/coach/ClientsScreen.kt` with the "+" button, "Invites" and "Active" sections and the note about 7 days [Figma: 148:11061]
- [X] T021 [US1] `app/coach/InviteClientViewModel.kt` and `app/coach/InviteClientSheet.kt` (invite mode, email error derived per 001 research R12) [Figma: 149:10835]
- [X] T022 [US1] `app/coach/InviteSentScreen.kt` with name, email and expiry date [Figma: 149:10901]
- [X] T023 [US1] Routes `Route.InviteClient` and `Route.InviteSent` in `app/navigation/Route.kt` and `app/App.kt`; "Invite your first client" in `app/auth/signup/AccountCreatedScreen.kt` opens the invite form (FR-001)
- [X] T024 [US1] Design check: Clients, Invite client (including the email error) and Invite sent against the frames [Figma: 148:11061, 149:10835, 149:10901]

**Checkpoint**: User Story 1 works on its own

---

## Phase 4: User Story 2 - Client Activates the Account (Priority: P2)

**Goal**: The client accepts the invite, creates a password, fills in details and is logged in
(UC01 3–6).

**Independent Test**: Open an invite link, complete the activation, log in again with the new
password; the coach sees the client as active (quickstart scenarios 5–10).

### Tests for User Story 2 (required by principle VII)

- [X] T025 [P] [US2] `be-test/invite/domain/ActivationServiceTest.kt`: detail ranges (age ≥ 15, height, weight, phone), password rules, outdated consent version, nothing stored after a validation error, single use of the token
- [X] T026 [P] [US2] `be-test/invite/api/InviteActivationIntegrationTest.kt`: `verify` for `VALID`, `USED`, `REPLACED`, `UNKNOWN`; `activate` 201 with a session that works on `/me`, login with the new password, consent row, `client_details` row, client listed as active for the coach and not for another coach; 410 and 422 cases
- [X] T027 [P] [US2] `app-test/invite/ActivationViewModelTest.kt`: link states to screens, password step blocks weak passwords, detail validation, values kept across steps and on network error, server password error returns to the password step, logout prompt when a session exists

### Backend for User Story 2

- [X] T028 [P] [US2] `be/invite/persistence/ClientDetailsRepository.kt` with the `ClientDetails` entity (data-model.md `client_details.user_id`, `client_details.date_of_birth`, `client_details.height_cm`, `client_details.weight_kg`, `client_details.phone`, `client_details.created_at`); `toString()` without values
- [X] T029 [US2] `be/invite/domain/ActivationService.kt` and `be/invite/domain/ClientDetailsValidator.kt`: verify the token state per data-model.md "What the client sees"; activate in one transaction (data-model.md `user_account.first_name` and `user_account.last_name` from the request, `user_account.password_hash`, `user_account.password_changed_at`, `user_account.activated_at`, `user_account.status` = `ACTIVE`, `auth_token.used_at`, `terms_consent.terms_version`), create a session
- [X] T030 [US2] `be/invite/api/InviteController.kt`: `POST /api/v1/invites/verify` and `/activate` per contracts/invites-api.yaml; request DTOs with masked `toString()`

### Mobile for User Story 2

- [X] T031 [P] [US2] `app/invite/InviteApi.kt`: `verify()`, `activate()`
- [X] T032 [US2] Invite routing in `app/App.kt`: `Route.Invite(token)` from the deep link, the logout prompt `LogoutForInviteDialog` when a session exists (research R10), `app/invite/ActivationViewModel.kt` shared by the activation steps
- [X] T033 [US2] `app/invite/AcceptInviteScreen.kt` with the coach's name, benefits, "Accept invite" and the consent sentence with links (FR-013) [Figma: 144:9803]
- [X] T034 [US2] `app/invite/InvitePasswordScreen.kt` reusing `PasswordField` and the read-only email [Figma: 294:13106]
- [X] T035 [US2] `app/invite/InviteDetailsScreen.kt` with `DetailsRow` fields, the privacy note and "Activate account" [Figma: 144:9862]
- [X] T036 [US2] `app/invite/AccountActivatedScreen.kt` ("You're all set, <name>", "Go to home") and `app/invite/InviteLinkStateScreen.kt` for used and replaced links [Figma: 144:9973, 144:10011]
- [X] T037 [US2] Design check: Accept invite, Create password, Your details, Account activated against the frames [Figma: 144:9803, 294:13106, 144:9862, 144:9973]

**Checkpoint**: User Stories 1 and 2 work independently

---

## Phase 5: User Story 3 - Expired Invite and a New Invite (Priority: P3)

**Goal**: The client of an expired invite asks for a new one; the coach sees the request and
resends (UC01 3a).

**Independent Test**: Expire an invite, request a new one from its link, see the request on the
coach's home and in the client list, resend, open the new link (quickstart scenarios 11–13).

### Tests for User Story 3 (required by principle VII)

- [X] T038 [P] [US3] `be-test/invite/domain/InviteResendTest.kt`: request recorded once (data-model.md `user_account.invite_requested_at`), only for expired invites; resend only for an expired invite of the caller, revokes the old token, clears the request, edits names and email
- [X] T039 [P] [US3] `be-test/invite/api/InviteResendIntegrationTest.kt` and authorization cases: `verify` of an expired link returns only `coachFirstName` (FR-019), `request-new` 202 in every case, `resend` 201 / 404 for another coach's client / 403 for a client / 409 `INVITE_STILL_PENDING`; old link `REPLACED`, new email sent, client list status `NEW_INVITE_REQUESTED` before and gone after
- [X] T040 [P] [US3] `app-test/invite/InviteExpiredViewModelTest.kt` and resend cases in `app-test/coach/InviteClientViewModelTest.kt`

### Backend for User Story 3

- [X] T041 [US3] `POST /api/v1/invites/request-new` in `be/invite/api/InviteController.kt` and `POST /api/v1/coach/invites/{clientId}/resend` in `be/invite/api/CoachInviteController.kt` with the logic in `be/invite/domain/InviteService.kt` (data-model.md `user_account.invite_requested_at`, `auth_token.revoked_at`)

### Mobile for User Story 3

- [X] T042 [US3] `app/invite/InviteExpiredScreen.kt` ("Request new invite") and `app/invite/NewInviteRequestedScreen.kt` [Figma: 144:10011, 144:10044]
- [X] T043 [US3] Resend mode of `app/coach/InviteClientSheet.kt` with the warning banner and prefilled values, and of `app/coach/InviteSentScreen.kt` with the "request removed" note; `Route.ResendInvite(clientId)` [Figma: 149:10956, 149:11021]
- [X] T044 [US3] Invite request rows with "Resend" on the coach home in `app/home/RoleShell.kt` (only this part of the Figma home) [Figma: 148:10660]
- [X] T045 [US3] Design check: Invite expired, Request sent, Resend invite, New invite sent and the home request row [Figma: 144:10011, 144:10044, 149:10956, 149:11021, 148:10660]

**Checkpoint**: all three stories work independently

---

## Phase 6: Polish & Cross-Cutting Concerns

- [X] T046 [P] Extend `be-test/common/LogSafetyTest.kt` with the invite and activation flow: no password, token, date of birth, height or weight in the logs
- [X] T047 [P] Update `README.md` (Trying it out: inviting a client) and `docs/design/figma-screens.md` if frames changed
- [X] T048 Security review: new endpoints scoped by the caller, no secrets in templates or configuration, no new file types missing from `.gitignore`
- [X] T049 Run [quickstart.md](quickstart.md) on Android and iOS, including the security spot checks

---

## Dependencies & Execution Order

- **Setup (Phase 1)** → **Foundational (Phase 2)** → stories in priority order US1 → US2 → US3 → **Polish**.
- **US2** needs invites from US1 to test end to end; its backend and screens do not depend on the US1 screens.
- **US3** builds on the invite service of US1 and the link routing of US2.
- Within a story: changeset/entities → services → endpoints → API client → view model → screens → design check.
- `changelog 002` is one file; its changesets are added in T003 only.

### Parallel Opportunities

- Phase 2: T006, T007, T008 (backend) and T009, T010, T011 (mobile) in parallel.
- Each story: its test tasks marked [P] in parallel; backend and mobile tracks in parallel once the contract is fixed.

---

## Implementation Strategy

1. Phases 1–2, then US1 → validate (quickstart 1–4) → demo
2. US2 → validate (5–10) → demo
3. US3 → validate (11–13) → demo
4. Polish → full quickstart run

---

## Notes

- Commits are made only with the thesis author's approval and without AI attribution (see CLAUDE.md)
- Stop at any checkpoint to validate the story independently
