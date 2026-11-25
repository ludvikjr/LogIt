# Research: Switching Between Coach Mode and Client Mode

**Feature ID**: `003-coach-client-mode` | **Date**: 2026-11-25 | **Plan**: [plan.md](plan.md)

Builds on the decisions of `specs/001-login-coach-signup/research.md` (sessions R2, device
storage R10, startup and routing R11, roles and own training R15, persistence R18, testing R19)
and `specs/002-client-invitation/research.md` (coach endpoint authorization R11). Only new or
changed decisions are recorded here.

## R1. Where the app mode lives (FR-014, FR-015, Key Entities "App mode")

- **Decision**: The mode (`COACH` or `CLIENT`) is a field of the stored session on the device
  (`StoredSession.mode`, default `COACH`), kept by `SessionManager`. `signIn` always creates a
  session in `COACH` mode, `setMode` saves the new mode to the session store, `validate` keeps
  the mode, and `logout` or an ended session removes it together with the token. A client account
  and a coach without own training always get the shell of their role, whatever is stored.
- **Rationale**: FR-015 asks for the mode to survive closing the app only while the login lasts,
  and FR-014 asks for a new login to start in coach mode. Both follow from storing the mode with
  the session: it lives exactly as long as the login on this device. The mode is not account data
  (spec, Key Entities), so the backend does not know it, and switching works offline (spec,
  Assumptions). Older stored sessions without the field decode with the default.
- **Alternatives considered**: a mode column on `user_account` (would sync the mode across
  devices and need a request for every switch, which the spec does not ask for); a separate
  key-value store on the device (a new dependency and a second place to clear on logout); keeping
  the mode only in memory (breaks FR-015).

## R2. Turning own training on (FR-010, FR-011, FR-013)

- **Decision**: New endpoint `PUT /api/v1/coach/own-training` without a body. It sets
  `user_account.coach_id = id` for the calling coach and returns the updated `CurrentUser`
  (`ownTrainingEnabled = true`). It is idempotent: a coach who already has own training gets
  `200` with no change. It is under `/api/v1/coach/**`, so a client gets `403` and an anonymous
  caller `401` (002 R11); it never takes an account id, so it can change only the caller's
  account.
- **Rationale**: own training is modeled as the coach being their own coach (001 R15), so turning
  it on is one column update and no schema change. `PUT` on a fixed resource expresses
  "make it enabled" and makes the retry of FR-011 safe.
- **Alternatives considered**: `PATCH /me` with `ownTrainingEnabled` (would also allow turning it
  off, which is out of scope); `POST` (not idempotent by meaning, a repeated tap after a lost
  response would look like a second action).

## R3. Client mode in the app shell (FR-004 – FR-009, FR-012)

- **Decision**: The mode does not add navigation routes. `Route.Home` keeps showing `RoleShell`,
  which now takes the current mode: in client mode it uses the client tab bar, shows the training
  mode bar above every tab, the client home with the own-plan card in the state without a block
  (4a), and the client profile (header and "Log out"). The selected tab is keyed by the mode, so
  every switch opens the Home tab of the target mode. Coach-only content (`coachHome`, the
  Clients tab) is composed only in coach mode, so client mode loads no client data (FR-008).
  Switching is a local state change, so it is immediate (SC-003) and a repeated tap sets the same
  mode again without effect (spec, Edge Cases).
- **Rationale**: the coach stays logged in as the same user; only what the shell shows changes.
  Keeping one route avoids back-stack handling between modes and lets the existing session
  routing (001 R11) keep working unchanged: an ended session still leads to the login screen.
- **Alternatives considered**: separate routes `CoachHome` / `ClientHome` (back navigation between
  modes would need extra rules, and both routes would need the session guard); a second shell
  composable for client mode (duplicates the tab bar and header handling of `RoleShell`).

## R4. "Plan your own training" after signup (FR-010, FR-011, US3)

- **Decision**: `AccountCreatedScreen` gets a small view model. If the session user already has
  own training, it switches to client mode and opens Home without a request. Otherwise it calls
  R2; on success it replaces the session user with the returned one, switches to client mode and
  opens Home. While the request runs, the row ignores further taps. On a network or server error
  the screen stays in coach mode with the message "Can't turn on your own training. Check your
  connection and try again." below the card (`status/danger`, Figma 330:13395); tapping the row
  again retries. A `401` ends the session as everywhere else.
- **Rationale**: this is the only place UC09 allows turning own training on (spec, Out of Scope),
  and the error state is designed in Figma.
- **Alternatives considered**: switching to client mode first and turning own training on in the
  background (client mode would exist for an account without own training if the request fails,
  against the failure postcondition of UC09).

## R5. The "(you)" item in the client list (FR-002, US2)

- **Decision**: The item is built in the app from the session user (`ownTrainingEnabled`, first
  and last name), not returned by `GET /coach/clients`. It is the first section "Your own
  training" above "Invites" (Figma 330:13247): avatar with initials in `accent/secondary`,
  "{first name} {last name} (you)", the subtitle "No block scheduled" until UC02 and UC03 exist,
  the "Self" chip in `accent/secondary-soft` / `accent/secondary` and a chevron. Tapping it switches
  to client mode. The coach's own account stays excluded from "Active" and from the client count,
  as in 002.
- **Rationale**: the session already has everything the item needs, and the client list contract
  stays unchanged.
- **Alternatives considered**: adding a `self` entry to `/coach/clients` (mixes the coach's own
  account into a list of clients and changes the 002 contract).

## R6. Profile "Mode" section (FR-001)

- **Decision**: The coach profile shows, between the header and "Log out", a "Mode" list section
  with one row: dumbbell icon tile (`accent/secondary-soft`), "Switch to My training", subtitle
  "Your own plan" and a round swap button in `accent/secondary` (Figma 202:12513). The whole row
  switches modes. The section is shown only for a coach with own training; the profile of a
  client and the profile in client mode stay as in 001.
- **Rationale**: matches the frame; the week information of the subtitle needs UC02/UC03.
- **Alternatives considered**: none; the frame defines the row.

## R7. Tests (constitution III, VII)

- **Decision**: Backend integration tests for `PUT /coach/own-training`: turns own training on
  and `/me` then reports it; repeated call keeps it on; a client gets `403`; without a session
  `401`; no other account changes; the coach still does not appear among their own active
  clients. Shared-code tests: `SessionManager` mode (sign-in starts in `COACH`, `setMode` is
  stored and restored, logout clears it, a stored session without the field loads as `COACH`),
  the view model of R4 (already enabled → no request; success → user updated and `CLIENT`;
  network error → stays `COACH` with the error, retry succeeds), and the client-list item shown
  only with own training.
- **Rationale**: authorization tests are mandatory for every endpoint that changes user data, and
  the mode rules (FR-014, FR-015) are where the shell logic can break. No UI tests, as in 001 and
  002.
- **Alternatives considered**: UI tests of the switch (the constitution requires a UI test only
  for the UC04 logging flow).
