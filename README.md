# LogIt

Mobilní aplikace pro osobní trenéry a jejich klienty. Vzniká jako praktická část bakalářské práce
„Návrh a vývoj fitness aplikace pro trenéry a jejich klienty“ na Fakultě informatiky a statistiky
VŠE v Praze. Návrh vychází z přístupu Human-Centered Design (ISO 9241-210), z rozhovorů s trenéry
a klienty a z rešerše existujících řešení.

## O aplikaci

Trenér v aplikaci sestavuje vícetýdenní tréninkové bloky a přiřazuje je klientům. Klient podle
plánu cvičí, zapisuje skutečně odcvičené hodnoty a ke cvikům přidává komentáře a videa. Trenér
záznamy kontroluje, dává zpětnou vazbu a sleduje vývoj výsledků. Aplikace přitom drží odděleně
předepsaný plán a skutečný průběh tréninku.

Role:

- **Trenér** se registruje sám, zve klienty, tvoří plány, dává zpětnou vazbu a exportuje výsledky.
- **Klient** získá účet jen na pozvánku od trenéra a vidí pouze svá data.
- Trenér může aplikaci používat i jako klient pro vlastní trénink.

## Případy užití

| ID | Název | Aktér |
|----|-------|-------|
| [UC01](docs/use-cases/UC01.md) | Navázání spolupráce | trenér, klient |
| [UC02](docs/use-cases/UC02.md) | Vytvoření a úprava tréninkového plánu | trenér |
| [UC03](docs/use-cases/UC03.md) | Zobrazení aktuálního tréninku | klient |
| [UC04](docs/use-cases/UC04.md) | Zaznamenání průběhu tréninku | klient, trenér |
| [UC05](docs/use-cases/UC05.md) | Předání zpětné vazby klientovi | trenér |
| [UC06](docs/use-cases/UC06.md) | Prohlížení historie a vývoje výsledků | klient, trenér |
| [UC07](docs/use-cases/UC07.md) | Export tréninkových výsledků | trenér |
| [UC08](docs/use-cases/UC08.md) | Nahrání videa ke cviku | klient |
| [UC09](docs/use-cases/UC09.md) | Přepnutí z trenérského módu do klientského | trenér |
| [UC10](docs/use-cases/UC10.md) | Přihlášení uživatele | nepřihlášený uživatel |
| [UC11](docs/use-cases/UC11.md) | Založení profilu | neregistrovaný uživatel (trenér) |

Rozsah aplikace je vymezen těmito případy užití. Jejich úplné znění včetně diagramu je v
[docs/use-cases/](docs/use-cases/README.md).

## Technologie

| Část | Technologie |
|------|-------------|
| Mobilní aplikace (iOS, Android) | Kotlin Multiplatform, Compose Multiplatform, Gradle |
| Backend | Kotlin, Spring Boot, REST API, Gradle |
| Databáze | PostgreSQL |

## Struktura repozitáře

```text
backend/      backend (Kotlin, Spring Boot, Gradle) – vlastní CI pipeline
mobile/       mobilní aplikace (Kotlin Multiplatform, Gradle) – vlastní CI pipeline
docs/         návrhová dokumentace (případy užití, design)
specs/        specifikace, plány a úkoly jednotlivých funkcí
.specify/     konfigurace spec-kitu, šablony a constitution projektu
```

Adresáře `backend/`, `mobile/` a `specs/` vznikají postupně s implementací jednotlivých funkcí.

## Vývojový proces

Vývoj probíhá metodou spec-driven development s nástrojem
[spec-kit](https://github.com/github/spec-kit). Každá funkce má v `specs/` specifikaci navázanou
na případy užití, technický plán a seznam úkolů, ze kterých se teprve píše kód. Závazná pravidla
projektu (oddělení plánu od skutečnosti, ochrana osobních údajů, testování, rozsah) popisuje
[constitution](.specify/memory/constitution.md).

Uživatelské rozhraní vychází z návrhu ve Figmě. Přehled obrazovek, komponent a design tokenů je
v [docs/design/figma-screens.md](docs/design/figma-screens.md).

## Stav

Aplikace je ve vývoji.
