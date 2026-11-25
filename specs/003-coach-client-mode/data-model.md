# Data Model: Switching Between Coach Mode and Client Mode

**Feature ID**: `003-coach-client-mode` | **Date**: 2026-11-25 | **Plan**: [plan.md](plan.md)

The feature needs no schema change and therefore no Liquibase changelog. Tables from 001 and 002
stay as described in `specs/001-login-coach-signup/data-model.md` and
`specs/002-client-invitation/data-model.md`.

## Backend

### user_account (used, unchanged schema)

| Column | Use in this feature |
|--------|---------------------|
| coach_id | Own training is on exactly when `coach_id = id` for a `COACH` account (001 R15, FR-003). `PUT /coach/own-training` changes it from `NULL` to `id` for the caller (research R2). |

State transition of a coach account:

```text
coach_id = NULL  ──PUT /coach/own-training──▶  coach_id = id
coach_id = id    ──PUT /coach/own-training──▶  coach_id = id   (no change)
```

- There is no transition back (turning own training off is out of scope).
- Only the caller's own row is updated; no other account, invite, token or client detail changes
  (FR-012, FR-013).
- `GET /coach/clients` keeps excluding the caller's own account from "Active" (002).

## Device

### StoredSession (changed)

Stored in the secure session store (iOS Keychain, Android Keystore-encrypted preferences;
001 R10).

| Field | Type | Change / rules |
|-------|------|----------------|
| token | string | unchanged |
| user | `CurrentUser` | unchanged; replaced by the response of `PUT /coach/own-training` (research R4) |
| mode | `AppMode` (`COACH`, `CLIENT`) | **new**, default `COACH` |

Rules (research R1):

- `signIn` (login, signup, invite activation) always stores `mode = COACH` (FR-014).
- `setMode` stores the new mode; the app reopens in it while the session lasts (FR-015).
- `validate` keeps the stored mode.
- Logout and an ended session remove the whole stored session, including the mode.
- The effective mode is `CLIENT` only when the stored mode is `CLIENT` and the user is a coach
  with `ownTrainingEnabled`; otherwise it is `COACH` (for a client account this means the client
  shell by role, as in 001).
- A session stored before this feature has no `mode` field and loads with the default `COACH`.
