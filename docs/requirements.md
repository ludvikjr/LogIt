# Požadavky systému

Funkční a nefunkční požadavky aplikace LogIt podle analýzy v bakalářské práci. Spolu s případy
užití v `docs/use-cases/` vymezují rozsah aplikace: každá specifikace v `specs/` uvádí požadavky,
které pokrývá, a přiřazuje k nim své vlastní požadavky (FR) a kritéria úspěchu (SC).

Sloupec „Zdroj“ odkazuje na kapitoly bakalářské práce, ze kterých požadavek vychází.

## Funkční požadavky

| ID | Požadavek | Zdroj | UC |
|----|-----------|-------|----|
| FP01 | Možnost založení účtu trenéra. Možnost získání účtu klienta pouze na základě pozvánky od trenéra. | kap. 4.2, rozhodnutí autora | UC01, UC11 |
| FP02 | Možnost pozvání nového klienta trenérem. | kap. 1 | UC01 |
| FP03 | Možnost přihlášení uživatele ke svému účtu a po přihlášení dostupnost funkcí své role. Možnost obnovení zapomenutého hesla. | kap. 5.2 (NP02) | UC10 |
| FP04 | Trenérovi musí být umožněno vytvořit klientovi vícetýdenní tréninkový plán složený z tréninků s cviky a předepsanými hodnotami série (opakování nebo jiná hodnota, RPE, cílová nebo maximální váha, poznámka), včetně supersérií. | kap. 1, 2 | UC02 |
| FP05 | Trenér musí mít možnost tréninkový plán kdykoli upravit a nový plán vytvořit úpravou kopie předchozího. | kap. 1, 2 | UC02 |
| FP06 | Klient bude moci v mobilním zařízení zobrazit trénink, který má podle plánu absolvovat. | kap. 2 | UC03 |
| FP07 | Klient má mít možnost zaznamenávání skutečně dosažených hodnot přímo k předepsanému tréninku. Zaznamenaný průběh nepřepisuje předepsaný plán. | kap. 2 | UC04 |
| FP08 | Klient bude moci během tréninku vyměnit cvik za jiný nebo požádat trenéra o změnu cviku v plánu. | kap. 2, 3 | UC04, UC05 |
| FP09 | Klientovi musí být umožněno před tréninkem vyplnit formulář (spánek, bolesti, další vlivy). Trenér má možnost vidět jeho odpovědi. | kap. 2, 3 | UC04, UC05 |
| FP10 | Trenér má možnost zaznamenat trénink za klienta. | kap. 1, 2 | UC04 |
| FP11 | Klient má možnost ke konkrétnímu cviku v tréninku připojit komentář, video a skutečné RPE. | kap. 2 | UC04, UC08 |
| FP12 | Trenér má přehled tréninků čekajících na kontrolu a má možnost klientovi předat zpětnou vazbu ke cvikům, videím i celému tréninku. | kap. 1, 2 | UC05 |
| FP13 | Klient i trenér musí mít umožněno zobrazit historii tréninků, plnění plánu a vývoj výsledků v jednotlivých cvicích. Trenér má možnost zobrazit si přehled nedávné aktivity svých klientů. | kap. 1, 2 | UC06 |
| FP14 | Trenér má možnost exportu výsledků klientů do souboru pro další zpracování. | kap. 2 | UC07 |
| FP15 | Trenér má umožněno aplikaci používat pro vlastní trénink podle vlastního plánu. | kap. 2, 4.2 (rozhodnutí autora) | UC09 |

## Nefunkční požadavky

Nefunkční požadavky jsou rozděleny podle charakteristik modelu kvality produktu ISO/IEC 25010:2023.
Požadavky vyplývající z ochrany osobních údajů tvoří samostatnou kategorii, protože nejde
o charakteristiku kvality produktu, ale o povinnosti stanovené nařízením GDPR.

| ID | Charakteristika | Požadavek | Zdroj |
|----|-----------------|-----------|-------|
| NP01 | Flexibilita | Aplikace je dostupná pro platformy iOS i Android se stejným rozsahem funkcí. | Cíle práce |
| NP02 | Zabezpečení | Klient má přístup pouze ke svým údajům. Trenér má přístup pouze k údajům klientů, se kterými spolupracuje. Oprávnění musí být ověřována na straně serveru, nikoli pouze v uživatelském rozhraní. | OWASP ASVS |
| NP03 | Zabezpečení | Hesla musí splňovat pravidla OWASP ASVS 5.0 úrovně L1: nejméně 8 znaků, povolená délka alespoň 64 znaků, kontrola proti seznamu nejčastěji používaných hesel a žádné povinné typy znaků. | OWASP ASVS |
| NP04 | Zabezpečení | Hesla se neukládají v čitelné podobě, ale pouze jako hash vytvořený algoritmem určeným pro ukládání hesel. Totéž platí pro přihlašovací tokeny a tokeny v odkazech. | OWASP Forgot Password Cheat Sheet; OWASP ASVS |
| NP05 | Zabezpečení | Přihlášení, obnova hesla ani omezení pokusů nesmí prozradit, zda k zadanému e-mailu existuje účet. Výjimkou je registrace, kde systém na obsazený e-mail upozorní (UC11). | OWASP ASVS; hodnoty stanovil autor |
| NP06 | Zabezpečení | Přihlášení vyprší po 30 dnech nečinnosti a končí odhlášením. Odkaz pro obnovení hesla platí 1 hodinu, pozvánka 7 dní. Oba jsou jednorázové a vydání nového odkazu zneplatní předchozí. | OWASP ASVS; NIST SP 800-63B-4; OWASP Forgot Password Cheat Sheet; hodnoty stanovil autor |
| NP07 | Zabezpečení | Veškerá komunikace mezi aplikací a serverem probíhá šifrovaně (HTTPS). Odpovědi obsahující osobní údaje se neukládají do mezipaměti. Přihlašovací údaje jsou v zařízení uloženy v zabezpečeném úložišti operačního systému. | OWASP ASVS; OWASP MASVS-STORAGE-1 |
| NP08 | Zabezpečení | Po pěti neúspěšných pokusech o přihlášení se stejným e-mailem během 15 minut systém další pokusy s tímto e-mailem na 15 minut odmítne, a to i se správným heslem. | OWASP ASVS; OWASP Forgot Password Cheat Sheet |
| NP09 | Zabezpečení | Videa jsou dostupná pouze klientovi a jeho trenérovi a nikdy nejsou zpřístupněna veřejným odkazem. Odkazy pro přehrání videa jsou časově omezené. | OWASP ASVS |
| NP10 | Ochrana osobních údajů | Údaje z předtréninkového formuláře, výška a váha jsou zdravotními údaji. Aplikace shromažďuje jen údaje nezbytné pro případy užití a zpracovává je pouze s výslovným souhlasem uživatele, který se uchovává spolu s verzí zásad ochrany osobních údajů. Zdravotní údaje se nesmí objevit v záznamech (v logu) aplikace. Nahraná videa neobsahují polohu ani jiná metadata záznamu. | GDPR; OWASP ASVS |
| NP11 | Ochrana osobních údajů | Videa se mažou 90 dní po kontrole trenérem, nebo 90 dní po uložení tréninku, pokud kontrolou neprošla. Videa nedokončeného tréninku se mažou po 24 hodinách. Nepřijatá pozvánka se i se jménem a e-mailem klienta smaže 30 dní po vypršení, pokud trenér neodešle novou. Záznamy o odeslaných e-mailech neobsahují obsah e-mailu ani odkaz a mažou se po 90 dnech, záznamy o neúspěšných pokusech o přihlášení po jednom dni. | GDPR; OWASP ASVS; lhůty stanovil autor |
| NP12 | Spolehlivost | Pokud se nepodaří uložit trénink nebo nahrát video, zadané hodnoty zůstanou zachovány a uživatel může akci zopakovat. | ISO/IEC 25010; rozhodnutí autora |
| NP13 | Schopnost interakce | Zaznamenání série během tréninku musí vyžadovat co nejmenší počet úkonů, nejvýše dvě klepnutí na sérii. | kap. 2 (zápis mezi sériemi); hodnotu stanovil autor |
| NP14 | Udržovatelnost | Doménová pravidla aplikace (validace tréninkového plánu, plnění týdnů a bloků, výpočet odhadovaného 1RM a osobních rekordů) a ověřování oprávnění u všech koncových bodů, které vracejí nebo mění údaje uživatelů, jsou pokryty automatickými testy. Hlavní průběh zaznamenání tréninku je ověřen testem uživatelského rozhraní. | rozhodnutí autora (navazuje na NP02) |

### Poznámky ke stanoveným hodnotám

- **NP05, NP08**: OWASP ASVS požaduje zdokumentovanou a implementovanou ochranu proti hádání hesel,
  konkrétní počet pokusů ani dobu blokace však nestanovuje. Hodnoty zablokují automatizované
  zkoušení hesel a uživatele, který se několikrát přepíše, omezí jen krátce. Blokace se počítá
  k zadanému e-mailu bez ohledu na to, zda k němu existuje účet, aby hlášení o blokaci neprozradilo,
  kdo aplikaci používá.
- **NP06**: OWASP ASVS ani OWASP Forgot Password Cheat Sheet konkrétní doby platnosti nestanovují.
  Hodnota 30 dní odpovídá horní hranici celkového limitu přihlášení, kterou pro nejnižší úroveň
  ověření doporučuje NIST SP 800-63B-4. Platnost odkazu pro obnovení hesla je krátká, aby se omezilo
  riziko jeho zneužití, ale ponechává uživateli dostatek času otevřít e-mail. Platnost pozvánky je
  delší, protože klient na ni nemusí reagovat ihned; hodnota 7 dní byla převzata z návrhu
  uživatelského rozhraní.
