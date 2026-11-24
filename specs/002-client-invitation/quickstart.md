# Quickstart: Client Invitation and Account Activation

**Feature ID**: `002-client-invitation` | **Plan**: [plan.md](plan.md)

Run the environment as described in the README (section "Development Environment"): Docker
Compose, backend with the `dev` profile, the app on an emulator with `adb reverse` or on the iOS
simulator. API details are in [contracts/invites-api.yaml](contracts/invites-api.yaml), the link
and email in [contracts/invite-link.md](contracts/invite-link.md).

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Manual validation scenarios

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US1 | Log in as a coach → Clients → "+" → fill in first name, last name and a new email → "Send invite" | "Invite sent" with the name, email and the date 7 days ahead; the invite is under "Invites" as "Pending" |
| 2 | US1 | Invite the same email again; invite the email of the dev client | Error at the email field; nothing is sent |
| 3 | US1 | Sign up a new coach → "Invite your first client" on the confirmation | The invite form opens |
| 4 | US1 | Open Mailpit | One email "<coach> invited you to train together" with "Accept invite" and the expiry date |
| 5 | US2 | Open the link in the emulator's or simulator's browser → "Open in LogIt" | Accept invite with the coach's name and the consent sentence with links |
| 6 | US2 | "Accept invite" → enter a weak, then a strong password → "Continue" | Strength indicator as in signup; continue only with a valid password |
| 7 | US2 | Fill in the details with a too-young date of birth, then valid values → "Activate account" | Error at the date of birth, values kept; then "You're all set, <name>" and the client home screen |
| 8 | US2 | Log out, log in with the invited email and the new password | Client home screen |
| 9 | US2 | As the coach, open Clients | The client is under "Active"; the invite is gone |
| 10 | US2 | Open the same invite link again | Message that the account is already active, "Log in" |
| 11 | US3 | Send an invite, move its expiry into the past (see below), open the link | "This invite has expired" → "Request new invite" → "Request sent" |
| 12 | US3 | As the coach, open Home and Clients | The request is shown with "Resend" in both places |
| 13 | US3 | "Resend" → check the prefilled data → "Send new invite" | "Invite sent" with the note that the request was removed; new email in Mailpit; the old link shows that a newer invite was sent |
| 14 | — | Open an invite link while logged in | Prompt to log out first |

To expire an invite during manual testing:

```bash
docker compose exec postgres psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
  -c "update auth_token set expires_at = now() - interval '1 minute' where type = 'INVITE' and used_at is null and revoked_at is null;"
```

## Security spot checks

- A second coach's `GET /api/v1/coach/clients` does not list the first coach's invites or clients;
  `POST /api/v1/coach/invites/{id}/resend` with another coach's client id answers `404`.
- A client's session token on `/api/v1/coach/**` answers `403`.
- An invited (not yet activated) email cannot log in and gets the same answer as an unknown email.
- Backend logs contain no password, token, date of birth, height or weight.
