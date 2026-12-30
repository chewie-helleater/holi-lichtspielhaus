# Online-Sitzplatzreservierung: Umsetzungsplan

> **Für ausführende Agenten:** PFLICHT-SKILL: superpowers:subagent-driven-development oder
> superpowers:executing-plans, Task für Task. Für jeden Endpunkt zusätzlich der Skill `rest-endpunkt-erstellen`.
> Schritte sind Checkboxen (`- [ ]`).

**Goal:** Gäste wählen Film und Spielzeit, reservieren einen Platz für fünf Minuten und buchen ihn verbindlich.

**Architecture:** Zwei Module, `programm` (Filme, Vorstellungen) und `reservierung` (Aggregate Root `Reservierung`). Die
Platzregel prüft `Saalplan` in der Domäne, bei Gleichzeitigkeit garantiert sie ein Unique Constraint. Die Oberfläche ist
eine React-Seite mit drei Schritten.

**Tech Stack:** Java 27, Spring Boot 4.2, Spring Modulith, jMolecules, MapStruct, Liquibase, PostgreSQL, React 19,
TanStack Query, Vitest, Playwright.

**Spec:** `docs/superpowers/specs/2026-12-30-sitzplatzreservierung-design.md`

## Global Constraints

- `AGENTS.md` und `.claude/rules/` gelten für jeden Task. Kein `@Transactional` in `application`, keine statischen
  Methoden außer Factories des eigenen Typs, 100 % Line- und Branch-Coverage.
- Saal: Reihe 1–10, Platz 1–20. Reservierungsdauer: 5 Minuten, gültig solange `jetzt < gueltigBis`.
- Contract: `plaetze` mit `minItems: 1`, `maxItems: 1`. Domäne, Use Case und Tabellen verarbeiten beliebig viele Plätze.
- Name, Geburtsdatum, E-Mail, Telefonnummer und Token nie in Logs, Spans, Metriken, Fehlermeldungen. Records damit
  überschreiben `toString()`.
- Zeit nur aus der injizierten `Clock`, nie `Instant.now()`.
- Fehler sind `application/problem+json` mit `type` `urn:holi:problem:<name>`; Namen in der Tabelle unten.
- Mutationstests, OWASP und `npm audit` nicht ausführen (nur CI).
- **Nach jedem der Tasks 2–7 anhalten:** zeigen, was neu ist und wie man es ausprobiert, Freigabe abwarten.

| `type`-Name | Status | Exception (`domain`) |
|---|---|---|
| `vorstellung-nicht-gefunden` | 404 | `VorstellungNichtGefunden` |
| `platz-vergeben` | 409 | `PlatzBereitsVergeben` |
| `vorstellung-begonnen` | 409 | `VorstellungBegonnen` |
| `reservierung-nicht-gefunden` | 404 | `ReservierungNichtGefunden` |
| `reservierung-abgelaufen` | 410 | `ReservierungAbgelaufen` |
| `bereits-gebucht` | 409 | `BereitsGebucht` |
| `angaben-ungueltig` | 400 | `AngabenUngueltig` |

## Review Focus

- Ungültige E-Mail beim Buchen: Springs Standardmeldung enthielte den Wert im Log. Er darf nirgends erscheinen (Task 5).
- Netz fehlt bei der Rückkehr in den Vordergrund: Reservierung behalten, lokal weiterzählen (Task 6).
- Ausgewählter Platz wird beim Nachladen des Saalplans vergeben: Auswahl aufheben und das sagen (Task 4).
- Zeitumstellung: 20:15 Uhr bleibt 20:15 Uhr Ortszeit (Task 2).
- Name nur aus Leerzeichen oder Geburtsdatum in der Zukunft: ablehnen (Task 5).

## Entscheidungen zur Umsetzung

- **Generator:** zwei Ausführungen gegen denselben Contract, begrenzt über `apisToGenerate` und `modelsToGenerate`,
  gleicher `output`. In einer Wegwerfkopie erprobt. Neue Modelle immer in `modelsToGenerate` eintragen.
- **Fehler des Frameworks** übernimmt `spring.mvc.problemdetails.enabled=true`. Je Modul übersetzt ein
  `@RestControllerAdvice` die eigenen Exceptions. Exceptions überschreiten keine Modulgrenze.
- **Zwei Use Cases in `programm`** statt des einen `ProgrammUseCase` aus dem Design: `ProgrammUseCase` bleibt intern,
  nur `VorstellungUseCase` ist für andere Module freigegeben. So wird weniger offengelegt.
- **Modulgrenze über Port und Adapter** (nach Task 3 geändert): `reservierung` nutzt nur seinen `VorstellungPort`,
  `infrastructure.programm.ProgrammAdapter` ruft `programm` auf.
- **Status abgeleitet:** `Reservierung` hält `Buchungsangaben` (leer, solange nicht gebucht); `getStatus()` ergibt sich
  daraus. Widersprüchliche Zustände gibt es so nicht. Gespeichert wird die Spalte `status` trotzdem, für das Bulk-Delete.
- **Kein Fremdschlüssel** von `reservierung` auf `vorstellung`: Die Tabellen gehören verschiedenen Modulen.
- `Optional.orElseThrow` ist in `application` erlaubt; weitere Bedingungen nicht.

---

### Task 1: Vorbereitung

- [ ] Auf dem vorhandenen Branch `feature/sitzplanreservierung_01` arbeiten. Design und Plan committen.
- [ ] `mvn verify` → `BUILD SUCCESS`; in `frontend/`: `npm ci && npm run verify` → Exit-Code 0. Sonst anhalten und melden.

---

### Task 2: Film und Spielzeit auswählen

**Ergebnis:** Die Startseite zeigt drei Filme mit ihren kommenden Spielzeiten; eine lässt sich auswählen.

**Files** (`B` = `src/main/java/holi/lichtspielhaus`, Tests spiegelbildlich unter `src/test/java`)
- Modify: `openapi/openapi.yaml`, `pom.xml` (Generator), `src/main/resources/application.yml`,
  `src/main/resources/db/changelog/db.changelog-master.yaml`, `B/ReservierungApplication.java` (`@Bean Clock`, UTC)
- Create: `src/main/resources/db/changelog/001-programm.yaml`
- Create: `B/programm/{domain,application,infrastructure}/package-info.java` mit den Ring-Annotationen
- Create: `B/programm/domain/{Film,FilmId,FilmRepository,Vorstellung,VorstellungId,VorstellungRepository,Programm,Spielplan}.java`
- Create: `B/programm/application/{ProgrammUseCase,ProgrammApplicationService,SpielplanUseCase,SpielplanApplicationService}.java`
- Create: `B/programm/infrastructure/web/{FilmApiDelegateImpl,FilmWebMapper}.java`,
  `B/programm/infrastructure/start/SpielplanRunner.java`,
  `B/programm/infrastructure/persistence/{Film,Vorstellung}{JpaEntity,JpaRepository,PersistenceMapper,PersistenceAdapter}.java`
- Create: `frontend/src/schritte/FilmAuswahl.tsx`, `frontend/src/index.css`; Modify: `App.tsx`, `main.tsx`, `package.json`
- Test: `src/test/java/holi/lichtspielhaus/PostgresKonfiguration.java` (Container als `@ServiceConnection`-Bean),
  `VerstellbareUhr.java` (`extends Clock`, `stelle(Instant)`, `vor(Duration)`), `programm/ProgrammIT.java`,
  `frontend/e2e/buchung.e2e.ts`

**Interfaces – Produces:**
```java
// programm.domain
record Programm(List<Eintrag> eintraege) { record Eintrag(Film film, List<Vorstellung> vorstellungen) {}
    static Programm aus(List<Film> filme, List<Vorstellung> vorstellungen); }
class Spielplan { List<Vorstellung> ergaenze(List<Film> filme, List<Vorstellung> vorhandene, LocalDate ab); } // @Service (jMolecules)
interface FilmRepository { List<Film> findeAlle(); Optional<Film> finde(FilmId id); }        // nach Titel sortiert
interface VorstellungRepository { List<Vorstellung> findeAb(Instant ab); Optional<Vorstellung> finde(VorstellungId id);
    void speichere(List<Vorstellung> vorstellungen); }
// programm.application
interface ProgrammUseCase { Programm ladeProgramm(); }
interface SpielplanUseCase { void ergaenzeVorstellungen(); }
```

- [ ] **Contract:** `GET /filme`, Tag `Film`, `operationId: ladeFilme` → 200 `Film[]`: `id` (uuid), `titel`,
  `vorstellungen[]` (`id` uuid, `beginn` date-time), alles Pflicht. Die vorhandene Generator-Ausführung auf `programm` umstellen
  (Pakete, `apisToGenerate` `Film`, `modelsToGenerate` `Film,Vorstellung`); die für `reservierung` kommt in Task 3. `mvn generate-sources`, `npm run generate`.
- [ ] **Web:** `FilmApiDelegateImplTest` (`@WebMvcTest`, `ProgrammUseCase` gemockt): `beginn` erscheint als
  `2027-01-15T19:15:00Z`. Rot, dann Delegate und Mapper umsetzen.
- [ ] **Application:** Tests mit gemockten Ports. `ladeProgramm` lädt ab `clock.instant()`; `ergaenzeVorstellungen` plant ab
  dem heutigen Datum in `Europe/Berlin` und speichert das Ergebnis.
- [ ] **Domain:** `ProgrammTest`: nach Beginn sortiert, Filme ohne Vorstellung fehlen. `SpielplanTest`:
  - leerer Bestand → 42 Vorstellungen (14 Tage × 15:00, 17:30, 20:15)
  - Film je Termin: Index `(epochDay + Nummer der Uhrzeit) mod Anzahl Filme`, damit jeder Film zu wechselnden Zeiten läuft
  - vorhandene Termine (gleicher Beginn) werden nicht erneut geplant; keine Filme → leere Liste
  - Zeitumstellung: 27.03.2027 20:15 → `19:15Z`, 28.03.2027 20:15 → `18:15Z`
- [ ] **Persistenz:** `film(id uuid pk, titel varchar(200))`, `vorstellung(id uuid pk, film_id uuid fk, beginn timestamp with
  time zone unique)`. Drei Filme: „Die Nacht der Leuchttürme“, „Kaffee auf dem Mond“, „Der letzte Vorhang“.
  `@DataJpaTest` für beide Adapter. `SpielplanRunner` ist `ApplicationRunner` mit `@Transactional`.
- [ ] **Frontend:** `@tanstack/react-query` 5 exakt eintragen, `QueryClientProvider` in `main.tsx`.
  `FilmAuswahl({ onAuswahl }: { onAuswahl: (v: GewaehlteVorstellung) => void })` mit
  `GewaehlteVorstellung = { id: string; filmTitel: string; beginn: string }`. Vitest (generiertes SDK gemockt):
  - je Film eine Überschrift, je Spielzeit ein Button, z. B. „Fr., 15.01., 20:15 Uhr“, auch bei Browser-Zeitzone
    `America/New_York`
  - Ladefehler → „Das Programm konnte nicht geladen werden.“ und Button „Erneut versuchen“
- [ ] **End-to-End:** `ProgrammIT` (`RANDOM_PORT`, `RestTestClient`): `GET /api/filme` liefert drei Filme, keine Vorstellung
  liegt vor der Testuhr; ein zweiter Aufruf von `ergaenzeVorstellungen` ändert die Anzahl nicht.
  Playwright: Spielzeit wählen → Überschrift „Sitzplatz wählen“ (zunächst mit Film und Spielzeit darunter).
- [ ] `mvn verify`, `npm run verify`, Container neu bauen, `npm run e2e`. Commit. **Anhalten.**

---

### Task 3: Saalplan ansehen

**Ergebnis:** Nach der Wahl der Spielzeit erscheint der Saal mit 10 × 20 Plätzen, noch alle frei.

**Files**
- Modify: `openapi/openapi.yaml`, `pom.xml`, `application.yml`, `frontend/src/App.tsx`
- Create: `B/programm/application/{VorstellungUseCase,VorstellungErgebnis,VorstellungApplicationService}.java`
- Create: `B/reservierung/{domain,application,infrastructure}/package-info.java`,
  `B/reservierung/domain/{VorstellungId,Vorstellung,VorstellungNichtGefunden,Sitzplatz,PlatzStatus,Platzbelegung,Saalplan}.java`,
  `B/reservierung/application/{SaalplanUseCase,SaalplanApplicationService,VorstellungPort}.java`,
  `B/reservierung/infrastructure/programm/{ProgrammAdapter,ProgrammMapper}.java`,
  `B/reservierung/infrastructure/web/{SaalplanApiDelegateImpl,SaalplanWebMapper,ReservierungFehlerHandler}.java`,
  `frontend/src/schritte/PlatzAuswahl.tsx`
- Test: `reservierung/SaalplanIT.java`

**Interfaces – Produces:**
```java
// programm.application, beide @NamedInterface("api")
interface VorstellungUseCase { Optional<VorstellungErgebnis> findeVorstellung(UUID id); }
record VorstellungErgebnis(UUID id, String filmTitel, Instant beginn) {}
// reservierung.domain
record Vorstellung(VorstellungId id, String filmTitel, Instant beginn) implements ValueObject {}
record Sitzplatz(int reihe, int platz) implements ValueObject, Comparable<Sitzplatz> {}   // Reihe, dann Platz
record Platzbelegung(Sitzplatz sitzplatz, PlatzStatus status) {}
record Saalplan(List<Platzbelegung> belegungen) { static Saalplan leer(); }
// reservierung.application
interface VorstellungPort { Optional<Vorstellung> finde(VorstellungId id); }
interface SaalplanUseCase { Saalplan ladeSaalplan(VorstellungId id); }
```

- [ ] **Contract:** `GET /vorstellungen/{vorstellungId}/saalplan`, Tag `Saalplan`, `operationId: ladeSaalplan` → 200
  `Saalplan` mit `plaetze[]` (`reihe` 1–10, `platz` 1–20, `status` `FREI|RESERVIERT|GEBUCHT`), 404 `Problem`. Schema
  `Problem` (`type`, `title`, `status`, `detail`) per `schemaMappings` auf `org.springframework.http.ProblemDetail`.
  Zweite Generator-Ausführung für `reservierung` (`apisToGenerate` `Saalplan`, ab Task 4 auch `Reservierung`).
- [ ] **Web:** `spring.mvc.problemdetails.enabled: true` setzen. `@WebMvcTest`: Antwort mit Status; `VorstellungNichtGefunden` → 404 mit `type`
  `urn:holi:problem:vorstellung-nicht-gefunden`; ungültige UUID → 400 als `application/problem+json`.
- [ ] **Application, Domain:** unbekannte Vorstellung bricht ab; `Saalplan.leer()` hat 200 Plätze, sortiert, alle `FREI`;
  `Sitzplatz` lehnt Reihe 0 und 11 sowie Platz 0 und 21 ab (`IllegalArgumentException`).
- [ ] **Frontend:** `PlatzAuswahl({ vorstellung, onZurueck })`. Je Platz ein Button „Reihe 3, Platz 7, frei“, Zustand auch
  durch Symbol erkennbar, reservierte und gebuchte `disabled`. `refetchInterval` 5000 ms. Klick wählt aus
  (`aria-pressed`). Button „Andere Spielzeit“. Auf dem Smartphone scrollt nur der Saalplan waagerecht, nicht die Seite.
- [ ] **End-to-End:** `SaalplanIT`: 200 freie Plätze, unbekannte Vorstellung 404. Playwright: Saalplan sichtbar, Platz
  auswählbar. Gates, Commit. **Anhalten.**

---

### Task 4: Platz für fünf Minuten reservieren

**Ergebnis:** Reservieren zeigt einen Countdown; in einem zweiten Browser ist der Platz als reserviert zu sehen und nach
fünf Minuten wieder frei.

**Files**
- Create: `db/changelog/002-reservierung.yaml`,
  `B/reservierung/domain/{Reservierung,ReservierungId,ReservierungStatus,ZugriffsToken,TokenHash,ReservierungRepository,PlatzBereitsVergeben,VorstellungBegonnen,ReservierungAbgelaufen}.java`,
  `B/reservierung/application/{ReservierungUseCase,ReservierungApplicationService,NeueReservierung}.java`,
  `B/reservierung/infrastructure/web/{ReservierungApiDelegateImpl,ReservierungWebMapper}.java`,
  `B/reservierung/infrastructure/persistence/{ReservierungJpaEntity,BelegterPlatz,ReservierungJpaRepository,ReservierungPersistenceMapper,ReservierungPersistenceAdapter}.java`
- Create: `frontend/src/reservierung/{useRestzeit.ts,fehlertyp.ts}`, `frontend/src/schritte/Dateneingabe.tsx`
- Modify: Contract, `modelsToGenerate`, `Saalplan`, `SaalplanApplicationService`, `ReservierungFehlerHandler`, `PlatzAuswahl.tsx`, `App.tsx`
- Test: `reservierung/ReservierenIT.java`

**Interfaces – Produces:**
```java
// domain
class Reservierung implements AggregateRoot<Reservierung, ReservierungId> {
    static Reservierung anlegen(TokenHash tokenHash, VorstellungId vorstellungId, Instant beginn, Set<Sitzplatz> plaetze, Instant jetzt);
    static Reservierung wiederherstellen(ReservierungId id, TokenHash tokenHash, VorstellungId vorstellungId,
        Set<Sitzplatz> plaetze, Instant gueltigBis);       // nur Persistenz; ab Task 5 mit Optional<Buchungsangaben>
    boolean istGueltig(Instant jetzt);
    Optional<Duration> restdauer(Instant jetzt);      // leer, wenn gebucht; wirft ReservierungAbgelaufen
    ReservierungStatus getStatus(); }
record ZugriffsToken(String wert) { static ZugriffsToken neu(); TokenHash hash(); }  // 32 Bytes SecureRandom, Base64url ohne Padding: 43 Zeichen
record TokenHash(String wert) {}                                                     // SHA-256, 64 Hex-Zeichen
interface ReservierungRepository { List<Reservierung> findeZuVorstellung(VorstellungId id);
    void legeAn(Reservierung r); void entferneAbgelaufene(VorstellungId id, Instant jetzt); }
// Saalplan zusätzlich
static Saalplan aus(List<Reservierung> reservierungen, Instant jetzt);
void pruefeFrei(Set<Sitzplatz> plaetze);              // wirft PlatzBereitsVergeben
// application
interface ReservierungUseCase { NeueReservierung reserviere(VorstellungId id, Set<Sitzplatz> plaetze); }
record NeueReservierung(Reservierung reservierung, ZugriffsToken token, Duration restdauer) {}
```
```ts
useRestzeit(endzeitpunkt: number, onAbgelaufen: () => void): number   // ganze Sekunden, nie negativ
fehlertyp(fehler: unknown): string | undefined                        // Name hinter urn:holi:problem:
```

- [ ] **Contract:** `POST /vorstellungen/{vorstellungId}/reservierungen`, Tag `Reservierung`, `operationId: reserviere`,
  Anfrage `plaetze[]` (`minItems: 1`, `maxItems: 1`, `uniqueItems: true`), 201 mit `reservierungId`, `token`,
  `gueltigBis`, `restSekunden` (abgerundet), `plaetze`; 400, 404, 409.
- [ ] **Web:** `@WebMvcTest`: 201 mit allen Feldern; beide 409 mit ihrem `type`; zwei Plätze, kein Platz und Reihe 11 → 400.
  `@Transactional` am Delegate.
- [ ] **Application:** Reihenfolge mit `InOrder` prüfen: Vorstellung laden → Zeit lesen → Reservierungen laden → `anlegen`
  → `pruefeFrei` → `entferneAbgelaufene` → `legeAn`. Bei vergebenem Platz werden die letzten beiden nicht aufgerufen.
  `token.hash()` stimmt mit der Reservierung überein.
- [ ] **Domain:**
  - `gueltigBis` = `jetzt` (auf Millisekunden gekürzt, weil PostgreSQL nur Mikrosekunden speichert) + 5 Minuten
  - gültig 1 ms vor `gueltigBis`, ungültig genau dann; `beginn == jetzt` → `VorstellungBegonnen`; leere Platzmenge → Fehler
  - `Saalplan`: gültige → `RESERVIERT`, abgelaufene → `FREI`; `pruefeFrei` mit einem freien und einem vergebenen Platz wirft
  - `ZugriffsToken`: 43 Zeichen, zwei neue sind verschieden, `toString()` enthält den Wert nicht
- [ ] **Persistenz:** `reservierung(id uuid pk, vorstellung_id uuid, token_hash char(64), status varchar(20), gueltig_bis
  timestamp with time zone)`, Index auf `vorstellung_id`. `reservierung_platz(reservierung_id uuid fk on delete cascade,
  vorstellung_id uuid, reihe int, platz int)`, Unique Constraint `uk_platz_je_vorstellung (vorstellung_id, reihe, platz)`.
  - Plätze als `@ElementCollection` von `BelegterPlatz`, nach Reihe und Platz sortiert eingefügt
  - `findeZuVorstellung` lädt Plätze per `join fetch` in einer Abfrage, sonst passen beide Stände evtl. nicht zusammen
  - `entferneAbgelaufene`: Bulk-Delete als SQL `status = 'RESERVIERT' and gueltig_bis <= :jetzt`, `clearAutomatically = true`.
    Kein JPQL: Hibernate würde die Plätze vorab ohne Sperre löschen, auch wenn die Reservierung gerade gebucht wird
  - `legeAn`: `saveAndFlush`; nur die Verletzung von `uk_platz_je_vorstellung` wird `PlatzBereitsVergeben`, anderes geht durch
  - `@DataJpaTest`: Abbildung hin und zurück, abgelaufene weg und gültige noch da, Constraint wird übersetzt, anderer
    `DataIntegrityViolationException` bleibt
- [ ] **Frontend:** Button „Platz reservieren“ (gesperrt ohne Auswahl und beim Senden) → `Dateneingabe` mit Überschrift
  „Deine Daten“, Platz und „Noch 4:59 Minuten reserviert“ (`role="timer"`); das Formular folgt in Task 5. Vitest:
  - `useRestzeit`: Uhr per `vi.setSystemTime` um 2 Minuten vorstellen, ohne Timer laufen zu lassen, dann
    `visibilitychange` → Anzeige springt um 120 Sekunden; bei 0 genau ein Aufruf von `onAbgelaufen`
  - Endzeitpunkt = `Date.now()` vor dem Absenden + `restSekunden * 1000`
  - Ablauf → Platzwahl mit „Deine Reservierung ist abgelaufen. Bitte wähle erneut einen Platz.“
  - `platz-vergeben` → „Dieser Platz ist leider schon vergeben.“, Saalplan neu laden; `vorstellung-begonnen` → Filmauswahl
    mit „Diese Vorstellung hat schon begonnen.“; anderer Fehler → „Das hat nicht geklappt. Bitte versuche es erneut.“
  - ausgewählter Platz ist nach dem Nachladen vergeben → Auswahl aufgehoben, Meldung wie bei `platz-vergeben`
- [ ] **End-to-End:** `ReservierenIT` gegen PostgreSQL, eigene Vorstellung je Test, `VerstellbareUhr` als `@Primary`:
  - `genauEineVonZwanzigParallelenAnfragenGewinnt`: 20 Threads, `CyclicBarrier`, ein Platz → einmal 201, 19-mal 409
  - `allesOderNichts`: Delegate direkt, wiederholt parallel {1/1, 1/2} gegen {1/2, 1/3} → genau eine gewinnt, vom Verlierer
    ist kein Platz belegt
  - `abgelaufenerPlatzIstWiederFrei`: Uhr +5 min → Saalplan `FREI`, neue Reservierung 201
  - Playwright: Platz reservieren, zweiter Browser-Kontext sieht ihn als reserviert. Jeder Test wählt zufällig eine
    Vorstellung und einen freien Platz.
- [ ] Gates, Commit. **Anhalten.**

---

### Task 5: Verbindlich buchen

**Ergebnis:** Der komplette Ablauf aus der Aufgabe funktioniert bis zur Bestätigung; der Platz ist danach gebucht.

**Files**
- Create: `db/changelog/003-buchung.yaml`,
  `B/reservierung/domain/{Gast,Zustimmungen,Buchungsangaben,ReservierungNichtGefunden,BereitsGebucht,AngabenUngueltig}.java`,
  `B/reservierung/application/ReservierungAnsicht.java`, `frontend/src/schritte/Bestaetigung.tsx`
- Modify: Contract, `modelsToGenerate`, `Reservierung`, `ReservierungRepository`, `Saalplan`, Use Case, Delegate, Mapper,
  Fehler-Handler, Persistenz, `Dateneingabe.tsx`, `App.tsx`
- Test: `reservierung/BuchenIT.java`, `reservierung/DatenschutzTest.java` (Muster: `ObservabilityTest`)

**Interfaces – Produces:**
```java
record Gast(String name, LocalDate geburtsdatum, String email, Optional<String> telefonnummer) {}
record Zustimmungen(boolean agb, boolean datenschutz, boolean newsletter) {}
record Buchungsangaben(Gast gast, Zustimmungen zustimmungen) {}
// Reservierung zusätzlich
void pruefeZugriff(ZugriffsToken token);                       // wirft ReservierungNichtGefunden
void buche(Buchungsangaben angaben, Instant jetzt);
// ReservierungRepository zusätzlich
Optional<Reservierung> findeMitSperre(ReservierungId id); void speichere(Reservierung r);
// ReservierungUseCase zusätzlich
ReservierungAnsicht buche(ReservierungId id, ZugriffsToken token, Buchungsangaben angaben);
record ReservierungAnsicht(Reservierung reservierung, Vorstellung vorstellung, Optional<Duration> restdauer) {}
```

- [ ] **Contract:** `POST /reservierungen/{reservierungId}/buchung`, Tag `Reservierung`, `operationId: buche`,
  Pflicht-Header `Reservierung-Token` (43 Zeichen). 201: `vorstellung` (`id`, `filmTitel`, `beginn`), `plaetze`.
  Fehler 400, 404, 409, 410. Felder:

  | Feld | Pflicht | Grenze |
  |---|---|---|
  | `name` | ja | 1–200, `^.*\S.*$` |
  | `geburtsdatum` | ja | `date` |
  | `email` | ja | `email`, bis 254 |
  | `telefonnummer` | nein | `^[+0-9 ()/-]{5,30}$` |
  | `agbAkzeptiert`, `datenschutzAkzeptiert`, `newsletter` | ja | boolean |

- [ ] **Web:** `@WebMvcTest`: 201; jeder Fehler mit `type`; fehlender Header, fehlendes Pflichtfeld, `name` „   “ → 400;
  ohne Telefonnummer 201.
- [ ] **Application:** `findeMitSperre` → `pruefeZugriff` → **danach** Zeit lesen (nach dem Warten auf die Sperre) → `buche` →
  `speichere` → Vorstellung laden. Unbekannte ID und falsches Token werfen dieselbe Exception mit derselben Meldung.
- [ ] **Domain:**
  - Prüfreihenfolge in `buche`: gebucht → abgelaufen → Angaben
  - AGB oder Datenschutz fehlt, Geburtsdatum heute oder später (Datum in `Europe/Berlin`), Name oder E-Mail leer →
    `AngabenUngueltig` ohne Eingabewerte in der Meldung
  - nach `buche` ist der Status `GEBUCHT`, `restdauer` leer und die Reservierung läuft nicht mehr ab; `Saalplan` zeigt `GEBUCHT`
  - `toString()` von `Gast` und `Buchungsangaben` enthält keine Eingabewerte; Token-Vergleich über `MessageDigest.isEqual`
- [ ] **Persistenz:** Spalten `name varchar(200)`, `geburtsdatum date`, `email varchar(254)`, `telefonnummer varchar(30)`, `agb`,
  `datenschutz`, `newsletter`, alle nullable. `findeMitSperre` mit `PESSIMISTIC_WRITE` und **ohne** `join fetch` (PostgreSQL
  lehnt `FOR UPDATE` mit Outer Join ab). `speichere` aktualisiert die geladene Entity per `@MappingTarget` und lässt die
  Plätze unberührt.
- [ ] **Frontend:** Formular mit den Feldern „Name“, „Geburtsdatum“, „E-Mail-Adresse“, „Telefonnummer (optional)“ und drei
  Checkboxen, Button „Verbindlich buchen“. Vitest:
  - Pflichtfeld leer oder ungültig → Meldung am Feld (`aria-describedby`), kein Aufruf; leere Telefonnummer wird weggelassen
  - Button beim Senden gesperrt; Erfolg und `bereits-gebucht` → „Deine Buchung ist bestätigt“ mit Film, Spielzeit, Platz
  - `reservierung-abgelaufen` und `reservierung-nicht-gefunden` → Platzwahl mit Ablaufmeldung; 400 und Netzfehler →
    Meldung, Eingaben bleiben stehen
  - Button „Neue Buchung“ beginnt von vorn
- [ ] **Datenschutz:** `DatenschutzTest` (`CapturedOutput`, `InMemorySpanExporter`): Buchung mit ungültiger E-Mail und eine
  erfolgreiche. Weder Log noch Spans (Attribute, Events) enthalten Name, E-Mail, Telefonnummer, Geburtsdatum oder Token.
- [ ] **End-to-End:** `BuchenIT`:
  - buchen → Saalplan `GEBUCHT`, auch nach +5 min; zweites Buchen 409; falsches Token und unbekannte ID → gleicher Status und Body
  - `buchenGewinntGegenVerfall`: T1 bucht in offener Transaktion (`TransactionTemplate`), Uhr +5 min, T2 reserviert denselben
    Platz und wartet (`pg_locks`, Awaitility), T1 committet → T2 409, Platz `GEBUCHT`
  - `verfallGewinntGegenBuchen`: T1 reserviert nach Ablauf in offener Transaktion, T2 bucht die alte und wartet, T1
    committet → T2 404, Platz gehört T1
  - Playwright: kompletter Ablauf bis zur Bestätigung
- [ ] Gates, Commit. **Anhalten.**

---

### Task 6: Reservierung nach Neuladen oder Hintergrund fortsetzen

**Ergebnis:** Neuladen während der Reservierung führt zurück zur Dateneingabe mit richtiger Restzeit.

**Files**
- Modify: Contract, `modelsToGenerate`, `ReservierungRepository`, Use Case, Delegate, Mapper, Persistenz, `App.tsx`
- Create: `frontend/src/reservierung/speicher.ts`

**Interfaces – Produces:**
```java
Optional<Reservierung> finde(ReservierungId id);                          // Repository, ohne Sperre
ReservierungAnsicht zeige(ReservierungId id, ZugriffsToken token);        // Use Case
```
```ts
type Zugriff = { reservierungId: string; token: string };
merkeZugriff(z: Zugriff): void; gemerkterZugriff(): Zugriff | undefined; vergissZugriff(): void   // sessionStorage-Schlüssel "reservierung"
```

- [ ] **Contract:** `GET /reservierungen/{reservierungId}`, `operationId: ladeReservierung`, Header wie in Task 5. 200:
  `status`, `vorstellung`, `plaetze`, `restSekunden` (nur bei `RESERVIERT`, nicht Pflicht). 400, 404, 410.
- [ ] **Backend:** `@WebMvcTest`: `RESERVIERT` mit, `GEBUCHT` ohne `restSekunden`; die Antwort enthält keine Gastdaten; 404 und 410.
  Application: `finde` → `pruefeZugriff` → Vorstellung laden, `restdauer(jetzt)`. Repository-Slice für `finde`.
- [ ] **Frontend:** Vitest:
  - `speicher`: hin und zurück; unlesbarer Inhalt → `undefined`; gespeichert sind nur ID und Token
  - beim Laden und bei `visibilitychange` auf `visible`: `RESERVIERT` → Dateneingabe mit neuem Endzeitpunkt, `GEBUCHT` →
    Bestätigung, 404 und 410 → vergessen, Platzwahl der bisherigen Vorstellung (nach einem Neuladen: Filmauswahl), Ablaufmeldung
  - Rückkehr in den Vordergrund lässt eingetippte Formulardaten stehen
  - Netzfehler: Zugriff behalten; im Vordergrund läuft der Countdown weiter, nach dem Neuladen „Erneut versuchen“
  - Ablauf und „Neue Buchung“ vergessen den Zugriff
- [ ] **End-to-End:** In `BuchenIT`: `GET` nach Reservieren, Buchen, Ablauf (410) und mit falschem Token (404). Playwright:
  reservieren, neu laden, Countdown sichtbar, buchen. Gates, Commit. **Anhalten.**

---

### Task 7: Reservierung freigeben

**Ergebnis:** „Anderen Platz wählen“ gibt den Platz sofort für andere frei.

**Files** – Modify: Contract, `Reservierung`, `ReservierungRepository`, Use Case, Delegate, Persistenz, `Dateneingabe.tsx`,
`App.tsx`

**Interfaces – Produces:** `Reservierung.pruefeFreigabe()` (wirft `BereitsGebucht`),
`ReservierungRepository.loesche(ReservierungId)`, `ReservierungUseCase.gibFrei(ReservierungId, ZugriffsToken)`

- [ ] **Contract:** `DELETE /reservierungen/{reservierungId}`, `operationId: gibReservierungFrei`, Header wie in Task 5.
  204, 400, 404, 409.
- [ ] **Backend:** `@WebMvcTest` für alle Antworten, `@Transactional` am Delegate. Application: `findeMitSperre` →
  `pruefeZugriff` → `pruefeFreigabe` → `loesche`. Domain: gebucht wirft, abgelaufen ist erlaubt. Slice: Plätze sind mit gelöscht.
- [ ] **Frontend:** Button „Anderen Platz wählen“. 204 und 404 → Zugriff vergessen, Platzwahl, Saalplan neu laden;
  `bereits-gebucht` → Bestätigung; Netzfehler → Meldung, Reservierung bleibt.
- [ ] **End-to-End:** In `BuchenIT`: freigeben → Platz `FREI` und sofort neu reservierbar; gebucht → 409; falsches Token → 404
  und Platz weiter reserviert. Playwright: Platz wechseln. Gates, Commit. **Anhalten.**

---

### Task 8: Dokumentation und Gates

- [ ] Skill `arc42-pflegen`: Module, Ablauf von Reservieren und Buchen als Sequenz, Entscheidungen (Aggregate Root,
  Unique Constraint, Token im Header), Glossar. **Kapitel 11 „Geöffneter Saalplan kann veraltet sein“** und der Satz in
  Kapitel 10 stimmen nicht mehr: Der Saalplan lädt alle 5 Sekunden nach, es bleiben höchstens 5 Sekunden Rückstand.
  XSS-Grenze und HTTPS-Pflicht als Risiko aufnehmen, Umsetzungsstand der Szenarien Q1–Q11 anpassen.
- [ ] `README.md`: Ausgangsdaten, 14-Tage-Grenze mit Neustart, HTTPS im Betrieb.
- [ ] Skill `pr-vorbereiten`. Commit.

---

### Task 9: Gesamtprüfung des Branches

- [ ] Review aller Änderungen gegen Design, Konstitution und „Review Focus“ durch einen frischen Reviewer.
- [ ] Bestätigte Befunde beheben, danach `mvn verify`, `npm run verify` und `npm run e2e` wiederholen. Commit.
