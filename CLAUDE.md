# CLAUDE.md

Pokyny pro Claude Code v repozitáři LogIt.

## Projekt

LogIt je mobilní aplikace (iOS + Android) pro osobní trenéry a jejich klienty, praktická část
bakalářské práce. Závazná pravidla projektu jsou v `.specify/memory/constitution.md`.
Dokumenty v repozitáři (constitution, spec, plány, úkoly) mohou číst vedoucí práce, oponent
a komise. Piš je věcně a bez interních poznámek.

## Jak se pracuje na features

- Každá feature jde přes spec-kit: `/speckit-specify` → (`/speckit-clarify`) → `/speckit-plan`
  → `/speckit-tasks` → `/speckit-implement`. Výstupy jsou v `specs/NNN-nazev/`.
- Pro návrh a plánování features NEPOUŽÍVEJ superpowers skilly `brainstorming`, `writing-plans`,
  `executing-plans` a `subagent-driven-development`; jejich roli tady plní spec-kit.
  Skilly na debugging, code review a ověření před dokončením použít můžeš.
- Šablony spec, plánu a úkolů jsou upravené v `.specify/templates/overrides/`. Původní šablony
  v `.specify/templates/` neměň.
- Rozsah vymezují use-casy UC01–UC11 v `docs/use-cases/`. Co v nich není, se neimplementuje.
- Když se chování změní během implementace, uprav nejdřív spec, potom kód.

## Figma

- Soubor `R2OHWABmO6U76IdqiberzM`, stránka **App design v2** (`125:9220`).
- Seznam obrazovek, komponent a tokenů s `node-id`: `docs/design/figma-screens.md`.
- Před `get_design_context` načti skill `figma-design-to-code`. Výstup z Figmy je referenční
  (React/Tailwind) a převádí se do Compose Multiplatform přes sdílené téma a komponenty
  v `designsystem/`, nikdy se nekopíruje.
- Barvy, typografie a stíny jen z tokenů. Když token nebo komponenta v kódu chybí, nejdřív
  ji přidej do design systému.
- Hotovou obrazovku porovnej se screenshotem frame (`get_screenshot`).

## Jazyk

- Spec, plány a úkoly česky; kód, identifikátory a commit zprávy anglicky.
- Texty v UI anglicky jako ve Figmě, připravené na lokalizaci.

## Git

- Před každým commitem, merge, rebase a tagem se zeptej autora.
- NIKDY nepushuj bez výslovného souhlasu autora. Před každým pushem se zeptej, i když předchozí
  push schválil; souhlas platí jen pro ten jeden push.

## Data

Rozhovory s respondenty z výzkumu obsahují osobní údaje. Nikdy je nekopíruj do repozitáře.
