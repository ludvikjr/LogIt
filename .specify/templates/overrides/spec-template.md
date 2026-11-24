# Feature Specification: [FEATURE NAME]

**Feature ID**: `[###-feature-name]`

**Created**: [DATE]

**Status**: Draft

**Input**: $ARGUMENTS

**Use cases**: [UCs this feature covers, e.g., UC10, UC11]

<!--
  LogIt rules for specifications:
  - The whole repository is in English; so is this specification.
  - Constitution principle I: the spec MUST list the use cases it covers. Their full text is in
    docs/use-cases/UCxx.md and scenarios are taken from there. Anything outside the use cases
    goes to "Out of Scope", never into requirements.
  - Mark open questions with [NEEDS CLARIFICATION: …]; all of them must be resolved before
    planning. The "## Clarifications" section (created by /speckit-clarify) goes right after
    this header.
-->

## Use Case Coverage *(mandatory)*

<!--
  Map every scenario of the listed use cases (main, alternative and error flows, e.g. "9a",
  "8a") to the story and requirements that cover it. A scenario without a story goes to
  "Out of Scope" together with the reason.
-->

| UC | Scenario | Story | Requirements |
|----|----------|-------|--------------|
| [UC10] | [Main success scenario] | [US1] | [FR-001, FR-002] |
| [UC10] | [4a – invalid credentials] | [US1] | [FR-003] |

### Out of Scope

- [Related behavior the feature deliberately does not cover and why, e.g., "Sign in with Google – not in UC10"]

## Requirements Coverage *(mandatory)*

<!--
  For every functional (FP) and non-functional (NP) requirement of docs/requirements.md the
  feature covers, list the requirements (FR) and success criteria (SC) of this spec that
  fulfil it.
-->

| Requirement | Summary | Covered by |
|-------------|---------|------------|
| [FP03] | [Login, features of the user's role, password reset] | [FR-001, FR-002] |
| [NP08] | [Limit of failed login attempts] | [FR-007] |

## User Scenarios & Testing *(mandatory)*

<!--
  Each user story has a short ID US1, US2, … and a priority P1, P2, P3, … (P1 is the most
  important); order the stories by priority.
  Each story must be independently developable, testable, deployable and demonstrable; the P1
  story alone must deliver a usable result.
-->

### User Story 1 - [Brief Title] (Priority: P1)

[Describe the user journey in plain language]

**Why this priority**: [Value and reason for the priority]

**Independent Test**: [How to verify the story on its own, e.g., "Can be fully tested by … and delivers …"]

**Acceptance Scenarios**:

1. **Given** [initial state], **When** [action], **Then** [expected outcome].
2. **Given** [initial state], **When** [action], **Then** [expected outcome].

---

### User Story 2 - [Brief Title] (Priority: P2)

[Describe the user journey in plain language]

**Why this priority**: [Value and reason for the priority]

**Independent Test**: [How to verify the story on its own]

**Acceptance Scenarios**:

1. **Given** [initial state], **When** [action], **Then** [expected outcome].

---

[Add more user stories as needed, each with a priority]

### Edge Cases

<!--
  Placeholder content – replace with real edge and error cases.
-->

- What happens when [boundary condition]?
- How does the system handle [error scenario]?

## Requirements *(mandatory)*

### Functional Requirements

<!--
  Placeholder content – replace with real requirements. Use MUST / MUST NOT.
  Mark unclear points with [NEEDS CLARIFICATION: specific question] (at most 3).
-->

- **FR-001**: System MUST [specific capability, e.g., "allow a coach to create an account"]
- **FR-002**: Users MUST be able to [key interaction]
- **FR-003**: System MUST NOT [forbidden behavior]
- **FR-004**: System MUST validate [rule] [NEEDS CLARIFICATION: which rule is not specified]

### Key Entities *(include if the feature involves data)*

- **[Entity 1]**: [What it represents, key attributes without implementation]
- **[Entity 2]**: [What it represents, relationships to other entities]

## UI Reference *(mandatory if the feature has UI)*

<!--
  Constitution principle V: every screen, sheet and dialog the feature touches MUST be listed
  with its Figma frame. Find node IDs in docs/design/figma-screens.md (file
  R2OHWABmO6U76IdqiberzM, page "App design v2"). Describe WHAT the screen shows and does, not
  how it is implemented. If a needed state is missing in Figma, write
  "[MISSING DESIGN: …]" instead of inventing it. Quote UI texts exactly as in Figma.
-->

| Screen / state | Figma frame (`node-id`) | Story | UI elements and texts |
|----------------|-------------------------|-------|-----------------------|
| [Log in] | [180:11781] | [US1] | [e.g., "Log in" button, error message below the password field] |

**Figma components used**: [e.g., Button (Primary, Secondary), Tab bar, Set row]

## Success Criteria *(mandatory)*

<!--
  Measurable, technology-agnostic criteria from the user's point of view.
-->

### Measurable Outcomes

- **SC-001**: [Measurable metric, e.g., "A coach creates an account within 2 minutes"]
- **SC-002**: [Satisfaction metric, e.g., "4 of 5 test participants complete the task without help"]

## Assumptions

<!--
  Placeholder content – replace with reasonable defaults the input did not specify.
-->

- [Assumption about users, e.g., "The user has an internet connection during sign-up"]
- [Assumption about scope or dependencies]
