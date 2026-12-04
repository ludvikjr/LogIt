# Feature Specification: Exporting Workout Results

**Feature ID**: `011-results-export`

**Created**: 2026-11-27

**Status**: Draft

**Input**: Exporting workout results according to use case UC07 (`docs/use-cases/UC07.md`): the coach
exports a client's results (or all clients' results, 1a) for a period into an Excel workbook (XLSX)
or CSV data and shares the file. Figma: Coach – Export results sheet 184:11927; entry points in the
client detail, the coach profile ("Export all results", 202:12513) and the coach Progress tab (export
icon). Builds on 001–010.

**Use cases**: UC07

## Clarifications

### Session 2026-12-02

- Q: Which file formats does the export offer? → A: An Excel workbook (XLSX) and CSV data; the PDF
  report is dropped, the coaches process the results in a spreadsheet editor.
- Q: What does "Video links" put into the export? → A: An app link per video that opens the video in
  the app after login (only for the coach or the client of the video); never a public or playable
  URL. A video deleted after the retention period shows "Video no longer available" in the app.
- Q: What does the export of all clients look like? → A: One file: the CSV has all clients in one
  table with the client column, the XLSX has one sheet per client named after the client.
- Q: Does the export contain the coach's prescription next to the performed values? → A: Yes, the
  planned amount and weight of each set under "Sets, reps & weights" and the planned RPE under "RPE
  & exercise ratings", taken from the prescription stored with the log.

## Use Case Coverage *(mandatory)*

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC07 | Main success scenario 1–7 – export of one client from the client detail | US1 | FR-001 – FR-010, FR-015 – FR-017 |
| UC07 | 1a – export of all clients from the profile or the Progress tab | US2 | FR-011, FR-012 |
| UC07 | 3a – custom range | US1 | FR-004 |
| UC07 | 6a – no log entries in the period or the file cannot be created | US1, US2 | FR-013 |

### Out of Scope

- A PDF report with a summary and charts – the export produces spreadsheet data only (Clarifications
  2026-12-02).
- Scheduled or automatic exports, exports by the client – not in UC07.
- Importing data – not in any use case.

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP14 | Export of results to a file | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-007, FR-008, FR-009, FR-010, FR-011, FR-012, FR-013, FR-015, FR-016, FR-017, SC-002, SC-003 |
| NP02 | Access only to own data / own clients, checked on the server | FR-014 |
| NP09 | Videos only for the client and coach, time-limited links | FR-015, SC-004 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - The coach exports a client's results (Priority: P1)

In the client detail the coach opens "Export results", chooses the period, what to include and the
format, and shares the created file by email or saves it.

**Why this priority**: the main scenario of UC07; respondents keep working in spreadsheets and want
to process the results there.

**Independent Test**: as a coach with a client who has logged workouts, export the current block
as XLSX and all blocks as CSV and open both files in a spreadsheet editor.

**Acceptance Scenarios**:

1. **Given** a client with 3 blocks and 46 logged workouts, **When** the coach chooses to export
   results in the client detail, **Then** the sheet "Export results" shows the client with "3
   blocks · 46 workouts logged" and the period, content and format choices (UC07 1–2).
2. **Given** the sheet, **When** it opens, **Then** "Current block" with the block name and dates is
   selected, "Sets, reps & weights", "RPE & exercise ratings" and "Comments & check-ins" are on,
   "Video links" is off and "Excel (XLSX)" is selected with the button "Export XLSX".
3. **Given** "CSV data" is selected, **When** the coach taps "Export CSV", **Then** a CSV file with
   one row per performed set of the period is created and the system share menu opens (UC07 6).
4. **Given** "Excel (XLSX)", **When** the coach exports, **Then** a workbook with the sets of the
   period is created and the share menu opens.
5. **Given** "Custom range", **When** the coach picks a start and an end date, **Then** only workouts
   logged in that range are exported (UC07 3a).
6. **Given** a content switch turned off, **When** the file is created, **Then** it does not contain
   that content.
7. **Given** "Video links" on and a set with a video, **When** the file is opened and the link is
   tapped on a device with the app, **Then** the app opens the video for the logged-in coach or
   client of that video.
8. **Given** no logged workout in the selected period, **When** the coach exports, **Then** the sheet
   says that there is nothing to export in the period and the coach can change the settings or
   close the sheet (UC07 6a).
9. **Given** the share menu, **When** the coach sends or saves the file, **Then** the sheet says
   "Results exported: {file name}" and the button changes to "Done", which closes the sheet;
   when the coach closes the share menu without choosing anything, the sheet stays as it was
   (UC07 6).

---

### User Story 2 - The coach exports the results of all clients (Priority: P2)

From the profile ("Export all results") or the Progress tab, the coach exports the results of all
active clients with the same choices.

**Why this priority**: alternative flow 1a; useful for a periodic overview, but the single-client
export is enough on its own.

**Independent Test**: as a coach with two clients with logs, export all clients as CSV and as XLSX.

**Acceptance Scenarios**:

1. **Given** the coach's profile, **When** the coach taps "Export all results", **Then** the export
   sheet opens for all clients with the number of active clients and their logged workouts (UC07
   1a).
2. **Given** the Progress tab, **When** the coach taps the export icon, **Then** the same sheet
   opens.
3. **Given** two clients with logs, **When** the coach exports, **Then** the file contains the
   results of both in one file: the CSV in one table with the client column, the XLSX with one sheet
   per client.
4. **Given** a client without logs in the period, **When** all clients are exported, **Then** that
   client is left out; when no client has logs in the period, the sheet says so (6a).

### Edge Cases

- "Current block" for a client without a current block: the option is not offered; "All blocks" is
  selected instead. For all clients, "Current block" means each client's current block.
- A custom range with the end before the start: the export is not possible until the range is
  valid.
- Swapped exercises are exported as performed, with the planned exercise next to them (`006`); the
  planned values are those of the planned exercise.
- A prescribed set the client did not fill is not exported (only performed sets are rows).
- Exercises without weight or in time, distance or calories export the amount with its unit and an
  empty weight.
- Check-in answers are health data (constitution III): they are exported only with "Comments &
  check-ins" on, the file is created for the coach's device and is not stored on the server.
- Video links lead into the app and never to the video itself; opening one without the app shows a
  page that offers to open the link in LogIt, without login the link waits for the login, and as
  another user or for a video deleted since the export the app says "This video isn't available."
  (`010`: videos are never public links). A video already deleted (`010` FR-022) is exported without
  a link.
- Two clients with the same name, or a name too long or with characters a sheet name cannot have:
  the sheet name is shortened and made unique (e.g. "Jana Nováková (2)").
- A client whose collaboration ended is not offered (`004` research R9).
- Creating the file fails (e.g. no connection): the sheet keeps the settings and the export can be
  tried again (6a).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The client detail MUST offer "Export results" for an active client with at least one
  logged workout.
- **FR-002**: The export sheet MUST show the client's initial and name with "{n} blocks · {m}
  workouts logged".
- **FR-003**: The period MUST be one of "Current block" ("{block} · {start} – {end}"), "All blocks"
  ("Since {Month Year} · {n} blocks") and "Custom range" ("Pick a start and end date").
- **FR-004**: "Custom range" MUST let the coach pick a start and an end date; workouts are included by
  their logged date, both dates inclusive.
- **FR-005**: The content switches MUST be "Sets, reps & weights", "RPE & exercise ratings",
  "Comments & check-ins" (on by default) and "Video links" (off by default); at least one of the
  first three MUST be on to export.
- **FR-006**: The format MUST be "Excel (XLSX)" ("Formatted sheets for Excel or Numbers", default) or
  "CSV data" ("Plain values for any spreadsheet"); the button reads "Export XLSX" or "Export CSV".
- **FR-007**: The CSV MUST contain one row per performed set with the client, date, block, week,
  workout, whether the coach logged the workout, exercise, planned exercise when swapped and set
  number; with "Sets, reps & weights" the
  planned amount and weight, the performed amount, its unit and the performed weight; with "RPE &
  exercise ratings" the planned RPE and the actual RPE; with "Comments & check-ins" the client's
  exercise comment, the coach's comment on the exercise, the coach's feedback on the workout and the
  check-in answers of the workout; with "Video links" the video links of the set. The first row
  holds the column names. The planned values come from the prescription stored with the log (`004`
  research R6), not from the current plan.
- **FR-008**: The XLSX MUST contain one sheet per exported client, named after the client, with the
  same columns as the CSV and the rows of that client, dates and numbers stored as typed cells (not
  text), a frozen header row and a filter on the header.
- **FR-009**: The created file MUST be named after the client, the period and the format and MUST be
  handed to the system share menu (email, save to files).
- **FR-010**: The export MUST NOT change any data (UC07 postconditions).
- **FR-011**: The coach's profile ("Export all results") and the Progress tab (export icon) MUST open
  the export sheet for all active clients with "{n} clients · {m} workouts logged".
- **FR-012**: The export of all clients MUST be one file with only the coach's active clients,
  without the coach's own training, leaving out clients without logs in the period; the CSV has the
  clients one after another in one table, the XLSX one sheet per client in the order of the client
  list.
- **FR-013**: With no logs in the period the sheet MUST say "No workouts logged in this period." and
  keep the settings; when the file cannot be created it MUST say "Can't create the file. Check your
  connection and try again." and keep the settings, and the export button tries again (UC07 6a).
- **FR-014**: Only the coach of an active client MUST be able to export that client's results
  (constitution III).
- **FR-015**: With "Video links" on, every set with a video that is not yet deleted MUST carry an
  HTTPS app link per video; opening it MUST open that video in the app (the coach's video review of
  `010`, or the client's reviewed video) and only after login as the coach or the client of the
  video; the link MUST NOT contain a playback token and MUST NOT play the video outside the app.
- **FR-016**: When the share menu reports that the coach sent or saved the file (iOS: the activity
  completed; Android: a target was chosen), the sheet MUST show "Results exported: {file name}" above the
  button and the button MUST change to "Done", which closes the sheet; changing any
  setting returns the sheet to the export button. Closing the share menu without a choice MUST
  leave the sheet unchanged.
- **FR-017**: While the file is being created, the sheet MUST be dimmed with the loading indicator
  in its middle and MUST NOT accept any change; the dimming disappears when the share menu opens or
  the 6a message is shown.

### Key Entities

- **Export request**: the client (or all clients), the period (current block, all blocks or a date
  range), the content switches and the format.
- **Export file**: an XLSX workbook or CSV data created from the logs of `006`, the feedback of
  `007` and the videos of `010`; not stored by the system.
- **Video link**: an HTTPS app link that identifies a video and opens it in the app; it grants no
  access by itself.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Export results sheet | 184:11927 | US1 | "Export results"; avatar, "{name}", "{n} blocks · {m} workouts logged"; "Period": "Current block", "All blocks", "Custom range"; "Include": "Sets, reps & weights", "RPE & exercise ratings", "Comments & check-ins", "Video links"; "Format": "Excel (XLSX)", "CSV data"; "Export XLSX"; "Opens the share sheet: email it, save to Files…" |
| Export entry in the client detail | 150:11041 | US1 | the export (upload) icon in the header |
| Export all results (profile) | 202:12513 | US2 | "Export all results", "XLSX or CSV for every client" |
| Export icon (Progress tab) | 202:12288 | US2 | the export icon next to the title |
| Custom range with dates | 407:15872 | US1 | "Custom range" selected with "{start} – {end}"; date fields "From" and "To" with the calendar icon open the system date picker |
| All clients | 407:15999 | US2 | users icon, "All clients", "{n} clients · {m} workouts logged"; "Current block": "Each client's current block"; "All blocks": "Since {Month Year} · {n} blocks" |
| Nothing to export | 407:16107 | US1, US2 | "No workouts logged in this period." above the export button |
| File not created | 407:16247 | US1, US2 | "Can't create the file. Check your connection and try again." above the export button |
| Creating the file | 418:15993 | US1, US2 | the sheet dimmed (`bg/hero` at 35 %) with the loading indicator on a `bg/surface` tile in the middle; the button shows "…" (FR-017) |
| Results exported | 415:15884 | US1, US2 | check icon and "Results exported: {file name}" on the soft accent background above the button; "Done"; the share note is hidden (FR-016) |

**Figma components used**: Sheet header, Radio list rows, Switch rows, Format cards, Button
(Primary with icon), Avatar, icons `icon/table` (XLSX card), `icon/chart` (CSV card),
`icon/calendar`, `icon/users`. The frame on the TBD page keeps the original "PDF report" card.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A coach exports a client's current block as XLSX in under 30 seconds from the client
  detail.
- **SC-002**: A CSV or XLSX export opens in a spreadsheet editor with one row per performed set and
  the values matching the logs in 100 % of the checked workouts.
- **SC-003**: An export with content switched off contains none of that content in 100 % of checks.
- **SC-004**: A video link opens the video in the app for its coach and client and shows no video to
  anyone else in 100 % of checks.

## Assumptions

- The share menu is the system one of iOS and Android; the app does not send emails itself.
- The file uses the app's English texts and units (kilograms); localization is deferred.
- "RPE & exercise ratings" covers the actual RPE of the client (`006`); "Comments & check-ins" covers
  the client's exercise comments, the coach's comments and feedback (`007`) and the check-in answers.
- Video links use the same verified app link domain as the password reset links (`001` research R8).
