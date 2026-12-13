# LogIt

A mobile application for personal coaches and their clients. It is being developed as the practical part
of the bachelor's thesis "Design and Development of a Fitness Application for Coaches and Their Clients"
at the Faculty of Informatics and Statistics, Prague University of Economics and Business. The design
is based on the Human-Centered Design approach (ISO 9241-210), on interviews with coaches and clients
and on research of existing solutions.

## About the Application

In the application, the coach builds multi-week training blocks and assigns them to clients. The client
trains according to the plan, logs the values actually achieved and adds comments and videos to the
exercises. The coach reviews the log entries, gives feedback and tracks the progress of results. The
application keeps the prescribed plan and the actual course of the workout separate.

Roles:

- **Coach** registers on their own, invites clients, creates plans, gives feedback and exports results.
- **Client** gets an account only by an invite from a coach and sees only their own data.
- The coach can also use the application as a client for their own training.

## Use Cases

| ID | Name | Actor |
|----|------|-------|
| [UC01](docs/use-cases/UC01.md) | Establishing collaboration | coach, client |
| [UC02](docs/use-cases/UC02.md) | Creating and editing a training plan | coach |
| [UC03](docs/use-cases/UC03.md) | Viewing the current workout | client |
| [UC04](docs/use-cases/UC04.md) | Logging workout progress | client, coach |
| [UC05](docs/use-cases/UC05.md) | Providing feedback to the client | coach |
| [UC06](docs/use-cases/UC06.md) | Viewing history and progress of results | client, coach |
| [UC07](docs/use-cases/UC07.md) | Exporting workout results | coach |
| [UC08](docs/use-cases/UC08.md) | Uploading an exercise video | client |
| [UC09](docs/use-cases/UC09.md) | Switching from coach mode to client mode | coach |
| [UC10](docs/use-cases/UC10.md) | User login | unauthenticated user |
| [UC11](docs/use-cases/UC11.md) | Creating a profile | unregistered user (coach) |

The scope of the application is defined by these use cases. Their full text, including the diagram, is in
[docs/use-cases/](docs/use-cases/README.md).

## Technologies

| Part | Technology |
|------|------------|
| Mobile application (iOS, Android) | Kotlin Multiplatform, Compose Multiplatform, Gradle |
| Backend | Kotlin, Spring Boot, REST API, Gradle |
| Database | PostgreSQL |

## Repository Structure

```text
backend/      backend (Kotlin, Spring Boot, Gradle) – own CI pipeline
mobile/       mobile application (Kotlin Multiplatform, Gradle) – own CI pipeline
docs/         design documentation (use cases, design)
specs/        specifications, plans and tasks of individual features
.specify/     spec-kit configuration, templates and the project constitution
```

The `backend/`, `mobile/` and `specs/` directories are created gradually as individual features are implemented.

## Development Process

Development follows the spec-driven development method using the
[spec-kit](https://github.com/github/spec-kit) tool. In `specs/`, each feature has a specification linked
to the use cases, a technical plan and a task list, and only then is the code written. The binding rules
of the project (separation of the plan from the actual data, personal data protection, testing, scope) are
described in the [constitution](.specify/memory/constitution.md).

All repository content (documentation, use cases, specifications, plans, tasks and code) is in
English. The use cases are English versions of those in the thesis, which is written in Czech.

The user interface is based on the design in Figma. An overview of screens, components and design tokens is
in [docs/design/figma-screens.md](docs/design/figma-screens.md).

## Development Environment

### Prerequisites

| Tool | Used for |
|------|----------|
| JDK 21 | backend and Gradle builds (Gradle Wrapper is included, no Gradle install needed) |
| Docker (Docker Desktop) | PostgreSQL and Mailpit; Testcontainers in backend tests |
| Android Studio with Android SDK and an emulator (API 26+) | Android app |
| Xcode with an iOS simulator runtime (macOS only) | iOS app |

Android Studio installs the SDK to `~/Library/Android/sdk` but does not add its tools to `PATH`.
Add them to `~/.zshrc` so that `adb` works in the terminal:

```bash
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$PATH:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator"
```

### 1. One-time setup

```bash
cp .env.example .env
```

Fill in the two values marked *required* in `.env`: `POSTGRES_PASSWORD` (any local password) and
`DEV_CLIENT_PASSWORD` (password of the prepared client test account, at least 8 characters).
`LOGIT_VIDEOS_SECRET` signs the playback links of exercise videos; without it the backend uses a
random key per run, so the links stop working after a restart. Uploaded videos are stored in
`LOGIT_VIDEOS_DIR` (`backend/videos/` locally, git-ignored).
The other values are ready for local development. `.env` is git-ignored and must never be
committed.

Android Studio creates `mobile/local.properties` with the SDK path when the `mobile/` project is
opened; alternatively create it with `sdk.dir=/Users/<you>/Library/Android/sdk`.

### 2. Start the database and the email catcher

```bash
docker compose up -d
```

- PostgreSQL listens on `localhost:5432`.
- Mailpit catches every email the backend sends; open http://localhost:8025 to read them.

### 3. Start the backend

```bash
cd backend
./gradlew bootRun --args='--spring.profiles.active=dev'
```

The API runs on http://localhost:8080. Liquibase creates the schema on start. The `dev` profile
creates the client test account from `DEV_CLIENT_EMAIL` / `DEV_CLIENT_PASSWORD` and loads the data
inserts in `db/changelog/data/`, e.g. the exercise library (Liquibase context `data`). Without the
`dev` profile only the schema runs and the exercise library stays empty; set
`LIQUIBASE_CONTEXTS=default,data` to load it elsewhere on purpose. In IntelliJ IDEA, run
`LogItApplication` with the active profile `dev` and the working directory `backend/`.

Check: `curl http://localhost:8080/api/v1/legal` returns the current Privacy Policy version.

### 4. Run the Android app

Start an emulator in Android Studio (Device Manager), then:

```bash
adb reverse tcp:8080 tcp:8080
cd mobile
./gradlew :androidApp:installDebug
```

`adb reverse` lets the app reach the backend as `localhost:8080`; it has to be repeated after
every emulator restart. Debug builds use `http://localhost:8080` (`logit.apiBaseUrl` in
`mobile/gradle.properties`). Alternatively open `mobile/` in Android Studio and run the
`androidApp` configuration.

### 5. Run the iOS app

```bash
open mobile/iosApp/iosApp.xcodeproj
```

Select an iPhone simulator and press Run. The first build compiles the shared Kotlin code through
Gradle and takes a few minutes. The simulator reaches the backend as `localhost` directly
(`API_BASE_URL` in `mobile/iosApp/Configuration/Config.xcconfig`).

### Trying it out

| Scenario | How |
|----------|-----|
| Coach signup | "I'm a coach" on the login screen; any new email |
| Client login | `DEV_CLIENT_EMAIL` / `DEV_CLIENT_PASSWORD` from `.env` |
| Password reset | "Forgot password?" → open the email in Mailpit → open its link in the emulator's or simulator's browser → "Open in LogIt" |
| Open a reset link directly | Android: `adb shell am start -a android.intent.action.VIEW -d "'logit://reset-password#token=<token>'"`; iOS: `xcrun simctl openurl booted "logit://reset-password#token=<token>"` |
| Logout | Profile tab → "Log out" |
| Invite a client | Log in as a coach → Clients tab → "+" → name and a new email → open the email in Mailpit |
| Activate an invited account | Open the invite link from Mailpit in the emulator's or simulator's browser → "Open in LogIt", or directly: `logit://invite#token=<token>` with the commands above; log out first or confirm the logout prompt |
| Expired invite | Expire open invites (SQL in [specs/002-client-invitation/quickstart.md](specs/002-client-invitation/quickstart.md)) → open the link → "Request new invite" → as the coach, "Resend" on Home or in Clients |

### Physical devices

- **Android phone over USB**: enable USB debugging, then `adb reverse tcp:8080 tcp:8080` and
  `./gradlew :androidApp:installDebug` as for the emulator.
- **iPhone or a phone without USB**: the backend must be reachable over HTTPS. Start the
  Cloudflare Tunnel (`CLOUDFLARE_TUNNEL_TOKEN` in `.env`, then
  `docker compose --profile tunnel up -d`), set `PUBLIC_BASE_URL` in `.env` to the tunnel URL and
  point the app to it: `-Plogit.apiBaseUrl=https://<host>` for Android, `API_BASE_URL` in
  `Config.xcconfig` for iOS (written as `https:/$()/<host>`). Running on an iPhone also requires
  `TEAM_ID` and `BUNDLE_ID` of the Apple Developer account in `Config.xcconfig`.

### Tests

```bash
cd backend && ./gradlew test            # unit, authorization and integration tests (needs Docker)
cd mobile && ./gradlew :shared:allTests # shared tests on the Android host and the iOS simulator
```

### Troubleshooting

| Problem | Fix |
|---------|-----|
| `adb: command not found` | Add the Android SDK tools to `PATH` (see Prerequisites) and open a new terminal |
| App shows "Can't connect" on the emulator | Run `adb reverse tcp:8080 tcp:8080` again and check that the backend is running |
| Backend cannot connect to PostgreSQL after changing `POSTGRES_PASSWORD` | The database keeps the first password; reset it with `docker compose down -v` (deletes local data) |
| Port 5432 or 8080 already in use | Stop the other PostgreSQL or application using it |
| No email in Mailpit | Check the backend log; password reset emails are sent only for active accounts |
| An invite link shows "Can't open your invite" | The backend is not reachable or runs an older build; restart it |

More validation scenarios are in
[specs/001-login-coach-signup/quickstart.md](specs/001-login-coach-signup/quickstart.md) and
[specs/002-client-invitation/quickstart.md](specs/002-client-invitation/quickstart.md).

## CI and Build Artifacts

The backend and the mobile app have separate GitHub Actions pipelines
(`.github/workflows/backend.yml`, `.github/workflows/mobile.yml`). Both run the tests and builds
on pull requests and on `main`; artifacts are published only from `main`.

| Artifact | Where | Tags / name |
|----------|-------|-------------|
| Backend Docker image | GitHub Container Registry, `ghcr.io/<owner>/logit-backend` | `latest` and `sha-<commit>` |
| Android debug APK | Actions → workflow run on `main` → Artifacts (kept for 14 days) | `logit-android-debug-main-<commit>` |
| Android release APK | GitHub release of a tag `v*` (`.github/workflows/release.yml`) | `LogIt-v<version>.apk` |

The image is built only after the backend tests pass. It contains no configuration; run it with
the environment variables from `.env.example`:

```bash
docker login ghcr.io            # GitHub username + personal access token with read:packages
docker run -p 8080:8080 --env-file .env -e DATABASE_URL=jdbc:postgresql://<db-host>:5432/logit \
  ghcr.io/<owner>/logit-backend:latest
```

To build the image locally: `docker build -f backend/Dockerfile -t logit-backend .` (from the
repository root). The debug APK points to `localhost:8080` unless the repository variables
`LOGIT_API_BASE_URL` and `LOGIT_APP_LINK_HOST` (Settings → Secrets and variables → Actions →
Variables) are set, e.g. to the Cloudflare Tunnel host. iOS builds are distributed through
TestFlight once the Apple Developer team is configured.

Releases (tags `v*`) deploy the backend to a Raspberry Pi behind a Cloudflare Tunnel and attach
the signed Android APK for the production backend to the GitHub release; see
[deploy/README.md](deploy/README.md).

## Status

The application is under development.
