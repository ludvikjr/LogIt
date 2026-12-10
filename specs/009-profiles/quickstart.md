# Quickstart: Profile of the Client and the Coach

**Feature ID**: `009-profiles` | **Plan**: [plan.md](plan.md)

Run the environment as described in the README (section "Development Environment"), the backend
with the `dev` profile. API details are in [contracts/profile-api.yaml](contracts/profile-api.yaml).

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Data

A coach with own training, three active clients (two with a current block), one invited client and
sent feedback on some logs. One client without a current block.

## Manual validation scenarios

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US1 | As a client with a current block, Profile tab | Card with the initial, the first name and "Client since {Month Year}"; "Coach" with the coach; "Current plan" with the block name (421:16140) |
| 2 | US1 | Tap "Current plan" | The block detail (`005`) |
| 3 | US1 | As a client without a current block, Profile tab | "Current plan" shows "No plan" and does not open anything |
| 4 | US2 | As the coach, Profile tab | Full name, "Coach since {Month Year}", "Clients" 3, "Blocks running" 2, "Reviewed" equal to the sent feedback; "Mode" with the own plan; "Coaching" with "Invite client" (202:12513) |
| 5 | US2 | Tap "Invite client" | The invite sheet (`002`) |
| 6 | US2 | Tap "Switch to My training" | Client mode (UC09); its profile shows "Log out" only |
| 7 | Edge | Stop the backend, open the Profile tab | The card with the name, "Can't load your profile. Check your connection and try again.", "Try again", "Log out" (391:17412, 391:17498); "Log out" works |
| 8 | US1, US2 | Tap "Log out" | The login screen (UC10 5a) |
| 9 | Auth | Call `/coach/profile` as a client; both endpoints without a session | `403`; `401` |
