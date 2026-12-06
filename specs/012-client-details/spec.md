# Feature Specification: Client details overview

**Feature ID**: `012-client-details`

**Created**: 2026-12-04

**Status**: Draft

**Input**: Client details overview. The personal details the client entered when activating the
account (UC01 step 5: first and last name, email, date of birth with age, height, weight, optional
phone) become viewable by the client and by their coach. The client sees them in their profile; the
coach sees them in the client detail and while planning a block. Read-only: editing the details
stays out of scope. The details are accessible only to the client and their coach (UC01 step 5,
constitution III).

**Use cases**: UC01, UC02

## Use Case Coverage *(mandatory)*

UC01 step 5 says the personal data "is then accessible only to them and the coach"; `002` stores
the data but no screen shows it yet. UC02 is where the coach uses it: when planning a block, the
coach sees who they plan for.

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC01 | 5 – the personal data is accessible to the client | US1 | FR-001 – FR-004, FR-009 |
| UC01 | 5 – the personal data is accessible to the coach | US2 | FR-005, FR-006, FR-008, FR-009 |
| UC02 | 1–2 – the coach plans a block and sees the client's details | US3 | FR-007, FR-008 |

### Out of Scope

- Editing the details by the client or the coach – editing the profile is deferred
  (`docs/use-cases/deferred.md`); the details stay as entered at activation.
- A history of the weight over time – no use case tracks body weight.
- Calling or emailing the client from the details – messages are deferred, the app does not contact
  the client itself.
- Details of the coach's own training – the coach never went through the client activation, so
  there are no details to show.

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP01 | Coach account; client account only through an invite | FR-001, FR-002, FR-003, FR-004 |
| FP04 | Multi-week training plan with prescribed sets and supersets | FR-005, FR-006, FR-007 |
| NP02 | Access only to own data / own clients, checked on the server | FR-008, SC-003 |
| NP10 | Health data, explicit consent, no health data in logs | FR-002, FR-009 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - The client sees their details (Priority: P1)

In the profile, the client sees the personal details they entered when activating the account and
that only they and their coach can see them.

**Why this priority**: UC01 promises that the data is accessible to the client; today the client
cannot see what they entered.

**Independent Test**: as an activated client, open the profile and compare the details with the
values entered at activation.

**Acceptance Scenarios**:

1. **Given** a client who entered the date of birth 4 March 1996, height 182 cm, weight 80 kg and a
   phone number, **When** they open the profile, **Then** the section "Your details" shows the
   email, "Mar 4, 1996 · 30 years", "182 cm", "80 kg" and the phone number.
2. **Given** a client who did not enter a phone number, **When** they open the profile, **Then** the
   phone row says "Not added".
3. **Given** the profile, **When** the client looks at the section, **Then** the note says that the
   details were entered at activation and are visible only to them and their coach.

---

### User Story 2 - The coach sees the client's details in the client detail (Priority: P1)

In the client detail, the coach sees the client's age, height and weight at a glance and opens all
details.

**Why this priority**: the coach plans training for a person; age, height and weight are the basic
context and UC01 makes them accessible to the coach.

**Independent Test**: as a coach with an active client, open the client detail, check the summary
line and open the details.

**Acceptance Scenarios**:

1. **Given** an active client born 4 March 1996, 182 cm and 80 kg, **When** the coach opens the
   client detail, **Then** the row "Details" shows "30 years · 182 cm · 80 kg".
2. **Given** the client detail, **When** the coach taps "Details", **Then** the sheet "Client
   details" shows the client's name and email, the date of birth with age, height, weight, phone and
   the date the details were entered.
3. **Given** the coach's own training (`003`), **When** the coach opens its detail, **Then** no
   "Details" row is shown.

---

### User Story 3 - The coach sees the details while planning a block (Priority: P2)

When the coach creates a new block (or copies the last one), the block form shows the client's
summary and opens the same details.

**Why this priority**: planning the next block is when the coach needs the context most; the client
detail already covers the details, so this is a shortcut.

**Independent Test**: as a coach, start a new block for an active client and open the details from
the form.

**Acceptance Scenarios**:

1. **Given** the coach creates a new block for a client, **When** the block form opens, **Then** the
   "Client" row shows the client's name with "30 years · 182 cm · 80 kg" under it.
2. **Given** the block form, **When** the coach taps the "Client" row, **Then** the sheet "Client
   details" opens and closing it returns to the unchanged form.

### Edge Cases

- The age is computed from the date of birth on the device's current day; on the birthday the new
  age is shown.
- A weight with a decimal (80.5 kg) is shown with one decimal; a whole weight without it (80 kg).
- A client whose collaboration ended is no longer the coach's client (`004`): the coach cannot see
  their details anymore.
- Another coach, or another client, asking for the details is denied (constitution III).
- The details come with the profile and the client detail: when those cannot be loaded, their
  existing load error with "Try again" applies (`009` FR-012, `004`); the sheet "Client details"
  shows the loading indicator and the same error with "Try again".
- The block form for the coach's own training shows the "Client" row without details and it is not
  tappable.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The client's profile MUST show the section "Your details" below the profile card with
  the rows "Email", "Date of birth" ("{Mon d, yyyy} · {n} years"), "Height" ("{n} cm"), "Weight"
  ("{n} kg") and "Phone" (the number, or "Not added").
- **FR-002**: Under the section the profile MUST say "Entered when you joined on {Mon d, yyyy}.
  Only you and your coach can see these details."
- **FR-003**: The details MUST be read-only; no row is interactive.
- **FR-004**: The age MUST be the number of whole years between the date of birth and today.
- **FR-005**: The client detail of an active client MUST show the row "Details" with "{n} years ·
  {h} cm · {w} kg" that opens the sheet "Client details"; the coach's own training MUST NOT show
  it.
- **FR-006**: The sheet "Client details" MUST show the client's avatar, full name and email, and the
  rows "Date of birth", "Height", "Weight" and "Phone" as in FR-001, with the note "Entered when
  {first name} joined on {Mon d, yyyy}."
- **FR-007**: The block form (new block, copied block) MUST show "{n} years · {h} cm · {w} kg" under
  the client's name in the "Client" row; tapping the row MUST open the sheet "Client details" and
  closing it MUST keep the form unchanged. For the coach's own training the row stays as it is.
- **FR-008**: Only the client and the coach of an active collaboration MUST be able to read the
  details; every other user MUST be denied (constitution III).
- **FR-009**: The details MUST NOT appear in logs, error messages or the results export (`011`).

### Key Entities

- **Client details** (from `002`): date of birth, height in cm, weight in kg, optional phone and the
  time they were entered; with the client's name and email they form the overview.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Client profile with details | 421:16140 | US1 | "Your details" between the profile card and "Coach"; Detail rows "Email" (mail), "Date of birth" (cake), "Height" (ruler), "Weight" (weight), "Phone" (phone); the note in `text/tertiary` |
| Client detail with the details row | 421:16312 | US2 | card under the header: user icon tile, "Details", "{n} years · {h} cm · {w} kg", chevron |
| Client details sheet | 421:16524 | US2, US3 | sheet "Client details": avatar, full name and email; Detail rows "Date of birth", "Height", "Weight", "Phone"; the note |
| Block form with the client summary | 421:16679 | US3 | "Client" row: name with "{n} years · {h} cm · {w} kg" under it, chevron |

**Figma components used**: Detail row (421:16135, new: icon tile, label, value), Sheet header,
Avatar, the profile row with chevron (client detail), the block form rows.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A client finds their date of birth, height and weight in the profile within 10
  seconds.
- **SC-002**: From the block form, a coach sees the client's age, height and weight without leaving
  the form in 100 % of tries.
- **SC-003**: Every request for the details by a user who is neither the client nor their active
  coach is denied in 100 % of checks.

## Assumptions

- The details are the values entered at activation (`002` FR-010, FR-011); nothing changes them in
  this version.
- Dates use the app's English format ("Mar 4, 1996"), weights kilograms; localization is deferred.
- Reading the details is enough for planning; the coach does not need them in the workout builder.
