# Contract: Video links in exported files

**Feature ID**: `011-results-export` | Covers FR-015 (research R8). Extends `001`
[contracts/deep-links.md](../../001-login-coach-signup/contracts/deep-links.md).

## Link in the file

```text
{PUBLIC_BASE_URL}/r/video#id={videoId}
```

- `{videoId}`: the UUID of an `exercise_video` (`010`) that is not deleted. It is in the URL
  fragment, so it never reaches a server in an HTTP request.
- The link carries no token; it grants no access by itself.

## App entry points

| Platform | Mechanism | Pattern | Result |
|----------|-----------|---------|--------|
| Android | App Link (`autoVerify`) | `https://{host}/r/video` | Opens the app with the pending video link |
| iOS | Universal Link (association `/r/*`, unchanged) | `https://{host}/r/video` | Opens the app with the pending video link |
| Both | Custom scheme (landing page button) | `logit://video#id={videoId}` | Opens the app with the pending video link |

After login (the link waits while nobody is logged in) the app calls
`GET /videos/{videoId}/link` ([export-api.yaml](export-api.yaml)):

| Response | App |
|----------|-----|
| `200`, `viewer = COACH` | switches to coach mode and opens `Route.VideoReview(logId, videoId)` (`010`, 190:12239 / 395:16161) |
| `200`, `viewer = CLIENT`, `reviewed = true` | switches to client mode and opens `Route.CoachFeedback(logId)` (`007`/`010`) |
| `200`, `viewer = CLIENT`, `reviewed = false` | switches to client mode and opens `Route.LogSummary(logId)` (`006`) |
| `404` | the current screen stays; a message "This video isn't available." |
| network error | the current screen stays; "Can't open the video. Check your connection and try again." |

## Backend web route

| Route | Response |
|-------|----------|
| `GET /r/video` | The landing page of `001` with the kind `video`: "Open the video" / "Open the link in the LogIt app to watch the video." and the "Open in LogIt" button (`logit://video` with the fragment copied by the inline script) and the install links. No video data on the page. |
