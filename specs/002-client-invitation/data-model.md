# Data Model: Client Invitation and Account Activation

**Feature ID**: `002-client-invitation` | **Date**: 2026-11-24 | **Plan**: [plan.md](plan.md)

Changes are made by the Liquibase changelog
`backend/src/main/resources/db/changelog/sql/002-client-invitation.sql`. Tables from 001 that are
not listed here stay unchanged (see `specs/001-login-coach-signup/data-model.md`).

## Changed entities

### user_account (changed)

| Column | Type | Change / rules |
|--------|------|----------------|
| status | varchar(16) | **new**, NOT NULL, default `ACTIVE`, CHECK in (`INVITED`, `ACTIVE`) |
| password_hash | varchar(255) | **now nullable**; CHECK: NOT NULL when `status = 'ACTIVE'` |
| password_changed_at | timestamptz | **now nullable**; CHECK: NOT NULL when `status = 'ACTIVE'` |
| invite_requested_at | timestamptz | **new**, NULL; when the client of an expired invite asked for a new one (FR-018) |
| activated_at | timestamptz | **new**, NULL; set when an invited client activates the account (coaches are `ACTIVE` from signup and keep NULL) |

- An invited client: `status = INVITED`, role `CLIENT`, `coach_id` = inviting coach, names and
  normalized email from the invite, no password.
- Existing accounts get `status = ACTIVE` through the column default.
- Login, sessions and password reset accept only `ACTIVE` accounts (research R2).

### auth_token (changed)

| Column | Change |
|--------|--------|
| type | CHECK extended to (`SESSION`, `PASSWORD_RESET`, `INVITE`) |

- `INVITE`: `user_id` = invited account, `expires_at = created_at + 7 days` (FR-004), single use
  (`used_at` at activation), `revoked_at` when a newer invite is sent (FR-022).

### email_log (changed)

| Column | Change |
|--------|--------|
| type | CHECK extended to (`PASSWORD_RESET`, `CLIENT_INVITE`) |

## New entities

### client_details

Personal data of a client (spec: "Client details"); 1:1 with the client's account. Contains
health-related values: never logged, readable only by the client and their coach.

| Column | Type | Rules |
|--------|------|-------|
| user_id | uuid | PK, FK → user_account.id, ON DELETE CASCADE |
| date_of_birth | date | NOT NULL; in the past, client at least 15 years old (FR-011) |
| height_cm | smallint | NOT NULL, CHECK 100–250 |
| weight_kg | numeric(4,1) | NOT NULL, CHECK 30.0–300.0 |
| phone | varchar(16) | NULL; E.164 format (`+` and 8–15 digits) |
| created_at | timestamptz | NOT NULL |

### terms_consent (reused)

A row is inserted at activation with the version the client confirmed and `health_data_consent`
(FR-013, FR-013a).

## Derived invite state

The coach's client list shows an invited account with the state derived from its newest `INVITE`
token:

| State | Condition |
|-------|-----------|
| Pending | token valid (`used_at`, `revoked_at` NULL, `now < expires_at`) |
| Expired | token not used, not revoked, `now >= expires_at` |
| New invite requested | Expired and `invite_requested_at` NOT NULL |

What the client sees when opening a link (FR-017):

| Link state | Condition |
|------------|-----------|
| VALID | token valid and account `INVITED` |
| EXPIRED | token neither used nor revoked, `now >= expires_at`, account `INVITED` |
| USED | token used (account `ACTIVE`) |
| REPLACED | token revoked because a newer invite was sent |
| UNKNOWN | no such token |

## State transitions

```text
(no account) ──(coach sends invite)──────────────▶ INVITED + INVITE token (7 days)
INVITED ──(7 days pass)─────────────────────────▶ INVITED, token expired
INVITED, token expired ──(client requests)───────▶ invite_requested_at set (once)
INVITED ──(coach resends)───────────────────────▶ old token revoked, new token, invite_requested_at cleared
INVITED, token expired ──(any coach invites the email)──▶ coach_id = new coach, names updated, old token
                                                         revoked, new token, invite_requested_at cleared
INVITED ──(client activates with valid token)───▶ ACTIVE, token used, client_details + terms_consent created
INVITED, newest token expired > 30 days ago ──(daily cleanup)──▶ account deleted with its tokens and email log rows (FR-025)
```

## Validation rules

| Rule | Source | Where enforced |
|------|--------|----------------|
| Invite names 1–100 characters, email format and normalization | FR-002 | backend (authoritative), app |
| Email not used by an `ACTIVE` account or an `INVITED` account with a pending invite; an expired invite is replaced | FR-003 | backend |
| Resend only for an expired invite of the caller's own client | FR-021, FR-023 | backend |
| Password rules of 001 (FR-011, FR-011a) | FR-009 | backend, app |
| Details ranges (age ≥ 15, height 100–250 cm, weight 30–300 kg, phone E.164) | FR-011 | backend, app, database checks |
| Consent version equals the current version | FR-013 | backend |
| Consent to the processing of health data given | FR-013a | backend, mobile |
