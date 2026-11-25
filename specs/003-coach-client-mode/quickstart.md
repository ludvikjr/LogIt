# Quickstart: Switching Between Coach Mode and Client Mode

**Feature ID**: `003-coach-client-mode` | **Plan**: [plan.md](plan.md)

Run the environment as described in the README (section "Development Environment"): Docker
Compose, backend with the `dev` profile, the app on an emulator with `adb reverse` or on the iOS
simulator. The endpoint is described in
[contracts/own-training-api.yaml](contracts/own-training-api.yaml), the stored mode in
[data-model.md](data-model.md).

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Manual validation scenarios

| # | Story | Steps | Expected result |
|---|-------|-------|-----------------|
| 1 | US1 | Sign up a coach with own training on → "Go to dashboard" → Profile | "Mode" section with "Switch to My training" and "Your own plan" above "Log out" |
| 2 | US1 | Tap "Switch to My training" | Client home with the training mode bar ("Training mode", "You're your own coach", "Coaching"), the date, "Welcome back, {first name}!", the card "Your own plan" / "No block scheduled" and the client tab bar; compare with Figma 330:13132 |
| 3 | US1 | In client mode open Profile | Training mode bar, "Profile" header and "Log out"; no "Mode" section |
| 4 | US1 | Tap "Coaching" in the bar | Coach home with the coach tab bar |
| 5 | US1 | Switch to client mode, close the app completely and open it again | The app opens in client mode (FR-015) |
| 6 | US1 | In client mode log out, log in again as the same coach | The app opens in coach mode (FR-014) |
| 7 | US1 | Turn on airplane mode and switch both ways | Switching works without a connection |
| 8 | US1 | Log in as a coach without own training and as the dev client → Profile | No "Mode" section, no training mode bar |
| 9 | US2 | As a coach with own training open Clients | First section "Your own training" with "{name} (you)", "No block scheduled", the "Self" chip and a chevron; the client count does not include the coach; compare with Figma 330:13247 |
| 10 | US2 | Tap the "(you)" item | Client mode opens on the home screen |
| 11 | US3 | Sign up a coach with own training off → "Plan your own training" | Client mode opens; after "Coaching" the profile has the "Mode" section and the client list the "(you)" item |
| 12 | US3 | Sign up a coach with own training off, turn on airplane mode → "Plan your own training" | The screen stays, the message "Can't turn on your own training. Check your connection and try again." appears below the card (Figma 330:13395); turn the connection on and tap again → client mode |
| 13 | US1–US3 | Note the client list and invites, switch modes several times, compare | Clients, invites and their states are unchanged (SC-004) |

## API check

```bash
# coach session token from login; repeated calls return 200 with ownTrainingEnabled = true
curl -s -X PUT -H "Authorization: Bearer $COACH_TOKEN" http://localhost:8080/api/v1/coach/own-training
# client session token → 403
curl -s -o /dev/null -w '%{http_code}\n' -X PUT -H "Authorization: Bearer $CLIENT_TOKEN" http://localhost:8080/api/v1/coach/own-training
```
