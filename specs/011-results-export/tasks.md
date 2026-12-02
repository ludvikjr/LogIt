---

description: "Task list for 011-results-export"
---

# Tasks: Exporting Workout Results

**Input**: Design documents from `/specs/011-results-export/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII (research R11): an authorization test for every new
endpoint (principle III), unit tests of the CSV writer, the sheet and file names and the planned
value formatting, integration tests that read the produced files back, app tests of the sheet rules
and the video deep link. A test task belongs to the same story as the code it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] the coach exports a client's results, [US2] the coach exports the results of
  all clients
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- No changelog: the feature adds no schema (data-model.md)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`);
  platform code in `mobile/shared/src/androidMain/kotlin/com/logit/app/` and
  `mobile/shared/src/iosMain/kotlin/com/logit/app/` (`android/`, `ios/`)

---

## Phase 1: Setup

- [ ] T001 [P] Backend dependencies `org.dhatim:fastexcel` 0.20.2 and, for tests, `org.dhatim:fastexcel-reader` 0.20.2 in `backend/gradle/libs.versions.toml` and `backend/build.gradle.kts` (research R2)
- [ ] T002 [P] Android entries in `mobile/androidApp/src/main/AndroidManifest.xml`: the App Link path `/r/video` in the `autoVerify` filter, `logit://video` in the custom scheme filter, a `FileProvider` with authority `${applicationId}.exports` and `mobile/androidApp/src/main/res/xml/export_paths.xml` exposing only `cache/exports/` (research R8, R9)
- [ ] T003 [P] Icons `ic_table_20` from Figma `icon/table` and `ic_chart_20` from `icon/chart` in `mobile/shared/src/commonMain/composeResources/drawable/` (convert the SVG exports with `svg2vector.py`) [Figma: 406:17537, 126:9239]

---

## Phase 2: Foundational (Blocking Prerequisites)

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

- [ ] T004 [P] `NOTHING_TO_EXPORT` in `be/common/api/ProblemCode.kt` (contracts/export-api.yaml, `422`)
- [ ] T005 [P] `ExportQueryRepository` in `be/export/persistence/ExportQueryRepository.kt`: read-only projection queries for the set rows of given clients and a log date range or block ids, with the joins of data-model.md "Sources" (prescription copy, sets, exercise names, sent `exercise_comment` and `workout_feedback`, videos with `deleted_at IS NULL`), ordered as data-model.md "ExportRow" states; plus the counts for the summary (started blocks, saved logs, first block start)
- [ ] T006 [P] `ExportRows` in `be/export/domain/ExportRows.kt`: column groups per content switch and the cell values of the columns of data-model.md `ExportRow` (column order, XLSX type and content switch as listed there; `ExportRow` "Planned amount" and "Planned RPE" as a number or a range text, `ExportRow` "Planned weight (kg)" as a number or `max N` from `weight_mode`, `ExportRow` "Logged by coach" `Yes` or empty, `ExportRow` "Planned exercise" only for a swap, per-exercise and per-workout values repeated per set); unit tests in `be-test/export/domain/ExportRowsTest.kt` (research R4)
- [ ] T007 [P] `CsvWriter` in `be/export/domain/CsvWriter.kt` (research R3: BOM, commas, CRLF, quoting, ISO dates, decimal point, apostrophe before `=`, `+`, `-`, `@`, tab, CR); unit tests in `be-test/export/domain/CsvWriterTest.kt`
- [ ] T008 [P] `XlsxWriter` and `SheetNames` in `be/export/domain/XlsxWriter.kt` and `be/export/domain/SheetNames.kt` (research R2, R7): one sheet per client, typed date and number cells, text always as string cells, frozen and filtered header, column widths; sheet names without `[ ] : * ? / \`, at most 31 characters, unique with ` (2)`; unit tests in `be-test/export/domain/SheetNamesTest.kt` and `be-test/export/domain/XlsxWriterTest.kt` (read back with fastexcel-reader)
- [ ] T009 [P] `ExportFileNames` in `be/export/domain/ExportFileNames.kt` (research R7: ASCII slug of the client or `all-clients`, the period, the extension; `Content-Disposition` with `filename` and `filename*`); unit tests in `be-test/export/domain/ExportFileNamesTest.kt`
- [ ] T010 [P] Request and response DTOs in `be/export/api/ExportDtos.kt` per contracts/export-api.yaml: parsing and validation of data-model.md `ExportRequest.clientId`, `ExportRequest.period`, `ExportRequest.from`, `ExportRequest.to`, `ExportRequest.content`, `ExportRequest.format` (`422 VALIDATION_FAILED`), `ExportSummaryDto` with data-model.md `ExportSummary.clientCount`, `ExportSummary.clientName`, `ExportSummary.blockCount`, `ExportSummary.workoutsLogged`, `ExportSummary.currentBlock`, `ExportSummary.hasCurrentBlock`, `ExportSummary.firstBlockStart`
- [ ] T011 [P] `ExportApi` in `app/export/ExportApi.kt` with the models of contracts/export-api.yaml: `summary(clientId?)`, `file(request)` returning the bytes and the file name from `Content-Disposition`, `NOTHING_TO_EXPORT` mapped to its own result; `KtorExportApi`, `AppContainer.exportApi`, `FakeExportApi` in `app-test/testing/Fakes.kt`
- [ ] T012 [P] `expect class FileSharer` in `app/export/FileSharer.kt` (write the bytes to the cache `exports/` directory after emptying it, open the system share menu with the MIME type); `actual` in `android/export/FileSharer.android.kt` (`FileProvider`, `Intent.ACTION_SEND` in a chooser) and `ios/export/FileSharer.ios.kt` (`NSCachesDirectory`, `UIActivityViewController` from the top view controller, popover anchor on iPad) (research R9); add `androidx.core` to `androidMain` of `mobile/shared/build.gradle.kts` if `FileProvider` is not on its compile classpath
- [ ] T013 [P] Design-system components `FormatCard` (icon tile, radio, title, description, selected outline) and `DateField` (label, value, calendar icon, opens `PlatformDatePicker`) in `app/designsystem/components/FormatCard.kt` and `app/designsystem/components/DateField.kt` [Figma: 184:11993, 407:15872]
- [ ] T014 [P] `ExportRules` in `app/export/ExportRules.kt`: the offered periods ("Current block" only when `ExportSummary.hasCurrentBlock`), defaults (period "Current block", or "All blocks" without a current block, three content switches on, "Video links" off, XLSX), export enabled only with one of the first three switches on and a valid range (`from <= to`), button label "Export XLSX"/"Export CSV", period subtitles ("{block} · {start} – {end}", "Since {Month Year} · {n} blocks", "{start} – {end}"), header line "{n} blocks · {m} workouts logged" / "{n} clients · {m} workouts logged"; tests in `app-test/export/ExportRulesTest.kt`
- [ ] T015 `Route.Export(clientId: String?)` in `app/navigation/Route.kt` and its sheet destination in `app/App.kt`

**Checkpoint**: Foundation ready – user story work can begin

---

## Phase 3: User Story 1 - The coach exports a client's results (Priority: P1) 🎯 MVP

**Goal**: From the client detail the coach exports one client's results for a period as XLSX or
CSV, optionally with video links that open the video in the app, and shares the file.

**Independent Test**: As a coach with a client who has logged workouts, export the current block
as XLSX and all blocks as CSV and open both files (quickstart scenarios 1–10).

### Tests for User Story 1 (required by principle VII)

- [ ] T016 [P] [US1] Integration test in `be-test/export/ExportFileIntegrationTest.kt`: one client, both formats read back (header, one row per performed set, typed cells in XLSX, BOM in CSV), columns per content switch, `CURRENT_BLOCK`/`ALL_BLOCKS`/`RANGE` (inclusive bounds), swapped exercise with its planned exercise and planned values, coach-logged workout, check-in answers only with `COMMENTS`, video links only with `VIDEOS` and none for a deleted video, `422 NOTHING_TO_EXPORT`, `422 VALIDATION_FAILED` for a range without dates and for `content=VIDEOS` alone, `Content-Disposition` and `Cache-Control: no-store`, no row changed after the export (FR-010)
- [ ] T017 [P] [US1] Authorization test in `be-test/export/ExportAuthorizationTest.kt` for `GET /coach/exports/summary` and `GET /coach/exports/file`: another coach's client `404`, an inactive client `404`, the coach's own training `404`, a client's session `403`, no session `401`
- [ ] T018 [P] [US1] Test in `be-test/video/VideoLinkIntegrationTest.kt` for `GET /videos/{videoId}/link`: the coach of the active client gets `COACH`, the client gets `CLIENT` with `reviewed` per data-model.md `VideoLinkTarget.reviewed`, another coach, another client, a deleted and a not attached video get `404`, no session `401`
- [ ] T019 [P] [US1] `video` links in `app-test/navigation/DeepLinkParserTest.kt`: `https://{host}/r/video#id={uuid}` and `logit://video#id={uuid}` parse, a missing or non-UUID id is rejected

### Backend for User Story 1

- [ ] T020 [US1] `ExportService` in `be/export/domain/ExportService.kt` for one client: scoping of data-model.md `ExportRequest.clientId` with `CoachClientAccess.client` without the own training (research R6), the period resolution with the current block of `PlanStatusService` (research R5), rows from `ExportQueryRepository`, the file from `CsvWriter` or `XlsxWriter`, `NOTHING_TO_EXPORT` when there is no row, `@Transactional(readOnly = true)`, a log line with only the coach id, format, period kind and row count (research R10); `summary` for one client filling data-model.md `ExportSummary.clientCount` (1), `ExportSummary.clientName`, `ExportSummary.blockCount`, `ExportSummary.workoutsLogged`, `ExportSummary.currentBlock`, `ExportSummary.hasCurrentBlock`, `ExportSummary.firstBlockStart`
- [ ] T021 [US1] Video link cells in `be/export/domain/ExportRows.kt`: `{PUBLIC_BASE_URL}/r/video#id={videoId}` per video of the set, one per line (data-model.md `ExportRow` "Video links", research R8)
- [ ] T022 [US1] `ExportController` in `be/export/api/ExportController.kt`: `GET /api/v1/coach/exports/summary` and `GET /api/v1/coach/exports/file` per contracts/export-api.yaml with the MIME types, `Content-Disposition` from `ExportFileNames` and `Cache-Control: no-store`
- [ ] T023 [P] [US1] `VideoLinkController` in `be/video/api/VideoLinkController.kt`: `GET /api/v1/videos/{videoId}/link` returning data-model.md `VideoLinkTarget.viewer`, `VideoLinkTarget.logId` and `VideoLinkTarget.reviewed`; `404` for anyone else and for deleted or not attached videos (contracts/export-api.yaml)
- [ ] T024 [P] [US1] Landing page kind `video` in `be/web/LandingController.kt` ("Open the video", "Open the link in the LogIt app to watch the video.") per contracts/deep-links.md; `/r/**` stays public in `be/common/security/SecurityConfig.kt`

### Mobile for User Story 1

- [ ] T025 [US1] `ExportViewModel` in `app/export/ExportViewModel.kt`: loads the summary, holds the choices of `ExportRules`, exports through `ExportApi` and `FileSharer`, shows "No workouts logged in this period." for `NOTHING_TO_EXPORT` and "Can't create the file. Check your connection and try again." for other failures, keeps the settings and lets the button try again (FR-013); tests in `app-test/export/ExportViewModelTest.kt`
- [ ] T026 [US1] `ExportSheet` in `app/export/ExportSheet.kt` with `LogItSheet`: avatar and header line, "Period" radio rows with the date fields for "Custom range" (`PlatformDatePicker`), "Include" switch rows, "Format" cards, the export button with the upload icon and "Opens the share sheet: email it, save to Files…", the footer message of the 6a states; "Current block" hidden when `ExportRules` does not offer it [Figma: 184:11927, 407:15872, 407:16107, 407:16247]
- [ ] T027 [US1] Export icon in the header of `app/block/ClientDetailScreen.kt` for an active client with at least one logged workout (from the logged workouts the client detail already loads, otherwise `ExportApi.summary(clientId)` per data-model.md `ExportSummary.workoutsLogged`), not for the coach's own training (FR-001), opening `Route.Export(clientId)`; remove "export" from the "not implemented" note of the file [Figma: 150:11041]
- [ ] T028 [P] [US1] `PendingLink.Video(videoId)` and the kind `video` with a UUID `id` in `app/navigation/DeepLinks.kt` (contracts/deep-links.md)
- [ ] T029 [US1] Video link handling: `VideoLinkResolver` in `app/video/VideoLinkResolver.kt` (`GET /videos/{videoId}/link` in `VideoApi`), in `app/App.kt` the pending link waits for a session, then switches the mode (`sessions.setMode`) and opens `Route.VideoReview(logId, videoId)`, `Route.CoachFeedback(logId)` or `Route.LogSummary(logId)`; "This video isn't available." for `404` and "Can't open the video. Check your connection and try again." for a network error, shown with the existing `InfoBanner` (`BannerTone` for errors) on the current screen until dismissed (contracts/deep-links.md) [Figma: 190:12239, 195:12278, 261:13140]
- [ ] T030 [US1] Design check: compare the export sheet and its states with the screenshots of 184:11927, 407:15872, 407:16107, 407:16247 and the client detail header with 150:11041; fix differences

**Checkpoint**: User Story 1 is fully functional and independently tested

---

## Phase 4: User Story 2 - The coach exports the results of all clients (Priority: P2)

**Goal**: From the profile or the Progress tab the coach exports the results of all active clients
into one file.

**Independent Test**: As a coach with two clients with logs, export all clients as CSV and as XLSX
(quickstart scenarios 11–12).

### Tests for User Story 2 (required by principle VII)

- [ ] T031 [P] [US2] Integration test in `be-test/export/ExportAllClientsIntegrationTest.kt`: without `clientId` the CSV holds all active clients in one table in the client list order and the XLSX one sheet per client; the own training, inactive clients and clients without rows in the period are left out; two clients with the same name get unique sheet names; `CURRENT_BLOCK` takes each client's current block; the summary counts all active clients (data-model.md `ExportSummary.clientCount`, `ExportSummary.hasCurrentBlock`); `422 NOTHING_TO_EXPORT` when no client has a row; another coach's clients never appear

### Implementation for User Story 2

- [ ] T032 [US2] All clients in `be/export/domain/ExportService.kt` for an absent data-model.md `ExportRequest.clientId`: the coach's `ACTIVE` clients in the client list order without the own training (research R6), per-client current blocks, the summary for all clients (data-model.md `ExportSummary.clientCount` = active clients, `ExportSummary.clientName` and `ExportSummary.currentBlock` absent, `ExportSummary.hasCurrentBlock` when any client has one)
- [ ] T033 [US2] All clients in `app/export/ExportSheet.kt` and `app/export/ExportViewModel.kt`: the users icon on the avatar, "All clients", "{n} clients · {m} workouts logged", "Current block" with "Each client's current block" [Figma: 407:15999]
- [ ] T034 [P] [US2] "Export all results" row with "XLSX or CSV for every client" in `app/profile/ProfileScreens.kt` opening `Route.Export(null)`, shown always (without logs the sheet answers with the 6a state); update the note about UC07 in the file [Figma: 202:12513]
- [ ] T035 [P] [US2] Export icon next to the title in the coach's Progress tab in `app/progress/ProgressScreens.kt` opening `Route.Export(null)` [Figma: 202:12288]
- [ ] T036 [US2] Design check: compare the all-clients sheet with 407:15999, the profile row with 202:12513 and the Progress title with 202:12288; fix differences

**Checkpoint**: User Stories 1 and 2 both work independently

---

## Phase 5: Polish & Cross-Cutting Concerns

- [ ] T037 [P] Security review: no client names, comments or check-in answers in backend logs or app logs; `Cache-Control: no-store` on the file; the `exports/` cache emptied before each export; `FileProvider` exposes only `cache/exports/`; no exported sample files in git
- [ ] T038 Run `cd backend && ./gradlew test` and `cd mobile && ./gradlew :shared:allTests`, build the iOS app, run the quickstart.md scenarios on the Android emulator (stop the emulator afterwards) and the share menu and video link scenarios on the iOS simulator

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: no dependencies
- **Foundational (Phase 2)**: depends on Setup (T001 before T008, T002 before T012, T003 before T013) – blocks all stories
- **User Story 1 (Phase 3)**: depends on Foundational
- **User Story 2 (Phase 4)**: depends on Foundational; reuses `ExportService`, `ExportSheet` and `ExportViewModel` of US1, so it follows US1
- **Polish (Phase 5)**: after both stories

### Within the Stories

- T020 before T021 and T022; T022 before T016 and T017 pass; T023 before T018 passes
- T025 before T026; T028 before T029; T026 and T027 before T030
- T032 before T031 passes and before T033; T033, T034, T035 before T036

### Parallel Opportunities

- Phase 1: T001, T002, T003 together
- Phase 2: T004 – T014 touch different files and can run together; T015 after T011
- US1: tests T016 – T019 together; T023, T024 and T028 alongside the export work
- US2: T034 and T035 together

### Parallel Example: User Story 1

```text
Backend:  T020 ExportService → T021 video link cells → T022 ExportController
          T023 VideoLinkController   T024 landing page kind "video"   (parallel)
Mobile:   T025 ExportViewModel → T026 ExportSheet → T027 client detail icon
          T028 PendingLink.Video → T029 video link handling          (parallel)
Tests:    T016  T017  T018  T019                                    (parallel)
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1 and Phase 2
2. Phase 3: export of one client with video links
3. **STOP and VALIDATE**: quickstart scenarios 1–10
4. Demo

### Incremental Delivery

1. Setup + Foundational → writers, rules and the sheet components ready
2. User Story 1 → export of one client → demo (MVP)
3. User Story 2 → export of all clients from the profile and the Progress tab → demo

---

## Notes

- [P] tasks = different files, no dependencies on incomplete tasks
- Commits are made only with the thesis author's approval (see CLAUDE.md)
- Every story ends with a design check against Figma
