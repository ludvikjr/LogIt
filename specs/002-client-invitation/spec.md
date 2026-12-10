# Feature Specification: Client Invitation and Account Activation

**Feature ID**: `002-client-invitation`

**Created**: 2026-11-24

**Status**: Draft

**Input**: Establishing collaboration between a coach and a client according to use case UC01 (full text in `docs/use-cases/UC01.md`). The coach invites a new client by first name, last name and email; the client receives an email with an activation link that opens the app, accepts the invite, creates a password, fills in personal details and activates the account. Includes alternative flow 3a: an expired invite, the client's request for a new invite shown to the coach on the home screen and in the client list, and resending the invite. Builds on feature `001-login-coach-signup` (accounts, sessions, password rules, email sending, deep links, design system).

**Use cases**: UC01

## Clarifications

### Session 2026-12-10

- Q: What happens to an invite the client never accepts? → A: When the newest invite link expired more than 30 days ago and the coach did not send a new one, the system deletes the invited account with the first name, last name and email the coach entered (GDPR Art. 5(1)(e)). The expired link itself is deleted at the same time (001 data-model `auth_token`), so the invite also leaves the coach's client list then. UC01 gets alternative flow 3b.
- Q: How does the invited person learn how their data is processed? → A: The invite email links the Privacy Policy, because the coach, not the client, entered their name and email (GDPR Art. 14(3)(b)).

### Session 2026-12-05

- Q: What does the client agree to? → A: Accepting the invite confirms that the client has read the Privacy Policy ("By accepting the invite, you confirm that you have read the Privacy policy"). The explicit consent to the processing of health data is a separate required checkbox on "Your details", where height and weight are entered: "I consent to the processing of my health data (height, weight and workout check-ins)" (constitution 1.6.0).

### Session 2026-12-04

- Q: Does the client consent to the Terms of Use? → A: No. The app has no Terms of Use yet; accepting the invite means agreeing to the Privacy Policy only (001, constitution 1.5.2).

### Session 2026-11-24

- Q: Must the client consent to the Terms of Use and the Privacy Policy during activation, and how? → A: Yes, by accepting the invite; the invite screen states that accepting means agreeing to the Terms of Use and the Privacy Policy, with links to both, and the consent is recorded with its version.
- Q: Which clients does the client list show in this feature? → A: The "Invites" section and the "Active" section; active clients are shown with their name only, without plan progress.

## Use Case Coverage *(mandatory)*

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC01 | Main success scenario, steps 1–2 – coach enters the client's details, the system sends the invite | US1 | FR-001 – FR-007 |
| UC01 | Main success scenario, steps 3–6 – client accepts the invite, creates a password, fills in personal data, the account is activated | US2 | FR-008 – FR-016, FR-024 |
| UC01 | 3a.1 – the invite expires | US3 | FR-017, FR-018 |
| UC01 | 3a.2 – the client requests a new invite | US3 | FR-018, FR-019 |
| UC01 | 3a.3 – the request is shown on the coach's home screen and in the client list | US3 | FR-020 |
| UC01 | 3a.4 – 3a.5 – the coach checks the prefilled data and sends a new invite | US3 | FR-021, FR-022 |
| UC01 | 3b – the coach does not send a new invite and the expired invite is deleted | US3 | FR-025 |
| UC01 | Precondition – the invite validity period is set | US1 | FR-004 |
| UC01 | Postcondition (success) – the client has an active account and can use the app | US2 | FR-014, FR-015 |
| UC01 | Postcondition (failure) – the system is in the same state as before | US1, US2 | FR-007, FR-016 |

### Out of Scope

- Cancelling or editing a pending (not yet expired) invite, and resending a pending invite – not in UC01.
- Ending the collaboration, removing a client, or one client having several coaches – not in UC01.
- Training plans, workouts and progress of clients shown in the client list and on the home screen ("Needs attention", block progress, "Your own training", recent activity) – UC02, UC05, UC06, UC09.
- Searching and filtering the client list – not in UC01.
- Changing personal data after activation and the client's profile content – not in UC01.
- Choosing units other than kilograms and centimeters – not in UC01.

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP01 | Coach account; client account only through an invite | FR-008, FR-009, FR-010, FR-011, FR-014, FR-015 |
| FP02 | Inviting a new client | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-017, FR-018, FR-019, FR-020, FR-021, FR-022, FR-024 |
| NP02 | Access only to own data / own clients, checked on the server | FR-012, FR-023, SC-005 |
| NP03 | Password rules (OWASP ASVS 5.0 L1) | FR-009 |
| NP06 | Login, reset link and invite validity | FR-004, FR-022, SC-006 |
| NP10 | Health data, explicit consent, no health data in logs | FR-013, FR-013a |
| NP11 | Retention periods | FR-025 |
| NP12 | No loss of entered values on failure, retry | FR-007, FR-016 |
| NP14 | Automated tests of domain rules and authorization | SC-005, SC-006 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Coach Invites a Client (Priority: P1)

A coach opens the client list (or the first step "Invite your first client" after signup), chooses to invite a client, enters the client's first name, last name and email and sends the invite. The coach sees a confirmation with the expiry date, and the invite appears in the client list as pending. The client receives an email with a link to activate the account.

**Why this priority**: Without an invite no client can get an account, so all coaching depends on this story (UC01 is the core function of the app).

**Independent Test**: Log in as a coach, send an invite to a new email and check that the email with the activation link arrives and that the invite is listed as pending with its expiry date.

**Acceptance Scenarios**:

1. **Given** a logged-in coach on the client list, **When** they choose to invite a client, **Then** the invite form with first name, last name and email is shown with information that the link is valid for 7 days.
2. **Given** the coach filled in a valid first name, last name and an email that has no account and no pending invite, **When** they send the invite, **Then** the system sends the client an email with an activation link and shows a confirmation with the client's name, email and the link's expiry date (UC01 1–2).
3. **Given** an invite was sent, **When** the coach opens the client list, **Then** the invite is listed under invites with the sent date, the expiry date and the status "Pending".
4. **Given** the entered email belongs to an existing account or already has a pending invite, **When** the coach sends the invite, **Then** the system shows an error at the email field and sends nothing.
5. **Given** the connection drops while sending, **When** the coach retries, **Then** all filled-in values are still in the form and no invite was created by the failed attempt.
6. **Given** a coach just created an account, **When** they choose "Invite your first client" on the signup confirmation, **Then** the invite form opens.

---

### User Story 2 - Client Activates the Account (Priority: P2)

The client opens the link from the email. The app opens on the invite screen showing which coach invited them and what they get. The client accepts the invite, creates a password, checks and fills in personal details and activates the account. They are logged in and see a confirmation; the coach now sees them as an active client.

**Why this priority**: The invite has value only when the client can activate the account; it completes UC01. It depends on US1 to have an invite to accept.

**Independent Test**: Open the link from an invite email on a device with the app, complete the activation and check that the client is logged in on the client home screen, can log in again with the new password, and appears as active in the coach's client list.

**Acceptance Scenarios**:

1. **Given** a valid invite link, **When** the client opens it, **Then** the app shows the invite screen with the coach's name, the option to accept the invite and the statement that accepting confirms having read the Privacy Policy (UC01 3).
2. **Given** the client accepted the invite, **When** they continue, **Then** they set a password with the same rules and live strength indicator as during coach signup, with the invited email shown read-only (UC01 4).
3. **Given** the client created a password, **When** they continue, **Then** they see their personal details with the first and last name prefilled from the invite, the email read-only, and fields for date of birth, height, weight and an optional phone number, with the note that only they and their coach can see these details (UC01 5).
4. **Given** all required details are valid, **When** the client activates the account, **Then** the account is active, the client is logged in and sees a confirmation addressing them by first name, followed by the client home screen (UC01 6).
5. **Given** a required detail is missing or out of range, **When** the client tries to activate the account, **Then** the system shows which field needs attention and keeps all entered values.
6. **Given** the client closes the app before activating, **When** they open the link again while it is still valid, **Then** they can complete the activation; nothing from the unfinished attempt was saved (UC01, failure postcondition).
7. **Given** the account was activated, **When** the coach opens the client list, **Then** the client is listed as active and the invite is no longer listed.

---

### User Story 3 - Expired Invite and a New Invite (Priority: P3)

A client who did not activate the account within 7 days opens the link and learns that the invite has expired. They request a new invite. The coach sees the request on the home screen and in the client list, checks the prefilled details and sends a new invite, which the client receives by email.

**Why this priority**: Without it an expired invite is a dead end for the client; it is needed only after the 7-day validity, so it follows the main flow.

**Independent Test**: Let an invite expire, open its link, request a new invite, check that the request appears for the coach on the home screen and in the client list, resend it and check that the client receives a new working link.

**Acceptance Scenarios**:

1. **Given** an invite older than 7 days, **When** the client opens its link, **Then** the app shows that the invite has expired and offers to request a new one (UC01 3a.1).
2. **Given** the client is on the expired invite screen, **When** they request a new invite, **Then** the system records the request and confirms that the coach was notified and a new email will follow (UC01 3a.2).
3. **Given** a client requested a new invite, **When** the coach opens the home screen or the client list, **Then** they see the request with the client's name and the option to resend (UC01 3a.3).
4. **Given** the coach chooses to resend, **When** the form opens, **Then** it is prefilled with the original first name, last name and email and explains that the invite expired and the client asked for a new link (UC01 3a.4).
5. **Given** the coach sends the new invite, **When** it is sent, **Then** the client receives a new email with a link valid for 7 days, the old link stops working, the request disappears from the home screen and the confirmation says so (UC01 3a.5).
6. **Given** an expired invite without a request, **When** the coach opens the client list, **Then** the invite is shown as expired and can be resent the same way.

---

### Edge Cases

- The client opens a link that was already used to activate an account. The app says the account is already active and offers to log in.
- The client opens an old link after the coach sent a newer invite. The old link is treated as no longer valid and the client is pointed to the newest email.
- The client requests a new invite several times. Only one request is recorded and shown to the coach.
- Someone is logged in on the device when the client opens the invite link. The app asks to log out before the activation continues.
- The client changes the prefilled name during activation. The account uses the changed name; the invite email stays as it was.
- The email of the invite is entered with uppercase letters or spaces. It is compared and stored the same way as in signup (001, FR-008).
- The connection drops during activation. The app reports it, offers a retry and keeps all entered values except that nothing is saved on the server until activation succeeds.
- Two coaches invite the same email. The second invite is rejected while the first one is pending; after it has expired, the second invite replaces it and the first coach no longer sees it. After the client's account is active, the email cannot be invited again.

## Requirements *(mandatory)*

### Functional Requirements

**Inviting a client (UC01 1–2)**

- **FR-001**: A logged-in coach MUST be able to open the invite form from the client list and from the first step "Invite your first client" on the signup confirmation.
- **FR-002**: The invite form MUST contain first name, last name and email, with the same validation as coach signup (names 1–100 characters, valid email format).
- **FR-003**: The system MUST reject an invite whose email belongs to an active account or has a pending invite, showing an error at the email field. An expired invite does not block the email: a new invite replaces it, the new coach becomes the inviting coach, the old link stops working and an open request for a new invite is cleared.
- **FR-004**: Every invite MUST be valid for 7 days from sending and MUST be usable for one activation only.
- **FR-005**: After sending, the system MUST send the client an email with the coach's first name, the client's first name, an activation link, the expiry date and a link to the Privacy Policy, and MUST record it in the email log (001, FR-021a).
- **FR-006**: After sending, the coach MUST see a confirmation with the client's name, email and expiry date, and the invite MUST be listed in the coach's client list with the sent date, expiry date and status (pending, expired, new invite requested).
- **FR-007**: A failed attempt to send an invite MUST NOT create an invite, and the form MUST keep all values (constitution IV).

**Activating the account (UC01 3–6)**

- **FR-008**: The activation link MUST open the app on the invite screen showing the inviting coach's name; if the app is not installed, the link MUST direct the user to install it (as in 001, FR-023a).
- **FR-009**: After accepting the invite, the client MUST set a password that follows the password rules of 001 (FR-011, FR-011a), with the invited email shown read-only.
- **FR-010**: The details step MUST show first name and last name prefilled from the invite and editable, the email read-only, and require date of birth, height (cm) and weight (kg); the phone number MUST be optional.
- **FR-011**: The system MUST validate the details: names 1–100 characters, date of birth in the past and the client at least 15 years old, height 100–250 cm, weight 30–300 kg, phone number in a valid international format if given.
- **FR-012**: The details step MUST state that the details are visible only to the client and their coach, and the system MUST make them accessible only to these two (constitution III).
- **FR-013**: The invite screen MUST state that accepting the invite confirms having read the Privacy Policy, with a link to it. When the account is activated, the system MUST store when and to which version the client confirmed it, together with the consent to the processing of health data (as for coaches, 001 FR-012).
- **FR-013a**: "Your details" MUST contain the required checkbox "I consent to the processing of my health data (height, weight and workout check-ins)"; the account MUST NOT be activated without it.
- **FR-014**: Activation MUST create an active client account linked to the inviting coach, mark the invite as used, log the client in and show a confirmation addressing them by first name, followed by the client home screen.
- **FR-015**: After activation the client MUST be able to log in with the email and the new password (001, UC10), and the coach MUST see the client as active in the client list instead of the invite.
- **FR-016**: Nothing entered during activation MUST be stored until the activation succeeds (UC01, failure postcondition); a failed activation MUST keep the entered values in the app.

**Expired invite and a new invite (UC01 3a)**

- **FR-017**: Opening an expired invite link MUST show that the invite has expired, with the option to request a new invite; opening a used link MUST say that the account is already active and offer login; opening a replaced link MUST say that a newer invite was sent.
- **FR-018**: Requesting a new invite MUST record one request per invite (repeated requests do not create more) and MUST show a confirmation that the coach was notified.
- **FR-019**: The request MUST be possible only from the link of the expired invite; the system MUST NOT reveal any data of the invite on the expired screen except the coach's first name.
- **FR-020**: The coach MUST see new invite requests on the home screen and in the client list, each with the client's name and the option to resend.
- **FR-021**: Resending MUST open the invite form prefilled with the original first name, last name and email, editable, with an explanation that the invite expired and the client asked for a new link; it MUST be available for every expired invite, with or without a request.
- **FR-022**: Sending the new invite MUST create a new invite valid for 7 days, invalidate the previous link, remove the request from the home screen and client list, and confirm this to the coach.
- **FR-025**: An invite whose newest link expired more than 30 days ago without a new invite MUST be deleted together with the invited account, including the first name, last name and email the coach entered; a later invite of the same email starts anew.

**Common**

- **FR-023**: A coach MUST see and manage only their own invites and clients; a client MUST see only their own data (constitution III, 001 FR-009).
- **FR-024**: The coach's client list MUST show the sections "Invites" (pending, expired and requested invites) and "Active" (activated clients with their name). Plan progress and other sections of the Figma screen are out of scope.

### Key Entities

- **Invite**: an invitation from a coach to a future client. Client's first name, last name and email, inviting coach, sent and expiry time, state (pending, expired, used, replaced), time of the client's request for a new invite.
- **Client account**: a user account with the client role, linked to its coach (the coach the client trains with, see 001 data model).
- **Consent**: when and to which version of the Privacy Policy the client confirmed it, with the consent to the processing of health data (same entity as in 001).
- **Client details**: personal data of a client – date of birth, height, weight and optional phone number; accessible only to the client and their coach.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Clients – invites and active clients | 148:11061 (sections "Invites" and "Active" only) | US1, US2, US3 | "+" button, "Invites" section with "Pending" and "Resend" rows, note "Invites are valid for 7 days…", "Active" section with client names |
| Invite client | 149:10835 | US1 | first name, last name, email, note "The invite link is valid for 7 days…", "Send invite" |
| Invite client – email error | derived from 149:10835 (as 001 research R12) | US1 | message below the email field |
| Invite sent | 149:10901 | US1 | "Invite sent", name, email and expiry date, "Done" |
| Invite email | 144:9756 | US1 | "<coach> invited you to train together", "Accept invite", expiry date, ignore note |
| Accept invite | 144:9803, consent sentence derived (Clarifications) | US2 | coach avatar and name, three benefits, "Accept invite", sentence "By accepting the invite, you confirm that you have read the Privacy policy" with the link |
| Create password | 294:13106 | US2 | read-only email, password with strength indicator, "Continue" |
| Your details | 144:9862 | US2 | first name, last name, email (locked), date of birth, height, weight, phone (optional), privacy note, "I consent to the processing of my health data (height, weight and workout check-ins)" (required), "Activate account" |
| Account activated | 144:9973 | US2 | "You're all set, <name>", "Go to home" |
| Invite expired | 144:10011 | US3 | "This invite has expired", "Request new invite" |
| New invite requested | 144:10044 | US3 | "Request sent", "Watch your inbox" |
| Coach home – invite request | 148:10660 (request row only) | US3 | row with "Invite expired · asked for a new link" and "Resend" |
| Resend invite | 149:10956 | US3 | warning banner, prefilled fields, "Send new invite" |
| Resend invite sent | 149:11021 | US3 | "Invite sent", note "The request is removed from Needs attention.", "Done" |

**Figma components used**: Button (Primary), Tab bar (Coach), `icon/...` icons; text fields, status chips and list rows follow the screens above and the components from 001.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A coach sends an invite within 1 minute of opening the invite form.
- **SC-002**: The invite email arrives within 2 minutes of sending.
- **SC-003**: A client completes the activation (from opening the link to the client home screen) within 3 minutes.
- **SC-004**: In user testing, at least 4 out of 5 participants complete the activation without assistance.
- **SC-005**: No coach can see or resend another coach's invites or see another coach's clients; no client can see another client's details. This is verified by tests for all data access paths created in this feature.
- **SC-006**: No invite link works after it was used, replaced or 7 days after sending; this is verified by tests.

## Assumptions

- The invite validity period is 7 days, as shown in Figma ("The invite link is valid for 7 days").
- If someone is logged in on the device when an invite link is opened, the app asks to log out before the activation continues; the activation then logs in the new client.
- Height is entered in centimeters and weight in kilograms; other units are out of scope.
- The minimum age of 15 years follows the age of digital consent in the Czech Republic.
- Each client has exactly one coach; an email that belongs to any account cannot be invited.
- Invite links use the same delivery as password reset links (001: HTTPS link with App Links / Universal Links, landing page and custom-scheme fallback).
- The client home screen after activation is the one from 001; its content is provided by UC03.
