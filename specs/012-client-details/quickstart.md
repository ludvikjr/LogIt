# Quickstart: Client details overview

**Feature**: `012-client-details`

## Prerequisites

- Backend running with the `dev` profile, the Android emulator with `adb reverse tcp:8080 tcp:8080`
  (see README).
- A coach with an activated client whose details are known (dev data: the demo clients), and the
  coach's own training turned on.

## Automated checks

```bash
cd backend && ./gradlew test
cd mobile && ./gradlew :shared:allTests
```

## Scenarios

1. **Client profile (US1)**: log in as the client, open Profile. "Your details" shows the email, the
   date of birth with the age, height, weight and phone (or "Not added") and the note with the
   activation date (Figma 421:16140).
2. **Client detail (US2)**: log in as the coach, open the client. The "Details" row shows "{age}
   years · {h} cm · {w} kg"; tapping it opens "Client details" with the name, email and rows (Figma
   421:16312, 421:16524).
3. **Own training (US2)**: open the coach's own training ("(you)" in Clients). No "Details" row.
4. **Block form (US3)**: start "New block" for the client (copy or scratch). The "Client" row shows
   the summary under the name; tapping it opens the sheet; closing it keeps the form as it was
   (Figma 421:16679).
5. **Access (FR-008)**: `GET /api/v1/coach/clients/{id}` with another coach's session returns 404;
   the response for the own client contains `details`.
6. **Loading**: with a slow or missing connection the sheet "Client details" shows the loading
   indicator and then the load error with "Try again".
