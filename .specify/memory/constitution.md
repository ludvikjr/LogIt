# LogIt Constitution

LogIt is a mobile application (iOS + Android) for personal coaches and their clients: the coach
builds multi-week training blocks, the client logs completed workouts, and the coach gives
feedback and tracks progress. It is the practical part of the bachelor's thesis "Design and
Development of a Fitness Application for Coaches and Their Clients" (Czech title: „Návrh a vývoj
fitness aplikace pro trenéry a jejich klienty“), Prague University of Economics and Business,
Faculty of Informatics and Statistics.

## Core Principles

### I. Use Cases Are the Source of Truth

- Every spec MUST state up front which use cases it covers (UC01–UC11) and take their main,
  alternative and error flows as acceptance criteria.
- Every spec MUST also list the functional (FP) and non-functional (NP) requirements of the
  thesis (`docs/requirements.md`) it covers and map them to its own requirements.
- A feature that is not backed by any use case MUST NOT be specified or implemented until the
  use cases are extended or changed.
- If implementation reveals a conflict with a use case, the spec (and the use case if needed)
  MUST be corrected, not just the code.

*Rationale:* the bachelor's thesis requires traceability from requirement → spec → code → test.

### II. Plan and Actual Are Separate Data

- The prescribed plan (block → week → workout → exercise → set, including supersets, RPE and
  target weight) and the values actually performed MUST be separate in the data model. Logging a workout NEVER overwrites the plan.
- An exercise swap, a workout logged by the coach on the client's behalf and a discarded workout
  MUST be explicitly marked in the data.
- Past weeks and finished blocks are read-only (UC04).

*Rationale:* comparing the plan with the actual results is the core value for the coach (UC04,
UC05, UC06).

### III. Privacy and Authorization by Design

- A client may read and change only their own data. A coach may access only the data of clients
  they actively work with.
- Authorization MUST be enforced on the backend for every endpoint. A check in the UI alone is
  not enough.
- Every endpoint that returns or changes user data MUST have a test verifying that another user
  is denied access.
- Data from the pre-workout check-in (sleep, pain, stress, illness, alcohol, nutrition) is health
  data (a special category under the GDPR). Only what the use cases require is collected, and
  these values MUST NOT appear in logs.
- Coach sign-up (UC11) and client activation (UC01) require that the user confirms having read the
  Privacy Policy and, separately, gives explicit consent to the processing of their health data
  (GDPR Art. 9(2)(a)). Both are stored with the account together with the policy version.

### IV. Logged Data Is Never Lost

- When saving a workout or uploading a video fails, the entered values MUST be preserved and the
  user MUST be able to retry the action (UC04 8a, UC08 4a).
- Logging a set during a workout MUST be possible one-handed; the goal is at most two taps per
  set.

*Rationale:* clients log in the gym, often with a weak signal and a dumbbell in hand.

### V. UI Follows Figma

- The design source is the Figma file `R2OHWABmO6U76IdqiberzM`, page "App design v2"
  (`125:9220`).
- Colors, typography and shadows MUST come from the Figma tokens (`accent/*`, `bg/*`, `text/*`,
  `status/*`, the `Redesign/*` text styles, the `Redesign/Card` and `Redesign/Float` shadows)
  translated into a single Compose theme. Hardcoded colors and sizes in screens are forbidden.
- Color semantics are respected: Primary = progress, done, main action; Secondary = now, new;
  Tertiary = less important metadata; Warning = needs attention soon; Danger = destructive
  action, overdue.
- Components in code correspond to the Figma components (Button, Tab bar, Set row,
  Exercise – collapsed, Check-in summary, `icon/*`) and have the same variants. Frames on the
  Figma page TBD describe deferred functionality (`docs/use-cases/deferred.md`) and are not
  implemented.
- Every spec with UI MUST reference a specific Figma frame (`node-id`). A finished screen is
  compared with a screenshot of its frame.
- TODO(FONT): Figma uses SF Pro, which cannot be used on Android. Until decided, the platform
  system font is used with sizes from the `Redesign/*` styles.

### VI. Simple Basics, Details on Demand

- The default screen shows only the information needed for the current step (what to train
  today, what to log, what to answer).
- Statistics, history and advanced options are one level deeper (detail, expansion, another
  screen).

*Rationale:* this follows directly from the evaluation of interviews with coaches and clients.

### VII. Tests Where the Logic Can Break

- Required unit tests: block and superset validation (UC02 9a, 9b), week and block completion,
  1RM and personal record calculation.
- Required authorization tests per principle III.
- A UI test is sufficient for the main flow of logging a workout (UC04).
- Full TDD is not required. Tests are written together with the code within the same task.

*Rationale:* tests target where a bug has the greatest impact: domain rules and data protection.

### VIII. Deliverable First

- The application scope is defined by the use-case analysis (UC01–UC11). Implementing anything
  beyond it is forbidden, even if it looks like a small thing.
- Every feature MUST be deliverable and demonstrable on its own, from the backend to the screen.
- Order: UC10/UC11 (login, sign-up) → UC01 (invite) → UC09 (role switching) → UC02 (block
  creation) → UC03/UC04 (viewing and logging workouts) → UC05/UC06 (feedback, progress) →
  UC07/UC08 (export, video). UC09 builds only on the accounts and the own training choice
  (UC11) and the client list (UC01); until UC02 and UC03 exist, client mode shows the state
  without a scheduled block (UC09 4a).
- A finished feature satisfies all principles of this constitution. The next feature is not
  started at the expense of the quality of the previous one.

## Technical Constraints

- **Repository:** the `logit` monorepo with the mobile app and the backend, each in its own
  directory (e.g., `mobile/`, `backend/`) with its own build and its own CI pipeline triggered
  only by changes in that part.
- **Mobile app:** Kotlin Multiplatform and Compose Multiplatform. Domain logic, the network layer
  and the UI are shared. Platform-specific code only where unavoidable (file sharing, video
  picking, notifications).
- **Backend:** Kotlin, Spring Boot, PostgreSQL. Schema changes only through versioned migrations.
- **Schema and data scripts:** schema changes (DDL) and data inserts are kept apart. Schema
  changelogs live in `db/changelog/sql/` and always run. Data inserts (e.g. the content of the
  exercise library, sample data) live in their own changelogs in `db/changelog/data/`, are never
  mixed into schema changelogs, and run only when explicitly enabled: a Liquibase context that the
  `dev` profile turns on; other environments enable it only on purpose.
- **Build:** both the backend and the mobile app use Gradle with the Gradle Wrapper; each part has
  its own build. `gradle-wrapper.jar` is part of the repository.
- **Interface:** REST API. The contract of each feature is described in `contracts/` of its plan
  before client implementation starts.
- **Language:** the whole repository is in English: constitution, specs, plans, tasks,
  documentation including use cases, code, identifiers, commit messages and UI texts (as in
  Figma). The thesis text itself is written in Czech outside the repository.
- **Localization:** localization of the app, including the language setting of the Figma design,
  is deferred to a later version (`docs/use-cases/deferred.md`). Until then the app is in English
  only; the language setting is not implemented.
- **Personal data from research:** interviews with respondents MUST NOT be copied into the
  repository.

## Repository Content

Under no circumstances may the following get into git or remain in its history:

- **Sensitive data:** passwords, tokens, API keys, certificates and private keys, keystores,
  `.env` files, `local.properties`, configurations with production credentials, and personal
  data.
- **Environment metadata files:** IDE configuration (`.idea/`, `*.iml`, `.vscode/`), operating
  system files (`.DS_Store`), build outputs and caches (`build/`, `.gradle/`, `.kotlin/`) and
  built artifacts (APK, AAB, IPA).

Rules:

- Everything listed above MUST be covered by `.gitignore`. A new file type is added to
  `.gitignore` before it is created.
- Sensitive values reach the application only through environment variables or local files
  outside git. The repository may contain only a template without values (e.g., `.env.example`).
- If such a file gets into git, it MUST be removed from the history as well, and the leaked
  credential MUST be revoked and replaced.

## Development Workflow

- Every feature goes through the spec-kit cycle: `specify` → (`clarify`) → `plan` → `tasks`
  → `implement`. The thesis author approves the spec and the plan before continuing.
- The plan MUST contain a Constitution Check that goes through principles I–VIII. A deviation is
  recorded in the Complexity Tracking table with a justification.
- A change in behavior is reflected in the spec first, then in the code.
- Commits, merges and pushes are made only by the thesis author, or by AI with their explicit
  consent.

## Governance

- This constitution takes precedence over all other practices in the project. Specs, plans and
  tasks MUST comply with it; `/speckit-analyze` reports a conflict as critical.
- Amendments are made by the thesis author with `/speckit-constitution` and recorded in a Sync
  Impact Report.
- Versioning: MAJOR for removing or redefining a principle, MINOR for a new principle or section
  or a materially changed rule, PATCH for wording clarifications.

**Version**: 1.6.0 | **Ratified**: 2026-11-23 | **Last Amended**: 2026-12-05
