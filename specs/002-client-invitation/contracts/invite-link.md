# Contract: Invite link and email

**Feature ID**: `002-client-invitation` | Covers FR-004, FR-005, FR-008 (research R4, R8)

## Link

```text
{PUBLIC_BASE_URL}/r/invite#token={token}        App Link / Universal Link, landing page
logit://invite#token={token}                     custom scheme (landing page button)
```

Token format and handling are the same as for the password reset link
(`specs/001-login-coach-signup/contracts/deep-links.md`): 43-character base64url, only in the URL
fragment and in request bodies. The backend route `GET /r/{kind}` serves the landing page for
`reset-password` and `invite`; the App Link intent filter and the Apple association cover
`/r/invite` as well.

The app calls `POST /invites/verify` and shows: `VALID` → Accept invite (144:9803);
`EXPIRED` → Invite expired (144:10011); `USED` → message that the account is active with
"Log in"; `REPLACED` → message that a newer invite was sent; `UNKNOWN` → same as `REPLACED`.

## Email (Figma 144:9756)

- From: `MAIL_FROM`, display name "<coach first name> via LogIt"
- Subject: "<coach first name> invited you to train together"
- HTML body: dark hero with the LogIt icon and the heading "<coach first name> invited you to
  train together", greeting "Hi <client first name>,", text "<coach> wants to coach you in LogIt.
  Accept the invite to activate your account, see your training plan, log workouts and share
  feedback with <coach>.", button "Accept invite" (the link), footer "This link expires on
  <date>. If you weren't expecting this email, you can ignore it." and "<coach> entered your name
  and email to invite you. How LogIt processes your data: Privacy policy" (link to
  `/legal/privacy`, FR-005).
- Plain-text alternative with the same text and the link.
- Recorded in `email_log` with type `CLIENT_INVITE` (no link, no body).
