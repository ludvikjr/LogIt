---

description: "Task list for 012-client-details"
---

# Tasks: Client details overview

**Input**: Design documents from `/specs/012-client-details/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: Required by constitution principle VII: unit tests of the age and the texts (research
R5), backend integration and authorization tests of both changed responses (principle III), a test
that the export does not contain the details (FR-009), view-model tests of the profile and the
block form. A test task belongs to the same story as the code it tests.

**Organization**: Tasks are grouped by user story so that each story can be implemented and
tested independently.

## Format: `[ID] [P?] [Story] Description [Figma: node-id]`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: [US1] the client sees their details, [US2] the coach sees the client's details in
  the client detail, [US3] the coach sees the details while planning a block
- **[Figma: node-id]**: before writing UI code, load the `figma-design-to-code` skill and fetch the
  node; translate it into Compose through `LogItTheme` and the design-system components.

## Path Conventions

- Backend code: `backend/src/main/kotlin/com/logit/backend/`, tests:
  `backend/src/test/kotlin/com/logit/backend/` (abbreviated as `be/` and `be-test/`)
- No changelog: the feature adds no schema (data-model.md)
- Mobile shared code: `mobile/shared/src/commonMain/kotlin/com/logit/app/`, tests:
  `mobile/shared/src/commonTest/kotlin/com/logit/app/` (abbreviated as `app/` and `app-test/`)

---

## Phase 1: Setup

No setup: no new dependency, icon or schema (plan, Tokens: `icon/mail`, `icon/cake`, `icon/ruler`,
`icon/weight`, `icon/phone`, `icon/user` already exist as drawables).

---

## Phase 2: Foundational (Blocking Prerequisites)

**⚠️ CRITICAL**: No story work can begin until this phase is complete.

- [ ] T001 [P] `ClientDetailsDto` and `ClientDetailsReader` in `be/invite/domain/ClientDetailsReader.kt` (research R1–R3): reads the `client_details` row through `ClientDetailsRepository` and the email from `user_account`; returns data-model.md `ClientDetails.email`, `ClientDetails.dateOfBirth`, `ClientDetails.heightCm`, `ClientDetails.weightKg`, `ClientDetails.phone`, `ClientDetails.enteredAt` (the date of `client_details.created_at`), or `null` when the account has no row
- [ ] T002 [P] Shared app model `ClientDetails` (serializable, matching contracts/client-details-api.yaml `ClientDetails`, `phone` nullable) in `app/profile/ClientDetails.kt`
- [ ] T003 [P] `ClientDetailsTexts` in `app/profile/ClientDetailsTexts.kt` (research R5; data-model.md "Derived in the app"): age in whole years between `dateOfBirth` and today (FR-004, new age on the birthday), "Mar 4, 1996 · 30 years", "182 cm", weight "80 kg" / "80.5 kg", the summary "30 years · 182 cm · 80 kg", phone or "Not added", the notes "Entered when you joined on {Mon d, yyyy}. Only you and your coach can see these details." (FR-002) and "Entered when {first name} joined on {Mon d, yyyy}." (FR-006); today injectable for tests; unit tests in `app-test/profile/ClientDetailsTextsTest.kt` (birthday today, day before the birthday, 29 February, whole and decimal weight, missing phone)
- [ ] T004 [P] Design-system component `DetailRow(icon, label, value)` in `app/designsystem/components/DetailsRow.kt` next to the editable `DetailsRow` of `002`, reusing its icon tile: read-only, label in `Redesign/Body Strong`, value in `Redesign/Caption` `text/secondary`, divider `border/subtle` [Figma: 421:16135]

**Checkpoint**: Foundation ready – user story work can begin

---

## Phase 3: User Story 1 - The client sees their details (Priority: P1) 🎯 MVP

**Goal**: The client's profile shows the section "Your details" with the values entered at
activation and the note who can see them.

**Independent Test**: As an activated client, open the profile and compare the details with the
values entered at activation (quickstart scenario 1).

### Tests for User Story 1 (required by principle VII)

- [ ] T005 [P] [US1] In `be-test/profile/api/ProfileApiIntegrationTest.kt`: the client's `GET /api/v1/me/profile` contains `details` with the email, date of birth, height, weight with one decimal, phone and `enteredAt`; a client without a phone gets `phone: null`; the coach's profile has no `details`

### Implementation for User Story 1

- [ ] T006 [US1] `details: ClientDetailsDto?` in `ClientProfileDto` (`be/profile/api/ProfileDtos.kt`) filled through `ClientDetailsReader` in `be/profile/domain/ProfileService.kt` (contracts/client-details-api.yaml `/api/v1/me/profile`)
- [ ] T007 [US1] `details: ClientDetails? = null` in the app's `ClientProfile` model in `app/profile/ProfileApi.kt`; test of the parsed response in `app-test/profile/ProfileTest.kt`
- [ ] T008 [US1] Section "Your details" in `ClientProfileScreen` (`app/profile/ProfileScreens.kt`, components in `app/profile/ProfileComponents.kt`) between the profile card and "Coach": overline title, `DetailRow`s "Email" (mail), "Date of birth" (cake), "Height" (ruler), "Weight" (weight), "Phone" (phone), no row interactive (FR-001, FR-003), the note in `text/tertiary` (FR-002); the section is hidden when `details` is `null` [Figma: 421:16140]
- [ ] T009 [US1] Design check: compare the client profile with the screenshot of 421:16140 and fix differences

**Checkpoint**: User Story 1 is fully functional and independently tested

---

## Phase 4: User Story 2 - The coach sees the client's details in the client detail (Priority: P1)

**Goal**: The client detail shows the row "Details" with the age, height and weight, which opens
the sheet "Client details"; the coach's own training has no such row.

**Independent Test**: As a coach with an active client, open the client detail, check the summary
line and open the details; open the own training and see no row (quickstart scenarios 2, 3, 5, 6).

### Tests for User Story 2 (required by principle VII)

- [ ] T010 [P] [US2] In `be-test/block/api/BlockApiIntegrationTest.kt`: `GET /api/v1/coach/clients/{clientId}` of an active client contains `details`; the coach's own training has `details: null`; another coach gets `404` and a client whose collaboration ended is not readable (FR-008, SC-003)
- [ ] T011 [P] [US2] In `be-test/export/api/ExportApiIntegrationTest.kt`: the produced CSV and XLSX contain neither the date of birth, nor the height, weight or phone of the client (FR-009, research R6)

### Implementation for User Story 2

- [ ] T012 [US2] `details: ClientDetailsDto?` in `ClientDetailDto` (`be/block/api/BlockDtos.kt`) filled through `ClientDetailsReader` in the `detail` handler of `be/block/api/BlockControllers.kt` (contracts/client-details-api.yaml `/api/v1/coach/clients/{clientId}`)
- [ ] T013 [US2] `details: ClientDetails? = null` in the app's `ClientDetail` model in `app/block/BlockApi.kt`
- [ ] T014 [US2] Details card under the header of `ClientDetailScreen` (`app/block/ClientDetailScreen.kt`): `ProfileRow` with the user icon tile, "Details", the summary from `ClientDetailsTexts` and a chevron, opening `Route.ClientDetails`; not shown when `details` is `null` (FR-005) [Figma: 421:16312]
- [ ] T015 [US2] `Route.ClientDetails(clientId: String)` in `app/navigation/Route.kt` and its sheet destination in `app/App.kt` with its own `ClientDetailViewModel` (research R4)
- [ ] T016 [US2] `ClientDetailsSheet` in `app/block/ClientDetailsSheet.kt`: `LogItSheet` "Client details", avatar, full name and email, `DetailRow`s "Date of birth", "Height", "Weight", "Phone", the note "Entered when {first name} joined on {Mon d, yyyy}." (FR-006); `LoadingIndicator` while loading and the load error with "Try again" (spec, Edge Cases) [Figma: 421:16524]
- [ ] T017 [US2] Design check: compare the client detail and the sheet with the screenshots of 421:16312 and 421:16524 and fix differences

**Checkpoint**: User Stories 1 and 2 both work independently

---

## Phase 5: User Story 3 - The coach sees the details while planning a block (Priority: P2)

**Goal**: The block form's "Client" row shows the client's summary and opens the same sheet.

**Independent Test**: As a coach, start a new block for an active client and open the details from
the form; closing the sheet keeps the form (quickstart scenario 4).

### Tests for User Story 3 (required by principle VII)

- [ ] T018 [P] [US3] In `app-test/block/BlockEditorViewModelTest.kt`: the editor exposes the client's details from the loaded client detail; for the coach's own training it exposes none; the draft is unchanged after the sheet was opened and closed

### Implementation for User Story 3

- [ ] T019 [US3] Client details in the state of `BlockEditorViewModel` (`app/block/BlockEditorViewModel.kt`), taken from the client detail it already loads (research R1)
- [ ] T020 [US3] "Client" row of `BlockFormScreen` (`app/block/BlockFormScreen.kt`) for a new and a copied block: the name with the summary caption under it and a chevron, tapping it opens `Route.ClientDetails` (FR-007); for the own training the row stays as it is and is not tappable [Figma: 421:16679]
- [ ] T021 [US3] Design check: compare the block form with the screenshot of 421:16679 and fix differences

**Checkpoint**: All user stories are independently functional

---

## Phase 6: Polish & Cross-Cutting Concerns

- [ ] T022 [P] Update the API contracts the feature changes: `specs/009-profiles/contracts/profile-api.yaml` (client profile) and `specs/004-block-creation/contracts/blocks-api.yaml` (client detail) reference `details` from `specs/012-client-details/contracts/client-details-api.yaml`
- [ ] T023 [P] `docs/design/figma-screens.md`: frames 421:16140, 421:16312, 421:16524, 421:16679 and the component 421:16135 are listed with their composables
- [ ] T024 Security review: no detail value in logs or error messages (FR-009), `details` only in the two responses of contracts/client-details-api.yaml
- [ ] T025 Run the automated checks of quickstart.md (`backend ./gradlew test`, shared tests incl. iOS) and quickstart scenarios 1–6 on the Android emulator

---

## Dependencies & Execution Order

### Phase Dependencies

- **Foundational (Phase 2)**: No dependencies – BLOCKS all user stories
- **User Stories (Phase 3+)**: All depend on Foundational; done sequentially by priority
  (US1 → US2 → US3)
- **Polish (Phase 6)**: Depends on all user stories

### User Story Dependencies

- **US1 (P1)**: after Foundational; independent
- **US2 (P1)**: after Foundational; independent of US1 (uses T001–T004 only)
- **US3 (P2)**: needs `Route.ClientDetails` and `ClientDetailsSheet` from US2 (T015, T016)

### Within Each User Story

- Backend response before the app model, the model before the screen; each story ends with a
  design check against Figma.
- Tests belong to the story they test; a story is not done until they pass.

### Parallel Opportunities

- T001–T004 touch different files and can run in parallel.
- T005 with T006; T010 and T011 with T012; T018 with T019.

---

## Parallel Example: Foundational

```text
T001 ClientDetailsReader (backend)
T002 ClientDetails model (app)
T003 ClientDetailsTexts + tests (app)
T004 DetailRow component (app)
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 2: Foundational
2. Phase 3: User Story 1
3. **STOP and VALIDATE**: quickstart scenario 1

### Incremental Delivery

1. Foundational → US1 (client profile) → US2 (client detail and sheet) → US3 (block form)
2. Each story adds value without breaking the previous ones

---

## Notes

- [P] tasks = different files, no dependencies
- The [USn] story label maps a task to its story for traceability
- Stop at any checkpoint to validate the story independently
