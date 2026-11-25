# Use Cases

Use cases of the LogIt application based on the analysis in the bachelor's thesis. They define the scope
of the application: each specification in `specs/` references the use cases it covers.

```mermaid
flowchart LR
    K["Client"]
    T["Coach"]
    NR["Unregistered user"]
    NP["Unauthenticated user"]

    subgraph APP["Fitness app"]
        UC01(["UC01 Establishing collaboration"])
        UC02(["UC02 Creating and editing a training plan"])
        UC03(["UC03 Viewing the current workout"])
        UC04(["UC04 Logging workout progress"])
        UC05(["UC05 Providing feedback to the client"])
        UC06(["UC06 Viewing history and progress of results"])
        UC07(["UC07 Exporting workout results"])
        UC08(["UC08 Uploading an exercise video"])
        UC09(["UC09 Switching from coach mode to client mode"])
        UC10(["UC10 User login"])
        UC11(["UC11 Creating a profile"])
    end

    K --- UC01 & UC03 & UC04 & UC06 & UC08
    T --- UC01 & UC02 & UC04 & UC05 & UC06 & UC07 & UC09
    NR --- UC11
    NP --- UC10
```

| ID | Name | Actor |
|----|------|-------|
| [UC01](UC01.md) | Establishing collaboration | coach, client |
| [UC02](UC02.md) | Creating and editing a training plan | coach |
| [UC03](UC03.md) | Viewing the current workout | client |
| [UC04](UC04.md) | Logging workout progress | client, coach |
| [UC05](UC05.md) | Providing feedback to the client | coach |
| [UC06](UC06.md) | Viewing history and progress of results | client, coach |
| [UC07](UC07.md) | Exporting workout results | coach |
| [UC08](UC08.md) | Uploading an exercise video | client |
| [UC09](UC09.md) | Switching from coach mode to client mode | coach |
| [UC10](UC10.md) | User login | unauthenticated user |
| [UC11](UC11.md) | Creating a profile | unregistered user (coach) |

Functionality moved to a later version is described in [deferred.md](deferred.md).

The source documents are in DOCX format outside the repository. When they change, these files must
be updated as well.
