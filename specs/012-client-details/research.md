# Research: Client details overview

**Feature**: `012-client-details` | **Date**: 2026-12-04

## R1. Where the details travel

- **Decision**: The existing responses get an optional `details` object: `GET /api/v1/me/profile`
  (`009`) for the client and `GET /api/v1/coach/clients/{clientId}` (`004`) for the coach. No new
  endpoint.
- **Rationale**: both screens already load these responses, and both endpoints already enforce who
  may read them (the client themself; the coach of an active collaboration, `004` research R9), so
  FR-008 needs no new authorization code. The block form loads the client detail too
  (`BlockEditorViewModel`), so it gets the summary without another request.
- **Alternatives considered**: a separate `GET …/details` endpoint – one more request on two screens
  and one more endpoint to authorize and test; embedding the details in the client list – the list
  does not need them and would expose them more widely.

## R2. Content of `details`

- **Decision**: `email`, `dateOfBirth`, `heightCm`, `weightKg` (one decimal), `phone` (nullable) and
  `enteredAt` (the date the details were created). The age is not sent.
- **Rationale**: the age depends on the day, so the app computes it from the date of birth on the
  device's current day (spec, Edge Cases), like other day-dependent values. The email lives in
  `user_account`, the rest in `client_details` (`002` data-model).
- **Alternatives considered**: sending the age from the backend – it would go stale in a cached
  screen and duplicate the date of birth.

## R3. The coach's own training and missing details

- **Decision**: `details` is `null` when no `client_details` row exists, which is the case for the
  coach's own training (the coach never went through the activation). The app then hides the
  "Details" row and keeps the block form's "Client" row as it is (FR-005, FR-007).
- **Rationale**: the data decides, not a special case for `self`; an activated client always has
  the row (`002` FR-010).

## R4. The details sheet

- **Decision**: One sheet route `ClientDetails(clientId)` opened from the client detail and from the
  block form. It loads the client detail through a `ClientDetailViewModel` of its own and shows the
  loading indicator until it arrives.
- **Rationale**: the sheet does not depend on which screen opened it; reloading one small response
  is cheaper than passing the details through navigation arguments, which must stay small and
  serializable, and keeps health data out of the saved navigation state.
- **Alternatives considered**: passing the values as route arguments – they would be stored in the
  back stack state.

## R5. Formatting

- **Decision**: Shared helpers in the app: the age as whole years between the date of birth and
  today; "Mar 4, 1996 · 30 years"; "182 cm"; the weight with one decimal only when it has one ("80
  kg", "80.5 kg"); the summary "30 years · 182 cm · 80 kg"; a missing phone as "Not added".
- **Rationale**: one place for the texts of FR-001, FR-005 and FR-007, covered by unit tests
  (constitution VII).

## R6. Keeping the details out of logs and exports

- **Decision**: No change: `ClientDetails` already masks its values in Hibernate's parameter logging
  (`002`), the request log does not print bodies, and the export (`011`) builds its rows from logs
  only. A test checks that the export does not contain the date of birth.
- **Rationale**: FR-009 and constitution III.
