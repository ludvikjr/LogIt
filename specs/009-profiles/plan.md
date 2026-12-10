# Implementation Plan: Profile of the Client and the Coach

**Feature ID**: `009-profiles` | **Date**: 2026-11-27 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/009-profiles/spec.md`

**Use cases**: UC09 (steps 1–2), UC10 (5a), UC01 (trigger)

## Summary

The Profile tab of both roles gets its designed content. The client sees the card with the name and
"Client since", the coach and the current plan; the coach sees the card with "Coach since" and the
totals of clients, running blocks and reviewed workouts, the mode switch of `003` and "Invite
client". Both keep "Log out", available even when the profile cannot be loaded.

Two read-only endpoints serve the data from existing tables (research R1, R2); no table is added.
The app adds a `profile/` package with two screens and view models (R4).

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001–008 (Spring Boot 4.2, Spring Data JPA/Hibernate 7; Kotlin
Multiplatform + Compose Multiplatform 1.12, Ktor, navigation-compose); no new libraries

**Storage**: PostgreSQL, no schema change (see [data-model.md](data-model.md)); nothing stored on
the device

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in `commonTest`
(mobile)

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: one request per profile

**Constraints**: read only (FR-007); logout independent of the network (FR-006)

**Scope**: 2 new endpoints (`GET /me/profile`, `GET /coach/profile`); changed screens: the Profile
tab of the client and of the coach, the coach home (the attention hero, computed in the app from the
client list of `002`/`004`)

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | The profile hosts UC09 1–2, UC10 5a and the UC01 trigger and presents existing data only; functions without a use case (editing the profile, messages, the exercise library, account settings) are out of scope and on the TBD page. |
| II | Plan and actual are separate data | n/a | Nothing is logged or planned. |
| III | Privacy and authorization by design | yes | Both endpoints return the caller's data only and take no identifier; `/coach/profile` needs the coach role; authorization tests (R5). |
| IV | Logged data is never lost | n/a | Only reads. |
| V | UI follows Figma | yes | Both screens and the load error map to frames (Design Mapping); deferred elements were moved to TBD first. |
| VI | Simple basics, details on demand | yes | Totals on the card; details stay on the screens the rows open. |
| VII | Tests where the logic can break | yes | Counts of the coach's totals and the "since" dates (integration tests), view models and the "Month Year" text (R5). |
| VIII | Deliverable first | yes | Each profile is demonstrable on its own. |
| — | Repository content | yes | No secrets or personal data; no new file types. |

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Fetch each node with the
`figma-design-to-code` workflow before implementing and compare with `get_screenshot`. "Export all
results" of 202:12513 belongs to UC07 and is not implemented here.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Client – Profile | 421:16140 | `ClientProfileScreen` in the Profile tab | changed (was logout only) |
| Coach – Profile | 202:12513 | `CoachProfileScreen` in the Profile tab | changed (was mode switch and logout) |
| Profile – can't load | 391:17412, 391:17498 | the error state of both screens | new |
| Coach – Home – attention hero | 148:10671 | `AttentionHero` in `coach/NeedsAttention.kt` on the coach home | new |

### Components

| Figma component (variant) | Compose component | Exists? |
|---------------------------|-------------------|---------|
| Screen heading ("Account", "Profile") | `ScreenHeading` | yes |
| Profile card (avatar with ring, name, chip) | `ProfileCard` | no – create in `profile/` |
| Stat tiles of the coach card | `ProfileStat` | no – create in `profile/` |
| List section and rows with icon tile, value and chevron | `ListSection` and a `ProfileRow` | section yes, row – create in `profile/` |
| Mode switch row | `ModeSwitchRow` | yes |
| Avatar | `Avatar` | yes |
| Button Destructive (client) / Secondary (coach) | `LogItButton` | yes |
| Load error text and "Try again" | `FieldMessage`, `LogItButton(Secondary)` | yes |

### Tokens

All colors, type styles and effects exist in `LogItTheme`. Icons: `calendar`, `clipboard`, `send`,
`chevronRight`, `logout` exist; the icons of the coach card row and the plan row are checked against
the frames during implementation and added from Figma if missing.

## Project Structure

### Documentation (this feature)

```text
specs/009-profiles/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── profile-api.yaml   # REST API (OpenAPI 3.1)
├── checklists/requirements.md
└── tasks.md               # /speckit-tasks
```

### Source Code (repository root)

Paths follow the structure of 001–008; only changed or new parts are listed.

```text
backend/src/main/kotlin/com/logit/backend/
└── profile/
    ├── api/                # ProfileController (/me/profile), CoachProfileController (/coach/profile), DTOs
    └── domain/             # ProfileService

backend/src/test/kotlin/com/logit/backend/profile/   # integration and authorization tests

mobile/shared/src/
├── commonMain/kotlin/com/logit/app/
│   ├── profile/            # ProfileApi, view models, ClientProfileScreen, CoachProfileScreen, components
│   ├── home/RoleShell.kt   # the Profile tab renders the profile slot; logout and mode switch stay
│   └── App.kt              # wiring, navigation to the block detail and the invite sheet
└── commonTest/kotlin/com/logit/app/profile/   # view models and texts
```

**Structure Decision**: Same monorepo layout. A backend module `profile/` reads the `auth/`,
`block/` and `feedback/` repositories (read side only); an app package `profile/`.

## Complexity Tracking

> **Fill in ONLY if the Constitution Check has a "no"**

No deviations.
