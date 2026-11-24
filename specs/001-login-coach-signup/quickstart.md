# Quickstart: Login and Coach Account Signup

**Feature ID**: `001-login-coach-signup` | **Plan**: [plan.md](plan.md)

How to run the feature locally and verify it end to end. API details are in
[contracts/auth-api.yaml](contracts/auth-api.yaml), deep links in
[contracts/deep-links.md](contracts/deep-links.md), data in [data-model.md](data-model.md).

## Prerequisites

- JDK 21, Docker (for PostgreSQL, Mailpit and Testcontainers)
- Android Studio with an emulator (API 26+); for iOS, Xcode with a simulator (macOS only)
- `cp .env.example .env` and fill in local values (database password, `DEV_CLIENT_EMAIL`,
  `DEV_CLIENT_PASSWORD`). `.env` is git-ignored.

## Run

```bash
docker compose up -d                              # PostgreSQL + Mailpit (UI: http://localhost:8025)
cd backend && ./gradlew bootRun --args='--spring.profiles.active=dev'
adb reverse tcp:8080 tcp:8080                     # emulator / USB phone reaches the backend as localhost
cd mobile && ./gradlew :androidApp:installDebug   # Android; iOS: open mobile/iosApp in Xcode and run
```

To open reset links on a physical phone, expose the backend through the tunnel and set
`PUBLIC_BASE_URL` in `.env` to the tunnel's hostname:

```bash
docker compose --profile tunnel up -d             # needs CLOUDFLARE_TUNNEL_TOKEN in .env
```

The `dev` profile creates the prepared client test account from `DEV_CLIENT_EMAIL` /
`DEV_CLIENT_PASSWORD`.

## Automated checks

```bash
cd backend && ./gradlew test                      # unit + authorization tests (Testcontainers)
cd mobile && ./gradlew :shared:allTests          # shared tests on Android host and iOS simulator
```

Both must pass before a story is considered done (constitution VII).

## Manual validation scenarios

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US1 | Fresh install → "I'm a coach" → fill the form with a new email, a 15+ character password, consent → "Create account" | "Account created" screen with the first name; "Go to dashboard" opens the coach home |
| 2 | US1 | Type a password: `abc`, `password1`, `a 12 char pwd`, a 15+ character phrase | Indicator: Weak, Weak (too common), Good, Strong; "Create account" is blocked while Weak |
| 3 | US1 | Sign up again with the same email in different case and with spaces | Error at the email field; names, email, toggle and consent stay filled; password is cleared |
| 4 | US1 | Uncheck consent and try to create the account | Account not created; consent is marked as required |
| 5 | US2 | Log in as the coach from scenario 1, close and reopen the app | Coach home; still logged in after restart |
| 6 | US2 | Log in with the dev client account | Client home |
| 7 | US2 | Enter a wrong password 5 times | Common "email or password is incorrect" message 5 times, then the lockout message; correct password is rejected for 15 minutes |
| 8 | US2 | Turn on airplane mode and log in | Network error with "Try again"; email and password stay filled |
| 9 | US3 | "Forgot password?" → submit the coach email; repeat with an unknown email | Same confirmation in both cases; one email arrives in Mailpit (within 2 minutes) |
| 10 | US3 | Open the link from Mailpit on the device | App opens on "Set a new password" with the email read-only |
| 11 | US3 | Save a new valid password | Login screen with the email prefilled; the new password works, the old one does not; other sessions of the account are logged out |
| 12 | US3 | Open the same link again; request two links and open the first one | "This link has expired" in both cases; "Request new link" shows the confirmation and sends a new email |
| 13 | US3 | Open the link on a device without the app | Landing page with "Open in LogIt" and install instructions |
| 14 | US4 | Profile → "Log out", then restart the app | Login screen in both cases |

## Security spot checks

- Backend logs after scenarios 1–12 contain no passwords, session tokens or reset tokens.
- `GET /api/v1/me` without a token, with a random token and with a logged-out token returns `401`.
- The database contains only Argon2id password hashes and SHA-256 hashes in `auth_token`.
- After scenario 9, `email_log` has one `SENT` row for the coach email and none for the unknown
  email; no row contains a link or token.
- `databasechangelog` lists the changesets of `001-login-coach-signup.sql`.
