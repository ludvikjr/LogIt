# Implementation Plan: Login and Coach Account Signup

**Feature ID**: `001-login-coach-signup` | **Date**: 2026-11-24 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-login-coach-signup/spec.md`

**Use cases**: UC10, UC11

## Summary

The feature lets a coach create an account (UC11), lets coaches and clients log in, stay logged
in and log out (UC10 main flow, 5a), and lets users reset a forgotten password through an emailed
link that opens the app (UC10 3a). As the first feature, it also creates the monorepo skeleton:
a Kotlin + Spring Boot backend with PostgreSQL, a Kotlin Multiplatform + Compose Multiplatform
app for Android and iOS, the shared design system built from the Figma tokens, local Docker
Compose environment and separate CI pipelines.

Technical approach (details in [research.md](research.md)): opaque bearer session tokens and
password reset tokens stored as hashes in one token table, sessions with a sliding 30-day expiry;
one role per account and a `coach_id` reference (a coach with own training is their own coach); Argon2id password hashes; password rules per OWASP ASVS
5.0 L1 with a bundled list of the 10,000 most common passwords evaluated in both the backend
(authoritative) and the app (live strength indicator); login throttling keyed by email; reset
links as HTTPS App Links / Universal Links with a fallback landing page; emails over SMTP sent
asynchronously.

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21 (backend, Android build)

**Primary Dependencies**: Kotlin Multiplatform + Compose Multiplatform 1.12, JetBrains
navigation-compose and lifecycle-viewmodel-compose, Ktor client, kotlinx.serialization (mobile);
Spring Boot 4.2 with Spring Web MVC, Spring Security, Spring Data JPA (Hibernate 7), Spring Mail,
Validation, Liquibase, Bouncy Castle for Argon2 (backend); both built with Gradle 9.6 and the Gradle
Wrapper; exact versions pinned in each part's `gradle/libs.versions.toml` (research R1)

**Storage**: PostgreSQL 17 with Liquibase SQL changelogs (backend; research R14); iOS Keychain and Android
Keystore-encrypted preferences for the session token and the cached user summary (research R10)

**Testing**: JUnit 5, Spring Boot Test, Testcontainers PostgreSQL (backend); `kotlin.test` in
`commonTest` (mobile); no UI tests in this feature (only UC04 requires one)

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend as a JVM 21 application in
Docker, exposed to phones through a Cloudflare Tunnel (research R16)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: not specified beyond the spec's user-facing criteria (SC-001, SC-002,
SC-006)

**Constraints**: passwords and tokens never in logs or URLs sent to the server (FR-019, research
R8); identical responses for existing and non-existing accounts in login, throttling and reset
(SC-004); form values kept on network errors (principle IV); secrets only via environment
variables (Repository Content)

**Scope**: 9 API endpoints and 5 web routes (see [contracts/](contracts/)); 9 screens plus the
role shells with profile log-out (see Design Mapping)

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | Every scenario of UC10 and UC11 is mapped in the spec's Use Case Coverage; every endpoint in the contract references its UC flow. Client activation and home screen content stay out (UC01, UC03, UC05, UC06). |
| II | Plan and actual are separate data | n/a | No training data in this feature. |
| III | Privacy and authorization by design | yes | Session filter on the backend for all non-public endpoints; `/me` and logout act only on the caller's own session; authorization tests for every authenticated endpoint; no health data collected; passwords and tokens excluded from logs; consent version recorded. |
| IV | Logged data is never lost | yes | All auth forms keep entered values on network or validation errors and offer "Try again" (password is cleared only after a server-side signup error, as the spec requires). |
| V | UI follows Figma | yes | Every screen maps to a frame (Design Mapping); both `[MISSING DESIGN]` states are derived from existing screens and tokens (research R12); all values from the Compose theme. |
| VI | Simple basics, details on demand | yes | Screens follow the Figma frames, which show only the current step. |
| VII | Tests where the logic can break | yes | Unit tests: password policy, email normalization, login throttling, reset-token lifecycle, session expiry; authorization tests for `/me` and `/auth/logout`; shared tests for the app's password policy and view-model states. |
| VIII | Deliverable first | yes | Delivered and demonstrable on its own: backend + both apps; stories US1–US4 are independent increments. |
| — | Repository content | yes | `.env` stays git-ignored and only `.env.example` is committed; keystores, signing keys and `local.properties` are already covered by `.gitignore`; SMTP credentials and app association values come from environment variables. The new `shared/common-passwords.txt` is a public list, not sensitive data. |

Platform-specific code (Keychain/Keystore storage, deep-link entry) is the unavoidable minimum
allowed by the Technical Constraints; it is not a deviation.

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Before implementing a
screen, fetch its node with the `figma-design-to-code` workflow and compare the result with
`get_screenshot`.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Login | 180:11781 | `LoginScreen` / `Route.Login` | new |
| Login – invalid credentials, locked out, network error | derived from 180:11781 (research R12) | `LoginScreen` error state | new |
| Coach signup | 180:11859 | `SignupScreen` / `Route.Signup` | new |
| Signup – email error | derived from 180:11859 (research R12) | `SignupScreen` field error state | new |
| Account created | 180:11948 | `AccountCreatedScreen` / `Route.AccountCreated` | new |
| Password reset – email entry | 298:13130 | `ForgotPasswordScreen` / `Route.ForgotPassword` | new |
| Password reset – confirmation | 298:13200 | `ResetLinkSentScreen` / `Route.ResetLinkSent` | new |
| Set new password | 298:13245 | `SetNewPasswordScreen` / `Route.SetNewPassword(token)` | new |
| Invalid password reset link | 298:13309 | `ResetLinkExpiredScreen` / `Route.ResetLinkExpired(token)` | new |
| Coach home (destination only) | 148:10660 | `CoachShell` with Tab bar, Home tab header only | new (shell) |
| Client home (destination only) | 128:9299 | `ClientShell` with Tab bar, Home tab header only | new (shell) |
| Coach profile – log out | 202:12513 | `ProfileScreen(role = Coach)`: header and "Log out" only | new (partial) |
| Client profile – log out | 421:16140 | `ProfileScreen(role = Client)`: header and "Log out" only | new (partial) |

Home and profile screens get only what this feature needs: the role-specific Tab bar, screen
headers and the "Log out" button. Other tabs are added by the features that own them.

### Components

| Figma component (variant) | Compose component | Exists? |
|---------------------------|-------------------|---------|
| Button (Primary, Dark, Secondary, Destructive) | `LogItButton(style, label, icon)` | no – create |
| Tab bar (Role × Active) | `LogItTabBar(role, active)` | no – create |
| `icon/*` (chevronLeft, user, mail, lock, check, dumbbell, send, clock, sparkle, clipboard) | `LogItIcons` (vector resources) | no – create |
| Text field with label and leading icon (not a Figma component; from 180:11859) | `LogItTextField(label, icon, value, error, readOnly)` | no – create |
| Password field with "Show" and strength indicator (from 180:11859) | `PasswordField` + `PasswordStrengthIndicator(level, hint)` | no – create |
| Switch row "I also train myself" (from 180:11859) | `ToggleCard` | no – create |
| Checkbox with linked text (from 180:11859) | `ConsentCheckbox` | no – create |
| Nav bar with back icon button (from 180:11859) | `LogItTopBar(title, onBack)` | no – create |
| Status badge (from 298:13200, 298:13309) | `StatusBadge(icon, tone)` | no – create |

### Tokens

All tokens used by the screens above become the Compose theme (`LogItTheme`) in
`designsystem/`:

- Colors: `accent/primary`, `accent/primary-soft`, `accent/secondary`, `accent/secondary-soft`,
  `accent/tertiary`, `accent/tertiary-soft`, `bg/canvas`, `bg/surface`, `bg/inset`, `bg/hero`,
  `text/primary`, `text/secondary`, `text/tertiary`, `text/on-accent`, `text/on-secondary`,
  `text/on-hero`, `text/on-hero-muted`, `border/subtle`, `status/danger`, `status/danger-soft`
  (error states, research R12)
- Typography: `Redesign/Display L`, `Redesign/Title 2`, `Redesign/Body`, `Redesign/Body Strong`,
  `Redesign/Caption`, `Redesign/Caption Strong`, `Redesign/Overline` – with the platform system
  font until TODO(FONT) is decided (constitution V)
- Effects: `Redesign/Card`, `Redesign/Glow`

The full palette from Foundations / Semantic palette (`173:11771`) is added at once so later
features do not need to touch the theme.

## Project Structure

### Documentation (this feature)

```text
specs/001-login-coach-signup/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/
│   ├── auth-api.yaml    # REST API (OpenAPI 3.1)
│   └── deep-links.md    # reset link, app links, web routes
├── checklists/
│   └── requirements.md
└── tasks.md             # Phase 2 output (/speckit-tasks)
```

### Source Code (repository root)

This feature defines the default structure; later plans follow it.

```text
.github/workflows/
├── backend.yml                  # paths: backend/**, shared/**
└── mobile.yml                   # paths: mobile/**, shared/**

docker-compose.yml               # PostgreSQL + Mailpit; cloudflared under the `tunnel` profile
.env.example                     # variable names without values

shared/
└── common-passwords.txt         # SecLists 10k list, copied into both builds (research R4)

backend/                         # Kotlin + Spring Boot, Gradle (gradlew), own CI pipeline
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/libs.versions.toml
├── src/main/kotlin/com/logit/backend/
│   ├── LogItApplication.kt
│   ├── common/                  # problem details, clock, security filter, config properties
│   ├── auth/
│   │   ├── api/                 # AuthController, PasswordResetController, MeController, DTOs
│   │   ├── domain/              # PasswordPolicy, EmailNormalizer, LoginThrottle, tokens
│   │   ├── persistence/         # repositories for the tables in data-model.md
│   │   └── mail/                # reset email composition and async sending
│   ├── legal/                   # LegalController, current version config
│   └── web/                     # landing page and .well-known routes
├── src/main/resources/
│   ├── application.yml
│   ├── db/changelog/
│   │   ├── db.changelog-master.yaml   # includeAll of sql/
│   │   └── sql/001-login-coach-signup.sql
│   ├── static/                  # landing page, legal pages
│   └── templates/mail/
└── src/test/kotlin/com/logit/backend/
    └── auth/                    # unit tests, authorization tests, integration tests

mobile/                          # Kotlin Multiplatform + Compose Multiplatform, Gradle (gradlew), own CI pipeline
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/libs.versions.toml
├── shared/                      # KMP library with all shared code (research R9)
│   ├── src/commonMain/kotlin/com/logit/app/
│   │   ├── App.kt               # theme, navigation host, session routing
│   │   ├── AppContainer.kt      # manual dependency wiring
│   │   ├── designsystem/        # LogItTheme (tokens), components
│   │   ├── core/                # ApiClient, SessionManager, SessionStore interface
│   │   ├── auth/                # screens + view models: login, signup, account created, password reset
│   │   ├── home/                # RoleShell (tab bar, home header, profile with log out)
│   │   ├── navigation/          # routes, deep-link parsing
│   │   └── domain/              # PasswordPolicy, EmailValidator
│   ├── src/commonMain/composeResources/drawable/   # Figma icons as vector drawables
│   ├── src/commonTest/kotlin/com/logit/app/
│   ├── src/androidMain/         # Keystore-encrypted SessionStore
│   └── src/iosMain/             # MainViewController, Keychain SessionStore, deep-link entry
├── androidApp/                  # Android application: Application, MainActivity, manifest (App Links)
└── iosApp/                      # Xcode project, Associated Domains entitlement, URL scheme
```

**Structure Decision**: Monorepo with independent Gradle builds in `backend/` and `mobile/`
(constitution, Technical Constraints). The only shared file is the common-password list in
`shared/`, copied into both builds at build time; no shared Gradle module, so each part keeps its
own build and pipeline. Base packages: `com.logit.backend` and `com.logit.app`.

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

No deviations.
