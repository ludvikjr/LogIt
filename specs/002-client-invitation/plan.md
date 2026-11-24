# Implementation Plan: Client Invitation and Account Activation

**Feature ID**: `002-client-invitation` | **Date**: 2026-11-24 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/002-client-invitation/spec.md`

**Use cases**: UC01

## Summary

A coach invites a client by name and email; the invite creates the client's account in the state
`INVITED` with a 7-day single-use link sent by email. The client opens the link in the app,
accepts the invite (consenting to the terms), creates a password, fills in personal details and
activates the account in one request, after which they are logged in. An expired link lets the
client request a new invite, which the coach sees on the home screen and in the client list and
resends with prefilled data. Details in [research.md](research.md); the feature reuses sessions,
password rules, email sending, link delivery and the design system of `001-login-coach-signup`.
CI is changed to publish artifacts only from `main`.

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001 (Spring Boot 4.2, Spring Data JPA/Hibernate 7, Liquibase,
Spring Mail; Kotlin Multiplatform + Compose Multiplatform 1.12, Ktor, navigation-compose);
no new libraries – the date picker uses the platform APIs (research R9)

**Storage**: PostgreSQL; Liquibase changelog `002-client-invitation.sql` (data-model.md);
session on the device as in 001

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in
`commonTest` (mobile); no UI tests

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: not specified beyond SC-001 – SC-003

**Constraints**: nothing stored until activation succeeds (FR-016, research R3); invited accounts
indistinguishable from unknown emails in login and reset (research R2); health-related details
never logged (constitution III); form values kept on errors (constitution IV)

**Scope**: 3 coach endpoints, 3 invite endpoints, generalized landing route `/r/{kind}`;
10 app screens or states plus the client list and the request row on the coach home

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | Every UC01 flow is covered (spec, Use Case Coverage); parts of the Figma client list and home screen that belong to UC02/UC05/UC06/UC09 stay out (spec, Out of Scope). |
| II | Plan and actual are separate data | n/a | No training data. |
| III | Privacy and authorization by design | yes | Coach endpoints require the `COACH` role and are scoped by the caller (research R11); client details readable only by the client and their coach, never logged; consent recorded at activation; authorization tests for all new endpoints. |
| IV | Logged data is never lost | yes | Invite and activation forms keep values on network and validation errors; activation values are kept in the app across the three steps until the single activation request succeeds. |
| V | UI follows Figma | yes | Every screen maps to a frame (Design Mapping); derived states: email error, consent sentence, link states USED/REPLACED, logout prompt. |
| VI | Simple basics, details on demand | yes | Client list shows only invites and names; no extra data. |
| VII | Tests where the logic can break | yes | Unit tests for invite state and validation rules; authorization tests for coach endpoints; integration tests of the flows; shared view-model tests. |
| VIII | Deliverable first | yes | Delivered after 001 per the constitution order; US1–US3 are independent increments. |
| — | Repository content | yes | No new secrets or file types; CI publishes only from `main`. |

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Fetch each node with the
`figma-design-to-code` workflow before implementing and compare with `get_screenshot`.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Clients – invites and active clients | 148:11061 (sections "Invites", "Active") | `ClientsScreen` (Clients tab of `RoleShell`) | new |
| Invite client | 149:10835 | `InviteClientSheet` / `Route.InviteClient` | new |
| Invite client – email error | derived from 149:10835 | `InviteClientSheet` error state | new |
| Invite sent | 149:10901 | `InviteSentScreen` | new |
| Resend invite | 149:10956 | `InviteClientSheet(mode = Resend)` / `Route.ResendInvite(clientId)` | new |
| Resend invite sent | 149:11021 | `InviteSentScreen(mode = Resend)` | new |
| Coach home – invite request row | 148:10660 (request row only) | `HomeContent` invite requests | changed |
| Account created – "Invite your first client" | 180:11948 | `AccountCreatedScreen` → `Route.InviteClient` | changed |
| Accept invite (+ consent sentence) | 144:9803 | `AcceptInviteScreen` / `Route.Invite(token)` | new |
| Create password | 294:13106 | `InvitePasswordScreen` | new |
| Your details | 144:9862 | `InviteDetailsScreen` | new |
| Account activated | 144:9973 | `AccountActivatedScreen` | new |
| Invite expired | 144:10011 | `InviteExpiredScreen` | new |
| New invite requested | 144:10044 | `NewInviteRequestedScreen` | new |
| Link used / replaced | derived from 144:10011 | `InviteLinkStateScreen` | new |
| Logout prompt for an invite link | derived (dialog in the style of 146:10576) | `LogoutForInviteDialog` | new |

### Components

| Figma component / pattern (variant) | Compose component | Exists? |
|-------------------------------------|-------------------|---------|
| Button (Primary, with leading icon) | `LogItButton` | yes |
| Tab bar (Coach, Clients active) | `LogItTabBar` | yes – enable the Clients tab |
| Sheet with handle and close button (149:10835) | `LogItSheet` | no – create |
| Field with icon tile (invite form) | `TileTextField` | no – create |
| Info banner (accent soft, clock icon) and warning banner (secondary soft) | `InfoBanner(tone)` | no – create |
| List section with overline title | `ListSection` | no – create |
| Invite row with avatar initials and status chip (Pending / Resend) | `InviteRow`, `Avatar`, `StatusChip` | no – create |
| Details card rows with icon tile and editable value (144:9862) | `DetailsRow` (text, number, date) | no – create |
| Date picker (no Figma frame; research R9) | `PlatformDatePicker` (`expect`/`actual`): iOS `UIDatePicker` sheet, Android `WheelDatePickerSheet` | no – create |
| Status badge with decorations | `StatusBadge` | yes |
| Password field with strength indicator | `PasswordField` | yes |

### Tokens

All colors, type styles and effects already exist in `LogItTheme`; no new tokens are needed. The
expired invite and the request state use `accent/secondary` and `accent/secondary-soft` as in
Figma. Icons to add from the frames: `icon/calendar`, `icon/cake`, `icon/ruler`, `icon/weight`,
`icon/phone`, `icon/clock` (16–18 px), `icon/alert`, `icon/x`, `icon/plus`, `icon/check-circle`,
plus the sizes used by the new screens (converted like in 001).

## Project Structure

### Documentation (this feature)

```text
specs/002-client-invitation/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── invites-api.yaml   # REST API (OpenAPI 3.1)
│   └── invite-link.md     # link, landing route, email
├── checklists/requirements.md
└── tasks.md               # /speckit-tasks
```

### Source Code (repository root)

Paths follow the structure of 001; only changed or new parts are listed.

```text
.github/workflows/
├── backend.yml                       # image job only on push to main (research R12)
└── mobile.yml                        # APK artifact only on push to main

backend/src/main/
├── kotlin/com/logit/backend/
│   ├── auth/persistence/             # UserAccount.status, inviteRequestedAt, activatedAt; TokenType.INVITE
│   ├── auth/domain/                  # Login/Session/PasswordReset accept only ACTIVE accounts
│   ├── invite/
│   │   ├── api/                      # CoachInviteController, CoachClientsController, InviteController, DTOs
│   │   ├── domain/                   # InviteService, ActivationService, ClientDetailsValidator, InviteState
│   │   ├── persistence/              # ClientDetails entity + repository
│   │   └── mail/                     # ClientInviteEmail (HTML + text)
│   ├── mail/                         # MailDispatcher: multipart HTML + text; EmailType.CLIENT_INVITE
│   └── web/                          # LandingController for /r/{kind}
└── resources/
    ├── db/changelog/sql/002-client-invitation.sql
    └── templates/mail/client-invite.html, client-invite.txt

backend/src/test/kotlin/com/logit/backend/invite/   # unit, authorization and integration tests

mobile/shared/src/
├── commonMain/kotlin/com/logit/app/
│   ├── coach/                        # ClientsScreen, InviteClientSheet, InviteSentScreen, view models, CoachApi
│   ├── invite/                       # AcceptInvite, InvitePassword, InviteDetails, AccountActivated,
│   │                                 # InviteExpired, NewInviteRequested, InviteLinkState, view models, InviteApi
│   ├── designsystem/components/      # LogItSheet, TileTextField, InfoBanner, ListSection, InviteRow,
│   │                                 # Avatar, StatusChip, DetailsRow, PlatformDatePicker (expect)
│   ├── home/                         # Clients tab enabled, invite request rows on the coach home
│   └── navigation/                   # Route.Invite*, DeepLinkParser for /r/invite and logit://invite
├── androidMain/                      # PlatformDatePicker (design-system wheel picker)
└── iosMain/                          # PlatformDatePicker (UIDatePicker)

mobile/androidApp/src/main/AndroidManifest.xml      # intent filters for /r/invite and logit://invite
```

**Structure Decision**: Same monorepo layout as 001. The invitation is a new backend module
`invite/` next to `auth/`, and new mobile packages `coach/` (coach side) and `invite/` (client
onboarding).

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

No deviations.
