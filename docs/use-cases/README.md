# Případy užití

Případy užití aplikace LogIt podle analýzy v bakalářské práci. Vymezují rozsah aplikace:
každá specifikace v `specs/` odkazuje na případy užití, které pokrývá.

```mermaid
flowchart LR
    K["Klient"]
    T["Trenér"]
    NR["Neregistrovaný uživatel"]
    NP["Nepřihlášený uživatel"]

    subgraph APP["Fitness aplikace"]
        UC01(["UC01 Navázání spolupráce"])
        UC02(["UC02 Vytvoření a úprava tréninkového plánu"])
        UC03(["UC03 Zobrazení aktuálního tréninku"])
        UC04(["UC04 Zaznamenání průběhu tréninku"])
        UC05(["UC05 Předání zpětné vazby klientovi"])
        UC06(["UC06 Prohlížení historie a vývoje výsledků"])
        UC07(["UC07 Export tréninkových výsledků"])
        UC08(["UC08 Nahrání videa ke cviku"])
        UC09(["UC09 Přepnutí z trenérského módu do klientského"])
        UC10(["UC10 Přihlášení uživatele"])
        UC11(["UC11 Založení profilu"])
    end

    K --- UC01 & UC03 & UC04 & UC06 & UC08
    T --- UC01 & UC02 & UC04 & UC05 & UC06 & UC07 & UC09
    NR --- UC11
    NP --- UC10
```

| ID | Název | Aktér |
|----|-------|-------|
| [UC01](UC01.md) | Navázání spolupráce | trenér, klient |
| [UC02](UC02.md) | Vytvoření a úprava tréninkového plánu | trenér |
| [UC03](UC03.md) | Zobrazení aktuálního tréninku | klient |
| [UC04](UC04.md) | Zaznamenání průběhu tréninku | klient, trenér |
| [UC05](UC05.md) | Předání zpětné vazby klientovi | trenér |
| [UC06](UC06.md) | Prohlížení historie a vývoje výsledků | klient, trenér |
| [UC07](UC07.md) | Export tréninkových výsledků | trenér |
| [UC08](UC08.md) | Nahrání videa ke cviku | klient |
| [UC09](UC09.md) | Přepnutí z trenérského módu do klientského | trenér |
| [UC10](UC10.md) | Přihlášení uživatele | nepřihlášený uživatel |
| [UC11](UC11.md) | Založení profilu | neregistrovaný uživatel (trenér) |

Zdrojové dokumenty jsou ve formátu DOCX mimo repozitář. Při jejich změně je potřeba aktualizovat
i tyto soubory.
