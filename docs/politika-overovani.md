# Politika ověřování elektronických podpisů AnEP

**Analyzátor elektronických podpisů (AnEP) — politika ověřování podpisu**

==Verze 1.27== · stav ke dni ==27. 12. 2026== · ==AnEP 1.7.0==, knihovna DSS ==6.5.2==

## 1 Úvod

### 1.1 K čemu tento dokument je

Kvalifikované služby ověřování platnosti podpisů zveřejňují svou politiku ověřování — dokument, který říká, podle jakých pravidel o platnosti podpisu rozhodují. Dva různé ověřovatelé mohou o témž podpisu dojít k různým závěrům, a bez takového dokumentu nelze poznat, zda se jeden z nich mýlí, nebo zda jen každý uplatňuje jiné pravidlo.

AnEP není služba vytvářející důvěru a jeho výsledek nemá právní účinky výsledku kvalifikované služby. Právě proto ale má říct otevřeně, jak ověřuje: čtenář, který dostane od AnEP jiný závěr než od jiného nástroje, má mít možnost dohledat, v čem se postupy liší.

Dokument je stavěný jako politika ověřování podpisu ve smyslu ETSI TS 119 172-1 — popisuje postup ověřování krok po kroku podle ETSI EN 319 102-1 a vyjmenovává, kde se AnEP od výchozího nastavení knihovny DSS odchyluje. Nepopisuje provoz, personál ani odpovědnost poskytovatele; to jsou náležitosti politiky služby (ETSI TS 119 441), a ty u aplikace provozované uživatelem na vlastním počítači nemají předmět.

### 1.2 AnEP v kostce

- Ověřuje **lokálně**. Dokument ani jeho otisk nikam neodcházejí; po síti se stahují jen důvěryhodné seznamy, revokační informace (OCSP, CRL) a chybějící certifikáty vydavatelů.
- Ověřuje **podle ETSI EN 319 102-1** prostřednictvím knihovny DSS Evropské komise (verze ==6.5.2==), vždy až po úroveň dlouhodobého ověření s archivními daty.
- Důvěru odvozuje z **evropských důvěryhodných seznamů** (LOTL a národní seznamy) a z **vlastního úložiště certifikátů**, které spravuje uživatel.
- Ve dvou věcech je **mírnější než výchozí politika DSS**: nevyžaduje, aby podpis nesl deklarovaný čas podpisu (atribut signing-time), a nevyžaduje, aby tento čas ležel v době platnosti certifikátu. Obojí jen oznámí jako poznámku k výsledku.
- Čtyři další odchylky od standardů jsou **ústupky**, které si uživatel zapíná výslovně, vždy jen pro jedno ověření, a které se ve výsledku vykazují.
- Výsledek je jeden ze tří: **platný**, **neplatný**, nebo **neznámá platnost**. Neznámá platnost není neplatnost — znamená, že rozhodnutí nebylo možné učinit, a výsledek vždy říká proč.

## 2 Identifikace

| Položka | Hodnota |
|---|---|
| Název | Politika ověřování elektronických podpisů AnEP |
| Verze | ==1.27== ze dne ==27. 12. 2026== |
| Platí pro | ==AnEP 1.7.0 (repozitář signature-analyzer, značka v1.7.0)== |
| Navazující dokument | Politika uchovávání elektronických podpisů AnEP, verze ==1.27== |
| Ověřovací jádro | knihovna DSS (Digital Signature Service) ==6.5.2== Evropské komise |
| Postup ověřování | ETSI EN 319 102-1 V1.4.0 (2024-03) |
| Struktura dokumentu | ETSI TS 119 172-1 (politika ověřování podpisu) |
| Kryptografická omezení | výchozí politika DSS ==6.5.2== podle ETSI TS 119 312 |
| Identifikátor (OID) | nepřidělen |

Politika popisuje chování aplikace. Kde se aplikace změní, mění se i politika; každá verze uvádí, k jakému stavu aplikace se vztahuje. Co aplikace dělá s dokumentem, aby zůstal ověřitelný, popisuje samostatná Politika uchovávání elektronických podpisů AnEP; obě politiky se vydávají se shodným číslem verze a vztahují se k témuž stavu aplikace.

## 3 Model ověřování a vstupy

### 3.1 Model

EN 319 102-1 dělí ověřování na řídicí aplikaci (Driving Application, DA), která připraví vstupy a vyloží výsledek, a ověřovací aplikaci (Signature Validation Application, SVA), která podle politiky rozhodne. V AnEP je řídicí aplikací AnEP sám, ověřovací aplikací knihovna DSS s politikou podle této kapitoly a kapitoly 6. Celý dokument zpracovává SVA — AnEP nepracuje v rozděleném modelu, kdy se ověřovateli posílá jen otisk.

### 3.2 Vstupy

| Vstup | Popis |
|---|---|
| Podepsaný objekt | dokument s vloženým podpisem (PDF, kontejner ASiC, CMS/PKCS#7 s obsahem, XML, JSON) |
| Externí podpis | samostatný soubor podpisu (.p7s, .xml, …) předložený vedle podepsaného obsahu |
| Evidenční záznam | záznam podle RFC 4998 nebo RFC 6283 předložený vedle dokumentu |
| ==Obal== | ==kontejner ASiC, datová zpráva, obalující podpis nebo dokument PDF s přílohou, z něhož byl dokument předán k ověření tlačítkem „Ověřit v AnEP“; jeho časové razítko slouží jako důkaz existence (8.4)== |
| Čas ověření | aktuální čas, nebo okamžik zadaný uživatelem (viz 11.3) |
| Heslo | heslo k PDF, které jej bez hesla neotevře |
| Kotvy důvěry | důvěryhodné seznamy EU a vlastní úložiště certifikátů (kapitola 5) |
| Revokační údaje | vložené v podpisu, stažené on-line, z vlastního úložiště CRL (kapitola 7) |

Při ověřování externího podpisu se posuzuje jen externí podpis. Podpisy, které nese samo předložené PDF, se v tom případě neověřují; výsledek na ně upozorní.

## 4 Podporované formáty

| Formát | Úrovně | Poznámka |
|---|---|---|
| PAdES (PDF) | B-B, B-T, B-LT, B-LTA | včetně dokumentových časových razítek a slovníku DSS/VRI |
| PDF-NOT-ETSI a PKCS#7 v PDF (SubFilter adbe.pkcs7.*) | — | podpisy bez atributů, které vyžaduje PAdES; ověří se s ústupkem (11.2), jinak vyjdou s neznámou platností pro nesoulad formátu |
| adbe.x509.rsa_sha1 | — | DSS je nezpracuje; podpisovou hodnotu ověří AnEP sám, certifikát přes DSS se stejnými kotvami a revokačními zdroji |
| CAdES, CMS, PKCS#7 | B-B až B-LTA, starší úrovně (BES, T, C, X, XL, A) | včetně datových zpráv ISDS (.zfo) |
| XAdES | B-B až B-LTA, starší úrovně | |
| JAdES | B-B až B-LTA | |
| ==CB-AdES (podpis COSE)== | ==B-B až B-LTA== | ==ověřuje se od verze 6.5.1 knihovny DSS; podpis odloučený i obalující; uchovává se jako ostatní formáty AdES (politika uchovávání, 8.1)== |
| ASiC-S, ASiC-E (CAdES i XAdES) | B-B až B-LTA | včetně samostatných časových razítek a evidenčních záznamů uvnitř kontejneru |
| OpenDocument (ODF) | podle vloženého XAdES | ověřuje se jako kontejner ASiC s XAdES |
| Office Open XML (DOCX, XLSX, PPTX) | — | **neověřuje se**; AnEP jen přečte, co v podpisu stojí. DSS nezná transformaci, kterou OOXML ke krytí obsahu potřebuje |
| Samostatné časové razítko (RFC 3161) | — | ověří se jako samostatný prvek |
| Evidenční záznam (RFC 4998, RFC 6283) | — | jako doklad existence dat; viz 8.4 |

==Kontejner ASiC-S nese jeden podepsaný soubor a v META-INF jediný soubor s podpisy, který může obsahovat i více souběžných podpisů (ETSI EN 319 162-1, čl. 4.3.1 a 4.3.3.2 bod 4). AnEP ověřuje každý z těchto podpisů samostatně a ve výsledku je uvádí jako samostatné podpisy.==

==Kontejner, jehož obsah není jednoznačný, AnEP neověří: obsahuje-li archiv ZIP dvě položky téhož jména nebo se jeho soupis souborů liší od hlaviček u souborů samých, mohou různé programy z téhož kontejneru přečíst různý obsah. Knihovna DSS takový kontejner od verze 6.5.2 odmítá a aplikace to oznámí.==

PDF, jehož hlavička `%PDF-` nezačíná na prvním bajtu, ale do prvního kilobajtu, se ověří od hlavičky; bajty před ní nekryje žádný podpis a výsledek je uvede.

## 5 Kotvy důvěry

### 5.1 Důvěryhodné seznamy EU

Výchozím zdrojem důvěry je seznam důvěryhodných seznamů Evropské komise (LOTL, `https://ec.europa.eu/tools/lotl/eu-lotl.xml`) a národní důvěryhodné seznamy, na které odkazuje. Podpisový certifikát seznamu LOTL se bere z jeho vlastního obsahu (pivoty LOTL jsou podporované).

- Seznamy se ukládají do mezipaměti a aplikace z ní startuje; kontrola nových verzí na síti probíhá na pozadí při spuštění aplikace, u každého národního seznamu nejvýše jednou za 12 hodin, a kdykoli na pokyn uživatele. Přerušená kontrola (zavřením aplikace) při dalším spuštění naváže u seznamů, které ještě ověřeny nebyly. Údaj o době ověření se po dokončení kontroly či obnovy na pozadí hned překreslí.
- Kotvou je certifikát služby uvedené v seznamu. Doba, po kterou kotva platí, končí tam, kde seznam službě ukončil kladný stav (tzv. sunset). Za kladný stav se považují i služby uznané na národní úrovni (`recognisedatnationallevel`, `setbynationallaw`).
- Kvalifikovanost certifikátu, podpisu a časového razítka určuje DSS podle údajů seznamu (typ služby, stav, kvalifikátory) k rozhodnému okamžiku.
- Je-li síť nedostupná, ověřuje se z mezipaměti; aplikace uvádí, kdy své kopie seznamů naposledy ověřila u zdroje, a na vyžádání i naposledy vydaný národní seznam (zemi, pořadové číslo a datum vydání).
- U každého podpisu, pečeti a časového razítka aplikace uvádí, podle kterého národního seznamu se jeho certifikát posuzoval: zemi, pořadové číslo seznamu a datum jeho vydání. Tím je doloženo, z jakého stavu seznamu závěr vychází.

### 5.2 Vlastní úložiště certifikátů

Uživatel může do vlastního úložiště vložit certifikáty, kterým má aplikace důvěřovat navíc — typicky kořen interní nebo komerční certifikační autority. Úložiště se čte při každém ověření znovu, změna platí okamžitě. Podpis, jehož řetěz vede k takové kotvě, výsledek označí jako ověřený vůči vlastní kotvě. ==Kotva z vlastního úložiště nemá časové omezení: doba platnosti jejího certifikátu se neposuzuje a důvěra v ni trvá, dokud je v úložišti. Nerozhoduje ani to, zda podpis vznikl až po konci této doby. Certifikáty pod kotvou v řetězu se posuzují běžným způsobem, takže koncový certifikát po skončení platnosti bez důkazu existence kotva nezachrání. Je-li kotvou sám podpisový certifikát, neposuzuje se ani jeho doba platnosti, ani revokace. Je-li podpis prokázán až k okamžiku po konci platnosti kotvy, nebo je kotvou sám podpisový certifikát po konci platnosti, výsledek to uvede v poznámce; závěr ověření se tím nemění.==

Certifikáty tuzemských komerčních autorit má AnEP přibalené jako **doplňkový materiál** pro sestavení řetězu, ne jako kotvy: důvěru k nim zakládá teprve vložení do vlastního úložiště.

Stejně je přibalený kořenový certifikát „SignMaster CA“ (Software602 a.s.), pod nímž služba Podepsat.online vydává jednorázové certifikáty pro zaručené elektronické podpisy. Ve výchozím stavu kotvou není; vkládá jej jen uživatel, a to tlačítkem v okně vlastních důvěryhodných certifikátů. Identitu podepisující osoby služba neověřuje (je pouze deklarovaná a ověřená zprávou na zadaný e-mail a kódem v SMS), takže důvěra v tuto autoritu je rozhodnutím ověřovatele.

Stejně je přibalený kořenový certifikát „BankID Document Root CA“ (Bankovní identita, a.s.) služby BankID Sign, pod nímž vydávající autorita „BankID Document CA“ vydává certifikáty pro zaručené elektronické podpisy. Ani ten ve výchozím stavu kotvou není a vkládá jej jen uživatel. Identitu podepisující osoby služba ověřuje skrze její bankovní identitu u banky, kterou certifikát uvádí v položce O předmětu.

### 5.3 Zvláštní případy kotev

- Je-li kotvou sám podpisový certifikát (seznam jej vede jako identitu služby), neposuzuje se jeho doba platnosti ani revokace; platí, dokud je služba v kladném stavu.
- Kotvou bývá i koncový certifikát časového razítka (TSU). Pro posouzení se bere identita služby, ne první certifikát řetězu.

## 6 Základní stavební bloky

Ověřování probíhá podle EN 319 102-1, kap. 5.2 a 5.3, s politikou, kterou tvoří výchozí politika DSS ==6.5.2== s úpravami podle tabulky níže. Úpravy uvedené jako **trvalé** platí vždy; **ústupky** jen tehdy, když si je uživatel zapne (kapitola 11).

| Stavební blok (EN 319 102-1) | Realizace v AnEP | Odchylka od výchozí politiky DSS |
|---|---|---|
| Kontrola formátu (5.2.2) | DSS | ústupek: PDF-NOT-ETSI (11.2) |
| Identifikace podpisového certifikátu (5.2.3) | DSS; certifikát z podpisu, doplňkové certifikáty z AIA a přibaleného materiálu | žádná |
| Inicializace validačního kontextu (5.2.4) | DSS; kotvy podle kapitoly 5 | žádná |
| Kontrola čerstvosti revokačních dat (5.2.5) | neprovádí se (výchozí stav DSS) | žádná; viz 7.4 |
| Ověření certifikátu X.509 (5.2.6) | DSS; řetěz ke kotvě v modelu skořápky (6.2), revokace (kapitola 7) | ústupky: revokační údaje po expiraci, vydavatel revokace mimo platnost (11.2) |
| Kryptografické ověření (5.2.7) | DSS; u adbe.x509.rsa_sha1 AnEP | žádná |
| Ověření akceptace podpisu (5.2.8) | DSS | **trvalé:** deklarovaný čas (signing-time) se nevyžaduje; shoda deklarovaného času s platností certifikátu se nevyžaduje (6.1). Ústupky: SHA-1, PDF-NOT-ETSI |
| Prezentace výsledku (5.2.9) | AnEP (kapitola 12) | — |

### 6.1 Deklarovaný čas podpisu

Výchozí politika DSS požaduje, aby podpis nesl podepsaný atribut signing-time (u PAdES se za něj počítá i údaj `/M` ve slovníku podpisu) a aby tento čas ležel v době platnosti podpisového certifikátu. AnEP oba požadavky trvale snižuje na varování:

- Deklarovaný čas pochází z hodin počítače podepisujícího a nic nedokládá. O době vzniku podpisu rozhoduje časové razítko nebo jiný důkaz existence (kapitola 8).
- EN 319 102-1 deklarovaný čas potřebuje jen pro kontrolu zpoždění razítka (time-stamp delay, 5.5.3 krok 5), kterou výchozí politika DSS sama neprovádí.
- Kvalifikovaná služba NCA/I.CA QVerify deklarovaný čas podle své politiky ověřování nezpracovává vůbec.

Chybí-li atribut, je-li zapsán v podobě, kterou knihovna nepřečte (GeneralizedTime místo UTCTime, které RFC 5652 předepisuje pro roky 1950–2049), nebo leží-li deklarovaný čas mimo platnost certifikátu, výsledek to uvede jako poznámku: ověřovatelé postavení na výchozím nastavení DSS mohou takový podpis odmítnout.

### 6.2 Model ověření řetězu certifikátů

Řetěz certifikátů se ověřuje v **modelu skořápky** (shell model). Je to model výchozí politiky DSS ==6.5.2== (`<Model Value="SHELL"/>`); AnEP ho nemění a žádný ústupek ho nepřepíná. Stejně se ověřují i řetězy certifikátů TSA u časových razítek.

Modely se liší tím, k jakému okamžiku musí platit certifikáty autorit nad podpisovým certifikátem. Podpisový certifikát sám musí ve všech třech platit k rozhodnému okamžiku — k času ověření, nebo, dokládá-li důkaz existence dřívější vznik podpisu, k okamžiku tohoto důkazu (8.4).

| Model | Certifikáty autorit musí platit (být v době platnosti a nezneplatněné) |
|---|---|
| skořápky (shell) — AnEP | k rozhodnému okamžiku, stejně jako podpisový certifikát |
| řetězu (chain) | každý k okamžiku, kdy vydal certifikát pod sebou |
| hybridní (hybrid) | k okamžiku vydání podpisového certifikátu |

Vyprší-li nebo je-li zneplatněn certifikát autority až poté, co vydala podpisový certifikát, obstojí podpis v modelu skořápky jen tehdy, když jeho vznik dokládá důkaz existence z doby, kdy certifikát autority ještě platil (časové razítko, evidenční záznam). Bez něj vede ověření k neznámé platnosti, ačkoli v modelu řetězu nebo v hybridním modelu by podpis obstál. Certifikáty autorit obvykle platí déle než certifikáty, které vydaly, a podpisový certifikát musí k rozhodnému okamžiku platit v každém modelu; modely se proto v praxi rozcházejí zřídka, hlavně při zneplatnění certifikátu autority (například po kompromitaci jejího klíče). Ověřovatelé, kteří pracují v jiném modelu, mohou v takovém případě o témž podpisu dojít k jinému závěru.

## 7 Revokační informace

### 7.1 Zdroje a jejich pořadí

1. Revokační údaje vložené v podpisu nebo v dokumentu (slovník DSS/VRI u PDF, atributy CAdES a XAdES).
2. On-line: nejprve OCSP, potom CRL z distribučního bodu certifikátu. ==Spojení jdou přímo, nebo přes proxy podle nastavení aplikace (podle systému, zadaná, žádná); na to, který údaj se získá a jak se posoudí, to vliv nemá.== ==Server, který na žádost neodpověděl ani po delším čekání, se do ukončení aplikace znovu nezkouší a údaj od něj se při dalších ověřeních posoudí jako nedostupný; časové limity spojení se tím nemění. Obnova důvěryhodných seznamů a změna proxy v nastavení tuto paměť neuplatňují, resp. ji mažou.==
3. Vlastní úložiště CRL, je-li v něm nějaký seznam — jako poslední záchrana, když on-line zdroje k danému certifikátu nic použitelného nevrátí. Z uložených seznamů se vybere ten, který stav certifikátu v době jeho platnosti dokládá nejlépe. ==U dokumentu předaného k ověření z obalu (oddíl 8.4), kterému razítko obalu samo nestačilo, se ověření zopakuje a seznam z úložiště se vybírá k okamžiku razítka obalu; jinak by se u dokumentu bez vlastního razítka vybíral k času ověření a seznam z doby platnosti certifikátu by nemohl posloužit.==

### 7.2 Údaje vydané po expiraci certifikátu

RFC 5280 (3.3) dovoluje autoritě po expiraci certifikátu záznam o jeho revokaci ze seznamu odstranit. Seznam nebo odpověď vydané po expiraci proto o certifikátu nic průkazného neříkají:

- CRL vydaný po expiraci certifikátu, jehož rozšíření `expiredCertsOnCRL` chybí nebo je pozdější než konec platnosti certifikátu, se nepoužije vůbec.
- OCSP odpověď vydaná po expiraci certifikátu se nepoužije; jejím připuštěním je ústupek (11.2).
- Při ověření k zadanému okamžiku v minulosti (11.3) se připustí jen takový pozdější údaj, který revokaci **dokládá**; údaj hlásící „nerevokován“ se zahodí.

### 7.3 Vydavatel revokačního údaje

Certifikát vydavatele revokačního údaje (respondéra OCSP nebo vydavatele CRL) musí k rozhodnému okamžiku platit. Připuštění údaje od vydavatele mimo dobu platnosti je ústupkem (11.2).

### 7.4 Čerstvost

Čerstvost revokačních údajů se jako samostatné kritérium neposuzuje (výchozí stav DSS). EN 319 102-1 s ní pracuje jinak než jako s propouštěcí podmínkou: zastaralý údaj posouvá kontrolní okamžik do minulosti (posun času ověření, 5.6.2.2) a vyžádá si dřívější důkaz existence.

### 7.5 Který údaj rozhodl

Výsledek uvádí, který revokační údaj byl k rozhodnutí využit (odkud pochází a kdy byl vydán) a které další údaje dokument nese a proč využity nebyly.

## 8 Časová razítka a důkaz existence

### 8.1 Ověření razítka

Razítko se ověřuje podle RFC 3161 a stavebního bloku 5.4 EN 319 102-1: kryptografie, otisk, certifikát TSA s řetězem ke kotvě, revokace certifikátu TSA. Neplatné razítko se do dalšího postupu nepočítá jako důkaz existence, výsledek však uvede, proč neobstálo. Má-li prvek vedle něj jiné platné razítko, které důkaz existence nést může a vzniklo ještě za platnosti podpisového certifikátu, neobstálé razítko o výsledku nerozhoduje: výsledek ho uvede jako poznámku, ne jako důvod (12.2).

### 8.2 Kvalifikovanost služby a její vyřazení

Kvalifikovanost razítka se posuzuje k jeho nejstaršímu důkazu existence, ne k času, který razítko samo tvrdí. Razítko služby, které důvěryhodný seznam mezitím kladný stav odňal, výsledek vykáže; o tom, zda kotva platí, rozhoduje doba důvěry certifikátu, ne jen stav služby.

### 8.3 Dva režimy posuzování razítek

| Režim | Popis |
|---|---|
| podle standardů (výchozí) | razítko s expirovaným certifikátem TSA se uzná, je-li jeho platnost doložena dalším razítkem nebo je-li certifikát kotvou (EN 319 102-1) |
| podle platnosti certifikátů | razítko se uzná, jen dokud platí certifikát TSA; odpovídá praxi některých tuzemských ověřovatelů |

Druhý režim zapíná uživatel výslovně a platí jen pro jedno ověření.

### 8.4 Zdroje důkazu existence

Rozhodný okamžik (best-signature-time) určují v tomto pořadí důkazy, které existenci podpisu dokládají nejdříve:

1. platné podpisové časové razítko, dokumentové razítko a archivní razítka (řada razítek, kde každé další prodlužuje doklad toho předchozího);
2. evidenční záznam (RFC 4998, RFC 6283) předložený s dokumentem nebo uložený v kontejneru;
3. **pozdější podpis s platným razítkem, který tento podpis kryje** (u PDF podle rozsahu bajtů). EN 319 102-1 pro to má vstup „time indication for signature existence“ předávaný řídicí aplikací (tabulka 20, krok 5.5.4); AnEP jej předá DSS a ověření zopakuje. Výsledek takto odvozený důkaz uvede výslovně, protože jiní ověřovatelé tuto úvahu obvykle nedělají.
4. ==**platné časové razítko obalu, z něhož byl dokument předán k ověření**: dokument otevřený v prohlížeči obalu a předaný tlačítkem „Ověřit v AnEP“, jehož bajty razítko obalu kryje — u kontejneru ASiC razítko kontejneru (otiskem v manifestu) nebo razítko podpisu kontejneru, u obalujícího podpisu (CMS, XAdES, JAdES) razítko podpisu, jehož podepsaným obsahem dokument je, u datové zprávy kvalifikované časové razítko podání (otisk zprávy kryje i písemnosti), případně razítko pečeti připojené při stažení, a u přílohy PDF razítko té revize dokumentu, která přílohu už obsahuje. Leží-li obal sám v jiném obalu (například kontejner ASiC v datové zprávě), poslouží i razítko vnějšího obalu, protože kryje i vnitřní obal s dokumentem; razítko vnitřního obalu, které by samo už neobstálo, se posoudí s důkazem z vnějšího obalu a obstojí-li, poslouží jako důkaz i ono. Stejně se využije razítko externího (odloučeného) podpisu: dokument PDF předložený spolu s externím podpisem, který sám nese vlastní podpisy, lze odkazem na kartě Analýzy ověřit samostatně a razítko externího podpisu, jehož otisk dokument kryje, se mu předá jako důkaz. Z více takových razítek se použije nejstarší, které k platnému závěru vede. Jde o týž vstup EN 319 102-1 jako v bodě 3; razítko obalu se ověří spolu s archivními razítky, která ho drží v platnosti, a nepočítá se, pokud samo neobstálo. Důkaz se uplatní jen u podpisu, jehož platnost jinak zůstává neznámá, a jen u dokumentu vyjmutého z obalu přímo prohlížečem — tentýž dokument otevřený samostatně ho nemá. Výsledek ho uvede výslovně a upozorní, že uchovávat je třeba celý obal. Ani tento důkaz nezakryje revokaci: dokládá-li některý známý revokační údaj odvolání certifikátu před okamžikem důkazu, výsledek na to upozorní (12.2), i když se ověření podle standardů opřelo o starší údaj, který o odvolání neví.==

Bez jakéhokoli důkazu existence je rozhodným okamžikem čas ověření.

## 9 Validační procesy

Ověřuje se vždy nejvyšším procesem, tedy **procesem pro podpisy s archivními daty** (EN 319 102-1, 5.6), který v sobě obsahuje proces pro základní podpisy (5.3) i proces pro podpisy s časem a dlouhodobými validačními daty (5.5). Používají se stavební bloky ověření v minulosti (5.6.2.1, 5.6.2.4), posunu času ověření (5.6.2.2) a extrakce důkazu existence (5.6.2.3).

## 10 Kryptografická omezení

AnEP přebírá kryptografická omezení beze změny z výchozí politiky DSS ==6.5.2== (ETSI TS 119 312). Algoritmus se posuzuje k okamžiku, kdy je jeho použití doloženo; pozdější razítko se silnějším algoritmem může podpis se slabším algoritmem udržet.

Data v tabulce jsou okamžiky, od kterých ETSI TS 119 312 algoritmus za spolehlivý nepovažuje. Co ověření udělá s algoritmem použitým po takovém datu, záleží na tom, zda datum leží před poslední aktualizací kryptografické sady ve výchozí politice DSS (==1. 11. 2026==), nebo za ní:

- **datum před aktualizací** je zjištěná skutečnost — algoritmus ověření **zamítne**;
- **datum za aktualizací** je odhad do budoucna — algoritmus ověření nezamítne, jen k výsledku připojí **varování**, že se algoritmus už nepovažuje za spolehlivý.

Tak postupuje knihovna DSS ve výchozím nastavení a AnEP to nemění.

| Algoritmus | Nespolehlivý od | Po tomto datu |
|---|---|---|
| MD5 | 1. 8. 2004 | zamítnutí |
| SHA-1 | 1. 8. 2012 (ústupek 11.2 jej připustí) | zamítnutí |
| RIPEMD-160 | 1. 8. 2014 | zamítnutí |
| SHA-224 | 1. 1. 2029 | varování |
| SHA-256, SHA-384, SHA-512, SHA3-256/384/512 | bez omezení | — |
| SHA3-224, MD2 | nepřipouštějí se vůbec — ETSI TS 119 312 je neuvádí | zamítnutí |
| RSA, RSASSA-PSS 786–1 023 bitů | 1. 8. 2010 | zamítnutí |
| RSA, RSASSA-PSS 1 024–1 899 bitů | 1. 10. 2019 | zamítnutí |
| RSA, RSASSA-PSS 1 900–2 999 bitů | ==1. 1. 2029== | varování |
| RSA 3 000 bitů a více | 1. 1. 2035 | varování |
| RSASSA-PSS 3 000 bitů a více | bez omezení | — |
| ECDSA pod 224 bitů | 1. 8. 2012 | zamítnutí |
| ECDSA 224–255 bitů | 1. 10. 2021 | zamítnutí |
| ECDSA 256 bitů a více | bez omezení | — |

Nejvíc se to týká klíčů RSA o 2 048 bitech, nejrozšířenějších u podpisových certifikátů i u autorit časových razítek. ==Do verze 6.5.1 uváděla knihovna DSS u těchto klíčů datum 1. 1. 2027, verze 6.5.2 ho posunula na 1. 1. 2029. Ověřeno 27. 12. 2026: podpis úrovně LTA, který je takovým klíčem podepsaný a nese časové razítko s takovým klíčem, vyjde při ověření k 1. 3. 2029 jako platný, s varováním u podpisu i u razítka; při ověření k 1. 3. 2027 varování o algoritmu nemá. Platnost tedy 1. 1. 2029 nekončí.== Ověřovatelé, kteří uplatňují aktualizovanou kryptografickou sadu nebo vlastní, přísnější pravidla, ale mohou takový algoritmus po tomto datu odmítnout.

Klíče RSA kratší než 786 bitů a ECDSA kratší než 160 bitů se nepřipouštějí vůbec. MD5 a RIPEMD-160 nespraví žádný ústupek, a stejně tak SHA3-224: ta slabá není, jen ji standardy pro elektronické podpisy neuvádějí (od 4. 10. 2026 ji AnEP hlásí jako samostatný důvod).

Něco jiného je podpisový algoritmus, který knihovna DSS ==6.5.2== vůbec nezná — typicky postkvantové ML-DSA a SLH-DSA. Takový podpis AnEP nezamítne, ale ani nedokáže ověřit: stav jeho platnosti zůstane neznámý, bez ohledu na ústupky. Od 23. 12. 2026 to AnEP hlásí jako samostatný důvod, který algoritmus jmenuje.

## 11 Ústupky

### 11.1 Co je ústupek

Ústupek je odchylka od standardů, kterou si uživatel zapne výslovně, aby zjistil, zda by podpis obstál za mírnějších podmínek. Platí vždy **jen pro jedno ověření** — po dokončení ověření se politika vrátí do výchozího stavu. Ústupky se neukládají a nepřenášejí mezi spuštěními aplikace.

U výsledku dosaženého s ústupky AnEP změří, které z nich byly pro kladný výsledek rozhodující (opakovaným ověřením bez nich), a vyjmenuje je. Výsledek s ústupkem nikdy netvrdí, že ověření proběhlo podle standardů.

### 11.2 Přehled ústupků

| Ústupek | Co připouští | Úprava politiky DSS |
|---|---|---|
| Využij i revokační informace vydané po expiraci certifikátu | OCSP či CRL vydané po skončení platnosti certifikátu | RevocationHasInformationAboutCertificate → IGNORE, AcceptableRevocationDataFound a RevocationIssuerValidAtProductionTime → WARN |
| Využij i revokační informace od již expirovaného vydavatele | údaj, jehož vydavatel k rozhodnému okamžiku neplatil | RevocationIssuerNotExpired → WARN |
| Ignorovat zastaralost algoritmu SHA-1 | podpisy a certifikáty s SHA-1 | datum zastarání SHA-1 posunuto na 1. 1. 2099 |
| Ověřovat i podpisy ve formátu PDF-NOT-ETSI | podpisy PDF bez atributů vyžadovaných PAdES | MessageDigestOrSignedPropertiesPresent → WARN |

Volba „Ověřování podpisů a pečetí dle standardů“ vypne nebo zapne všechny čtyři najednou. Odkaz „Ověřit s ústupky podatelny katastru“ v posouzení vkladové listiny (12.5) zapne pro jedno opakované ověření tři z nich — všechny kromě SHA-1.

### 11.3 Ověření k zadanému okamžiku

Uživatel může ověřit k okamžiku v minulosti. Protože revokační údaj stažený dnes je vůči tehdejšímu certifikátu vždy vydaný po jeho expiraci, uděluje si zadaný okamžik ústupek z 7.2 sám, avšak **zúžený**: propustí jen údaj, který revokaci dokládá. Výsledek vždy uvede, že platí k zadanému okamžiku, ne k dnešku.

## 12 Výsledek ověření

### 12.1 Indikace

| Výsledek | Indikace EN 319 102-1 | Význam |
|---|---|---|
| Platný | TOTAL-PASSED | ověření bylo dokončeno a podpis obstál |
| Neplatný | TOTAL-FAILED | ověření bylo dokončeno a prokázalo vadu (porušená integrita, revokace před podpisem, …) |
| Neznámá platnost | INDETERMINATE | ověření nebylo možné dokončit; uvede se sub-indikace a důvody |

### 12.2 Vysvětlení výsledku

Výsledek se netváří jako konečný verdikt bez odůvodnění. K neplatnému a neznámému výsledku uvádí **důvody** — číslovaná, česky formulovaná zjištění, každé s popisem problému, technickým rozvedením a radou, co může pomoci. Důvody řadí od těch, které žádný ústupek nespraví, k těm, které ústupek spraví.

Důvody mají říkat, co výsledek skutečně drží. Proto se nálezy navzájem potlačují — silnější zjištění umlčí slabší, a rada, po které by se výsledek nezměnil, se nevydá. Neobstálé časové razítko se jako důvod uvede jen tehdy, když prvek nemá jiné platné razítko z doby platnosti podpisového certifikátu; jinak by zastínilo skutečnou příčinu výsledku, typicky chybějící revokační informace, u nichž ověření podle EN 319 102-1 ke zkoumání razítek vůbec nedojde.

Ke každému výsledku pak uvádí **průběh ověřování** (k jakému okamžiku se ověřovalo, o co se rozhodný okamžik opřel, který revokační údaj rozhodl) a **poznámky k výsledku** — výhrady, které verdikt nemění, ale čtenář je potřebuje znát, například že jiní ověřovatelé mohou podpis odmítnout kvůli deklarovanému času (6.1), že kvalifikovanost razítka stojí na službě s odňatým stavem, nebo že důkaz existence byl odvozen z pozdějšího podpisu.

### 12.3 Právní kvalifikace

Druh podpisu se uvádí podle nařízení eIDAS (kvalifikovaný elektronický podpis, zaručený podpis založený na kvalifikovaném certifikátu, …) a podle zákona č. 297/2016 Sb. (uznávaný elektronický podpis, uznávaná elektronická pečeť).

U uznávaného elektronického podpisu se uvádí, zda může mít účinky úředně ověřeného podpisu podle § 6 odst. 2 zákona č. 12/2020 Sb. Že je má, se uvádí jen tehdy, když kvalifikovaný certifikát nese zapsaný osobní doklad držitele. Doklad se čte z atributu serialNumber předmětu certifikátu podle registračních schémat ETSI EN 319 412-1 čl. 5.1.3, a to jen ze dvou: `IDCCZ-` (občanský průkaz) a `PASCZ-` (cestovní pas). Jiné hodnoty se uvádějí jako identifikátor držitele bez výkladu.

==U platného kvalifikovaného či uznávaného elektronického podpisu se uvádí, že postačuje pro podání (úkon fyzické osoby) vůči orgánu veřejné moci v elektronické podobě podle § 6 zákona č. 297/2016 Sb.; u platné kvalifikované či uznávané elektronické pečeti obdobně pro úkon právnické osoby podle § 9 téhož zákona. Nejde-li o podpis dokumentu ve formátu PDF, připojí se upozornění, že většina orgánů veřejné moci přijímá elektronicky podepsaná podání jen ve formátu PDF. U platného zaručeného elektronického podpisu se naopak uvádí, že pro podání vůči orgánu veřejné moci podle § 6 téhož zákona nepostačuje.==

==Je-li prvek neplatný pro **porušení integrity** (podepsaný obsah se po podpisu změnil), druh se zachová a označí jako neplatný — například „neplatný kvalifikovaný elektronický podpis“ nebo „neplatná uznávaná elektronická pečeť“. Výklad dodá, že podpis současný obsah dokumentu nekryje, a proto se k podpisu na dokumentu v této podobě neváží účinky, které by jinak měl podle nařízení eIDAS a zákona č. 297/2016 Sb. U jiných příčin neplatnosti se druh uvádí jako dosud.==

Předmět certifikátu může nést **více atributů serialNumber** — například číslo dokladu a vedle něj klientské číslo vydavatele. Posuzují se všechny, nikoli jen první; nese-li certifikát dokladů více, uvedou se všechny.

### 12.4 Protokoly

K výsledku jsou k dispozici protokoly knihovny DSS (zjednodušený, podrobný, diagnostická data, protokol podle ETSI TS 119 102-2) a protokol AnEP ve formátu PDF/A-2b. Výsledek AnEP není opatřen podpisem ani pečetí — AnEP není kvalifikovanou službou a jeho výsledek je podkladem, ne potvrzením.

### 12.5 Posouzení dokumentu jako vkladové listiny

V expertním módu AnEP u každého dokumentu PDF s vnitřními podpisy posoudí, zda splňuje technické požadavky ČÚZK na elektronickou vkladovou listinu: formát PDF, nejde o prostý sken, podpisy jsou platné a založené na kvalifikovaném certifikátu, certifikáty jsou v dokumentu, pravost podpisu je prokázána (IK MPSV či číslo osobního dokladu v certifikátu; zápis v registru obyvatel a úřední ověření AnEP posoudit nedokáže) a po posledním podpisu je platné kvalifikované časové razítko. Pečeti a značky se neposuzují. Výsledek zní „splňuje“, „nesplňuje“, nebo „nelze posoudit“.

Posouzení platnosti podpisů vychází z informace podatelny katastru (říjen 2026): podatelna ověřuje nejprve podle standardů bez ústupků, a když podpis neobstojí, může jej ověřit ještě službou SecuSign Validation, a využít tak i její vlastní zásobu revokačních informací. Odtud plyne:

- Podpis platný s ústupky z 11.2 **kromě SHA-1** požadavek splňuje.
- Podpis platný jen díky ústupku pro SHA-1 i podpis, jehož platnost je neznámá kvůli SHA-1 (důvod 15), požadavek **nesplňuje** — podatelna SHA-1 nepřijímá.
- Podpis **neznámé platnosti** vede k výsledku „nelze posoudit“. Neproběhlo-li ještě ověření s ústupky podatelny, AnEP je doporučí; proběhlo-li a platnost zůstala neznámá kvůli revokačním informacím, upozorní, že podatelna může mít k dispozici vlastní zásobu revokačních informací služby, kterou využívá.
- Podpis platný jen s ústupky, který potřebuje časové razítko a nemá žádné, jehož certifikát by ještě platil, vede k výsledku „nelze posoudit“: ověřovatel, který posuzuje razítka podle platnosti certifikátů (druhý režim v 8.3), takové razítko uznat nemusí.
- U podpisu v nereferenčním formátu AnEP upozorní, že podatelna takové podpisy zatím přijímá, ale chystá se jejich přijímání omezit; na výsledek to vliv nemá.

Posouzení je odhadem na základě výsledku ověření, ne rozhodnutím podatelny; věcný obsah dokumentu ani to, zda jej podepsali všichni účastníci, AnEP neposuzuje.

### 12.6 Změny dokumentu PDF po podpisu

Podpis v PDF nekryje celý soubor, nýbrž tu jeho podobu (revizi), která existovala v okamžiku podpisu. Co přibylo přírůstkovou aktualizací potom, kryté není. AnEP přebírá posouzení takových změn z výchozí politiky DSS 6.5.1 beze změny:

| Změna po podpisu | Úroveň v politice DSS | Dopad na verdikt |
|---|---|---|
| přidání či odebrání stránky (`PdfPageDifference`) | FAIL | podpis neobstojí |
| změna obsahu stránky (`PdfVisualDifference`) | WARN | verdikt se nemění, jen varování |
| zásah do formulářových a podpisových polí, anotací, nedefinované změny | WARN | verdikt se nemění, jen varování |

Změnu obsahu stránky — tedy to, že čtenář dnes vidí něco jiného, než co bylo podepsáno — AnEP přesto výslovně vykazuje, protože podpis platný podle verdiktu se pak týká jiné podoby dokumentu, než jakou má čtenář před sebou:

- v **Zjednodušeném přehledu** jedním řádkem s čísly dotčených stran;
- v **Rozšířeném přehledu** samostatným blokem nad kartami prvků, který uvede dotčené strany a nabídne náhled dokumentu v podobě kryté podpisem i v dnešní podobě.

Jiné validátory mohou takovou změnu hodnotit jinak, například neplatností podpisů a časových razítek nebo neznámým stavem jejich platnosti.

Byla-li za posledním podpisem či razítkem **vyplněna pole formuláře** nebo přibyly či se změnily **anotace, které jsou na stránce vidět** (poznámky, razítka, zvýraznění a podobně), AnEP to zjišťuje vlastním porovnáním podoby kryté podpisem s dnešní podobou. Výchozí politika DSS 6.5.1 takové změny ve vizuálním porovnání stránek nezachytí, protože dnešní podobu porovnává bez anotací přidaných či změněných po podpisu — a vzhled vyplněného pole je také anotace. Verdikt se tím nemění a nejde o varování: formát PDF takové doplnění po podpisu dovoluje a u formulářů podepsaných ještě nevyplněných či u poznámek příjemce je obvyklé. Doplněné hodnoty a anotace ale podpis nekryje, a proto je AnEP vykazuje:

- v **Zjednodušeném přehledu** jedním řádkem bez varovného zabarvení;
- v **Rozšířeném přehledu** samostatným blokem nad kartami prvků, který vyjmenuje vyplněná pole a anotace s čísly stran a nabídne náhled dokumentu v podobě kryté podpisem i v dnešní podobě.

Blok také uvede, zda podepisující změny po podpisu omezil — certifikačním podpisem, zámkem celého dokumentu, nebo zámkem vybraných polí — a zda se doplnění do povoleného vešlo. Certifikační podpis či zámek se stupněm 1 nedovoluje žádné takové doplnění, se stupněm 2 vyplnění formuláře, ale ne anotace, se stupněm 3 obojí; zámek polí nedovoluje vyplnit pole, která zamyká. Překračuje-li doplnění povolené, výchozí politika DSS 6.5.1 to uvede jen jako připomínku a verdikt nemění; AnEP verdikt také nemění (podepsaná data porušena nejsou), ale blok v Rozšířeném přehledu má varovné zabarvení a Zjednodušený přehled na něj upozorní varovným řádkem. Jiné validátory mohou podpis v takovém případě označit za neplatný. Změny anotací, které na stránce vidět nejsou (například odkazy), se uvádějí jen v Analýze.

Proběhlo-li takové vyplnění či doplnění anotací **mezi dvěma podpisy** (nebo mezi podpisem a časovým razítkem), uvede to karta dřívějšího podpisu: co bylo doplněno, že je tento podpis nekryje a který pozdější prvek je kryje. Kryje-li je jen časové razítko, karta dodá, že razítko dokládá okamžik, nejpozději kdy doplnění existovalo, nikoli kdo je provedl. Náhled dokumentu nabídne i podobu krytou dřívějším podpisem.

Přibyla-li za posledním podpisem či razítkem jen validační data nebo jiné rozšíření dokumentu, obsah se nemění; AnEP to uvede v expertním módu jako informaci, že přibylé údaje nekryje žádný podpis ani razítko.

### 12.7 Prohlížení podpisové struktury (Inspektor)

V expertním módu nabízí AnEP v záložce Detailní rozbor **Inspektor** — prohlížeč podpisové struktury dokumentu PDF, podpisu CAdES, kontejneru ASiC a podpisu XAdES a JAdES. Ukazuje strukturu tak, jak je v souboru uložena: podpisy a pečetě, časová razítka včetně razítek vnořených v podpisech, u PDF slovník `/DSS`, záznamy `/VRI` a revize dokumentu s podobou `/DSS` v každé z nich, u podpisů jejich atributy či vlastnosti, certifikáty, seznamy CRL a odpovědi OCSP.

Inspektor čte soubor nezávisle na ověřování a o výsledku ověření **nerozhoduje** — jeho zjištění do verdiktu, důvodů ani poznámek k výsledku nevstupují. Přepočítává jen to, co lze zjistit bez politiky ověřování:

- otisk podepsaných dat (atribut message-digest nad rozsahem `/ByteRange` či nad podepsaným souborem, odkazy podpisu XAdES, oddělená data podpisu JAdES),
- otisk v časovém razítku podpisu a razítku obsahu,
- otisk podpisového certifikátu uvedený v podpisu,
- strukturní souvislosti: ke kterému podpisu patří záznam VRI, ve které revizi přibyla položka `/DSS`, zda rozsah podpisu končí na konci revize.

Kryptografickou platnost podpisů, řetězy certifikátů ani stav revokace neposuzuje; to je věcí ověřování podle této politiky. U prvků, které se podaří spárovat s výsledkem ověření, uvádí odděleně od zjištění o souboru, jak s nimi ověřování naložilo: výsledek podpisu či razítka, roli certifikátu v řetězu a který revokační údaj rozhodl, nebyl přijat nebo nebyl použit.

### 12.8 Podpis kódu u programů

Program pro Windows (spustitelný soubor .exe či .dll a instalační balíček .msi) může nést podpis kódu podle technologie Authenticode. Není to elektronický podpis dokumentu ve smyslu eIDAS a AnEP ho neposuzuje podle této politiky: nevyhodnocuje kvalifikovanost ani právní kvalifikaci a výsledek neuvádí v kartě Analýzy, nýbrž v prohlížeči kontejnerů. Postup je tento:

- **Integrita** — AnEP přepočte otisk souboru a porovná ho s podepsaným. U souboru PE se hašuje celý soubor kromě pole CheckSum, položky tabulky certifikátů a tabulky samotné; u balíčku MSI obsah všech proudů složeného dokumentu v pořadí podle jména a s předotiskem metadat (MsiDigitalSignatureEx). Postup pro MSI Microsoft nezveřejnil; AnEP ho přebírá z nástroje osslsigncode.
- **Matematika podpisu a razítka** — podpis se ověří klíčem certifikátu podepisujícího; časové razítko (RFC 3161 i starší protipodpis Authenticode) musí krýt hodnotu podpisu a jeho podpis musí sedět. Protipodpis, který podepisuje holý otisk bez struktury DigestInfo (razítka Symantec a VeriSign), se uzná jen při přesné shodě otisku.
- **Kotvy důvěry** — kořeny z úložiště důvěryhodných certifikátů Windows na počítači, kde AnEP běží; certifikáty pro podpis kódu se k důvěryhodným seznamům EU neváží. Na jiném systému se certifikát neověří a výsledek to uvede. AnEP vidí jen kořeny v počítači nainstalované, ne ty, které by si Windows dotáhly až při první potřebě, ani omezení účelu, která Windows u kořenů evidují; výsledek proto může záviset na počítači.
- **Certifikát** — řetěz ke kotvě a revokaci ověřuje knihovna DSS k okamžiku ověření, revokační informace přednostně z CRL. Účel certifikátu musí odpovídat (podepisování kódu, u razítka časová razítka). Platné časové razítko je důkazem existence: certifikát, který vypršel nebo byl zneplatněn až po čase razítka, obstojí.
- **Údaje vydané po expiraci** — na rozdíl od oddílu 7.2 se revokační údaj vydaný po expiraci certifikátu pro podpis kódu přijme, je-li vydán do 10 let od expirace: Baseline Requirements for Code Signing (CA/B Forum, verze 3.11.0, oddíly 7.2 a 4.10.1) ukládají autoritám vést zneplatněné certifikáty v CRL i v odpovědích OCSP nejméně po tuto dobu. Pozdější údaj o zneplatnění nevypovídá a výsledek je „nelze rozhodnout“.
- **Kryptografická omezení** — podle výchozí politiky DSS (oddíl 10); řetěz se SHA-1 tedy vede k výsledku „nelze rozhodnout“, ačkoli Windows takové starší řetězy u razítek dosud přijímají.

Celkový verdikt je **platný**, obstojí-li integrita, matematika podpisu, certifikát podepisujícího a (je-li razítko) razítko i certifikát jeho autority; **neplatný**, neobstojí-li kterákoli z nich; jinak **nelze rozhodnout**. Bez razítka se certifikát posuzuje k okamžiku ověření.

==**Oficiální sestavení AnEP.** Od verze 1.1.0 nese instalátor i spustitelný soubor AnEP podpis kódu autora aplikace. Je-li program podepsán certifikátem, který AnEP zná jako certifikát svého autora, a podpis je platný, AnEP uvede, že jde o oficiální sestavení. Rozhoduje otisk certifikátu, ne jméno v něm: předmět certifikátu pro podpis kódu nenese jedinečný identifikátor osoby. Je-li program platně podepsán certifikátem se jménem autora od téže certifikační autority, který AnEP nezná (například obnoveným certifikátem, který starší verze AnEP ještě nezná), uvede to jen jako náznak a zobrazí otisk certifikátu k porovnání se stránkou aplikace. Program, který se podle jména souboru vydává za AnEP, ale je nepodepsaný, podepsaný někým jiným nebo s neplatným podpisem, AnEP označí jako neoficiální. Na celkový verdikt podpisu kódu to nemá vliv.==

### 12.9 ==Elektronické autorizační razítko==

==U podpisu, jehož certifikát nese v organizační jednotce (OU) označení „Elektronické autorizační razítko“ (vydávají je Česká komora architektů a Česká komora autorizovaných inženýrů a techniků činných ve výstavbě), AnEP posoudí požadavky § 13 odst. 3 písm. b) zákona č. 360/1992 Sb.:==

- ==podpis je platný kvalifikovaný elektronický podpis,==
- ==je opatřen kvalifikovaným elektronickým časovým razítkem,==
- ==certifikát uvádí jméno autorizované osoby, číslo, pod nímž je zapsána v seznamu autorizovaných osob (druhá položka OU), obor, popřípadě specializaci (položka title), a označení Komory (položka O).==

==U každého údaje se uvede hodnota z certifikátu, nebo že chybí. U čísla autorizace AnEP upozorní na neobvyklý tvar (u ČKA mívá pět číslic, u ČKAIT sedm); na výsledek ověření podpisu to vliv nemá. Posouzení vychází z výsledku ověření a z údajů certifikátu; zda je osoba v seznamu autorizovaných osob skutečně zapsána a zda autorizace trvá, AnEP neověřuje.==

==Zákon ani pravidla komor neurčují, ve kterých položkách certifikátu mají tyto údaje být. Rozložení odpovídá profilu kvalifikovaného certifikátu pro elektronický podpis, který vydává Česká pošta (PostSignum) a v němž je zákazníkem Komora: položka O a organizationIdentifier nesou název a IČO zákazníka, povinná položka OU číslo žadatele u zákazníka (zde číslo autorizace), nepovinná položka OU rozlišující organizační jednotku (zde označení „Elektronické autorizační razítko“) a položka title funkci žadatele (zde obor či specializaci) – Certifikační politika PostSignum QCA, Kvalifikované certifikáty pro elektronický podpis, verze 2.1.5, kapitola 7.1, tabulka 2. Samotné označení „Elektronické autorizační razítko“ žádný zveřejněný dokument nestanoví; AnEP je převzal z certifikátů, které komory vydávají.==

==Samostatná část bloku posuzuje dokument jako takový: má jít o dokument PDF v archivním formátu PDF/A-3, který není uzamčen pro přidávání dalších podpisů či pečetí. Uvede se, ke kterému profilu PDF/A se dokument hlásí, a výsledek ověření shody s tímto profilem validátorem veraPDF, protože deklarace a skutečný stav dokumentu se mohou rozcházet. Uzamčení se posuzuje podle certifikačního podpisu i podle zámku podpisového pole, který další změny zakazuje. Na posouzení požadavků § 13 odst. 3 písm. b) tato část vliv nemá.==

==Blok končí odhadem, do kdy lze platnost podpisu ověřit postupem podle standardů, bez jakýchkoli ústupků (i když jsou pro ověření zapnuté), a co tuto lhůtu určuje. Odhad je týž jako odhad pro validátory ověřující podle standardů podle kapitoly 5 politiky uchovávání. U podpisu, který se jako platný ověřit nepodařilo, blok odkazuje na zjištěné důvody, proč tomu tak je.==

## 13 Omezení podle ETSI TS 119 172-1

Tabulka uvádí, jak AnEP naplňuje omezení podle přílohy A.4.2.1 (tabulka A.2) a přílohy C normy ETSI TS 119 172-1.

| Omezení | Hodnota v AnEP |
|---|---|
| (m)1.1 SetOfTrustAnchors | důvěryhodné seznamy EU (LOTL a národní) a vlastní úložiště certifikátů; doba důvěry podle stavu služby (kapitola 5) |
| (m)1.2 CertificationPath | sestavuje se z certifikátů v podpisu a dokumentu, z AIA a z přibaleného doplňkového materiálu |
| (m)1.3–1.10 počáteční parametry RFC 5280 6.1.1 | neuplatňují se (výchozí hodnoty) |
| (m)2.1 RevocationCheckingConstraints | eitherCheck — OCSP nebo CRL (kapitola 7) |
| (m)2.2 RevocationFreshnessConstraints | neuplatňují se (7.4) |
| (m)2.3 RevocationInfoOnExpiredCerts | údaj po expiraci jen s rozšířením expiredCertsOnCRL dřívějším než konec platnosti certifikátu (7.2) |
| (m)3 LoAOnTSPPractices | neuplatňuje se |
| a) EUQualifiedCertificateRequired | ne — kvalifikovanost se vyhodnotí a uvede, nevyžaduje se |
| b) EUQualifiedCertificateSigRequired, c) EUQualifiedCertificateSealRequired | ne — vyhodnotí se a uvede |
| d) EUSSCDRequired, g) EUQSigCDRequired, h) EUQSealCDRequired | ne — vyhodnotí se a uvede |
| e) EUAdESigRequired, f) EUAdESealRequired | ne — vyhodnotí se a uvede |

## 14 Srovnání s jinými ověřovateli

Pro orientaci, proč mohou různé nástroje dojít k různým závěrům. Údaje o ostatních ověřovatelích pocházejí z jejich zveřejněných politik a z pozorování, ne z jejich zdrojového kódu.

| Pravidlo | AnEP | SecuSign Validation (Software602) | QVerify (I.CA, NCA) |
|---|---|---|---|
| Ověřovací jádro | DSS ==6.5.2== | vlastní | vlastní knihovny I.CA |
| Dostupnost | aplikace pro kohokoli | veřejná služba | jen na smlouvu |
| Deklarovaný čas (signing-time) | nevyžaduje, jen poznámka | čte i nestandardní zápis | nezpracovává |
| Deklarovaný čas mimo platnost certifikátu | nevadí, jen poznámka | neuvedeno | nezpracovává |
| Čerstvost revokace | neposuzuje | 24hodinová ochranná lhůta volitelná, ve výchozím stavu vypnutá | podle nextUpdate; bez něj neprojde |
| Vlastní archiv CRL | úložiště spravované uživatelem | stahuje CRL každých 60 minut | neuvedeno |
| SHA-1 | jen jako ústupek | přijímá bez poznámky (pozorováno) | nepřijímá |
| Starší a nereferenční formáty | ano (PDF-NOT-ETSI jako ústupek) | výslovně vyjmenovává | nejmenuje |
| ASiC a XAdES úrovně LTA | ano | ano | jen do LT |
| Podpisová politika v PAdES a CAdES | podporována | neuvedeno | odmítá |
| Změny PDF po podpisu | vykáže, rozdíl ve vzhledu je varování (12.6) | hlásí | po posledním podpisu jen validační data a metadata |
| Evidenční záznamy | ano | neuvedeno | ne |
| Ověření k zadanému okamžiku | ano (11.3) | ano, jen s volbou „ignorovat chybějící důkaz existence“ | neuvedeno |

## 15 Změny politiky

| Verze | Datum | Změna |
|---|---|---|
| 1.0 | 4. 10. 2026 | první vydání |
| 1.1 | 5. 10. 2026 | oddíl 10: rozlišeno, kdy vypršení algoritmu vede k zamítnutí a kdy jen k varování; doplněn RSASSA-PSS s klíčem 3 000 bitů a více; odkaz na politiku uchovávání vydanou spolu s touto verzí a stav aplikace sjednocený s ní |
| 1.2 | 8. 10. 2026 | oddíl 12.3: účinky úředně ověřeného podpisu a zapsaný osobní doklad; posuzují se všechny atributy serialNumber předmětu certifikátu, ne jen první |
| 1.3 | 8. 10. 2026 | nový oddíl 12.5: posouzení dokumentu jako vkladové listiny podle postupu podatelny katastru (ústupky kromě SHA-1, neznámá platnost vede k „nelze posoudit“); oddíl 11.2: místo tlačítka tolerantního ověření, které se už nenabízí, odkaz pro ověření s ústupky podatelny katastru |
| 1.4 | 9. 10. 2026 | nový oddíl 12.6: změny dokumentu PDF po podpisu — jak je posuzuje politika DSS, kde je AnEP vykazuje (Zjednodušený a Rozšířený přehled, náhled kryté i dnešní podoby) a že je jiné validátory mohou hodnotit jinak |
| 1.5 | 13. 10. 2026 | oddíly 8.1 a 12.2: neobstálé časové razítko se uvádí jako důvod jen tehdy, když prvek nemá jiné platné razítko z doby platnosti podpisového certifikátu; jinak jako poznámka k výsledku |
| 1.6 | 13. 10. 2026 | nový oddíl 12.7: Inspektor podpisové struktury v expertním módu — co ukazuje, které otisky přepočítává a že jeho zjištění do výsledku ověření nevstupují; ověřování samo se nemění |
| 1.7 | 17. 10. 2026 | nový oddíl 6.2: řetěz certifikátů se ověřuje v modelu skořápky (shell) výchozí politiky DSS — čím se liší od modelu řetězu a hybridního modelu a kdy to mění závěr; odkaz na něj v tabulce stavebních bloků (5.2.6); ověřování samo se nemění |
| ==1.8== | ==17. 10. 2026== | ==beze změny obsahu; číslo verze a stav aplikace sjednocené s verzí 1.8 politiky uchovávání, která mění, jaké revokační údaje vkládá přerazítkování== |
| ==1.9== | ==17. 10. 2026== | ==beze změny obsahu; číslo verze a stav aplikace sjednocené s verzí 1.9 politiky uchovávání, která upřesňuje, jaké revokační údaje vkládá prodloužení== |
| ==1.10== | ==30. 10. 2026== | ==nový oddíl 12.8: podpis kódu u programů (.exe, .dll, .msi) — integrita, matematika podpisu a razítka, kotvy z úložiště Windows, revokační údaje vydané po expiraci přijaté po dobu, kterou je autoritám ukládají pravidla CA/B Fóra pro podpis kódu; ověřování elektronických podpisů dokumentů se nemění== |
| ==1.11== | ==31. 10. 2026== | ==oddíl 4: nově se ověřují podpisy CB-AdES (COSE); ověřovacím jádrem je knihovna DSS 6.5.1 — jádro ověřování i výchozí politika se proti 6.5 nezměnily, novější jsou knihovny, na kterých stojí (mj. Bouncy Castle 1.86)== |
| ==1.12== | ==31. 10. 2026== | ==oddíl 4: podpisy CB-AdES aplikace nově i uchovává; ověřování samo se nemění; číslo verze sjednocené s verzí 1.12 politiky uchovávání== |
| ==1.13== | ==1. 11. 2026== | ==oddíl 8.4: nový zdroj důkazu existence — platné časové razítko obalu (kontejneru ASiC, obalujícího podpisu, datové zprávy, dokumentu PDF s přílohami), z něhož byl dokument předán k ověření tlačítkem „Ověřit v AnEP“, i vnějšího obalu, v němž obal leží; razítko externího podpisu pro vlastní podpisy dokumentu PDF== |
| ==1.14== | ==1. 11. 2026== | ==oddíl 12.8: rozpoznání oficiálního sestavení AnEP podle otisku certifikátu autora; program, který se jménem vydává za AnEP a autor ho nepodepsal, se označí jako neoficiální; verdikt podpisu kódu se nemění== |
| ==1.15== | ==3. 11. 2026== | ==oddíl 7.1: u dokumentu předaného z obalu, kterému razítko obalu samo nestačilo, se seznam z vlastního úložiště CRL vybírá k okamžiku razítka obalu, ne k času ověření; platí pro AnEP 1.1.1== |
| ==1.16== | ==3. 11. 2026== | ==doplněno, co aplikace dělá už od verze 1.1.0 a politika dosud neuváděla: oddíl 3.2 obal jako vstup; oddíl 12.3 podání vůči orgánu veřejné moci (§ 6 a 9 zákona č. 297/2016 Sb.) a druh prvku s porušenou integritou; nový oddíl 12.9 elektronické autorizační razítko; oddíl 7.1 on-line zdroje přes proxy podle nastavení. Ověřování samo se nemění; platí pro AnEP 1.2.0== |
| ==1.17== | ==5. 11. 2026== | ==beze změny obsahu; AnEP 1.3.0 mění velikost rozhraní, spojení přes proxy (na to, který údaj se získá a jak se posoudí, to nemá vliv) a uvádí číslo verze v protokolech; platí pro AnEP 1.3.0== |
| ==1.18== | ==6. 11. 2026== | ==oddíl 5.2: kotva z vlastního úložiště nemá časové omezení; výsledek uvede v poznámce, je-li podpis prokázán až k okamžiku po konci platnosti kotvy nebo je kotvou sám podpisový certifikát po konci platnosti; poznámka platí od verze AnEP následující po 1.3.0== |
| ==1.19== | ==9. 11. 2026== | ==oddíl 7.1: server revokačních údajů nebo certifikátů vydavatelů, který neodpověděl ani po delším čekání, se do ukončení aplikace znovu nezkouší; platí od verze AnEP následující po 1.3.0== |
| ==1.20== | ==11. 11. 2026== | ==beze změny obsahu; číslo verze sjednocené s verzí 1.20 politiky uchovávání== |
| ==1.21== | ==11. 11. 2026== | ==beze změny obsahu; číslo verze sjednocené s verzí 1.21 politiky uchovávání== |
| ==1.22== | ==11. 11. 2026== | ==beze změny obsahu; změny ve verzích 1.18 až 1.21 platí od AnEP 1.4.0; platí pro AnEP 1.4.0== |
| ==1.23== | ==21. 11. 2026== | ==oddíl 12.6: vyplněná pole formuláře a anotace viditelné na stránce, které přibyly za posledním podpisem či razítkem nebo mezi podpisy, AnEP zjišťuje vlastním porovnáním a uvádí bez změny verdiktu, varovně jen tehdy, překračují-li to, co podepisující povolil certifikačním podpisem či zámkem; jiné validátory mohou změnu obsahu hodnotit neplatností podpisů i časových razítek; platí pro AnEP 1.5.0== |
| ==1.24== | ==24. 11. 2026== | ==oddíl 12.9: doplněno, o jaký profil certifikátu se rozložení údajů elektronického autorizačního razítka opírá (certifikační politika PostSignum QCA); ověřování samo se nemění== |
| ==1.25== | ==25. 11. 2026== | ==kapitola 4: doplněno, že soubor s podpisy v kontejneru ASiC-S může nést více souběžných podpisů a že AnEP každý z nich ověřuje samostatně; ověřování samo se nemění== |
| ==1.26== | ==9. 12. 2026== | ==oddíl 12.9: doplněna část o dokumentu (PDF/A-3, uzamčení pro další podpisy), která na posouzení požadavků nemá vliv, a odhad, do kdy lze platnost podpisu ověřit postupem podle standardů; změny ve verzích 1.24 a 1.25 platí od AnEP 1.6.0; platí pro AnEP 1.6.0== |
| ==1.27== | ==27. 12. 2026== | ==ověřovacím jádrem je knihovna DSS 6.5.2. Kapitola 10: RSA a RSASSA-PSS o 1 900–2 999 bitech jsou nespolehlivé od 1. 1. 2029 (dosud od 1. 1. 2027), kryptografická sada je aktualizovaná k 1. 11. 2026; podpisový algoritmus, který knihovna nezná, se hlásí jako samostatný důvod. Kapitola 4: kontejner ASiC s nejednoznačným obsahem se neověřuje. Platí pro AnEP 1.7.0== |
