# Feature Specification: Switching Between Coach Mode and Client Mode

**Feature ID**: `003-coach-client-mode`

**Created**: 2026-11-25

**Status**: Draft

**Input**: Switching from coach mode to client mode according to use case UC09 (full text in `docs/use-cases/UC09.md`). A coach with own training enabled switches the app from the profile (main scenario), from the "you" item in the client list (1a) or from the screen shown after signup (1b) into client mode, which shows the client home screen with the coach's own plan, weekly completion and upcoming workout and a training-mode indicator at the top; the coach returns to coach mode from the top bar. Alternative flow 4a: no own block scheduled – the client home is shown without an upcoming workout. Plan content itself (blocks, workouts, logging, history) belongs to UC02, UC03, UC04 and UC06; this feature provides the mode switch and the client-mode shell. Builds on `001-login-coach-signup` (own training stored with the coach account, signup confirmation with the "Plan your own training" option) and `002-client-invitation` (client list, role shell).

**Use cases**: UC09

## Clarifications

### Session 2026-11-25

- Q: In which mode does the app reopen after the coach closes it in client mode? → A: In the last used mode, remembered on the device while the login lasts; a new login always starts in coach mode.
- Q: How are the states missing in Figma handled (client mode home without a block, the "(you)" item without a block, the error when turning own training on)? → A: They are designed in Figma from the existing components and tokens and referenced in the UI Reference.

## Use Case Coverage *(mandatory)*

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC09 | Precondition – the coach has own training mode activated | US1, US2, US3 | FR-001, FR-002, FR-010 |
| UC09 | Main success scenario, steps 1–2 – the profile offers switching to own training | US1 | FR-001, FR-003 |
| UC09 | Main success scenario, steps 3–4 – the app switches to client mode, shows the client home screen and the training mode information at the top | US1 | FR-004, FR-005, FR-006, FR-007 |
| UC09 | Main success scenario, step 5 – the coach works with the app as a client | US1 | FR-007, FR-008 |
| UC09 | Main success scenario, step 6 – return to coach mode from the top bar | US1 | FR-009 |
| UC09 | 1a – switching from the "you" item in the client list | US2 | FR-002, FR-004 |
| UC09 | 1b – switching from the screen shown after the account is created | US3 | FR-010 |
| UC09 | 1b.1a – own training cannot be turned on, the app stays in coach mode with an error and a retry | US3 | FR-011 |
| UC09 | 4a – no own block scheduled, the home screen has no upcoming workout | US1 | FR-006 |
| UC09 | Postconditions – client mode with the coach's own plan; clients' data unchanged; on failure the app stays in coach mode | US1, US3 | FR-008, FR-011, FR-012 |

### Out of Scope

- The content of the own plan in client mode: the current week, weekly completion, the upcoming workout and recent activity on the home screen, the "Week N of M" information in the profile and in the client list – they need blocks and workouts from UC02 and UC03. Until then, client mode always shows the state without a scheduled block (4a).
- Working with the app as a client in client mode (viewing and logging workouts, history and progress) – UC03, UC04, UC06. The "Workouts" and "Progress" tabs of client mode stay inactive, as for clients.
- Creating the own plan from coach mode (UC09 4a.2, step 5) – UC02.
- Turning own training off – not in UC09.
- Turning own training on later from the profile or elsewhere than the screen after signup – UC09 names only signup and the screen after the account is created.
- The remaining parts of the coach profile and of the client list in Figma (statistics, "Coaching" and "Account" sections, search, "Needs attention") – other use cases or not covered by any use case.

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP15 | Coach's own training | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-007, FR-009, FR-010, FR-011, FR-012, FR-014, FR-015 |
| NP02 | Access only to own data / own clients, checked on the server | FR-008, FR-013 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Switch to own training from the profile and back (Priority: P1)

A coach who also trains opens the profile and sees the "Mode" section with "Switch to My training". After tapping it, the app changes to client mode: it shows the client home screen with the client tab bar and, at the top, a bar saying the coach is in training mode with a button to return to coaching. Because the coach has no own block yet, the home screen shows no upcoming workout. Tapping "Coaching" in the top bar brings the coach back to the coach home screen.

**Why this priority**: This is the main success scenario of UC09 and delivers the mode switch on its own; the other entry points reuse it.

**Independent Test**: Sign up as a coach with own training turned on, open the profile, switch to own training, check the client home screen with the training mode bar, then return to coach mode.

**Acceptance Scenarios**:

1. **Given** a logged-in coach with own training activated, **When** they open the profile, **Then** the profile shows the "Mode" section with "Switch to My training" and the subtitle "Your own plan".
2. **Given** the coach is on the profile, **When** they choose "Switch to My training", **Then** the app shows the client home screen in client mode with the training mode bar ("Training mode", "You're your own coach", "Coaching") at the top and the client tab bar.
3. **Given** the coach has no own block scheduled, **When** client mode opens, **Then** the home screen shows the greeting and the state without a scheduled block, with no upcoming workout (4a).
4. **Given** the coach is in client mode, **When** they choose "Coaching" in the top bar, **Then** the app shows the coach home screen with the coach tab bar.
5. **Given** a logged-in coach without own training, **When** they open the profile, **Then** the profile has no "Mode" section.
6. **Given** the coach switched modes, **When** the list of their clients, invites or the clients' data is viewed afterwards, **Then** nothing in it has changed.

---

### User Story 2 - Switch from the "you" item in the client list (Priority: P2)

In the client list, a coach with own training sees the "Your own training" section with an item for themselves, labeled "(you)" and "Self". Tapping it switches the app to client mode the same way as from the profile.

**Why this priority**: Alternative flow 1a; a shortcut from the screen the coach uses most.

**Independent Test**: As a coach with own training, open the client list, tap the "(you)" item and check that client mode opens.

**Acceptance Scenarios**:

1. **Given** a coach with own training, **When** they open the client list, **Then** the list shows the "Your own training" section with the coach's name followed by "(you)" and the "Self" label.
2. **Given** the client list with the "(you)" item, **When** the coach taps it, **Then** the app switches to client mode and shows the client home screen with the training mode bar.
3. **Given** a coach without own training, **When** they open the client list, **Then** the "Your own training" section is not shown.

---

### User Story 3 - Plan own training right after signup (Priority: P3)

On the screen shown after the account is created, the coach chooses "Plan your own training". The app turns own training on for the account if it was not chosen during signup and switches to client mode.

**Why this priority**: Alternative flow 1b; it is used once per account, but it is the only way for a coach who skipped own training during signup to activate it.

**Independent Test**: Sign up as a coach without own training, choose "Plan your own training" on the confirmation screen and check that client mode opens and that the profile and client list then offer own training.

**Acceptance Scenarios**:

1. **Given** a coach who just created an account with own training turned on, **When** they choose "Plan your own training", **Then** the app switches to client mode.
2. **Given** a coach who just created an account without own training, **When** they choose "Plan your own training", **Then** own training is turned on for the account and the app switches to client mode.
3. **Given** own training was turned on this way, **When** the coach returns to coach mode, **Then** the profile shows the "Mode" section and the client list shows the "(you)" item.
4. **Given** turning own training on fails (e.g., no connection), **When** the coach chooses "Plan your own training", **Then** the app stays on the screen in coach mode, explains the problem and lets the coach try again.

---

### Edge Cases

- The coach logs out in client mode. The next login opens coach mode (`001` FR-004).
- The login expires while the coach is in client mode. After logging in again, the app opens in coach mode.
- The coach closes and reopens the app while in client mode. The app reopens in client mode (FR-015).
- A client account never sees any mode switching: no "Mode" section in the profile, no training mode bar.
- The coach taps the switch repeatedly while the screen is changing. The app switches once.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The profile of a coach with own training activated MUST contain the "Mode" section with the "Switch to My training" item and the subtitle "Your own plan". The profile of a coach without own training and of a client MUST NOT contain it.
- **FR-002**: The client list of a coach with own training activated MUST contain the "Your own training" section with one item for the coach: avatar with initials, the coach's name followed by "(you)" and the "Self" label. The client list of a coach without own training MUST NOT contain it.
- **FR-003**: Own training MUST be considered activated exactly when it is stored with the coach account (`001` FR-018, or turned on by FR-010).
- **FR-004**: Choosing "Switch to My training" in the profile or the "(you)" item in the client list MUST switch the app to client mode and show the client home screen.
- **FR-005**: Every screen of client mode reached from its tab bar MUST show the training mode bar at the top: the coach's avatar, "Training mode", "You're your own coach" and the "Coaching" button.
- **FR-006**: The client home screen in client mode MUST show the date, the greeting with the coach's first name and the state without a scheduled block, with no upcoming workout (4a).
- **FR-007**: Client mode MUST use the client tab bar (Home, Workouts, Progress, Profile) with the same enabled tabs as a client account; tabs whose content belongs to other use cases are shown but inactive.
- **FR-008**: In client mode, the app MUST show only the coach's own training data and MUST NOT show or change data of the coach's clients.
- **FR-009**: Choosing "Coaching" in the training mode bar MUST switch the app back to coach mode and show the coach home screen.
- **FR-010**: Choosing "Plan your own training" on the screen after the account is created MUST turn own training on for the coach account if it is not on yet, and then switch to client mode.
- **FR-011**: If turning own training on fails, the app MUST stay in coach mode on the same screen, show an error message and allow retrying.
- **FR-012**: Switching between modes MUST NOT change any data of the coach's clients, invites or the coach account, except turning own training on by FR-010.
- **FR-013**: Turning own training on MUST be allowed only for the logged-in coach's own account; a client account MUST NOT be able to turn it on.
- **FR-014**: A new login MUST open coach mode for a coach, also when they were in client mode before logging out (`001` FR-004).
- **FR-015**: While the login lasts, the app MUST reopen in the mode it was in when it was closed.

### Key Entities

- **User account** (from `001`): a coach with own training activated is their own coach. This feature only reads this setting and turns it on through FR-010.
- **App mode**: whether the logged-in coach currently uses the app as a coach or as their own client. It belongs to the app on the device, not to the account's data shown to anyone else.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Coach – Profile | 202:12513 | US1 | "Mode" section with the "Switch to My training" item (subtitle "Your own plan · Week 3 of 6", swap button); in this feature the subtitle is "Your own plan" without the week. Header "Account" / "Profile" and "Log out" as in `001`. |
| Client – My training (coach) | 184:12152 | US1, US2, US3 | Training mode bar at the top: avatar, "Training mode", "You're your own coach", "Coaching" button; date overline; "Welcome back, {first name}!"; client tab bar. The "This week" card and "Recent activity" belong to UC03 and UC06. |
| Client – My training (coach) – no block | 330:13132 | US1 | Training mode bar, date, "Welcome back, {first name}!", hero card "Your own plan" / "No block scheduled" / "Switch to Coaching to create a block for yourself."; no upcoming workout and no recent activity (4a). |
| Coach – Clients | 148:11061 | US2 | "Your own training" section with "{first name} {last name} (you)", "Self" label and a chevron; the subtitle "My strength block · Week 3 of 6" belongs to UC02/UC03. |
| Coach – Clients – own training without a block | 330:13247 | US2 | "Your own training" section with "{first name} {last name} (you)", subtitle "No block scheduled", "Self" label and a chevron. |
| Coach – Account created | 180:11948 | US3 | "Plan your own training", "Coach yourself. Switch modes in Profile". |
| Coach – Account created – own training failed | 330:13395 | US3 | Below the card in `status/danger`: "Can't turn on your own training. Check your connection and try again."; choosing "Plan your own training" again retries. |
| Profile (client mode) | 421:16140 | US1 | Header "Account" / "Profile" and "Log out" as for a client in `001`; the other sections belong to other use cases. |

**Figma components used**: Tab bar (Coach, Client), Button (Destructive), Avatar, Chip ("Self"), list section and list rows from `002`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A coach with own training switches from the coach home screen to client mode in at most 2 taps (Profile tab, "Switch to My training").
- **SC-002**: A coach returns from any screen of client mode to coach mode in 1 tap.
- **SC-003**: Switching modes in either direction shows the target home screen within 1 second.
- **SC-004**: In all acceptance tests, the data of the coach's clients and invites is identical before and after switching modes.
- **SC-005**: 4 of 5 test participants who are coaches find how to switch to their own training without help.

## Assumptions

- Switching modes does not require a connection; only turning own training on (FR-010) does.
- The training mode bar is shown on every tab of client mode, so the coach can return from anywhere (UC09 step 6 mentions the top bar without naming a screen).
- In client mode, the "Profile" tab shows the same content as for a client account in `001` (header and "Log out"); logging out there logs the coach out of the app.
- Until UC02 exists, no coach has an own block, so the client home in client mode is always in the state without a scheduled block.
