# Feature Specification: Login and Coach Account Signup

**Feature ID**: `001-login-coach-signup`

**Created**: 2026-11-23

**Status**: Approved

**Input**: User login and coach profile creation according to use cases UC10 (User login) and UC11 (Creating a profile). The full text is in `docs/use-cases/UC10.md` and `docs/use-cases/UC11.md`; the screens are in the Auth section in Figma (`docs/design/figma-screens.md`). This is the first feature of the project, so it also establishes the foundation of the application (backend, mobile app, design system); the specification, however, describes only the behavior from the user's perspective.

**Use cases**: UC10, UC11

## Clarifications

### Session 2026-12-10

- Q: How long are the records of failed login attempts kept? → A: One day after their 15-minute window started; the daily cleanup job deletes older records. The email in a record may belong to someone without an account, so it is kept only as long as the protection needs it (GDPR Art. 5(1)(e)).
- Q: What does the Privacy Policy version `2026-12-v3` add? → A: The source of the data a coach enters when inviting a client (GDPR Art. 14), how to obtain a copy of the safeguards for transfers outside the EU, how a coach loses access when the client stops training with them, the client's own details among what the client sees, the TestFlight distribution of the iOS test version by Apple, and the retention of failed login attempts and of invites that were not accepted.

### Session 2026-12-05

- Q: What does the coach agree to at signup? → A: The Privacy Policy is information, so the coach confirms having read it ("I have read the Privacy policy"). Separately, the coach gives explicit consent to the processing of their health data ("I consent to the processing of my health data (workout check-ins)"), which their own training collects; both checkboxes are required (constitution 1.6.0).
- Q: Who provides the text of the Privacy Policy? → A: The policy is part of the backend; the controller and the contact email are configuration values.

### Session 2026-12-04

- Q: Does the coach consent to the Terms of Use? → A: No. The app has no Terms of Use yet, so the consent covers only the Privacy Policy (the processing of personal data); constitution 1.5.2.

### Session 2026-11-23

- Q: Does logout belong to this feature, given that it is in neither UC10 nor UC11? → A: Yes; UC10 is extended with alternative flow 5a – Logout.
- Q: Where does the user set a new password after opening the link from the email? → A: In the mobile app; the link opens it directly on the screen for setting a new password.

## Use Case Coverage *(mandatory)*

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| UC11 | Main success scenario – coach account creation | US1 | FR-010 – FR-018 |
| UC11 | 1a – user already has an account | US1 | FR-017 |
| UC11 | 5a – email is already registered or invalid | US1 | FR-013, FR-014 |
| UC11 | 5b – weak password or missing consent | US1 | FR-011, FR-012 |
| UC10 | Main success scenario – login | US2 | FR-001, FR-002, FR-004, FR-005 |
| UC10 | 3b – user has no account | US2 | FR-006 |
| UC10 | 4a – invalid credentials | US2 | FR-003, FR-007 |
| UC10 | 3a – forgotten password | US3 | FR-020 – FR-023a |
| UC10 | 3a.4a – password reset link is not valid | US3 | FR-022, FR-022a |
| UC10 | 3a.5a – new password does not meet the rules | US3 | FR-011, FR-011a, FR-023 |
| UC10 | 5a – logout | US4 | FR-024 |
| UC10 | Postcondition – user stays logged in | US2 | FR-005 |

### Out of Scope

- Content of the coach and client home screens – belongs to UC03, UC05 and UC06. This feature only provides the transition to the home screen according to the role.
- Switching between coach mode and client mode – UC09. This feature only stores the own training choice made during signup.
- Features offered on the signup confirmation (inviting a client, creating a block, own training) – UC01, UC02, UC09.
- Client account activation via an invite, including password creation – UC01. The client creates a password during activation on the "Client – Create password" screen (`294:13106`); this feature assumes that a client who is logging in already has a password.
- Email verification after signup, login via Google or Apple, two-factor authentication, password change from the profile and account deletion – these are in neither UC10 nor UC11.

## Requirements Coverage *(mandatory)*

Functional (FP) and non-functional (NP) requirements of the thesis (`docs/requirements.md`)
covered by this feature, with the requirements and success criteria of this spec that
fulfil them.

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| FP01 | Coach account; client account only through an invite | FR-010, FR-013, FR-014, FR-015, FR-016, FR-017 |
| FP03 | Login, features of the user's role, password reset | FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-020, FR-021, FR-022a, FR-023, FR-023a, FR-024 |
| FP15 | Coach's own training | FR-018 |
| NP02 | Access only to own data / own clients, checked on the server | FR-009, SC-005 |
| NP03 | Password rules (OWASP ASVS 5.0 L1) | FR-011, FR-011a, FR-011b, SC-007 |
| NP04 | Passwords and tokens stored only as hashes | FR-019, implementation plan (`research.md`) |
| NP05 | No disclosure of whether an account exists | FR-003, FR-013, FR-021, SC-004 |
| NP06 | Login, reset link and invite validity | FR-005, FR-022 |
| NP07 | HTTPS, no caching, secure storage on the device | implementation plan (`research.md`) |
| NP08 | Limit of failed login attempts | FR-007 |
| NP10 | Health data, explicit consent, no health data in logs | FR-010, FR-012 |
| NP11 | Retention periods | FR-007a, FR-021a |
| NP14 | Automated tests of domain rules and authorization | SC-005, SC-007 |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Coach Creates an Account (Priority: P1)

A coach who does not use the app yet selects coach account creation on the login screen. They fill in their first name, last name, email and password, confirm that they have read the Privacy Policy, consent to the processing of their health data and create the account. Optionally, they turn on the option that they also train themselves. After the account is created, they are logged in and see a confirmation offering first steps.

**Why this priority**: The coach is the only user who can create an account on their own. Without the coach, no client or plan can exist, so all other features depend on this story.

**Independent Test**: On a freshly installed app, go through signup with a new email. The user ends up logged in on the signup confirmation and, after continuing, on the coach home screen.

**Acceptance Scenarios**:

1. **Given** the user is on the login screen, **When** they select coach account creation, **Then** the signup form is displayed.
2. **Given** the user has filled in a valid first name, last name, a new email, a sufficiently strong password and checked both consents, **When** they select account creation, **Then** the coach account is created, the user is logged in and sees a confirmation that addresses them by first name and offers three first steps and a transition to the home screen.
3. **Given** the user is typing a password, **When** the password changes, **Then** the system continuously shows its strength and advice on how to make it stronger.
4. **Given** a first name or last name is empty, the email does not have a valid format, the password is too weak or a consent is not checked, **When** the user looks at the form, **Then** the "Create account" button is disabled, so the account cannot be created, and the password strength advice shows what the password is missing (UC11 5b). Required fields are marked with an asterisk, and an email with an invalid format is pointed out as soon as the user leaves the email field.
5. **Given** the entered email already belongs to an existing account or does not have a valid format, **When** the user selects account creation, **Then** the system shows an error at the email field, does not create the account, and all filled-in data except the password remain in the form (UC11 5a).
6. **Given** the user is on the signup screen, **When** they select Log in, **Then** they are taken to the login screen (UC11 1a).
7. **Given** the user turned on own training during signup, **When** the account is created, **Then** the account stores that the coach also wants the own training mode.

---

### User Story 2 - User Logs In (Priority: P2)

A coach or client with an active account opens the app, enters their email and password and reaches the home screen of their role. The next time they open the app, they do not have to log in again.

**Why this priority**: Without login, nobody who already has an account can access the app, and the separation of data by role depends on login. The priority is one level lower than signup only because without signup there would be nobody to log in.

**Independent Test**: Log in with an existing coach account and with a prepared client account. Each ends up on the home screen of their role and stays logged in after the app is closed and restarted.

**Acceptance Scenarios**:

1. **Given** a user who is not logged in opens the app, **When** the app loads, **Then** the login screen is displayed.
2. **Given** a user with an active coach account has entered the correct email and password, **When** they select Log in, **Then** they are logged in and see the coach home screen.
3. **Given** a user with an active client account has entered the correct email and password, **When** they select Log in, **Then** they are logged in and see the client home screen.
4. **Given** the user has entered a wrong email or password, **When** they select Log in, **Then** the system reports that the email or password is incorrect, does not reveal which of them is wrong, and the email remains filled in (UC10 4a).
5. **Given** the user has no account and is a client, **When** they look at the login screen, **Then** they see information that they activate their account via the link in the invite from their coach (UC10 3b.2).
6. **Given** a logged-in user closes the app, **When** they open it again, **Then** they are still logged in and see the home screen of their role.

---

### User Story 3 - User Resets a Forgotten Password (Priority: P3)

A user who does not remember their password selects password reset on the login screen, enters their email and receives a link. The link opens the app on the screen for setting a new password. After the new password is set, the app returns to the login screen with the email filled in and the user logs in with the new password.

**Why this priority**: Without password reset, a user who forgets their password loses access to their data. However, password reset is not necessary for the first demonstration of the app.

**Independent Test**: For an existing account, request a password reset, open the link from the email, set a new password and log in with it. The old password no longer works.

**Acceptance Scenarios**:

1. **Given** the user is on the login screen, **When** they select password reset, **Then** a form for entering the email is displayed, prefilled with the email from the login screen (UC10 3a.1).
2. **Given** the user has entered an email, **When** they submit the request, **Then** the system confirms that if an account exists for the email, a link for setting a new password has been sent to it, and offers a return to login (UC10 3a.2–3a.3).
3. **Given** the user has opened a valid link from the email, **When** the app opens, **Then** it displays the screen for setting a new password with the account email, which cannot be changed (UC10 3a.4).
4. **Given** the user is on the new password screen, **When** they set a password that meets the rules, **Then** the password is changed, the app displays the login screen with the email filled in and the old password stops being valid (UC10 3a.5–3a.6).
5. **Given** the new password does not meet the rules, **When** the user attempts to save it, **Then** the system does not save the password and shows what needs to be changed (UC10 3a.5a).
6. **Given** the link has already been used or has expired, **When** the user opens it, **Then** the system reports that the link is not valid and offers to send a new one; after sending, it displays the same confirmation as in scenario 2 (UC10 3a.4a).

---

### User Story 4 - User Logs Out (Priority: P4)

A logged-in coach or client logs out in their profile and the app returns to the login screen.

**Why this priority**: Without logout, it is not possible to switch to another account on the device (UC10 5a). However, logout is not necessary for the first demonstration of login and signup.

**Independent Test**: A logged-in user logs out in their profile. The app displays the login screen and requires login after a restart.

**Acceptance Scenarios**:

1. **Given** a logged-in user is in their profile, **When** they select Log out, **Then** they are logged out and see the login screen.
2. **Given** the user has logged out, **When** they open the app again, **Then** they see the login screen.

---

### Edge Cases

- An email entered with uppercase letters or with leading or trailing spaces is considered the same email as without them.
- The user attempts to sign up as a coach with an email that already belongs to a client. Signup fails in the same way as with any other email already in use (UC11 5a) and the system offers login.
- The connection drops during login or signup. The system reports that the action cannot be completed, offers a retry and the filled-in data remain (constitution, Principle IV).
- The user closes the app in the middle of signup. The account is not created and none of the filled-in data is stored (UC11, postconditions).
- Repeated failed login attempts to a single account. The system temporarily limits further attempts.
- A password reset request for an email that has no account. The system displays the same confirmation as for an existing account, so that it is not possible to find out who uses the app.
- The user requests a password reset several times in a row. Only the most recently sent link is valid.

## Requirements *(mandatory)*

### Functional Requirements

**Login (UC10)**

- **FR-001**: The system MUST display the login screen with email and password fields to a user who is not logged in when the app is opened.
- **FR-002**: The user MUST be able to show the entered password and hide it again.
- **FR-003**: For invalid credentials, the system MUST display a single common message stating that the email or password is incorrect, and keep the email filled in.
- **FR-004**: After a successful login, the system MUST display the home screen according to the user's role: the coach home screen to a coach and the client home screen to a client. A coach who has turned on own training is logged into coach mode.
- **FR-005**: The login MUST persist across closing and restarting the app until the user logs out or until the login expires after 30 days of inactivity.
- **FR-006**: The login screen MUST offer coach account creation and, for clients, information that they activate their account via the link in the invite from their coach.
- **FR-007**: After 5 failed login attempts with the same email within 15 minutes, the system MUST reject further attempts with that email for 15 minutes, even with the correct password, and clearly inform the user about it.
- **FR-007a**: Records of failed login attempts MUST be deleted one day after their 15-minute window started.
- **FR-008**: The email MUST be compared regardless of letter case and surrounding spaces, both during login and signup.
- **FR-009**: The data a user can access after login MUST correspond to their role: a client only their own data, a coach only the data of their clients (constitution, Principle III).

**Coach Account Creation (UC11)**

- **FR-010**: The signup form MUST contain first name, last name, email, password, the own training option, the confirmation "I have read the Privacy policy" with a link to it, and the explicit consent "I consent to the processing of my health data (workout check-ins)".
- **FR-011**: While the password is being typed, the system MUST continuously display its strength on four levels and advice on how to make the password stronger:
  - *Weak*: a password shorter than 8 characters or a password from the list of the most common passwords. Such a password MUST NOT be possible to save.
  - *Fair*: 8–11 characters.
  - *Good*: 12–14 characters.
  - *Strong*: 15 or more characters.
- **FR-011a**: The password rules MUST comply with OWASP ASVS 5.0, level L1: a minimum length of 8 characters, an allowed length of at least 64 characters, a check against a list of at least 3,000 of the most common passwords, no mandatory character types (uppercase letters, digits, symbols) and the ability to paste the password so that a password manager can be used. The rules apply wherever a password is set: during coach signup, client account activation (UC01) and password reset.
- **FR-011b**: The "Create account" button MUST stay disabled until the first name and last name are filled in, the email has a valid format, the password meets the rules (FR-011a) and both consents are checked (UC11 5b). Required fields (first name, last name, email, password, both consents) MUST be marked with an asterisk. An email with an invalid format MUST be pointed out at the email field as soon as the user leaves the field; the error disappears while the user edits the email again. The backend validates the same rules independently.
- **FR-012**: The system MUST NOT allow an account to be created without both consents and MUST store with the account when and to which version of the Privacy Policy the user confirmed it, together with the consent to the processing of health data.
- **FR-013**: The system MUST verify that the email has a valid format and that no account (coach or client) exists for it. Otherwise, it MUST display an error at the email field and not create the account.
- **FR-014**: When signup fails, the filled-in first name, last name, email, own training option and consents MUST remain in the form.
- **FR-015**: Self-service signup MUST create only a coach account. A client account MUST NOT be created this way.
- **FR-016**: After the account is created, the user MUST be logged in and MUST see a confirmation addressing them by first name, with three first steps (invite the first client, create a training block, plan own training) and a transition to the coach home screen. Until the first-step features are implemented, the options lead to the coach home screen.
- **FR-017**: The signup screen MUST offer a transition to login for a user who already has an account.
- **FR-018**: The system MUST store with the coach account whether the coach turned on the own training mode during signup.

**Common**

- **FR-019**: The system MUST NOT display the password anywhere (except via the option to show it while typing), store it in readable form or write it to logs.

**Password Reset (UC10 3a)**

- **FR-020**: The user MUST be able to request a password reset from the login screen by entering their email.
- **FR-021**: The system MUST send a link for setting a new password to the email of an existing account and display the same confirmation to the user regardless of whether the account exists.
- **FR-021a**: The system MUST record every email it sends: recipient, email type, the account it belongs to, the time it was requested and sent, and whether sending succeeded or failed with the reason. The record MUST NOT contain the link or any other part of the email content. Records are deleted after 90 days.
- **FR-022**: The link MUST be valid for 1 hour and usable only once. Sending a new link MUST invalidate previous links.
- **FR-022a**: When an invalid link (expired or already used) is opened, the system MUST report that the link is not valid and offer to send a new link to the email for which the original link was issued.
- **FR-023**: The link from the email MUST open the mobile app directly on the screen for setting a new password. The new password MUST meet the same rules as during signup (FR-011, FR-011a). After the password is set, the system displays the login screen with the email prefilled.
- **FR-023a**: If the app is not installed on the device, the link MUST clearly direct the user to install it.

**Logout (UC10 5a)**

- **FR-024**: A logged-in user (both coach and client) MUST be able to log out in their profile. This ends the login on the device and the app displays the login screen.

### Key Entities

- **User account**: a person with access to the app. Email (unique), password (only in unreadable form), first name, last name, role (coach or client), coach, creation date. For a client, the coach is the coach they train with; a coach who turned on own training is their own coach.
- **Consent**: when and to which version of the Privacy Policy the user confirmed it, and that they consented to the processing of their health data.
- **Email record**: a record of an email sent by the system. Recipient, type, account, time of request and sending, result. Contains no link or message content.
- **Token**: a secret issued to an account, either a device login or a password reset link. It has a type, a validity period and a state (valid, used, revoked). A device login ends on logout or expiration; a password reset link is single use.

## UI Reference *(mandatory if the feature has UI)*

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| Login | 180:11781 | US2, US3, US1 | "Log in" button, "Forgot password?" link, "I'm a coach" card, information for clients with an invite |
| Login – invalid credentials | derived from 180:11781 (plan, research R12) | US2 | message according to FR-003, email remains filled in |
| Coach signup | 180:11859 | US1 | password strength indicator, "I also train myself" switch, "I have read the Privacy policy" with the link, "I consent to the processing of my health data (workout check-ins)", "Create account" button (disabled until the form is valid), "Log in" link; required fields marked with an asterisk in `status/danger` |
| Signup – email error | derived from 180:11859 (plan, research R12) | US1 | UC11 5a |
| Account created | 180:11948 | US1 | greeting by name, three first steps, "Go to dashboard" button |
| Password reset – email entry | 298:13130 | US3 | "Forgot password?" heading, email field, "Send reset link" button, "Log in" link |
| Password reset – confirmation | 298:13200 | US3 | "Check your email" heading, text according to FR-021, "Back to log in" button |
| Set new password | 298:13245 | US3 | "Set a new password" heading, read-only email field, password field with "Show" option and strength indicator, "Save password" button |
| Invalid password reset link | 298:13309 | US3 | "This link has expired" heading, "Request new link" button |
| Coach home screen | 148:10660 | US1, US2 | only the destination after login; content provided by UC05 and UC06 |
| Client home screen | 128:9299 | US2 | only the destination after login; content provided by UC03 |
| Coach profile | 202:12513 | US4 | "Log out" button |
| Client profile | 421:16140 | US4 | "Log out" button |

**Figma components used**: Button (Primary variant), Tab bar (Role × Active variants), `icon/*` icons. Text fields, the password strength indicator, the switch and the checkbox are not components in Figma; their appearance is taken from the screens above.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A new coach creates an account within 2 minutes of opening the signup form.
- **SC-002**: A user with an account logs in within 30 seconds of opening the app.
- **SC-003**: In user testing, at least 4 out of 5 participants complete both coach signup and login without assistance.
- **SC-004**: No login attempt with wrong credentials succeeds and no error message reveals whether an account with the given email exists. The exception is the message about an email already in use during signup, which is required by UC11 5a.
- **SC-005**: After login, a client sees no data of another client and no coach features. This is verified by tests for all data access paths created in this feature.
- **SC-006**: The email with the password reset link arrives within 2 minutes of the request.
- **SC-007**: Neither a password shorter than 8 characters nor a password from the list of the most common passwords can be set during signup or password reset; this is verified by tests against the rules in FR-011a.

## Assumptions

- Client accounts are created only in UC01, where the client creates a password during account activation. To verify client login in this feature, a prepared client test account is used.
- In this feature, the coach and client home screens are only the destination after login (with navigation according to the role). Their content will be provided by other features.
- The login expires after 30 days of inactivity, after which the user logs in again, which is common practice for mobile apps.
- The password rules and strength levels are based on OWASP ASVS 5.0 (level L1), against which the security of login will be assessed. Password strength is therefore determined by length, not by mandatory character types. The list of the most common passwords is part of the app and does not require an external service.
- The password reset link is valid for 1 hour, which is common practice.
- The Privacy Policy describes the data the app processes, its purposes and legal bases, recipients, retention and the user's rights (GDPR Art. 13); the controller and the contact email are configuration values. The app has no Terms of Use yet.
- Sending emails will be handled by an email delivery service, which will be determined in the plan.
