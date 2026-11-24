---

description: "Task list for 001-login-coach-signup"
---

# Tasks: Login and Coach Account Signup

**Input**: Design documents from `/specs/001-login-coach-signup/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII: unit tests for the password policy, email
normalization, token lifecycle and login throttling; an authorization test for every endpoint
that reads or changes user data (principle III); shared tests for the app's password policy and
view-model states. No UI tests in this feature. A test task belongs to the same story as the code
it tests and is done together with it.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] signup, [US2] login, [US3] password reset, [US4] logout
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch
  the node; translate it into Compose through `LogItTheme` and the design-system components,
  never copy the generated code.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated below as `be/` and `be-test/`)
- Changelog: `backend/src/main/resources/db/changelog/sql/001-login-coach-signup.sql`
  (abbreviated as `changelog 001`)
- Mobile shared code: `mobile/composeApp/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/composeApp/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and
  `app-test/`)

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Monorepo skeleton, local environment and CI (plan: Project Structure; research R1,
R4, R14, R16)

- [X] T001 Create `docker-compose.yml` (PostgreSQL 17, Mailpit, `cloudflared` under the `tunnel` profile; all values from `.env`) and `.env.example` listing every variable without values (database, SMTP, `PUBLIC_BASE_URL`, `IOS_DOWNLOAD_URL`, `ANDROID_DOWNLOAD_URL`, Android/Apple association values, `CLOUDFLARE_TUNNEL_TOKEN`, `DEV_CLIENT_EMAIL`, `DEV_CLIENT_PASSWORD`); confirm `.gitignore` covers `.env`
- [X] T002 [P] Add `shared/common-passwords.txt` (SecLists `10k-most-common.txt`) and `shared/README.md` stating its source, license (MIT) and that both builds copy it (research R4)
- [X] T003 Create the backend Gradle build: `backend/settings.gradle.kts`, `backend/build.gradle.kts`, `backend/gradle/libs.versions.toml`, Gradle Wrapper, `be/LogItApplication.kt`; dependencies per plan Technical Context (Spring Boot 4 web, security, data-jdbc, mail, validation, liquibase, Bouncy Castle, Testcontainers); JVM toolchain 21; a task copying `shared/common-passwords.txt` into the build's resources
- [ ] T004 [P] Create the mobile Gradle build: `mobile/settings.gradle.kts`, `mobile/build.gradle.kts`, `mobile/gradle/libs.versions.toml`, Gradle Wrapper, `mobile/composeApp/build.gradle.kts` (Android minSdk 26, iOS targets, Compose Multiplatform, navigation, lifecycle-viewmodel, Ktor, kotlinx.serialization, base URL as build config), `mobile/iosApp/` Xcode project (iOS 16), `app/App.kt` placeholder; a task copying `shared/common-passwords.txt` into `composeResources/files/`
- [X] T005 [P] Add `.github/workflows/backend.yml` (paths `backend/**`, `shared/**`; `./gradlew build` in `backend/`, Testcontainers on the runner)
- [ ] T006 [P] Add `.github/workflows/mobile.yml` (paths `mobile/**`, `shared/**`; shared tests and Android debug build on Linux, iOS framework build on macOS)
- [X] T007 Add `backend/src/main/resources/application.yml` (datasource, mail and Liquibase from environment variables; `dev` profile) and `be/common/config/LogItProperties.kt` (`publicBaseUrl`, `iosDownloadUrl`, `androidDownloadUrl`, `legal.version`, `legal` URLs, Android package and certificate fingerprint, Apple app ID)

**Checkpoint**: both builds compile, `docker compose up -d` starts the database and Mailpit

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Schema core, sessions, security, design system and app shell that every story needs

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

### Backend

- [X] T008 Create `backend/src/main/resources/db/changelog/db.changelog-master.yaml` (`includeAll` of `sql/`, `errorIfMissingOrEmpty: true`) and `changelog 001` with formatted-SQL changesets `logit:001-login-coach-signup-1…` and rollbacks for `user_role` (data-model.md `user_role.id`, `user_role.name`; insert `COACH` and `CLIENT` with fixed UUIDs), `user_account` (data-model.md `user_account.id`, `user_account.email`, `user_account.password_hash`, `user_account.first_name`, `user_account.last_name`, `user_account.role_id`, `user_account.coach_id`, `user_account.created_at`, `user_account.password_changed_at`) and `auth_token` (data-model.md `auth_token.id`, `auth_token.user_id`, `auth_token.type`, `auth_token.token_hash`, `auth_token.created_at`, `auth_token.expires_at`, `auth_token.used_at`, `auth_token.revoked_at`, index on `user_id, type`)
- [X] T009 [P] Integration-test support in `be-test/support/IntegrationTest.kt`: Spring Boot test base with a shared Testcontainers PostgreSQL, Liquibase applied, a fixed test `Clock`, and helpers to create users and sessions
- [X] T010 [P] RFC 9457 error handling in `be/common/api/ApiException.kt`, `be/common/api/ProblemCode.kt` and `be/common/api/GlobalExceptionHandler.kt` (problem `code` and field `errors` as in contracts/auth-api.yaml `Problem`)
- [X] T011 [P] `be/auth/domain/EmailNormalizer.kt` (trim + lowercase, format check, max length per data-model.md `user_account.email`) with `be-test/auth/domain/EmailNormalizerTest.kt`
- [X] T012 [P] `be/auth/domain/PasswordPolicy.kt` (levels Weak/Fair/Good/Strong by code points, 8–128, case-insensitive common-list check loaded from resources; error codes `PASSWORD_TOO_SHORT`, `PASSWORD_TOO_LONG`, `PASSWORD_TOO_COMMON`) with `be-test/auth/domain/PasswordPolicyTest.kt` covering every boundary from FR-011 and FR-011a
- [X] T013 [P] `be/auth/domain/SecureTokens.kt` (32 random bytes, base64url string, SHA-256 hex hash matching data-model.md `auth_token.token_hash`) with `be-test/auth/domain/SecureTokensTest.kt`
- [X] T014 Persistence in `be/auth/persistence/`: `UserAccountRepository`, `UserRoleRepository` (lookup by data-model.md `user_role.name`), `AuthTokenRepository` (find valid by hash, revoke by user and type, update expiry) mapped to the tables from T008
- [X] T015 `be/auth/domain/SessionService.kt`: create a `SESSION` token (data-model.md `auth_token.expires_at` = now + 30 days), resolve a bearer token only when valid (`auth_token.used_at`, `auth_token.revoked_at`, `auth_token.expires_at`) and the account has a role (data-model.md `user_account.role_id`), sliding refresh when less than 30 days minus 1 hour remain, revoke one session, revoke all sessions of a user; `be-test/auth/domain/SessionServiceTest.kt` covers expiry, refresh throttling and revocation
- [X] T016 Security in `be/common/security/`: `SessionTokenAuthenticationFilter.kt`, `SecurityConfig.kt` (stateless; public routes `/api/v1/auth/signup`, `/api/v1/auth/login`, `/api/v1/auth/password-reset/**`, `/api/v1/legal`, `/r/**`, `/.well-known/**`, `/legal/**`; everything else authenticated; `Argon2PasswordEncoder` bean per research R3; `Cache-Control: no-store` on `/api/**` per research R16); `401` responses use problem code `UNAUTHENTICATED`
- [X] T017 `GET /api/v1/me` in `be/auth/api/MeController.kt` and `be/auth/api/CurrentUserDto.kt` (`role` from data-model.md `user_role.name`; `ownTrainingEnabled` = data-model.md `user_account.coach_id` equals `user_account.id`) per contracts/auth-api.yaml
- [X] T018 Authorization test `be-test/auth/api/MeAuthorizationTest.kt`: no token, unknown token, revoked token and expired session → `401`; a valid session returns only its own user (FR-009, SC-005)

### Mobile

- [ ] T019 [P] Theme in `app/designsystem/theme/` (`LogItColors`, `LogItTypography`, `LogItShadows`, `LogItTheme`) with every token listed in plan Design Mapping → Tokens and the full semantic palette, system font with `Redesign/*` sizes (TODO(FONT)) [Figma: 173:11771]
- [ ] T020 [P] Icons: export the `icon/*` vectors used by this feature into `mobile/composeApp/src/commonMain/composeResources/drawable/` and expose them in `app/designsystem/icons/LogItIcons.kt` [Figma: 126:9223]
- [ ] T021 [P] `app/designsystem/components/LogItButton.kt` (Primary, Dark, Secondary, Destructive; optional icon; loading and disabled states) [Figma: 126:9456]
- [ ] T022 [P] `app/designsystem/components/LogItTextField.kt` (label, leading icon, error message in `status/danger`, read-only variant on `bg/inset` with lock icon) and `app/designsystem/components/PasswordField.kt` + `PasswordStrengthIndicator.kt` (4 segments, hint text, "Show"/"Hide", paste allowed) [Figma: 180:11889]
- [ ] T023 [P] `app/designsystem/components/LogItTopBar.kt`, `ToggleCard.kt`, `ConsentCheckbox.kt` (linked "Terms of use" and "Privacy policy"), `StatusBadge.kt` [Figma: 180:11859, 298:13200]
- [ ] T024 [P] `app/designsystem/components/LogItTabBar.kt` (Role × Active variants) [Figma: 126:9599]
- [ ] T025 [P] Shared domain in `app/domain/PasswordPolicy.kt` (same rules as T012, common list from compose resources, advice texts from research R4) and `app/domain/EmailValidator.kt`, with `app-test/domain/PasswordPolicyTest.kt` and `app-test/domain/EmailValidatorTest.kt`
- [ ] T026 [P] Networking in `app/core/network/`: `ApiClient.kt` (Ktor, JSON, base URL, bearer token from `SessionStore`), `ApiResult.kt` (success, `ApiError` with problem `code` and field errors, `NetworkError`), DTOs matching contracts/auth-api.yaml
- [ ] T027 [P] `app/core/session/SessionStore.kt` (`expect`: token + cached `CurrentUser`), `mobile/composeApp/src/androidMain/kotlin/com/logit/app/core/session/SessionStore.android.kt` (Keystore AES-GCM over SharedPreferences) and `mobile/composeApp/src/iosMain/kotlin/com/logit/app/core/session/SessionStore.ios.kt` (Keychain, after first unlock) per research R10
- [ ] T028 App shell: `app/AppContainer.kt` (manual wiring), `app/navigation/Routes.kt` (type-safe routes from plan Design Mapping), `app/App.kt` (`LogItTheme` + `NavHost`), `mobile/composeApp/src/androidMain/kotlin/com/logit/app/MainActivity.kt`, `mobile/composeApp/src/iosMain/kotlin/com/logit/app/MainViewController.kt`
- [ ] T029 Role shells `app/home/CoachShell.kt` and `app/home/ClientShell.kt`: Tab bar for the role and the Home tab header only (content belongs to UC03, UC05, UC06) [Figma: 148:10660, 128:9299]

**Checkpoint**: backend starts with the schema applied, `/me` is protected; the app launches with the theme and an empty navigation host

---

## Phase 3: User Story 1 - Coach Creates an Account (Priority: P1) 🎯 MVP

**Goal**: A coach signs up from the login screen, is logged in and sees the confirmation (UC11).

**Independent Test**: On a fresh install, "I'm a coach" → fill the form → "Create account" →
"Account created" with the first name → "Go to dashboard" → coach home (quickstart scenarios
1–4).

### Tests for User Story 1 (required by principle VII)

- [X] T030 [P] [US1] `be-test/auth/api/SignupIntegrationTest.kt`: `201` with session and `role = COACH`; `409 EMAIL_TAKEN` also for different case/spaces and for an email of a client; `422` codes `EMAIL_INVALID`, `PASSWORD_TOO_SHORT`, `PASSWORD_TOO_COMMON`, `NAME_REQUIRED`, `CONSENT_REQUIRED`, `CONSENT_VERSION_OUTDATED`; consent row stored with version; own training sets `coach_id = id`, otherwise `NULL`; the returned token works on `/me`
- [ ] T031 [P] [US1] `app-test/auth/signup/SignupViewModelTest.kt` with a fake API: live strength level, button disabled while Weak or consent missing, `EMAIL_TAKEN`/`EMAIL_INVALID` mapped to the email field, password cleared and other values kept after a server error, all values kept after a network error

### Backend for User Story 1

- [X] T032 [US1] Add the `terms_consent` changeset to `changelog 001` (data-model.md `terms_consent.id`, `terms_consent.user_id`, `terms_consent.terms_version`, `terms_consent.consented_at`)
- [X] T033 [P] [US1] Legal documents: `be/legal/LegalController.kt` (`GET /api/v1/legal` from `LogItProperties`) and static pages `backend/src/main/resources/static/legal/terms.html` and `privacy.html` with placeholder text for the author's documents (research R13)
- [X] T034 [US1] `be/auth/persistence/TermsConsentRepository.kt` and `be/auth/domain/SignupService.kt`: validate names (data-model.md `user_account.first_name`, `user_account.last_name`), normalize and check uniqueness (`user_account.email`), apply `PasswordPolicy`, hash with Argon2id (`user_account.password_hash`), create the account with role `COACH` (`user_account.role_id`, FR-015), set `user_account.coach_id` to the new id when own training is on (FR-018), set `user_account.password_changed_at`, store consent (`terms_consent.terms_version` must equal the current version), create a session — all in one transaction
- [X] T035 [US1] `POST /api/v1/auth/signup` in `be/auth/api/AuthController.kt` with request/response DTOs per contracts/auth-api.yaml

### Mobile for User Story 1

- [ ] T036 [P] [US1] `app/auth/AuthApi.kt`: `signup()` and `legal()` on `ApiClient`
- [ ] T037 [US1] Login screen layout with navigation only in `app/auth/login/LoginScreen.kt`: hero, email and password fields, "Forgot password?" link, "Log in" button, "I'm a coach" card navigating to signup, client invite note (login action comes in US2) [Figma: 180:11781]
- [ ] T038 [US1] `app/auth/signup/SignupViewModel.kt` and `app/auth/signup/SignupScreen.kt`: form, live strength indicator, own-training toggle, consent with links opened in the browser, "Log in" link back, email error state derived per research R12 with a "Log in" action in the `EMAIL_TAKEN` message (spec edge case), network error with "Try again"; on success store the session and navigate to Account created [Figma: 180:11859]
- [ ] T039 [US1] `app/auth/signup/AccountCreatedScreen.kt`: greeting by first name, three first steps (all lead to the coach home until UC01, UC02, UC09 exist, FR-016), "Go to dashboard" → `CoachShell` [Figma: 180:11948]
- [ ] T040 [US1] Design check: compare Login layout, Signup (including the email error state) and Account created with the frame screenshots and fix differences [Figma: 180:11781, 180:11859, 180:11948]

**Checkpoint**: User Story 1 is fully functional and independently tested

---

## Phase 4: User Story 2 - User Logs In (Priority: P2)

**Goal**: Coaches and clients log in, land on their role's home and stay logged in (UC10 main
flow, 3b, 4a).

**Independent Test**: Log in as a coach and as the dev client; each reaches their home and is
still logged in after restart; 5 wrong passwords lock the email for 15 minutes (quickstart
scenarios 5–8).

### Tests for User Story 2 (required by principle VII)

- [X] T041 [P] [US2] `be-test/auth/domain/LoginThrottleTest.kt`: counting within the 15-minute window, lock on the 5th failure, unlock after `locked_until`, new window after expiry, reset on success
- [X] T042 [P] [US2] `be-test/auth/api/LoginIntegrationTest.kt`: `200` for coach and client with the correct `role`; identical `401 INVALID_CREDENTIALS` for a wrong password and an unknown email; email matched case-insensitively with spaces; `429 TOO_MANY_ATTEMPTS` with `Retry-After` after 5 failures, also for the correct password and for an unknown email
- [ ] T043 [P] [US2] `app-test/auth/login/LoginViewModelTest.kt` and `app-test/startup/StartupRouterTest.kt`: invalid credentials and lockout messages, values kept on network error; startup with a stored session routes by cached role, `401` from `/me` clears the session, offline keeps the cached route

### Backend for User Story 2

- [X] T044 [US2] Add the `login_throttle` changeset to `changelog 001` (data-model.md `login_throttle.email`, `login_throttle.failed_count`, `login_throttle.window_started_at`, `login_throttle.locked_until`)
- [X] T045 [US2] `be/auth/persistence/LoginThrottleRepository.kt` and `be/auth/domain/LoginThrottle.kt` per data-model.md state transitions "Login throttle"
- [X] T046 [US2] `be/auth/domain/LoginService.kt` (throttle check first, constant-time password verification also for unknown emails, an account without a role answers like invalid credentials per data-model.md `user_account.role_id`, session on success) and `POST /api/v1/auth/login` in `be/auth/api/AuthController.kt` per contracts/auth-api.yaml
- [X] T047 [P] [US2] Dev seed `be/dev/DevClientSeeder.kt` (`@Profile("dev")`): create the client test account from `DEV_CLIENT_EMAIL`/`DEV_CLIENT_PASSWORD` with role `CLIENT` (data-model.md `user_account.role_id`) and no coach if it does not exist

### Mobile for User Story 2

- [ ] T048 [P] [US2] Extend `app/auth/AuthApi.kt` with `login()` and `me()`
- [ ] T049 [US2] `app/auth/login/LoginViewModel.kt` and the login action in `app/auth/login/LoginScreen.kt`: show/hide password, `INVALID_CREDENTIALS` and `TOO_MANY_ATTEMPTS` messages below the password field per research R12, network error with "Try again", email kept; on success store the session and open the role's shell (FR-004) [Figma: 180:11781]
- [ ] T050 [US2] Startup routing in `app/startup/StartupRouter.kt` used by `app/App.kt` per research R11
- [ ] T051 [US2] Design check: Login including the error states against the frame and research R12 [Figma: 180:11781]

**Checkpoint**: User Stories 1 and 2 work independently

---

## Phase 5: User Story 3 - User Resets a Forgotten Password (Priority: P3)

**Goal**: A user requests a link, opens it in the app, sets a new password and logs in with it
(UC10 3a, 3a.4a, 3a.5a).

**Independent Test**: Request a reset for the coach, open the link from Mailpit on the device,
set a new password, log in with it; the old password and other sessions stop working; an
expired link offers a new one (quickstart scenarios 9–13).

### Tests for User Story 3 (required by principle VII)

- [X] T052 [P] [US3] `be-test/auth/domain/PasswordResetServiceTest.kt`: issuing revokes earlier valid reset tokens; validity 1 hour; single use; completing sets `used_at`, revokes all sessions and updates `password_changed_at`; a policy error keeps the token valid; resend works for expired and used tokens; an unknown email creates no token and no `email_log` row
- [X] T053 [P] [US3] `be-test/auth/api/PasswordResetIntegrationTest.kt`: `202` identical for existing and unknown emails; `verify` `200` with email / `410 RESET_LINK_INVALID`; `complete` `200`, `410`, `422`; `resend` `202`; exactly one email captured with a link whose fragment token works; `email_log` row `SENT` without link or token
- [ ] T054 [P] [US3] `app-test/auth/reset/DeepLinkParserTest.kt` and `app-test/auth/reset/SetNewPasswordViewModelTest.kt`: token parsed from the HTTPS and custom-scheme fragment; valid → form with read-only email, `410` → expired route; policy errors shown; success → login with prefilled email

### Backend for User Story 3

- [X] T055 [US3] Add the `email_log` changeset to `changelog 001` (data-model.md `email_log.id`, `email_log.user_id`, `email_log.recipient`, `email_log.type`, `email_log.status`, `email_log.error`, `email_log.created_at`, `email_log.sent_at`)
- [X] T056 [P] [US3] `be/mail/EmailLogRepository.kt` and `be/mail/MailSender.kt`: create a `PENDING` row in the caller's transaction, send asynchronously after commit, update to `SENT` (`email_log.sent_at`) or `FAILED` (`email_log.error`, truncated), never store link, token or body (FR-021a, research R7)
- [X] T057 [P] [US3] Reset email template `backend/src/main/resources/templates/mail/password-reset.txt` and `be/auth/mail/PasswordResetEmail.kt` building the link `{PUBLIC_BASE_URL}/r/reset-password#token=…` per contracts/deep-links.md
- [X] T058 [US3] `be/auth/domain/PasswordResetService.kt`: request (normalize email; for an existing account revoke valid reset tokens, create a `PASSWORD_RESET` token with data-model.md `auth_token.expires_at` = now + 1 hour, log and send the email), verify, complete (`PasswordPolicy`, new hash, `auth_token.used_at`, revoke sessions, `user_account.password_changed_at`), resend by token per data-model.md state transitions "Password reset token"
- [X] T059 [US3] `be/auth/api/PasswordResetController.kt`: `POST /api/v1/auth/password-reset`, `/verify`, `/complete`, `/resend` per contracts/auth-api.yaml
- [X] T060 [P] [US3] Web routes per contracts/deep-links.md: landing page rendered by `be/web/ResetLandingController.kt` from `backend/src/main/resources/templates/web/reset-password.html` ("Open in LogIt" with the fragment copied to `logit://reset-password`, TestFlight link on iOS and APK link on Android from `LogItProperties`, research R17) and `be/web/WellKnownController.kt` (`assetlinks.json`, `apple-app-site-association` from `LogItProperties`)

### Mobile for User Story 3

- [ ] T061 [P] [US3] Extend `app/auth/AuthApi.kt` with `requestPasswordReset()`, `verifyResetToken()`, `completePasswordReset()`, `resendResetLink()`
- [ ] T062 [US3] Deep links: `app/auth/reset/DeepLinkParser.kt`; Android App Link (`autoVerify`) and `logit` scheme intent filters in `mobile/composeApp/src/androidMain/AndroidManifest.xml` handled in `MainActivity.kt`; iOS Associated Domains entitlement (`applinks:` host from `Config.xcconfig`), URL scheme and bundle identifier placeholder in `mobile/iosApp/Configuration/Config.xcconfig` (research R17), forwarded to the shared navigation
- [ ] T063 [US3] `app/auth/reset/ForgotPasswordViewModel.kt` and `ForgotPasswordScreen.kt` (email prefilled from the login screen, "Send reset link", "Log in" link) [Figma: 298:13130]
- [ ] T064 [P] [US3] `app/auth/reset/ResetLinkSentScreen.kt` ("Check your email", "Back to log in") [Figma: 298:13200]
- [ ] T065 [US3] `app/auth/reset/SetNewPasswordViewModel.kt` and `SetNewPasswordScreen.kt` (verify on open, read-only email, password with strength indicator, "Save password", then login with the email prefilled) [Figma: 298:13245]
- [ ] T066 [P] [US3] `app/auth/reset/ResetLinkExpiredScreen.kt` ("Request new link" → resend → Reset link sent) [Figma: 298:13309]
- [ ] T067 [US3] Wire "Forgot password?" in `app/auth/login/LoginScreen.kt` and the email prefill after a completed reset
- [ ] T068 [US3] Design check: all four reset screens against their frames [Figma: 298:13130, 298:13200, 298:13245, 298:13309]

**Checkpoint**: User Stories 1–3 work independently

---

## Phase 6: User Story 4 - User Logs Out (Priority: P4)

**Goal**: A logged-in coach or client logs out in the profile (UC10 5a).

**Independent Test**: Profile → "Log out" → login screen; after a restart the login screen is
still shown (quickstart scenario 14).

### Tests for User Story 4 (required by principle VII)

- [X] T069 [P] [US4] `be-test/auth/api/LogoutAuthorizationTest.kt`: without a token `401`; logout revokes only the caller's session (`auth_token.revoked_at`), another session of the same user and sessions of other users stay valid
- [ ] T070 [P] [US4] `app-test/home/ProfileViewModelTest.kt`: logout clears the stored session and routes to login, also when the API call fails offline

### Implementation for User Story 4

- [X] T071 [US4] `POST /api/v1/auth/logout` in `be/auth/api/AuthController.kt` revoking the current session per contracts/auth-api.yaml
- [ ] T072 [US4] Extend `app/auth/AuthApi.kt` with `logout()`; `app/home/ProfileViewModel.kt` and `app/home/ProfileScreen.kt` (header and "Log out" only) added as the Profile tab of both shells [Figma: 202:12513, 129:9625]
- [ ] T073 [US4] Design check: both profile screens (the implemented part) against their frames [Figma: 202:12513, 129:9625]

**Checkpoint**: all four stories work independently

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Retention, security checks and documentation across stories

- [X] T074 [P] `be/auth/domain/CleanupJob.kt`: daily deletion of `auth_token` rows expired, used or revoked more than 30 days ago and `email_log` rows older than 90 days (data-model.md `auth_token`, `email_log` retention rules), with a test in `be-test/auth/domain/CleanupJobTest.kt`
- [X] T075 [P] `be-test/common/LogSafetyTest.kt`: run signup, login and the full reset flow with captured logs and assert no password, session token or reset token appears (FR-019)
- [X] T076 [P] `be-test/common/CacheControlTest.kt`: every `/api/**` response has `Cache-Control: no-store` (research R16)
- [ ] T077 [P] Update `README.md` (how to run: link to quickstart, required environment variables) and `docs/design/figma-screens.md` if frames changed during implementation
- [ ] T078 Security review: `.gitignore` covers all new file types, no secrets in `application.yml`, `docker-compose.yml` or the iOS/Android projects, `.env.example` has no values
- [ ] T079 Run [quickstart.md](quickstart.md) end to end on Android and iOS, including the security spot checks

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: no dependencies
- **Foundational (Phase 2)**: depends on Setup; BLOCKS all user stories
- **User Stories (Phases 3–6)**: depend on Foundational; done in priority order US1 → US2 → US3 → US4
- **Polish (Phase 7)**: after all stories

### User Story Dependencies

- **US1 (P1)**: after Foundational; no dependency on other stories
- **US2 (P2)**: after Foundational; reuses the Login screen layout from T037 (if US1 is skipped, T037 moves into US2)
- **US3 (P3)**: after Foundational; uses the Login screen for the entry link and prefill (T067)
- **US4 (P4)**: after Foundational; needs only the role shells from T029

### Within Each User Story

- Tests are written together with the code they test; a story is not done until they pass.
- Changeset → repository/domain service → endpoint → API client → view model → screen → design check.
- Changesets are appended to the same `changelog 001` file, so they are never parallel.

### Parallel Opportunities

- Setup: T002, T004, T005, T006 in parallel after T001/T003 start.
- Foundational: backend T009–T013 in parallel; mobile T019–T027 in parallel; backend and mobile tracks are independent.
- Each story: its test tasks marked [P] in parallel; backend and mobile tracks in parallel once the contract is fixed.

### Parallel Example: User Story 1

```text
Backend track: T030 → T032 → T033 [P] → T034 → T035
Mobile track:  T031 → T036 [P] → T037 → T038 → T039 → T040
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1: Setup
2. Phase 2: Foundational
3. Phase 3: User Story 1
4. **STOP and VALIDATE**: quickstart scenarios 1–4
5. Demo if ready

### Incremental Delivery

1. Setup + Foundational → foundation ready
2. US1 → validate → demo (MVP)
3. US2 → validate → demo
4. US3 → validate → demo
5. US4 → validate → demo
6. Polish → full quickstart run

---

## Notes

- [P] tasks = different files, no dependencies on incomplete tasks
- The [USn] label maps a task to its story for traceability
- Commits are made only with the thesis author's approval (see CLAUDE.md)
- Stop at any checkpoint to validate the story independently
