# Research: Profile of the Client and the Coach

Decisions for `009-profiles`. Earlier decisions that still apply: the session and logout of `001`,
the coach's own training as a user who is their own coach (`001`, `003` research R3), the coach
scoping of active clients (`004` R9), the client's `/me` endpoints (`005` R1), the plan status with
the current block (`004`, `PlanStatusService`) and the review state of a log (`007` R1).

## R1. Profile data is read from existing tables (FR-001 – FR-005, FR-007)

- **Decision**: No new table and no changelog. The client's profile reads `user_account`
  (`first_name`, `activated_at`, `coach_id`), the coach's first name through `coach_id` and the
  current block from `PlanStatusService`. The coach's profile reads `user_account` (`first_name`,
  `last_name`, `created_at`), the active clients (`findByCoachIdAndStatus(coach, ACTIVE)` without
  the coach), their plan statuses (a current block counts as running) and the number of
  `workout_feedback` rows of the coach on logs of those clients.
- **Rationale**: the profile only presents data owned by other features (FR-007); counting on
  request keeps it consistent with the client list and the review screens.
- **Alternatives considered**: stored counters updated on events (duplicated data); computing the
  totals in the app from the client list (an extra request per client for the plan status and no
  count of reviewed workouts in the app).

## R2. Two read-only endpoints (FR-011)

- **Decision**: `GET /me/profile` for every logged-in user (the client's profile) and
  `GET /coach/profile` with the coach role (the coach's profile). Both return the caller's data
  only. "Client since" uses `activated_at` (a client activated before `002` stored it falls back to
  `created_at`), "Coach since" `created_at`; both are sent as dates and formatted in the app
  ("July 2026").
- **Rationale**: the same `/me` and `/coach` split as `005`–`008`; nothing of another user can be
  requested, so no identifier is accepted.
- **Alternatives considered**: extending the login response with profile data (stale until the next
  login, and the counts change during the session).

## R3. "Reviewed" counts sent feedback (FR-004, FR-005)

- **Decision**: "Reviewed" is the number of `workout_feedback` rows of the coach whose log belongs to
  a currently active client other than the coach. A log with exercise comments but no overall
  feedback is not reviewed (`007`: a review is finished by sending the feedback).
- **Rationale**: matches "Reviewed" in the inbox of `007`; one row per log, so a workout counts once.
- **Alternatives considered**: counting all feedback ever sent including former clients (does not
  match the other tiles, which cover active clients only).

## R4. App structure and the shell (FR-006, FR-008 – FR-010, FR-012)

- **Decision**: a `profile/` package with `ProfileApi`, `ClientProfileViewModel` and
  `CoachProfileViewModel` (both `LoadingViewModel`), `ClientProfileScreen` and `CoachProfileScreen`.
  `RoleShell` keeps `ProfileViewModel.logout` and the mode switch of `003`, and passes the profile
  content as a slot like the other tabs (`App.kt`). The header, the card with the name from the
  session and "Log out" render before and regardless of the load; the sections need the response.
  On a load error the card is followed by the error text, "Try again" and "Log out" (391:17412,
  391:17498). The profile of a coach in client mode stays as in `003` (log out only).
  "Invite client" navigates to `Route.InviteClient` (`002`); "Current plan" to the block detail
  (`Route.ClientBlock`, `005`).
- **Rationale**: logging out never depends on the network (UC10 5a); the shell already composes
  tab content from slots.
- **Alternatives considered**: one profile screen with role branches (two different layouts in one
  composable).

## R5. Tests (constitution VII)

- **Decision**: backend integration tests of both endpoints (counts with an own training, an
  invited client, a client without a block and a log without feedback; `activated_at` fallback)
  and authorization tests (no session `401`, a client on `/coach/profile` `403`); app tests of the
  view models (load, error and retry) and the "Month Year" text.
- **Rationale**: the totals are the only logic of the feature.
