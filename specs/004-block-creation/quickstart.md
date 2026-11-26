# Quickstart: Creating and Editing a Training Block

**Feature ID**: `004-block-creation` | **Plan**: [plan.md](plan.md)

Run the environment as described in the README (section "Development Environment"). The backend
must run with the `dev` profile so that the exercise library is loaded (research R1). API details
are in [contracts/blocks-api.yaml](contracts/blocks-api.yaml), tables in
[data-model.md](data-model.md).

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Manual validation scenarios

Prepare a coach with own training and one active client (invite and activate as in 002, or the
dev client).

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US1 | Clients → the active client | Client detail "No block planned" with "New block" (Figma 333:13264) |
| 2 | US1 | "New block" | The empty block form opens directly: client, today, 4 weeks (153:11358) |
| 3 | US1 | "Create block" with nothing filled in | Name and workouts are pointed out, nothing is saved (333:13654) |
| 4 | US1 | Name "Strength Foundations", 6 weeks; "Add workout" "Full body strength"; "Add exercise": search "dead" → Deadlift; Browse "Compound" → Barbell back squat; filter Compound + Hamstrings, Glutes → Romanian deadlift | Three exercises in the order added; "Show N exercises" matches the list |
| 5 | US1 | Deadlift: 3 × 1–3 reps, RPE 7–9 (window), Cap 180 kg, a note; collapse | Summary "3 × 1–3 reps · RPE 7–9 · Cap 180 kg · note" |
| 6 | US1 | Plank: unit "Seconds", 45; RPE "From" 8 only | "3 × 45 s · RPE 8" |
| 7 | US1 | Confirm the workout, "Create block" | Client detail shows the current block "Week 1 of 6"; Clients shows "Strength Foundations · Week 1 of 6" |
| 8 | US1 | Turn off the connection, create another block, confirm | Error, everything stays in the form; with the connection on, retry saves it |
| 9 | US2 | In a workout "Link as superset" between squat and RDL, rounds 4 | "Superset · 4 rounds", 1a/1b collapsed, both with 4 sets |
| 10 | US2 | Change rounds to 3 | Both exercises have 3 sets |
| 11 | US2 | Set 1b to 2 sets, "Create block" | 1b and the superset pointed out (334:13884), nothing saved |
| 12 | US2 | "Unlink" | Separate exercises with unchanged values |
| 13 | US3 | Client detail → the current block | "Edit block" with weeks W1–W6, "0 of N", later weeks "Upcoming" |
| 14 | US3 | Rename, change one exercise, back | "Discard changes?" dialog (336:13674); "Keep editing" stays, "Discard changes" leaves the block unchanged |
| 15 | US3 | Rename, confirm | New name in the client detail and the list |
| 16 | US3 | Try to shorten the current block below the current week / change its start date | Not possible |
| 17 | US4 | Exercise menu → "Replace exercise" → Front squat | Front squat with the same sets, reps, RPE, weight and note |
| 18 | US4 | Exercise menu → "Delete exercise" → "Cancel", then again → "Delete exercise" | Dialog text as in 255:12549; after deleting, renumbered; a superset of one becomes separate |
| 19 | US5 | "New block" for the client with a block | Sheet "Copy previous block" with name, weeks and workouts (150:11426) |
| 20 | US5 | Copy → "Adjust exercises": +5 kg on Deadlift, replace an exercise, add Hip thrust, back | "New: … Cap 185 kg", "Replaces …", "New in this block"; "N changes" chip; name "Strength Foundations II" |
| 21 | US5 | "Create block" | New block starts after the copied one ends; the copied block is unchanged |
| 22 | US6 | Make a client's current block end within the week (short block starting in the past via a dev database edit) | Coach home lists the client with "Last week · block ends …", "N left" and "Create plan"; "Create plan" opens the new block flow |
| 23 | Own | Clients → "(you)" row → "Plan" | Own client detail; a block can be created; the "(you)" row and profile show "{block} · Week N of M" (334:14425) |
| 24 | Auth | Call the endpoints with a client session and with another coach's session (see below) | `403` and `404` |

## API check

```bash
curl -s -H "Authorization: Bearer $COACH_TOKEN" http://localhost:8080/api/v1/coach/exercises | head -c 300
curl -s -H "Authorization: Bearer $COACH_TOKEN" http://localhost:8080/api/v1/coach/clients/$CLIENT_ID
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $OTHER_COACH_TOKEN" http://localhost:8080/api/v1/coach/clients/$CLIENT_ID
```
