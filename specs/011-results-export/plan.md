# Implementation Plan: Exporting Workout Results

**Feature ID**: `011-results-export` | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/011-results-export/spec.md`

**Use cases**: UC07

## Summary

The coach opens the export sheet from the client detail, the profile or the Progress tab, picks the
period, the content and XLSX or CSV. The backend builds the file in memory from the logs, comments,
feedback and videos and returns it without storing it (research R1 – R7); the app saves it to its
cache and opens the system share menu (R9). With "Video links" on, each video gets an app link
`/r/video#id=…` that opens the video in the app only for its coach or client (R8).

## Technical Context

**Language/Version**: Kotlin 2.4 (mobile app and backend), JVM 21

**Primary Dependencies**: as in 001–010; new in the backend: `org.dhatim:fastexcel` 0.20.2 (XLSX
writer) and, for tests only, `org.dhatim:fastexcel-reader` 0.20.2 (research R2); Android
`androidx.core` `FileProvider` (already on the classpath through AndroidX) and iOS UIKit
`UIActivityViewController` for sharing (R9)

**Storage**: none new – no table and no schema changelog ([data-model.md](data-model.md)); on the
device the created file in the cache directory `exports/` until the next export

**Testing**: JUnit 5 + Spring Boot Test + Testcontainers (backend), `kotlin.test` in `commonTest`
(mobile); manual check of the share menu on the Android emulator and the iOS simulator (R11)

**Target Platform**: iOS 16+, Android 8.0+ (minSdk 26), backend container (GHCR)

**Project Type**: mobile app + API (monorepo)

**Performance Goals**: an export of one client's current block is ready in under 2 s, so the whole
flow fits SC-001 (30 s); the export of all clients over all blocks stays a single request

**Constraints**: the export changes no data (FR-010, read-only transaction); the file contains
health data – not stored on the server, not logged, removed from the device cache by the next export
(constitution III); video links grant no access (FR-015)

**Scope**: 3 new endpoints (`GET /coach/exports/summary`, `GET /coach/exports/file`,
`GET /videos/{videoId}/link`) and the web route `GET /r/video`; new screen: the export sheet with its
states; changed: the client detail header, the coach profile, the coach Progress tab, deep link
handling

## Constitution Check

*GATE: Must pass before Phase 0 and again after the Phase 1 design.*

Checked before Phase 0 and re-checked after Phase 1 design; result unchanged.

| # | Principle | Pass? | How / notes |
|---|-----------|-------|-------------|
| I | Use cases are the source of truth | yes | UC07 main flow, 1a, 3a and 6a; the format change (XLSX instead of PDF) was made in UC07 first (Clarifications 2026-12-02). Nothing beyond UC07. |
| II | Plan and actual are separate data | yes | The export reads the prescription copied into the log and the performed sets side by side; swaps and coach-logged workouts are marked in their own columns (R4). |
| III | Privacy and authorization by design | yes | `CoachClientAccess` scoping, `404` for anything else; the file is not stored on the server and not cached (`no-store`); no names, comments or check-in answers in logs; video links carry no token and resolve only for the video's coach or client; authorization tests for all three endpoints (R6, R8, R10, R11). |
| IV | Logged data is never lost | n/a | The export only reads; a failed export keeps the sheet settings (FR-013). |
| V | UI follows Figma | yes | Every state maps to a frame, including the 4 designed for this feature; the PDF card stays on TBD (Design Mapping). |
| VI | Simple basics, details on demand | yes | The export lives one tap away in the client detail, the profile and the Progress tab; defaults let the coach export with one more tap. |
| VII | Tests where the logic can break | yes | CSV writer and sheet name unit tests, file content integration tests for both formats, authorization tests, app rule tests (R11). |
| VIII | Deliverable first | yes | US1 alone exports one client end to end; US2 adds the entry points for all clients. |
| — | Repository content | yes | No sample files committed; tests create and read the files in memory. |

## Design Mapping *(mandatory if the feature has UI)*

Source: Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2". Fetch each node with the
`figma-design-to-code` workflow before implementing and compare with `get_screenshot`.

### Screens

| Screen (spec) | Figma frame | Composable / route | New / changed |
|---------------|-------------|--------------------|---------------|
| Export results sheet | 184:11927 | `ExportSheet` / `Route.Export(clientId: String?)` | new |
| Custom range with dates | 407:15872 | `ExportSheet` (period `RANGE`, `PlatformDatePicker`) | new |
| All clients | 407:15999 | `ExportSheet` (`clientId = null`) | new |
| Nothing to export, file not created | 407:16107, 407:16247 | `ExportSheet` footer message | new |
| Client detail – export icon | 150:11041 | `ClientDetailScreen` (`004`) header action | changed |
| Coach profile – "Export all results" | 202:12513 | `CoachProfileScreen` (`009`) `ProfileRow` | changed |
| Coach Progress – export icon | 202:12288 | `CoachProgressScreen` (`008`) title action | changed |
| Video link target | 190:12239, 195:12278, 261:13140 | `Route.VideoReview`, `Route.CoachFeedback`, `Route.LogSummary` (existing) | changed (deep link) |

### Components

| Figma component (variant) | Compose component | Exists? |
|---------------------------|-------------------|---------|
| Sheet header with close button | `LogItSheet` | yes |
| Avatar (client initial) / users icon tile | `Avatar`, `IconTile` | yes |
| Radio list rows in a card | `RadioRow` in `ListSection` / `DividedItems` | yes |
| Switch rows | `LogItSwitch` in a row of `ListSection` | yes |
| Date fields "From" / "To" with the calendar icon | `DateField` + `PlatformDatePicker` | picker yes; create `DateField` in `designsystem/components` |
| Format cards (icon tile, radio, title, description; selected outline) | `FormatCard` | no – create in `designsystem/components` |
| Button (Primary with icon `upload`) | `LogItButton` | yes |
| Footer message (danger caption) | text with `status/danger` as in `007` "feedback not sent" | yes (pattern) |
| Video link messages ("This video isn't available.") | `InfoBanner` (`designsystem/components/Fields.kt`) | yes |
| `icon/table`, `icon/chart` 20 px, `icon/users` on the avatar | Compose vector resources | `ic_table_20` no – convert from Figma 406:17537; `ic_chart_20` no – derive from `ic_chart_22`; `ic_users_22` yes |

### Tokens

All colors, type styles and the `Redesign/Card` shadow exist in `LogItTheme`; the selected format
card uses `accent/primary` for the outline and `accent/primary-soft` for the icon tile, the
unselected one `bg/inset`.

## Project Structure

### Documentation (this feature)

```text
specs/011-results-export/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── export-api.yaml    # REST API (OpenAPI 3.1)
│   └── deep-links.md      # video links in the file
├── checklists/requirements.md
└── tasks.md               # /speckit-tasks
```

### Source Code (repository root)

```text
backend/
├── build.gradle.kts, gradle/libs.versions.toml     # fastexcel, fastexcel-reader (test)
├── src/main/kotlin/com/logit/backend/
│   ├── export/
│   │   ├── api/            # ExportController (summary, file), DTOs, request parsing
│   │   ├── domain/         # ExportService (scoping, periods), ExportRows (planned value formatting),
│   │   │                   # CsvWriter, XlsxWriter, SheetNames, ExportFileNames
│   │   └── persistence/    # ExportQueryRepository (read-only projection queries)
│   ├── video/api/          # VideoLinkController (GET /videos/{id}/link)
│   ├── web/                # LandingController: kind "video"
│   └── common/api/ProblemCode.kt   # NOTHING_TO_EXPORT
└── src/test/kotlin/com/logit/backend/export/       # unit, integration and authorization tests

mobile/
├── androidApp/src/main/
│   ├── AndroidManifest.xml          # /r/video App Link, logit://video, FileProvider
│   └── res/xml/export_paths.xml
├── shared/src/commonMain/kotlin/com/logit/app/
│   ├── export/             # ExportApi, ExportRules, ExportViewModel, ExportSheet, expect FileSharer
│   ├── designsystem/components/   # FormatCard, DateField
│   ├── navigation/         # Route.Export, PendingLink.Video, DeepLinkParser kind "video"
│   ├── video/              # VideoLinkResolver (GET /videos/{id}/link)
│   ├── block/, profile/, progress/   # entry points
│   └── composeResources/drawable/    # ic_table_20, ic_chart_20
├── shared/src/commonTest/kotlin/com/logit/app/export/   # ExportRules tests; navigation/ deep link tests
├── shared/src/androidMain/kotlin/com/logit/app/export/  # FileSharer (FileProvider + ACTION_SEND)
└── shared/src/iosMain/kotlin/com/logit/app/export/      # FileSharer (UIActivityViewController)
```

**Structure Decision**: a new `export` module in the backend and the app, following the
`api/domain/persistence` split of earlier features; `persistence/` holds only a read-only Spring Data
repository with projection queries over the existing tables (`001` research R18), no entity. The
video link resolver belongs to the `video` module of `010`.

## Complexity Tracking

No deviations.
