# Feature Specification: [FEATURE NAME]

**Feature Branch**: `[###-feature-name]`

**Created**: [DATE]

**Status**: Draft

**Input**: User description: "$ARGUMENTS"

**Use cases**: [UC IDs this feature covers, e.g., UC10, UC11]

<!--
  LogIt (constitution principle I): every spec MUST name the use cases it covers.
  Read their full text in docs/use-cases/UCxx.md and take scenarios from there.
  Write the spec content in Czech. Keep scope strictly within the listed use cases;
  anything outside the use-case analysis goes to "Out of Scope", never into requirements.
-->

## Use Case Coverage *(mandatory)*

<!--
  Map every scenario of the listed use cases (main flow, alternative flows, exceptions such
  as "9a", "8a") to the user story and requirements that cover it. A scenario with no
  covering story must be listed under Out of Scope with a reason.
-->

| UC | Scénář | User story | Požadavky |
|----|--------|------------|-----------|
| [UC10] | [Hlavní scénář] | [US1] | [FR-001, FR-002] |
| [UC10] | [4a – nesprávné heslo] | [US1] | [FR-003] |

### Out of Scope

- [Related behavior deliberately not covered and why, e.g., "Social login – není v UC10"]

## Requirements Coverage *(mandatory)*

<!--
  Ke každému funkčnímu (FP) a nefunkčnímu (NP) požadavku z docs/requirements.md, který feature
  pokrývá, uveď požadavky (FR) a kritéria úspěchu (SC) této specifikace, které ho naplňují.
-->

| Požadavek | Shrnutí | Pokryto |
|-----------|---------|---------|
| [FP03] | [Přihlášení, funkce role, obnova hesla] | [FR-001, FR-002] |
| [NP08] | [Omezení neúspěšných pokusů o přihlášení] | [FR-007] |

## User Scenarios & Testing *(mandatory)*

<!--
  IMPORTANT: User stories should be PRIORITIZED as user journeys ordered by importance.
  Each user story/journey must be INDEPENDENTLY TESTABLE - meaning if you implement just ONE of them,
  you should still have a viable MVP (Minimum Viable Product) that delivers value.

  Assign priorities (P1, P2, P3, etc.) to each story, where P1 is the most critical.
  Think of each story as a standalone slice of functionality that can be:
  - Developed independently
  - Tested independently
  - Deployed independently
  - Demonstrated to users independently
-->

### User Story 1 - [Brief Title] (Priority: P1)

[Describe this user journey in plain language]

**Why this priority**: [Explain the value and why it has this priority level]

**Independent Test**: [Describe how this can be tested independently - e.g., "Can be fully tested by [specific action] and delivers [specific value]"]

**Acceptance Scenarios**:

1. **Given** [initial state], **When** [action], **Then** [expected outcome]
2. **Given** [initial state], **When** [action], **Then** [expected outcome]

---

### User Story 2 - [Brief Title] (Priority: P2)

[Describe this user journey in plain language]

**Why this priority**: [Explain the value and why it has this priority level]

**Independent Test**: [Describe how this can be tested independently]

**Acceptance Scenarios**:

1. **Given** [initial state], **When** [action], **Then** [expected outcome]

---

### User Story 3 - [Brief Title] (Priority: P3)

[Describe this user journey in plain language]

**Why this priority**: [Explain the value and why it has this priority level]

**Independent Test**: [Describe how this can be tested independently]

**Acceptance Scenarios**:

1. **Given** [initial state], **When** [action], **Then** [expected outcome]

---

[Add more user stories as needed, each with an assigned priority]

### Edge Cases

<!--
  ACTION REQUIRED: The content in this section represents placeholders.
  Fill them out with the right edge cases.
-->

- What happens when [boundary condition]?
- How does system handle [error scenario]?

## Requirements *(mandatory)*

<!--
  ACTION REQUIRED: The content in this section represents placeholders.
  Fill them out with the right functional requirements.
-->

### Functional Requirements

- **FR-001**: System MUST [specific capability, e.g., "allow users to create accounts"]
- **FR-002**: System MUST [specific capability, e.g., "validate email addresses"]
- **FR-003**: Users MUST be able to [key interaction, e.g., "reset their password"]
- **FR-004**: System MUST [data requirement, e.g., "persist user preferences"]
- **FR-005**: System MUST [behavior, e.g., "log all security events"]

*Example of marking unclear requirements:*

- **FR-006**: System MUST authenticate users via [NEEDS CLARIFICATION: auth method not specified - email/password, SSO, OAuth?]
- **FR-007**: System MUST retain user data for [NEEDS CLARIFICATION: retention period not specified]

### Key Entities *(include if feature involves data)*

- **[Entity 1]**: [What it represents, key attributes without implementation]
- **[Entity 2]**: [What it represents, relationships to other entities]

## UI Reference *(mandatory if the feature has UI)*

<!--
  LogIt (constitution principle V): every screen, sheet and dialog the feature touches
  MUST be listed with its Figma frame. Look up node IDs in docs/design/figma-screens.md
  (Figma file R2OHWABmO6U76IdqiberzM, page "App design v2"). Describe WHAT the screen shows
  and does, not how it is implemented. If a needed state has no frame in Figma, write
  "[NEEDS DESIGN: ...]" instead of inventing one.
-->

| Obrazovka / stav | Figma frame (`node-id`) | User story | Poznámka |
|------------------|-------------------------|------------|----------|
| [Log in] | [180:11781] | [US1] | [e.g., chybová hláška pod polem hesla] |

**Figma components used**: [e.g., Button (Primary, Secondary), Tab bar, Set row]

## Success Criteria *(mandatory)*

<!--
  ACTION REQUIRED: Define measurable success criteria.
  These must be technology-agnostic and measurable.
-->

### Measurable Outcomes

- **SC-001**: [Measurable metric, e.g., "Users can complete account creation in under 2 minutes"]
- **SC-002**: [Measurable metric, e.g., "System handles 1000 concurrent users without degradation"]
- **SC-003**: [User satisfaction metric, e.g., "90% of users successfully complete primary task on first attempt"]
- **SC-004**: [Business metric, e.g., "Reduce support tickets related to [X] by 50%"]

## Assumptions

<!--
  ACTION REQUIRED: The content in this section represents placeholders.
  Fill them out with the right assumptions based on reasonable defaults
  chosen when the feature description did not specify certain details.
-->

- [Assumption about target users, e.g., "Users have stable internet connectivity"]
- [Assumption about scope boundaries, e.g., "Mobile support is out of scope for v1"]
- [Assumption about data/environment, e.g., "Existing authentication system will be reused"]
- [Dependency on existing system/service, e.g., "Requires access to the existing user profile API"]
