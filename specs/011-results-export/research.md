# Research: Exporting Workout Results

**Feature ID**: `011-results-export` | **Date**: 2026-12-02 | **Plan**: [plan.md](plan.md)

## R1. The file is created on the backend and shared from the device

- **Decision**: One backend endpoint (`GET /api/v1/coach/exports/file`, [export-api.yaml](contracts/export-api.yaml))
  builds the CSV or XLSX in memory from the logs and returns it as the response body with
  `Content-Disposition: attachment` and `Cache-Control: no-store`. Nothing is written to the server's
  disk or database. The app downloads the bytes, writes them to an `exports/` directory in its cache
  (emptied before every export) and hands the file to the system share menu (R9).
- **Rationale**: the backend already holds every source (logs `006`, comments and feedback `007`,
  videos `010`) and the authorization rules (`CoachClientAccess`); creating an XLSX needs a ZIP
  writer, which the JVM has and Kotlin Multiplatform common code does not. One implementation serves
  both platforms and is covered by backend tests.
- **Alternatives considered**: a JSON endpoint and the file built on the device – needs a
  multiplatform ZIP and XLSX writer and duplicates the row rules in the app; storing the file on the
  server and sending a download link – the file contains health data (check-ins), and the spec
  forbids storing it.

## R2. XLSX writer: fastexcel

- **Decision**: `org.dhatim:fastexcel` 0.20.2 (Apache-2.0) in the backend; `org.dhatim:fastexcel-reader`
  0.20.2 only in tests to read the produced workbooks back.
- **Rationale**: a small streaming writer (one dependency, `opczip`) with typed cells, frozen panes,
  auto filters, column widths and date formats – exactly what FR-008 needs. The export of all
  clients over all blocks stays in the tens of thousands of rows, well within its streaming model.
- **Alternatives considered**: Apache POI – about ten times larger with many transitive
  dependencies for features LogIt does not use; writing the OOXML parts by hand – more code and
  more ways to produce a file that Excel or Numbers refuses.

## R3. CSV format

- **Decision**: RFC 4180, comma separator, CRLF line ends, UTF-8 with a byte order mark (Excel then
  reads diacritics in names correctly), fields quoted when they contain a comma, quote or line break.
  Dates as `yyyy-MM-dd`, numbers with a decimal point and without thousands separators. Text cells that
  start with `=`, `+`, `-`, `@`, a tab or a carriage return get a leading apostrophe (CSV formula
  injection, OWASP). In the XLSX all text is written as string cells, never as formulas.
- **Rationale**: the CSV opens directly in Excel, Numbers and Google Sheets; comments are typed by
  clients, so they must not turn into formulas on opening.
- **Alternatives considered**: semicolon separator (Excel default in Czech locale) – the app is in
  English (localization deferred) and Google Sheets and Numbers expect commas.

## R4. Rows and columns

- **Decision**: one row per performed set (`workout_log_set`), sorted by client (in the order of the
  client list), log date, workout start and the exercise position and set number. Columns in this
  order; a group is present only when its content switch is on (FR-007):

  | Group | Columns |
  |-------|---------|
  | always | Client, Date, Block, Week, Workout, Logged by coach, Exercise, Planned exercise, Set |
  | Sets, reps & weights | Planned amount, Planned weight (kg), Amount, Unit, Weight (kg) |
  | RPE & exercise ratings | Planned RPE, Actual RPE |
  | Comments & check-ins | Exercise comment, Coach comment, Workout feedback, Sleep (h), Pain, Other factors |
  | Video links | Video links |

  - "Planned exercise" is filled only for a swapped exercise (`006`), the planned values are those
    of the prescription copied into the log (`004` research R6), not the current plan.
  - A prescribed single value is a number; a range or a weight limit is text as the app shows it
    (`8–10`, `RPE 7–8` → `7–8`, `max 80`). "Unit" is the unit of the amount (`reps`, `s`, `m`, `kcal`).
  - Per-exercise and per-workout values (actual RPE, comments, feedback, check-in answers) repeat on
    every set row of that exercise or workout, so each row can be filtered on its own.
  - "Video links" holds the links of the set's videos that are not deleted, separated by a line break
    (R8).
- **Rationale**: one flat table is what spreadsheets filter and pivot best; repeating the
  per-workout values avoids merged cells and keeps CSV and XLSX identical in content.
- **Alternatives considered**: separate sheets for workouts and check-ins – the clarification chose
  one sheet per client with the set rows.

## R5. Period, counts and the default selection

- **Decision**: the period is `CURRENT_BLOCK`, `ALL_BLOCKS` or `RANGE` (`from`, `to`, both inclusive,
  `from <= to`, compared with `workout_log.log_date`). `CURRENT_BLOCK` takes the logs of each client's
  current block as `PlanStatusService` defines it (the block running today); a client without one
  contributes nothing. The sheet header comes from
  `GET /api/v1/coach/exports/summary` with the number of blocks and logged workouts, the current block
  (name and dates) and the month of the first block, for one client or for all active clients.
  When a client has no current block the app preselects "All blocks" and hides "Current block".
- **Rationale**: reuses the definition of the current block the client detail already shows, so
  the sheet and the client detail never disagree.

## R6. Who is exported

- **Decision**: one client – `CoachClientAccess.client` (an active client of the coach, `404`
  otherwise); the coach's own training is not offered (FR-001 speaks of a client). All clients – the
  coach's `ACTIVE` clients in the order of the client list, without the coach's own training;
  clients without a row in the period are left out (FR-012). When no client has a row, the endpoint
  answers `422 NOTHING_TO_EXPORT` (FR-013) and the app shows "No workouts logged in this period."
- **Rationale**: the same scoping as every other coach endpoint (constitution III, `004` research R9).

## R7. File and sheet names

- **Decision**: `logit-{client-slug}-{period}.{xlsx|csv}`, e.g. `logit-jana-novakova-2026-11-02-2026-12-13.xlsx`
  or `logit-all-clients-all-blocks.csv`; the slug is ASCII (diacritics removed, lower case, hyphens),
  sent in `Content-Disposition` as `filename` and `filename*=UTF-8''…`. XLSX sheet names are the client
  names with `[ ] : * ? / \` removed, cut to 31 characters and made unique with a ` (2)` suffix.
- **Rationale**: ASCII file names survive every mail client and file system; the sheet name rules
  are Excel's.

## R8. Video links

- **Decision**: a link is `{PUBLIC_BASE_URL}/r/video#id={videoId}` – the same `/r/` App Link and
  Universal Link domain as the password reset (`001` research R8); the video id is in the fragment,
  so it never reaches a server log. The backend landing page gets the kind `video` ("Open the video in
  the LogIt app"), Android declares the path `/r/video` and `logit://video`, iOS already covers `/r/*`.
  In the app `DeepLinkParser` reads the kind `video` with a UUID `id`; the link waits until a user is
  logged in, then `GET /api/v1/videos/{videoId}/link` answers who the viewer is: the coach of an
  active client gets `COACH` with the log id (the app switches to coach mode and opens
  `Route.VideoReview(logId, videoId)`), the client of the video gets `CLIENT` (the app opens the coach
  feedback of the workout when it was reviewed, otherwise the workout summary). Anyone else and a
  deleted video get `404`, and the app shows "This video isn't available." A link carries no token and
  grants no access by itself (FR-015).
- **Rationale**: videos are never public (`010`), playback keeps using the signed one-hour URLs of
  `010` research R5 inside the app; a link in a file that may be forwarded therefore exposes nothing.
- **Alternatives considered**: signed stream URLs in the file – they expire within an hour and would
  play the video for anyone holding the file.

## R9. Sharing the file on the device

- **Decision**: a `FileSharer` interface in `commonMain`, implemented per platform and passed to
  `AppContainer` by the platform entry points (as `VideoReducer` of `010`). Android: the file in `cacheDir/exports`,
  a `FileProvider` (authority `${applicationId}.exports`, path `exports/`) and
  `Intent.ACTION_SEND` with the MIME type in a chooser. iOS: the file in `NSCachesDirectory/exports`
  and `UIActivityViewController` presented from the top view controller (on iPad anchored to the
  root view). The `exports/` directory is emptied before each export.
- **Rationale**: constitution, Technical Constraints – file sharing is one of the allowed
  platform-specific parts; the system share menu covers email and saving to Files (UC07 6).

## R10. Errors, privacy and logging

- **Decision**: a network or server failure keeps the sheet with its settings and shows "Can't create
  the file. Check your connection and try again." (FR-013); the export button tries again. The backend
  logs only the coach id, the format, the period kind and the row count – never names, comments or
  check-in answers (constitution III). The export reads data only (FR-010) in a read-only transaction.
- **Rationale**: the file contains health data; the logs must not.

## R11. Tests

- **Decision**: backend unit tests for the CSV writer (quoting, BOM, formula injection), the sheet
  name rules and the planned value formatting; integration tests (Testcontainers) for both formats
  read back (rows, columns per switch, typed cells, sheet per client, period filters, swapped
  exercise, coach-logged workout, deleted video without link), `422 NOTHING_TO_EXPORT`, and the
  authorization tests: another coach's client, an inactive client, a client calling the coach
  endpoint, and the video link endpoint for a stranger and a deleted video (constitution III, VII).
  App: `commonTest` for the sheet rules (defaults, at least one content switch, valid range, default
  period without a current block, button label) and the `video` deep link parsing.
