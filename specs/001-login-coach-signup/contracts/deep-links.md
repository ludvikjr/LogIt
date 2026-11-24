# Contract: Password reset link and deep links

**Feature ID**: `001-login-coach-signup` | Covers FR-022, FR-023, FR-023a (research R8)

## Link in the email

```text
{PUBLIC_BASE_URL}/r/reset-password#token={token}
```

- `{token}`: 43-character base64url encoding of 32 random bytes. It is in the URL fragment, so it
  is never sent to the server in an HTTP request.
- `PUBLIC_BASE_URL` is an environment variable of the backend (HTTPS in every environment that
  a phone can reach).

## App entry points

| Platform | Mechanism | Pattern | Result |
|----------|-----------|---------|--------|
| Android | App Link (`autoVerify`) | `https://{host}/r/reset-password` | Opens the app on *Set new password* |
| iOS | Universal Link | `https://{host}/r/reset-password` | Opens the app on *Set new password* |
| Both | Custom scheme (fallback page button) | `logit://reset-password#token={token}` | Opens the app on *Set new password* |

The app reads the token from the fragment, then calls `POST /auth/password-reset/verify`
(see [auth-api.yaml](auth-api.yaml)). `200` → *Set new password* (`298:13245`);
`410` → *Reset link expired* (`298:13309`).

## Backend web routes (not under `/api/v1`)

| Route | Response |
|-------|----------|
| `GET /r/reset-password` | HTML landing page rendered by the backend: "Open in LogIt" button (custom scheme with the fragment copied by inline script) and install instructions with the TestFlight link on iOS (`IOS_DOWNLOAD_URL`) and the APK link on Android (`ANDROID_DOWNLOAD_URL`) (FR-023a, research R17). No token handling on the server. |
| `GET /.well-known/assetlinks.json` | Android Digital Asset Links for the app's package name and signing certificate fingerprint (from environment variables). |
| `GET /.well-known/apple-app-site-association` | iOS association for the app ID (`TEAMID.bundleId`, from environment variables) and the path `/r/*`. |
| `GET /legal/terms`, `GET /legal/privacy` | Static HTML pages with the current Terms of Use and Privacy Policy (research R13). |

## Email content

- Subject: "Reset your LogIt password"
- Body: the link above, its 1-hour validity, and a note that the email can be ignored if the
  user did not request a reset. No other personal data.
