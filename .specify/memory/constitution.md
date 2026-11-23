# LogIt Constitution

LogIt je mobilní aplikace (iOS + Android) pro osobní trenéry a jejich klienty: trenér sestavuje
vícetýdenní tréninkové bloky, klient zapisuje odcvičené tréninky, trenér dává zpětnou vazbu a
sleduje pokrok. Je praktickou částí bakalářské práce „Návrh a vývoj fitness aplikace pro trenéry
a jejich klienty“ (VŠE FIS).

## Core Principles

### I. Use-casy jsou zdroj pravdy

- Každá spec MUSÍ v úvodu uvést UC, které pokrývá (UC01–UC11), a převzít z nich hlavní,
  alternativní i chybové scénáře jako akceptační kritéria.
- Každá spec MUSÍ také uvést funkční (FP) a nefunkční (NP) požadavky z bakalářské práce
  (`docs/requirements.md`), které pokrývá, a přiřadit k nim své požadavky.
- Funkce, která nemá oporu v žádném UC, se NESMÍ specifikovat ani implementovat, dokud se UC
  nedoplní nebo neupraví.
- Pokud se při implementaci zjistí rozpor s UC, MUSÍ se opravit spec (případně UC), ne jen kód.

*Proč:* bakalářská práce potřebuje dohledatelnost požadavek → spec → kód → test.

### II. Plán a skutečnost jsou oddělená data

- Předepsaný plán (blok → týden → trénink → cvik → série, včetně supersérií, střídání, RPE
  a cílové váhy) a skutečně odcvičené hodnoty MUSÍ být v datovém modelu oddělené.
  Zápis tréninku NIKDY nepřepisuje plán.
- Výměna cviku, zápis trenérem za klienta a zahozený trénink MUSÍ být v datech explicitně
  označené.
- Minulé týdny a ukončené bloky jsou jen pro čtení (UC04).

*Proč:* porovnání plánu se skutečností je jádro hodnoty pro trenéra (UC04, UC05, UC06).

### III. Soukromí a oprávnění od návrhu

- Klient smí číst a měnit jen svá data. Trenér smí přistupovat jen k datům klientů,
  se kterými aktivně spolupracuje.
- Oprávnění se MUSÍ vynucovat na backendu u každého endpointu. Kontrola jen v UI nestačí.
- Každý endpoint, který vrací nebo mění uživatelská data, MUSÍ mít test, který ověří,
  že cizí uživatel přístup nedostane.
- Údaje z předtréninkového formuláře (spánek, bolest, stres, nemoc, alkohol, výživa) jsou
  zdravotní údaje (zvláštní kategorie podle GDPR). Sbírá se jen to, co je v UC, a tyto
  hodnoty se NESMÍ objevit v logách.
- Registrace trenéra vyžaduje souhlas s podmínkami a zpracováním osobních údajů (UC11).

### IV. Zapsaná data se neztratí

- Když selže uložení tréninku nebo nahrání videa, zadané hodnoty MUSÍ zůstat zachované
  a uživatel MUSÍ mít možnost akci zopakovat (UC04 8a, UC08 4a).
- Zápis série během tréninku MUSÍ jít jednou rukou; cílem je nejvýše dvě ťuknutí na sérii.

*Proč:* klient zapisuje v posilovně, často se slabým signálem a s činkou v ruce.

### V. UI podle Figmy

- Zdrojem designu je Figma soubor `R2OHWABmO6U76IdqiberzM`, stránka „App design v2“ (`125:9220`).
- Barvy, typografie a stíny MUSÍ pocházet z Figma tokenů (`accent/*`, `bg/*`, `text/*`,
  `status/*`, typografické styly `Redesign/*`, stíny `Redesign/Card`, `Redesign/Float`)
  převedených do jednoho Compose tématu. Hardcodované barvy a velikosti v obrazovkách jsou
  zakázané.
- Sémantika barev se dodržuje: Primary = pokrok, hotovo, hlavní akce; Secondary = teď, nové;
  Tertiary = méně důležitá metadata; Warning = brzy vyžaduje pozornost; Danger = destruktivní
  akce, prošlé.
- Komponenty v kódu odpovídají komponentám ve Figmě (Button, Tab bar, Set row,
  Exercise – collapsed, Alternate toggle, `icon/*`) a mají stejné varianty.
- Každá spec s UI MUSÍ odkazovat na konkrétní Figma frame (`node-id`). Hotová obrazovka se
  porovná se screenshotem frame.
- TODO(FONT): Figma používá SF Pro, který na Androidu nelze použít. Do rozhodnutí se použije
  systémové písmo platformy a velikosti podle stylů `Redesign/*`.

### VI. Jednoduché základy, detaily na vyžádání

- Výchozí obrazovka ukazuje jen informace potřebné pro aktuální krok (co dnes cvičit, co
  zapsat, na co odpovědět).
- Statistiky, historie a pokročilé volby jsou o úroveň níž (detail, rozbalení, další obrazovka).

*Proč:* vyplývá to přímo z vyhodnocení rozhovorů s trenéry a klienty.

### VII. Testy tam, kde se láme logika

- Povinné unit testy: validace bloku a supersérií (UC02 9a, 9b), střídání cviků v lichých
  a sudých kolech, výpočet plnění týdne a bloku, výpočet 1RM a osobních rekordů.
- Povinné autorizační testy podle principu III.
- UI test stačí pro hlavní průchod zápisu tréninku (UC04).
- Plné TDD se nevyžaduje. Testy se píšou spolu s kódem v rámci stejného úkolu.

*Proč:* testy míří tam, kde má chyba největší dopad: na doménová pravidla a ochranu dat.

### VIII. Nejdřív to, co se dá dodat

- Rozsah aplikace vymezuje use-case analýza (UC01–UC11). Implementovat cokoli nad její rámec
  je zakázané, i když to vypadá jako drobnost.
- Každá feature MUSÍ jít samostatně dodat a předvést od backendu po obrazovku.
- Pořadí: UC10/UC11 (přihlášení, registrace) → UC01 (pozvánka) → UC02 (tvorba bloku)
  → UC03/UC04 (zobrazení a zápis tréninku) → UC05/UC06 (zpětná vazba, pokrok)
  → UC07/UC08/UC09 (export, video, přepínání rolí).
- Hotová feature splňuje všechny principy této constitution. Další feature se nezačíná
  na úkor kvality té předchozí.

## Technická omezení

- **Repozitář:** monorepo `logit` s mobilní aplikací a backendem, každá část v samostatném
  adresáři (např. `mobile/`, `backend/`) s vlastním buildem a vlastní CI pipeline spouštěnou
  jen změnami v dané části.
- **Mobilní aplikace:** Kotlin Multiplatform a Compose Multiplatform. Doménová logika,
  síťová vrstva i UI jsou sdílené. Kód specifický pro platformu jen tam, kde to jinak nejde
  (sdílení souborů, výběr videa, notifikace).
- **Backend:** Kotlin, Spring Boot, PostgreSQL. Změny schématu jen přes verzované migrace.
- **Build:** backend i mobilní aplikace používají Gradle s Gradle Wrapperem, každá část má
  vlastní build. `gradle-wrapper.jar` je součástí repozitáře.
- **Rozhraní:** REST API. Kontrakt každé feature se popíše v `contracts/` jejího plánu dřív,
  než se začne implementovat klient.
- **Jazyk:** specifikace a plány česky; kód, identifikátory a commity anglicky; texty v UI
  anglicky jako ve Figmě a připravené na lokalizaci (Figma obsahuje volbu jazyka).
- **Osobní data z výzkumu:** rozhovory s respondenty se NESMÍ kopírovat do repozitáře.

## Obsah repozitáře

Do gitu se za žádných okolností NESMÍ dostat a v historii nesmí zůstat:

- **Citlivé údaje:** hesla, tokeny, API klíče, certifikáty a privátní klíče, keystory,
  `.env` soubory, `local.properties`, konfigurace s produkčními přístupy a osobní údaje.
- **Soubory s metadaty prostředí:** konfigurace IDE (`.idea/`, `*.iml`, `.vscode/`), soubory
  operačního systému (`.DS_Store`), výstupy buildu a cache (`build/`, `.gradle/`, `.kotlin/`)
  a sestavené artefakty (APK, AAB, IPA).

Pravidla:

- Vše výše uvedené MUSÍ být pokryto v `.gitignore`. Nový typ souboru se do `.gitignore` přidá
  dřív, než vznikne.
- Citlivé hodnoty se do aplikace dostávají jen přes proměnné prostředí nebo lokální soubory
  mimo git. V repozitáři smí být jen šablona bez hodnot (např. `.env.example`).
- Pokud se takový soubor do gitu dostane, MUSÍ se odstranit i z historie a uniklý přístupový
  údaj se MUSÍ zneplatnit a vyměnit.

## Vývojový proces

- Každá feature prochází spec-kit cyklem: `specify` → (`clarify`) → `plan` → `tasks`
  → `implement`. Spec a plán schvaluje autor práce před pokračováním.
- Plán MUSÍ obsahovat Constitution Check, který projde principy I–VIII. Odchylka se zapíše
  do tabulky Complexity Tracking s odůvodněním.
- Změna chování se nejdřív propíše do spec, potom do kódu.
- Commit, merge i push dělá jen autor práce, nebo AI s jeho výslovným souhlasem.

## Governance

- Constitution má přednost před ostatními postupy v projektu. Spec, plán i úkoly s ní MUSÍ
  být v souladu; `/speckit-analyze` hlásí rozpor jako kritický.
- Změnu provádí autor práce příkazem `/speckit-constitution` a zapíše ji do Sync Impact Report.
- Verzování: MAJOR pro odebrání nebo předefinování principu, MINOR pro nový princip nebo
  sekci, PATCH pro upřesnění formulací.

**Version**: 1.1.0 | **Ratified**: 2026-11-23 | **Last Amended**: 2026-11-23
