# Implementation Plan: Client details overview

**Feature ID**: `012-client-details` | **Date**: 2026-12-04 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/012-client-details/spec.md`

**Use cases**: UC01, UC02

## Summary

The client and their coach can see the personal details entered at activation (UC01 step 5). The
existing responses of the client's profile (`009`) and the coach's client detail (`004`) get an
optional `details` object (research R1), so no new endpoint and no new authorization path is needed.
The app shows the section "Your details" in the client's profile, a "Details" row in the client
detail that opens the sheet "Client details", and the client summary in the block form's "Client"
row, which opens the same sheet. The age and the texts are computed in shared code (R5). No schema
change.

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001–011; nothing new

**Storage**: none new – reads `user_account` and `client_details` ([data-model.md](data-model.md))

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in `commonTest`
(mobile); the quickstart on the Android emulator and the shared tests on the iOS simulator

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: not specified; the details add a few fields to responses that are already
loaded

**Constraints**: the details are health-related data (constitution III): readable only by the
client and the coach of an active collaboration, masked in logs, never exported (FR-008, FR-009)

**Scope**: changed responses `GET /api/v1/me/profile` and `GET /api/v1/coach/clients/{clientId}`
([contracts/client-details-api.yaml](contracts/client-details-api.yaml)); new sheet route
`ClientDetails`; changed screens: client profile, client detail, block form; new design-system
component `DetailRow`

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | UC01 step 5 makes the data accessible to the client and the coach; UC02 is where the coach uses it. Editing, weight history and contacting the client are out of scope. |
| II | Plan and actual are separate data | n/a | no workout data |
| III | Privacy and authorization by design | yes | the details ride on endpoints that already authorize the client and the active coach (R1); tests: the client's own profile contains them, the coach's client detail contains them, another coach gets 404; values stay masked in logs and out of the export (R6) |
| IV | Logged data is never lost | n/a | read-only |
| V | UI follows Figma | yes | four frames designed before planning (421:16140, 421:16312, 421:16524, 421:16679) and the component Detail row (421:16135); see Design Mapping |
| VI | Simple basics, details on demand | yes | the client detail and the block form show one summary line; the full details open in a sheet |
| VII | Tests where the logic can break | yes | unit tests of the age and the texts (R5), backend integration and authorization tests, view-model tests of the profile and the block form |
| VIII | Deliverable first | yes | US1 (client profile) works on its own; US2 and US3 add the coach's views |
| — | Repository content | yes | no new file types, no personal data in the repository (example values only) |

Post-design re-check: unchanged, all gates pass.

## Design Mapping *(mandatory if the feature has UI)*

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Client profile with details | 421:16140 | `ClientProfileScreen` (`Route.Home`, Profile tab) | changed: section "Your details" between the profile card and "Coach" |
| Client detail with the details row | 421:16312 | `ClientDetailScreen` (`Route.ClientDetail`) | changed: details card under the header |
| Client details sheet | 421:16524 | `ClientDetailsSheet` (`Route.ClientDetails`, sheet) | new |
| Block form with the client summary | 421:16679 | `BlockFormScreen` (`Route.BlockForm`) | changed: "Client" row with the summary and chevron |

### Components

| Figma component (variant) | Compose component | Exists? |
|---------------------------|-------------------|---------|
| Detail row (421:16135) | `DetailRow(icon, label, value)` | no – create in `designsystem/components/` |
| Profile row with chevron (129:9680) | `ProfileRow` (`009`) | yes – reused for "Details" |
| Block form row (153:11194) | the form row of `BlockFormScreen` | yes – gets an optional caption and chevron |
| Sheet header, Avatar | `LogItSheet`, `Avatar` | yes |
| Loading indicator (417:15993) | `LoadingIndicator` | yes |

### Tokens

`text/primary`, `text/secondary`, `text/tertiary` (the note), `accent/primary` +
`accent/primary-soft` (icon tiles), `bg/surface`, `border/subtle` (dividers); typography
`Redesign/Body Strong` (labels), `Redesign/Caption` (values, the summary, the note),
`Redesign/Overline` (section title). Icons `icon/mail`, `icon/cake`, `icon/ruler`, `icon/weight`,
`icon/phone`, `icon/user` already exist as drawables. No token is missing.

## Project Structure

### Documentation (this feature)

```text
specs/012-client-details/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/client-details-api.yaml
└── tasks.md             # /speckit-tasks
```

### Source Code (repository root)

```text
backend/src/main/kotlin/com/logit/backend/
├── invite/domain/ClientDetailsReader.kt        # new: builds the details object (email + client_details)
├── profile/api/ProfileDtos.kt, profile/domain/ProfileService.kt   # `details` in the client profile
└── block/api/BlockDtos.kt, block/api/BlockControllers.kt          # `details` in the client detail
backend/src/test/kotlin/com/logit/backend/
├── profile/api/ProfileApiIntegrationTest.kt     # details in the profile
├── block/api/BlockApiIntegrationTest.kt         # details for the coach, null for own training, 404 for another coach
└── export/…                                     # the export does not contain the date of birth

mobile/shared/src/commonMain/kotlin/com/logit/app/
├── designsystem/components/DetailRow.kt         # new component (Figma 421:16135)
├── profile/                                     # ClientDetails model, texts, the profile section
├── block/                                       # ClientDetail.details, details card, block form row, ClientDetailsSheet
├── navigation/Route.kt                          # Route.ClientDetails (sheet)
└── App.kt                                       # sheet registration and navigation
mobile/shared/src/commonTest/kotlin/com/logit/app/
└── profile/ClientDetailsTextsTest.kt, block/…   # formatting and view-model tests
```

**Structure Decision**: existing monorepo modules; the backend reader lives next to the
`client_details` entity in `invite/` (where `002` created it) and is used by `profile` and `block`.

## Complexity Tracking

No deviations.
