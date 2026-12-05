# Research: Client Invitation and Account Activation

**Feature ID**: `002-client-invitation` | **Date**: 2026-11-24 | **Plan**: [plan.md](plan.md)

Builds on the decisions of `specs/001-login-coach-signup/research.md` (sessions R2, Argon2id R3,
password policy R4, email R7, links R8, persistence R18). Only new or changed decisions are
recorded here.

## R1. Where an invite lives

- **Decision**: Sending an invite creates the client's account right away in the state
  `INVITED` (role `CLIENT`, `coach_id` = inviting coach, no password). The invite link is a token
  of the new type `INVITE` in the existing `auth_token` table, valid 7 days. Activation sets the
  password and details and changes the state to `ACTIVE`. A resent invite revokes the previous
  `INVITE` token of the account and issues a new one.
- **Expired invites** (FR-003): inviting an email whose account is `INVITED` with an expired
  invite reuses that account: `coach_id` is set to the inviting coach, names are updated, the
  previous `INVITE` token is revoked, `invite_requested_at` is cleared and a new token is issued.
  For the same coach this is the same as resending. A pending invite still blocks the email.
- **Rationale**: keeps one table for all tokens (decision of 001); the unique email of
  `user_account` enforces FR-003 for existing accounts and pending invites at once; the coach's
  client list is a single query on accounts with `coach_id` = coach (`INVITED` → "Invites",
  `ACTIVE` → "Active").
- **Alternatives considered**: a separate `invite` table with its own token and the account
  created only at activation (duplicates the token lifecycle and needs a second uniqueness check
  across two tables).

## R2. Account state and login

- **Decision**: `user_account.status` (`INVITED`, `ACTIVE`). Login, sessions and password reset
  treat an `INVITED` account exactly like a non-existent one (same responses as 001, SC-004);
  `password_hash` and `password_changed_at` are nullable only while the account is `INVITED`
  (database check constraint).
- **Rationale**: an invited client cannot log in before activation, and nothing reveals that an
  invite exists for an email.
- **Alternatives considered**: an empty placeholder password hash (hides the state in data and is
  easy to get wrong).

## R3. Activation as one request

- **Decision**: The app collects the password (step 4) and the details (step 5) on separate
  screens but sends them to the backend in one activation request together with the token and
  the consent version. The backend validates everything and activates the account in one
  transaction; on success it returns a session like signup.
- **Rationale**: FR-016 – nothing is stored until activation succeeds; no half-activated accounts.
  The app validates the password locally before the details step, so the final request fails on
  the password only if the rules changed meanwhile; the app then returns to the password step.
- **Alternatives considered**: saving each step on the server (needs cleanup of unfinished
  activations and contradicts the failure postcondition of UC01).

## R4. Invite link and its states

- **Decision**: Link `{PUBLIC_BASE_URL}/r/invite#token=…` and the custom scheme
  `logit://invite#token=…`, delivered like the reset link (001 R8). The landing page and the App
  Link / Universal Link rules are generalized from `/r/reset-password` to `/r/{kind}`. Verifying a
  token returns one of: `VALID` (with the invite data), `EXPIRED`, `USED`, `REPLACED`, `UNKNOWN`.
  For `EXPIRED` only the coach's first name is returned (FR-019).
- **Rationale**: one delivery mechanism for all emailed links; the app can show the right screen
  for every state (FR-017).

## R5. Request for a new invite

- **Decision**: `user_account.invite_requested_at` is set when the client requests a new invite
  from an expired link; repeated requests keep the first time (FR-018). Resending clears it.
  The coach's home screen and client list read it from the client list endpoint.
- **Rationale**: at most one open invite per invited account, so the request belongs to the
  account; no extra table.
- **Alternatives considered**: a column on `auth_token` (mixes invite-only data into the generic
  token table).

## R6. Client details

- **Decision**: New table `client_details` (1:1 with the client's account): date of birth,
  height in cm, weight in kg with one decimal, optional phone in E.164 format. Validated on the
  backend (FR-011). Height and weight are treated as health data: never logged, `toString()`
  masked, accessible only to the client and their coach (constitution III). This feature exposes
  them through no read endpoint.
- **Rationale**: keeps the shared `user_account` free of client-only data.

## R7. Consent of the client (Clarifications, FR-013)

- **Decision**: The accept screen shows "By accepting the invite, you confirm that you have read the Privacy policy"
  with the link from `GET /legal` (the Terms of Use were removed on 2026-12-04); the activation request carries the consent version
  and the backend stores it in `terms_consent`, rejecting an outdated version like signup does.
- **Change (2026-12-05)**: the explicit consent to the processing of health data is a checkbox on
  "Your details" (FR-013a); the activation request carries `healthDataConsent` and the backend
  rejects it without the consent (`HEALTH_DATA_CONSENT_REQUIRED`), as signup does (001 R13).

## R8. Invite email

- **Decision**: The invite email follows the Figma frame 144:9756: an HTML version with the
  heading "<coach> invited you to train together", the greeting, the "Accept invite" button and
  the expiry date, plus a plain-text alternative. `MailDispatcher` is extended to send
  multipart messages; the email log type list gains `CLIENT_INVITE`.
- **Rationale**: the email is part of the designed flow (constitution V); the text alternative
  keeps it readable in every mail client.

## R9. Date of birth input

- **Decision**: A date picker behind an `expect`/`actual` composable, opened from the "Date of
  birth" row: on iOS the native `UIDatePicker` in wheels style in a half-height sheet, on Android
  a design-system wheel picker (day, month, year) in a bottom panel with the same layout
  ("Cancel", title, "Done") built from the Figma tokens. Height and weight are numeric fields in
  the rows of the details card.
- **Rationale**: Figma has no frame for the picker itself, so it follows the app's tokens and the
  iOS pattern the design is based on. The iOS picker matches the platform and the design; the
  Android `DatePickerDialog` brings the Material look (its own accent color, header and calendar)
  that does not match the app. Compose Multiplatform foundation has no date picker.
- **Alternatives considered**: Android `DatePickerDialog` (used first; replaced because it does
  not match the design); Material 3 `DatePicker` (second design language, heavy dependency);
  free text date entry (error-prone).

## R10. Logged-in user opening an invite link

- **Decision**: If a session exists when an invite link is opened, the app shows a confirmation
  "Log out to accept this invite?"; confirming logs out (001 logout) and continues with the
  invite, cancelling keeps the current session and ignores the link.

## R11. Authorization of coach endpoints

- **Decision**: Coach endpoints (`/api/v1/coach/**`) require the role `COACH`; every query is
  scoped by the caller's id (`coach_id`). Another coach's client id answers `404`, a client caller
  `403`. Authorization tests cover every endpoint (constitution III, VII).

## R12. CI artifacts only from `main`

- **Decision**: The backend image is published and the Android debug APK uploaded only for pushes
  to `main`; pull requests still run the tests and builds. Image tags: `latest` and
  `sha-<commit>`.
- **Rationale**: the author's decision (2026-11-24); keeps the registry free of per-PR images.
