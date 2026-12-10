# Research: Login and Coach Account Signup

**Feature ID**: `001-login-coach-signup` | **Date**: 2026-11-24 | **Plan**: [plan.md](plan.md)

Each section records a decision, the rationale and the alternatives considered. All
"NEEDS CLARIFICATION" items from the Technical Context are resolved here.

## R1. Versions and toolchain

- **Decision**: Kotlin 2.4, Compose Multiplatform 1.12, Spring Boot 4.2, Liquibase 5, JVM
  toolchain 21 (LTS) for the backend and the Android build, Gradle 9.6 with the Gradle Wrapper in both
  `backend/` and `mobile/`. The exact patch versions are the latest stable ones at project setup
  and are pinned in each part's `gradle/libs.versions.toml`.
- **Rationale**: current stable lines with official support for Kotlin Multiplatform and
  Spring Boot; JVM 21 is an LTS release supported by Spring Boot 4, the Android Gradle Plugin and
  CI runners without extra setup.
- **Alternatives considered**: JVM 25 (newest LTS, but adds tooling risk without benefit for this
  feature); Spring Boot 3.5 (older generation, no reason to start a new project on it).

## R2. Session mechanism (FR-005, FR-024, "Device login" entity)

- **Decision**: Opaque bearer tokens. On login or signup the backend generates a 256-bit random
  token, returns it once and stores only its SHA-256 hash in `auth_token` (type `SESSION`) with
  `expires_at = now + 30 days`. `expires_at` is moved forward on authenticated requests (at most
  once per hour to limit writes). Logout sets `revoked_at`. Implemented as a Spring Security
  filter that resolves the token to the user.
- **Rationale**: matches the spec directly (sliding 30-day expiry, logout ends the login on the
  device), is revocable immediately, and keeps the client simple (one token, no refresh flow).
  Storing only the hash means a database leak does not expose usable tokens.
- **Alternatives considered**: JWT access + refresh tokens (stateless access token cannot be
  revoked on logout without a deny list; refresh rotation adds complexity with no benefit for a
  single backend); server-side cookie sessions (awkward for a native mobile client).

## R3. Password hashing (FR-019)

- **Decision**: Argon2id via Spring Security `Argon2PasswordEncoder`
  (`defaultsForSpringSecurity_v5_8`, Bouncy Castle provider).
- **Rationale**: recommended by OWASP ASVS 5.0 and the OWASP Password Storage Cheat Sheet;
  unlike bcrypt it has no 72-byte input limit, so passwords of 64+ characters (FR-011a) are hashed
  in full.
- **Alternatives considered**: bcrypt (72-byte truncation conflicts with long passphrases);
  PBKDF2 (acceptable but needs very high iteration counts for equal strength).

## R4. Password policy and strength levels (FR-011, FR-011a, SC-007)

- **Decision**:
  - Levels by length: Weak `< 8` or common, Fair 8–11, Good 12–14, Strong ≥ 15 characters.
    Length is counted in Unicode code points, without trimming. Maximum accepted length is 128.
  - The common-password list is SecLists `Passwords/Common-Credentials/10k-most-common.txt`
    (MIT license), compared case-insensitively. It is stored once in the repository at
    `shared/common-passwords.txt`; both Gradle builds copy it into their resources at build time.
  - The backend enforces the policy on every endpoint that sets a password (authoritative);
    the mobile app evaluates the same rules in shared code for the live strength indicator.
  - Advice texts: Weak → "Use at least 8 characters" / "This password is too common";
    Fair and Good → "use 15 or more characters to make it strong"; Strong → no advice.
- **Rationale**: OWASP ASVS 5.0 L1 requires a minimum of 8 characters, at least 64 allowed, a
  check against at least the top 3,000 passwords and no composition rules; length is the factor
  ASVS and NIST SP 800-63B emphasize. A 10k list exceeds the 3,000 minimum and is ~80 KB.
- **Alternatives considered**: zxcvbn-style entropy estimation (no maintained Kotlin
  Multiplatform port; harder to explain and test against fixed rules); a breached-password API
  such as Have I Been Pwned (external dependency, required only at ASVS L2+).

## R5. Brute-force protection (FR-007, SC-004)

- **Decision**: Throttling keyed by the normalized email in `login_throttle`, independent of
  whether an account exists: 5 failures within a 15-minute window set `locked_until = now + 15
  min`. While locked, login returns `429 TOO_MANY_ATTEMPTS` with `Retry-After`, even for correct
  credentials. A successful login resets the counter.
- **Rationale**: keying by email (not account) means the lock message appears the same way for
  existing and non-existing emails, so it does not reveal who uses the app (SC-004).
- **Alternatives considered**: per-account counters on `user_account` (reveals account
  existence through the lock message); per-IP limits (mobile networks share IPs; can be added
  later as defense in depth).
- **Change (2026-12-10)**: the daily cleanup job deletes rows whose window started more than one
  day ago (FR-007a); a lock lasts at most 30 minutes after the window started, so no running
  protection is lost.

## R6. Email normalization (FR-008)

- **Decision**: Normalize as `trim()` + `lowercase(Locale.ROOT)`; store the normalized form in a
  unique column. Format validation uses a pragmatic check (one `@`, non-empty local part, domain
  with a dot, no whitespace, max 254 characters).
- **Rationale**: simple, deterministic, matches the spec's edge case.
- **Alternatives considered**: PostgreSQL `citext` (does not handle surrounding spaces; extra
  extension); full RFC 5322 validation (rejects nothing users really type, adds complexity).

## R7. Email delivery (FR-021, SC-006)

- **Decision**: `spring-boot-starter-mail` over SMTP. Locally, Mailpit (SMTP capture with a web
  UI) runs in Docker Compose; in other environments the SMTP host and credentials come from
  environment variables. Emails are sent asynchronously after the transaction commits, so the
  response time of `POST /auth/password-reset` does not depend on whether the account exists.
- **Rationale**: provider-agnostic, no SDK lock-in, trivially testable; async sending closes the
  timing side channel for account enumeration.
- **Email log (FR-021a)**: every email is recorded in `email_log`. The row is created with
  status `PENDING` in the same transaction as the reset token; the asynchronous sender updates it
  to `SENT` or `FAILED` (with the SMTP error message). No link, token or body is stored, only
  metadata. Requests for emails without an account create no row, so the log contains no data of
  people who do not use the app. A failed email is not retried automatically: the token cannot be
  recovered from its hash, and the user can simply request a new link.
- **Provider for real delivery**: Mailpit is used until the author chooses an SMTP service for
  delivery to real mailboxes (needed for testing on phones and for SC-006); switching needs only
  environment variables.
- **Alternatives considered**: a provider SDK (e.g., SendGrid; ties the code to one vendor);
  synchronous sending (leaks account existence through response time); a transactional outbox
  with automatic retries (would require storing the reset link or token in readable form until
  the email is sent); logging emails only to the application log (not queryable, mixed with other
  output).

## R8. Password reset link and deep linking (FR-022, FR-022a, FR-023, FR-023a)

- **Decision**:
  - Reset tokens: 256-bit random, only the SHA-256 hash stored in `auth_token` (type
    `PASSWORD_RESET`), valid 1 hour, single use; issuing a new token revokes all previous valid
    reset tokens of the account. Sessions and reset tokens share one table because they have the
    same lifecycle (hash, expiry, use, revocation).
  - The email contains an HTTPS link to the backend: `{PUBLIC_BASE_URL}/r/reset-password#token=…`
    (token in the URL fragment, so it is not sent in HTTP requests or written to server logs).
  - Android App Links and iOS Universal Links are declared for the `/r/` path; the backend serves
    `/.well-known/assetlinks.json` and `/.well-known/apple-app-site-association`. When the app is
    installed, the OS opens it directly on the new-password screen.
  - When the app is not installed (or links are not verified), the backend serves a small static
    landing page at `/r/reset-password` with an "Open in LogIt" button (custom scheme
    `logit://reset-password#token=…`) and install instructions with a configurable download link
    (FR-023a).
  - The app sends the token to the API only in request bodies, never in URLs.
- **Rationale**: one link works in all cases; the fallback page satisfies FR-023a; keeping the
  token out of URLs sent to servers follows ASVS guidance on sensitive data in URLs.
- **Alternatives considered**: custom-scheme-only links (many email clients do not make them
  clickable, no install fallback); a reset form on the web (rejected in Clarifications: the new
  password is set in the app).

## R9. Mobile architecture

- **Decision**:
  - A `shared` KMP library module with `commonMain` holding UI, view models, navigation, API
    client and domain rules; `androidMain`/`iosMain` only for secure storage and deep-link entry.
    A separate `androidApp` module is the Android application, because Android Gradle Plugin 9
    no longer combines the Kotlin Multiplatform plugin with `com.android.application` in one
    module. The Xcode project in `iosApp` is based on the Kotlin/KMP-App-Template (Apache 2.0).
  - Debug builds call the local backend at `http://localhost:8080` through
    `adb reverse tcp:8080 tcp:8080`; on current emulator images apps cannot reach the host alias
    `10.0.2.2` over the virtual Wi-Fi network.
  - Navigation: JetBrains `navigation-compose` (multiplatform) with type-safe routes.
  - View models: JetBrains `lifecycle-viewmodel-compose`; UI state as immutable data classes
    exposed via `StateFlow`.
  - Networking: Ktor client + kotlinx.serialization; base URL from build configuration.
  - Dependency wiring: a small manual `AppContainer` (no DI framework).
- **Rationale**: official multiplatform libraries, minimal dependencies, everything testable
  in `commonTest`.
- **Alternatives considered**: Koin (not needed at this size); Decompose/Voyager navigation
  (third-party, no benefit over the official library).

## R10. Secure token storage on the device (FR-005)

- **Decision**: `expect`/`actual` `SessionStore`: iOS Keychain (`kSecClassGenericPassword`,
  accessible after first unlock); Android Keystore-generated AES-GCM key encrypting the token
  stored in `SharedPreferences`. The cached user summary (id, first name, role, own-training
  flag) is stored next to the token so that the app can route to the correct home screen while
  offline.
- **Rationale**: platform-native secure storage is the only correct place for a long-lived
  credential; Jetpack `security-crypto` (EncryptedSharedPreferences) is deprecated.
- **Alternatives considered**: plain `SharedPreferences`/`NSUserDefaults` (insecure);
  third-party wrappers (small benefit for ~60 lines of platform code).

## R11. Startup and routing by role (FR-001, FR-004, FR-005)

- **Decision**: On start, if a session is stored the app shows the cached role's home screen
  immediately and validates the session with `GET /me` in the background; a `401` clears the
  session and shows the login screen. Without a stored session, the login screen is shown.
  Routing by `role`: COACH → coach home (also when own training is on); CLIENT → client home.
- **Rationale**: fast start, works offline (constitution IV mindset), and an expired or revoked
  session is still detected.
- **Alternatives considered**: blocking splash until `/me` responds (slow, fails offline).

## R12. Missing designs (spec: `[MISSING DESIGN]`)

- **Decision**: Both missing states are derived from existing screens:
  - *Login – invalid credentials / locked out*: the password field keeps its layout; a message
    in `Redesign/Caption` with `status/danger` appears below the password field (same position as
    the strength hint on the signup screen); the email field stays filled.
  - *Signup – email error*: the email input border uses `status/danger` and the message below the
    field uses `Redesign/Caption` + `status/danger`.
  - Network errors on any auth form: the same inline message pattern with a "Try again" action;
    the form keeps all values.
- **Rationale**: reuses tokens and the existing field-with-caption layout; no new components.
- **Alternatives considered**: snackbar/toast (easily missed, inconsistent with inline
  validation); waiting for new Figma frames (blocks the feature for a small visual detail).

## R13. Privacy Policy (FR-010, FR-012)

- **Decision**: The backend serves the document as a static page
  (`/legal/privacy`) and exposes the current version via `GET /legal`. The
  signup request carries the consented version; the backend rejects a version that is not
  current. The version is a configuration value (initially `2026-11-v1`).
- **Rationale**: one place to update texts; the stored version proves what the user agreed to.
- **Change (2026-12-04)**: the Terms of Use page was removed, the app has no terms of use yet
  (constitution 1.5.2). The consent table keeps its name `terms_consent`.
- **Change (2026-12-05)**: the page holds the Privacy Policy (GDPR Art. 13) with the controller and
  the contact email from configuration (`LEGAL_CONTROLLER`, `LEGAL_CONTACT_EMAIL`); the version
  is `2026-12-v1`. The request also carries `healthDataConsent`, the explicit consent to the
  processing of health data (constitution 1.6.0); without it the backend rejects the request with
  `HEALTH_DATA_CONSENT_REQUIRED` and stores `health_data_consent` in `terms_consent`.
- **Change (2026-12-09)**: the policy names Resend, Inc. as the email delivery provider; the
  version is `2026-12-v2`.
- **Change (2026-12-10)**: the policy states the source of the data entered by the coach (GDPR
  Art. 14), how to obtain a copy of the transfer safeguards, the TestFlight distribution by Apple,
  and the retention of failed login attempts (001 FR-007a) and of invites that were not accepted
  (002 FR-025); the version is `2026-12-v3`. The invite email links the policy (002 FR-005).
- **Alternatives considered**: bundling texts in the app (cannot update without a release).

## R14. Local environment and CI

- **Decision**: `docker-compose.yml` at the repository root with PostgreSQL 17 and Mailpit;
  values come from `.env` (git-ignored) with a committed `.env.example`.
  Database migrations use Liquibase with formatted SQL changelogs:
  - One master changelog `backend/src/main/resources/db/changelog/db.changelog-master.yaml`
    runs all SQL changelogs in `db/changelog/sql/` with `includeAll` (alphabetical order,
    `errorIfMissingOrEmpty: true`).
  - Each feature adds one SQL changelog named `[001-999]-feature-name.sql`, matching the
    feature ID (this feature: `001-login-coach-signup.sql`). The file starts with
    `--liquibase formatted sql` and contains `--changeset logit:<file>-<n>` blocks with plain
    PostgreSQL DDL/DML and `--rollback` statements, so it stays a readable, runnable SQL script.
  - A changeset is never edited after it has been applied; changes go into a new changeset or,
    for a new feature, a new file.
  Two GitHub Actions workflows with path filters: `backend.yml` (`backend/**`, `shared/**`:
  build + tests with Testcontainers) and `mobile.yml` (`mobile/**`, `shared/**`: shared tests and
  Android build; iOS framework build on a macOS runner).
- **Build artifacts**: after the tests pass, the backend pipeline publishes a Docker image
  (`backend/Dockerfile`, JRE 21, non-root user, no configuration baked in) to GitHub Container
  Registry as `ghcr.io/<owner>/logit-backend` with the tags `pr-<number>`, `sha-<commit>` and
  `latest` (from `main`). The mobile pipeline attaches the Android debug APK to every run.
- **Rationale**: satisfies the constitution (separate builds and pipelines, secrets only via
  environment variables) with a one-command local setup.
- **Alternatives considered**: H2 for tests (behaves differently from PostgreSQL); Flyway
  (equally suitable, but the project uses Liquibase with SQL changelogs); Liquibase XML/YAML
  changesets (less readable than plain SQL); explicit `include` entries per file (easy to forget
  when adding a feature; the numbered names already define the order).

## R15. Roles and own training (FR-004, FR-015, FR-018)

- **Decision**: One role per account from the `user_role` code list (`id uuid`, `name`:
  `COACH`, `CLIENT`), referenced by `user_account.role_id` with `ON DELETE SET NULL`. `user_account.coach_id` holds the
  coach the account trains with; a coach with own training has `coach_id = id`. The API exposes
  `role` and a derived `ownTrainingEnabled`.
- **Rationale**: the coach–client relationship needed by UC01 lives directly on the account, and
  own training is the same relationship pointing to oneself, so no separate flag or profile
  table is needed.
- **Alternatives considered**: a role junction table allowing several roles per account
  (unnecessary when own training is modeled through `coach_id`); a `coach_profile` table with an
  own-training flag (duplicates what `coach_id` expresses).

## R16. Exposing the backend (FR-023, FR-023a)

- **Decision**: The backend is reachable from phones only through a Cloudflare Tunnel.
  `cloudflared` runs as an optional Docker Compose service (profile `tunnel`) with the tunnel
  token from `.env` (`CLOUDFLARE_TUNNEL_TOKEN`); the backend port is not published to the
  internet. `PUBLIC_BASE_URL` is the tunnel's hostname.
  - With a named tunnel on a domain managed in Cloudflare, the hostname is stable, so Android
    App Links and iOS Universal Links can be verified for it.
  - Without a domain, a quick tunnel (`*.trycloudflare.com`) gets a new hostname on every start.
    App Links and Universal Links then cannot be verified, and the reset link opens the app
    through the landing page and the custom scheme (research R8), which still satisfies FR-023
    and FR-023a.
  - All `/api/**` responses carry `Cache-Control: no-store`, so neither Cloudflare nor the device
    caches personal data. Only the static landing and legal pages may be cached.
- **Rationale**: no open inbound ports on the host, HTTPS with a valid certificate without
  managing certificates, and Cloudflare's DDoS protection in front of the API. Application
  security (authentication, authorization, throttling) stays in the backend; the tunnel does not
  replace it. Cloudflare terminates TLS and therefore processes request data, including
  passwords in transit; this is recorded as a processor in the thesis's data protection section.
- **Alternatives considered**: a public VPS or PaaS with its own TLS (cost and more operations
  work for a thesis project); ngrok (similar, but stable domains require a paid plan); Cloudflare
  Access in front of the API (requires interactive login or service tokens, unsuitable for a
  public mobile app).

## R17. App distribution and iOS app identity (FR-023a)

- **Decision**: The author joins the paid Apple Developer Program. iOS builds are distributed
  through TestFlight, which also enables the Associated Domains entitlement for Universal Links.
  Android builds are distributed as a signed APK download link. The landing page shows the
  TestFlight link on iOS and the APK link on Android (`IOS_DOWNLOAD_URL`,
  `ANDROID_DOWNLOAD_URL`).
  - The iOS bundle identifier is chosen when registering the App ID (it must be globally unique,
    so `com.logit.app` may not be available) and is set in
    `mobile/iosApp/Configuration/Config.xcconfig`; the Kotlin package names do not depend on it.
- **Rationale**: TestFlight is needed for usability testing with participants who use iPhones
  (SC-003); Universal Links then come at no extra cost.
- **Alternatives considered**: a free Apple account (installs only from Xcode to the author's own
  devices, expiring after 7 days; no Associated Domains); Google Play internal testing (adds a
  one-time fee and review steps not needed for an APK shared with testers).

## R18. Persistence with Hibernate (JPA)

- **Decision**: Spring Data JPA with Hibernate for all data access. Liquibase owns the schema;
  Hibernate maps it. Rules that avoid the usual JPA pitfalls:
  - `spring.jpa.hibernate.ddl-auto: validate`: the application does not start when entities and
    the Liquibase schema disagree.
  - `spring.jpa.open-in-view: false`: no lazy loading while rendering responses; all data
    access happens inside service transactions.
  - Entities are regular classes (opened by the Kotlin all-open plugin, with the no-arg
    constructor from the kotlin-jpa plugin), never data classes. Equality is based on the
    application-generated UUID; `toString()` prints only the id, so no personal data or hashes
    reach logs.
  - New rows are stored with `InsertRepository.insert` (`EntityManager.persist`); `save` would
    issue an extra SELECT for an assigned id.
  - Associations only where the data is always needed together (`user_account.role_id` →
    `user_role`, eager); other foreign keys are plain UUID columns, so loading an account never
    loads a graph.
  - Bulk `update`/`delete` queries are `@Modifying(flushAutomatically = true)`; code does not
    rely on entities loaded before a bulk query in the same transaction.
  - Changes to loaded entities are written by dirty checking only inside `@Transactional`
    service methods, and only where the code changes them on purpose.
- **Rationale**: the author's choice for the whole project; it keeps the mapping of the deeper
  training-plan model (UC02) consistent with this feature.
- **Alternatives considered**: `JdbcClient` with explicit SQL (used in the first version of the
  backend; no hidden behavior, but more mapping code for nested aggregates); Spring Data JDBC
  (aggregate mapping without lazy loading, but less familiar).

## R19. Testing approach (constitution VII)

- **Decision**:
  - Backend: JUnit 5 + Spring Boot Test + Testcontainers PostgreSQL; unit tests for the password
    policy, email normalization, login throttling and reset-token lifecycle; authorization tests
    for every authenticated endpoint (no token, invalid token, expired session, another user's
    session).
  - Mobile: `kotlin.test` in `commonTest` for the password policy and view-model state
    transitions using a fake API.
  - No UI tests in this feature (required only for UC04).
- **Rationale**: tests target the rules where defects matter (security and access), as the
  constitution requires.
