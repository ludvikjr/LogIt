# Quickstart: Exporting Workout Results

**Feature ID**: `011-results-export` | **Plan**: [plan.md](plan.md)

Run the environment as described in the README (section "Development Environment"), the backend
with the `dev` profile. API details are in [contracts/export-api.yaml](contracts/export-api.yaml),
the video links in [contracts/deep-links.md](contracts/deep-links.md), the columns in
[data-model.md](data-model.md).

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Data

A coach with two active clients with saved workouts in the current block and in a finished block;
one workout with a swapped exercise, one logged by the coach, one with a check-in with pain, a
client comment, a coach comment and workout feedback, and one with an uploaded video (`010`); a third
active client without logs. A spreadsheet editor (Numbers, Excel or Google Sheets) to open the files.

## Manual validation scenarios

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US1 | As the coach, open a client's detail and tap the export icon | The sheet "Export results" with "{n} blocks · {m} workouts logged", "Current block" with the block and dates, three switches on, "Video links" off, "Excel (XLSX)" and "Export XLSX" (184:11927) |
| 2 | US1 | "Export XLSX", save the file to Files / Downloads and open it | The share menu opens; one sheet named after the client with the frozen, filtered header and one row per performed set of the current block; dates and numbers are real numbers; planned values next to the performed ones |
| 3 | US1 | "All blocks", "CSV data", "Export CSV", open the CSV | The rows of every block; names with diacritics read correctly; the swapped exercise shows the planned exercise; the coach-logged workout says "Yes" |
| 4 | US1 | Turn off "Comments & check-ins" and "RPE & exercise ratings", export | No comment, feedback, check-in or RPE column in the file |
| 5 | US1 | Turn off all three content switches | The export button is disabled |
| 6 | US1 | "Custom range", pick an end before the start | The range is invalid and cannot be exported; with a valid range only workouts dated inside it are exported (407:15872) |
| 7 | US1 | A custom range without logs, export | "No workouts logged in this period." and the settings stay (407:16107) |
| 8 | US1 | Turn the network off, export | "Can't create the file. Check your connection and try again."; with the network on, the button exports (407:16247) |
| 9 | US1 | "Video links" on, export, tap the link of the video on the device (logged in as the coach) | The app opens the video review of that video (190:12239); logged in as its client, the app opens the coach feedback or the workout summary |
| 10 | US1 | Open the same link logged in as another coach, and in a desktop browser | The app says "This video isn't available."; the browser shows the landing page without any video |
| 11 | US2 | Profile → "Export all results"; Progress tab → export icon | The sheet for all clients with "{n} clients · {m} workouts logged" (407:15999) |
| 12 | US2 | Export all clients as XLSX and as CSV | XLSX: one sheet per client with logs, the client without logs left out; CSV: one table with the client column |
| 13 | Auth | Call `/coach/exports/file` with another coach's client, an inactive client and a client's session | `404`, `404`, `403` |
