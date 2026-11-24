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

## Status

The application is under development.
