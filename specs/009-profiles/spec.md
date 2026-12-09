# Feature Specification: Profile of the Client and the Coach

**Feature ID**: `009-profiles`

**Created**: 2026-11-27

**Status**: Draft

**Input**: Profile of the client and of the coach as designed in Figma (Profile 129:9625, Coach –
Profile 202:12513), the screens not covered by any single use case (they host UC09 switching to own
training and UC10 logging out). The coach profile has no Account section (moved to TBD,
`docs/use-cases/deferred.md`); localization is deferred (constitution 1.5.1). Builds on 001–008.

**Use cases**: UC09 (steps 1–2), UC10 (5a), UC01 (trigger, 3a.3), UC02 (trigger)

## Clarifications

### Session 2026-12-09

- Q: After signup or activation the Privacy Policy is no longer reachable in the app, although it tells the user how to withdraw the health data consent and exercise their rights. Where does the user find it? → A: Both profiles get the section "Privacy" with the row "Privacy policy", "How LogIt processes your data", above "Log out"; it opens the policy in the browser (FR-006a; Figma 425:16408, 425:16429, 425:16456).

### Session 2026-12-04

- Q: What does the hero show when nothing needs attention? → A: "All on track" with the number of active clients and the running blocks and pending invites; a coach without active clients gets "Invite your first client" with a button to the invite sheet (FR-014, FR-014a; Figma 419:16021, 419:16202).

### Session 2026-11-27

- Q: Editing the profile (the pencil button) has no use case – leave it out or extend a use case? → A: Leave it out; the button moved to the TBD page (`deferred.md`).
- Q: The client's "Account" section (Notifications, Language) and the "Units" row? → A: Leave them out like the coach's Account section; "Training" keeps "Current plan".
- Q: The message button on the client's coach card and the coach's "Exercise library" row? → A: Leave both out (TBD); the library is browsed while building a block (UC02).

## Use Case Coverage *(mandatory)*

The profile is the screen where UC09 starts and where UC10 5a logs the user out. Today it shows
only the mode switch and "Log out" (`001`, `003`). This feature completes the screen as designed:
it presents data that already exists (the user, the coach, the current block, the coach's clients)
and links to functions delivered by other features. It adds no new function of its own
(constitution I); functions shown in Figma without a use case are listed in Out of Scope.

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC09 | 1–2 – the coach goes to the profile; it shows the switch to own training and the current week of the own plan | US2 | FR-008, FR-009 |
| UC10 | 5a – logout from the profile | US1, US2 | FR-006 |
| UC01 | Trigger – the coach chooses to invite a new client (also from the profile) | US2 | FR-010 |
| UC01 | 3a.3 – requests for a new invite on the coach's home screen (counted in the hero) | US3 | FR-013, FR-014 |
| UC01 | Trigger – inviting the first client from the home screen | US3 | FR-014a |
| UC02 | Trigger – blocks that have ended or are ending (counted in the hero) | US3 | FR-013, FR-014 |
| UC11, UC01 | 4, 3 – the Privacy Policy the user confirmed stays reachable after signup or activation | US1, US2 | FR-006a |

### Out of Scope

- The "Account" section of the coach's profile (Notifications, Units, Language) – no use case;
  moved to the TBD page and `docs/use-cases/deferred.md`. Localization of the app is deferred
  (constitution, Technical Constraints).
- "Export all results" of the coach's profile – delivered with exporting results (UC07, 1a.1).
- Editing the profile (the pencil button) – no use case; moved to TBD (Clarifications).
- The client's "Account" section (Notifications, Language) and the "Units" row – no use case;
  moved to TBD (Clarifications).
- The message button on the client's coach card and the coach's "Exercise library" row – no use
  case (there is no messaging; the library is browsed while building a block, UC02); moved to TBD.
- The profile of a coach in own training (client mode) – stays as in `003`: switching back is in the
  training mode bar; the profile there shows "Log out" only.

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP02 | Inviting a new client | FR-010 |
| FP03 | Login, features of the user's role, password reset | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-007, FR-009, FR-012, FR-013, FR-014, FR-014a, FR-014b |
| FP15 | Coach's own training | FR-008 |
| NP02 | Access only to own data / own clients, checked on the server | FR-011 |
| NP10 | Health data, explicit consent, no health data in logs | FR-006a |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - The client sees their profile (Priority: P1)

The client opens the Profile tab and sees who they are and since when they train in LogIt, who
their coach is, which plan they follow, and can log out.

**Why this priority**: the client's Profile tab is the only tab without content today; it carries
the logout of UC10.

**Independent Test**: as an active client with a current block, open the Profile tab: the card with
the initials, the name and "Client since {month year}", the coach, "Current plan" with the block
name opening the block detail, and "Log out".

**Acceptance Scenarios**:

1. **Given** an active client activated in July 2026, **When** they open the Profile tab, **Then**
   the profile shows "Account", "Profile", the avatar with the initial, the first name and "Client
   since July 2026".
2. **Given** the client's coach David, **When** the profile is shown, **Then** the "Coach" section
   shows David's initial, "David" and "Your coach".
3. **Given** a current block "Strength Foundations", **When** the client taps "Current plan",
   **Then** the block detail of `005` opens.
4. **Given** no current block, **When** the profile is shown, **Then** "Current plan" shows "No
   plan" and does not open anything.
5. **Given** the profile, **When** the client taps "Log out", **Then** the client is logged out and
   sees the login screen (UC10 5a).

---

### User Story 2 - The coach sees their profile (Priority: P1)

The coach opens the Profile tab and sees their name, since when they coach, how many clients they
have, how many blocks are running and how many workouts they have reviewed; they can switch to own
training, invite a client and log out.

**Why this priority**: the coach's profile hosts UC09 and UC10 5a.

**Independent Test**: as a coach with clients, open the Profile tab and check the card, the totals,
"Mode", "Coaching" and "Log out".

**Acceptance Scenarios**:

1. **Given** a coach David Černý registered in March 2026, **When** they open the Profile tab,
   **Then** the card shows the avatar, "David Černý", "Coach since March 2026" and the tiles
   "Clients", "Blocks running" and "Reviewed".
2. **Given** 6 active clients, 5 of them with a current block, and 214 reviewed workouts, **When**
   the profile is shown, **Then** the tiles show 6, 5 and 214.
3. **Given** a coach with own training, **When** the profile is shown, **Then** "Mode" shows "Switch
   to My training" with "Your own plan · Week 3 of 6" and switches to client mode (UC09).
4. **Given** a coach without own training, **When** the profile is shown, **Then** the "Mode"
   section is not shown.
5. **Given** the profile, **When** the coach taps "Invite client", **Then** the invite sheet of `002`
   opens (UC01).
6. **Given** the profile, **When** the coach taps "Log out", **Then** they are logged out (UC10 5a).

---

### User Story 3 - The coach sees at a glance what needs attention (Priority: P2)

On the home screen the coach sees a summary above the clients that need attention: how many clients
need attention and why. With nothing to attend to, the hero says that all is on track, and a coach
without clients is invited to add the first one.

**Why this priority**: the rows of "Needs attention" (`004` FR-040) and the invite requests (`002`
FR-020) already exist; the summary adds the overview designed for the home screen.

**Independent Test**: as a coach with clients whose blocks have ended or end this week and with an
invite request, open the home screen and check the hero.

**Acceptance Scenarios**:

1. **Given** 2 clients whose block has ended, 2 in the last week of their block and 1 invite
   request, **When** the coach opens the home screen, **Then** the hero shows "Needs attention",
   "5 clients" and the chips "2 blocks ended", "2 ending this week" and "1 invite expired".
2. **Given** 5 active clients, 4 of them with a running block, 1 pending invite and nothing that
   needs attention, **When** the home screen is shown, **Then** the hero shows "All on track", "5
   clients", "Nothing needs your attention right now." and the chips "4 blocks running" and "1 invite
   pending".
3. **Given** only 1 client whose block has ended, **When** the home screen is shown, **Then** the hero
   shows "1 client" and only the chip "1 block ended".
4. **Given** a coach without active clients and without invites, **When** the home screen is shown,
   **Then** the hero shows "Get started", "Invite your first client", the text and the button "Invite
   client", which opens the invite sheet (UC01 1).

### Edge Cases

- The coach's own training is not one of their clients: it counts neither in "Clients" nor in
  "Blocks running".
- A client whose collaboration ended (`004`) is not counted in "Clients" or "Blocks running".
- A workout reviewed by the coach counts once in "Reviewed", however many comments it has.
- The profile cannot be loaded (no connection): the card with the name from the login, the error
  with "Try again" and "Log out" are shown, so the user can always log out (FR-012).
- A client with 4 or fewer workouts left whose block does not end this week counts in the hero's
  number but in none of its chips, as the chips of the design cover ended blocks, blocks in their
  last week and invite requests.
- The client's card shows the first name only, as in Figma; the coach's card shows the full name.
- A user without a coach (not expected for an activated client): the "Coach" section is not shown.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The client's profile MUST show the overline "Account", the title "Profile", a card with
  the avatar (initial), the first name and "Client since {Month Year}" from the month the client's
  account was activated.
- **FR-002**: The client's profile MUST show the "Coach" section with the coach's initial, first name
  and "Your coach".
- **FR-003**: The client's profile MUST show the "Training" section with "Current plan" and the name
  of the current block opening its detail (`005`), or "No plan" without a current block.
- **FR-004**: The coach's profile MUST show the overline "Account", the title "Profile", a card with
  the avatar, the full name, "Coach since {Month Year}" from the month of registration (UC11) and the
  tiles "Clients" (active clients), "Blocks running" (active clients with a current block) and
  "Reviewed" (workouts of the coach's clients with sent feedback, `007`).
- **FR-005**: The totals MUST NOT count the coach's own training or clients whose collaboration
  ended.
- **FR-006**: Both profiles MUST end with "Log out", which logs the user out (UC10 5a); "Log out" MUST
  stay available when the rest of the profile fails to load.
- **FR-006a**: Both profiles MUST show the section "Privacy" with the row "Privacy policy" and
  "How LogIt processes your data" above "Log out"; the row opens the current Privacy Policy
  (UC11 step 4, UC01 step 3) in the browser. The row needs no profile data, so it is shown also
  while the profile loads or cannot be loaded.
- **FR-007**: Both profiles MUST be read-only: the data shown is changed only by the features that
  own it.
- **FR-008**: The coach's profile MUST show the "Mode" section with "Switch to My training" and the
  own plan's block and week (`003`, `004`) only when the coach has own training (UC09 1–2).
- **FR-009**: The coach's profile MUST NOT show the "Account" section (deferred).
- **FR-010**: The coach's profile MUST show the "Coaching" section with "Invite client" opening the
  invite sheet of `002` (UC01).
- **FR-011**: The data of the profile MUST be available only to the user themselves; a coach's
  totals cover only their own clients (constitution III).
- **FR-012**: When the profile cannot be loaded, it MUST show the card with the avatar and the name
  of the logged-in user, "Can't load your profile. Check your connection and try again.", "Try
  again" and "Log out".

- **FR-013**: The coach's home screen MUST show the hero "Needs attention" above the clients that
  need attention, with the number of clients ("{n} client" / "{n} clients") listed under "Needs
  attention" (`004` FR-040) plus the invite requests (`002` FR-020), and the chips "{n} block(s)
  ended", "{n} ending this week" (clients in the last week of their block) and "{n} invite(s)
  expired"; a chip with 0 is not shown.
- **FR-014**: When nothing needs attention and the coach has at least one active client, the hero
  MUST show "All on track" with the number of active clients ("{n} client" / "{n} clients"), the check
  tile, "Nothing needs your attention right now." and the chips "{n} block(s) running" (active
  clients with a current block) and "{n} invite(s) pending" (invites waiting for activation); a chip
  with 0 is not shown. The heroes of FR-013 and FR-014 are not interactive (the rows below carry the
  actions).
- **FR-014a**: When nothing needs attention and the coach has no active client, the hero MUST show
  "Get started", "Invite your first client", "Send an invite by email. When your client sets up their
  account, you can plan their first block." and the button "Invite client", which opens the invite
  sheet (`002`); with pending invites the text is "{n} invite(s) sent. When a client sets up their
  account, you can plan their first block." The coach's own training is never counted.
- **FR-014b**: When the client list cannot be loaded, no hero is shown.

### Key Entities

- **Client profile**: first name, activation month, the coach's first name, the current block (id,
  name) or none.
- **Coach profile**: first and last name, registration month, the number of active clients, of
  active clients with a current block and of reviewed workouts.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Client – Profile | 129:9625 | US1 | "Account", "Profile"; card: avatar, "{first name}", "Client since {Month Year}"; "Coach": avatar, "{coach first name}", "Your coach"; "Training": "Current plan" "{block name}"; "Privacy": "Privacy policy", "How LogIt processes your data"; "Log out" (destructive) |
| Coach – Profile | 202:12513 | US2 | "Account", "Profile"; card: avatar, "{full name}", "Coach since {Month Year}", tiles "Clients", "Blocks running", "Reviewed"; "Mode": "Switch to My training", "Your own plan · Week {n} of {N}"; "Coaching": "Invite client"; "Privacy": "Privacy policy", "How LogIt processes your data"; "Log out" (secondary) |
| Coach – Home – attention hero | 148:10671 | US3 | "Needs attention", "{n} clients", the alert tile, chips "{n} blocks ended", "{n} ending this week", "{n} invite expired" |
| Coach – Home – all on track | 419:16021 | US3 | "All on track", "{n} clients", the check tile on `accent/primary`, "Nothing needs your attention right now.", chips "{n} blocks running", "{n} invite pending" (FR-014) |
| Coach – Home – no clients | 419:16202 | US3 | "Get started", "Invite your first client", the users tile, the text, "Invite client" with the plus icon (FR-014a) |
| Client – Profile – can't load, Coach – Profile – can't load | 391:17412, 391:17498 | US1, US2 | header, the card with the avatar and the name, "Can't load your profile. Check your connection and try again.", "Try again", "Log out" |

**Figma components used**: Screen heading, Card, List section and rows with icon tiles, Mode switch
row, Avatar, Button (Destructive, Secondary), Tab bar.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A client finds the name of their coach and of their current plan on the Profile tab in
  one tap from any tab.
- **SC-002**: The coach's totals match the counts of active clients, running blocks and reviewed
  workouts in 100 % of the checked test data sets.
- **SC-003**: Logging out from the profile works in 100 % of attempts, including without a
  connection to the server.

## Assumptions

- "Client since" uses the month the client activated the account (`002`), or the month the account
  was created when no activation is recorded; "Coach since" the month the coach registered (`001`).
- The coach's own training and its block are not a client of the coach (`003`).
- Figma's numbers (6, 5, 214, "142 exercises") are sample data.
