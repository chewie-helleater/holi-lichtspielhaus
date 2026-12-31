# Architekturdokumentation: Online-Sitzplatzreservierung

Stand: Buchung von der Filmauswahl bis zur Bestätigung umgesetzt.

## 1 Einführung und Ziele

Gäste des Holi Lichtspielhauses reservieren online einen Sitzplatz und buchen ihn verbindlich.

Die wichtigsten Qualitätsziele, nach Priorität:

| Nr. | Ziel | Bedeutung |
|---|---|---|
| 1 | Korrektheit bei parallelen Anfragen | Ein Platz wird nie doppelt vergeben. |
| 2 | Verlässliche Auskunft | Freie, reservierte und gebuchte Plätze stimmen jederzeit, auch nach Ablauf einer Reservierung. |
| 3 | Einfache Bedienung | Gäste werden Schritt für Schritt durch die Buchung geführt. |

Die Szenarien dazu stehen in Kapitel 10.

## 2 Randbedingungen

- Java und Spring Boot, startbar als Docker-Container
- Genau ein Saal mit 10 Reihen zu je 20 Plätzen
- Keine Verwaltungsoberfläche, keine Zahlung, keine Benutzerkonten, kein E-Mail-Versand

Weitere Vorgaben stehen in `AGENTS.md`.

## 3 Kontextabgrenzung

```mermaid
flowchart TB
    gast(["<b>Gast</b><br/>[Person]<br/>Reserviert und bucht einen Sitzplatz"]):::person
    app["<b>Online-Sitzplatzreservierung</b><br/>[System]<br/>Spring-Boot-Anwendung"]:::system
    otel["<b>Observability-Plattform</b><br/>[Externes System]<br/>Empfängt Traces und Metriken"]:::extern
    gast -->|"Nutzt<br/>[HTTP, im Betrieb HTTPS]"| app
    app -->|"Sendet Traces und Metriken<br/>[OTLP/HTTP]"| otel
    classDef person fill:#08427b,stroke:#5b9bd5,color:#ffffff
    classDef system fill:#1168bd,stroke:#5b9bd5,color:#ffffff
    classDef extern fill:#5f6368,stroke:#a0a4a8,color:#ffffff
```

## 4 Lösungsstrategie

- Modularer Monolith mit Spring Modulith, je Modul als Onion-Architektur aufgebaut
- API-Contract zuerst, Schnittstellen und API-Client werden daraus generiert
- Self-Contained System: Oberfläche, Fachlogik und Daten gehören zusammen, das Frontend bleibt herauslösbar

## 5 Bausteinsicht

| Baustein | Aufgabe |
|---|---|
| `frontend/` | React-Anwendung, führt von der Wahl des Films bis zur bestätigten Buchung. Ruft das Backend über den generierten API-Client auf. |
| `src/` | Spring-Boot-Anwendung. Liefert das gebaute Frontend unter `/` aus, Endpunkte liegen unter `/api`. |

| Modul im Backend | Aufgabe |
|---|---|
| `programm` | Filme und Vorstellungen. Ergänzt beim Start die Vorstellungen der nächsten 14 Tage. |
| `reservierung` | Saalplan, Reservierungen für fünf Minuten und verbindliche Buchungen. |

```mermaid
flowchart TB
    frontend["<b>Frontend</b><br/>[Container: React]<br/>Oberfläche im Browser"]:::system
    subgraph backend["Backend"]
        reservierung["<b>reservierung</b><br/>[Modul]<br/>Saalplan, Reservierungen, Buchungen"]:::baustein
        programm["<b>programm</b><br/>[Modul]<br/>Filme und Vorstellungen"]:::baustein
    end
    db[("<b>postgres</b><br/>[Container: PostgreSQL 16]<br/>Daten beider Module")]:::system
    frontend -->|"Reserviert, bucht, gibt frei<br/>[HTTP /api]"| reservierung
    frontend -->|"Lädt das Programm<br/>[HTTP /api]"| programm
    reservierung -->|"Sucht Vorstellungen<br/>[VorstellungPort]"| programm
    reservierung -->|"Liest und schreibt<br/>[JDBC]"| db
    programm -->|"Liest und schreibt<br/>[JDBC]"| db
    style backend fill:none,stroke:#8a8f94,stroke-dasharray:5 5
    classDef system fill:#1168bd,stroke:#5b9bd5,color:#ffffff
    classDef baustein fill:#2d6a9f,stroke:#8fc1e8,color:#ffffff
```

`reservierung` nutzt `programm`, umgekehrt gibt es keinen Zugriff. Die Regeln dazu stehen unter
[Modulgrenzen](#modulgrenzen).

Die Endpunkte in den folgenden Abschnitten liegen unter `/api`. Verbindlich ist der Contract `openapi/openapi.yaml`.
Bei den Fehlern steht nur der Name aus `urn:holi:problem:<name>`. Jede Anfrage mit Parametern kann zusätzlich 400 ohne
eigenen `type` ergeben, wenn ihr Format nicht stimmt.

### Modul `programm`

Kennt die Filme und ihre Vorstellungen.

| Endpunkt | Aufgabe | Erfolg | Fachliche Fehler |
|---|---|---|---|
| `GET /filme` | Filme mit ihren kommenden Vorstellungen | 200 | keine |

| Eingehender Port | Aufgabe | Aufgerufen von |
|---|---|---|
| `ProgrammUseCase` | Filme mit kommenden Vorstellungen laden | Web-Adapter |
| `SpielplanUseCase` | Vorstellungen der nächsten 14 Tage ergänzen | Adapter `infrastructure.start` beim Start |
| `VorstellungUseCase` | Eine Vorstellung mit Filmtitel und Beginn suchen | anderen Modulen |

- **Ausgehende Ports:** `FilmRepository` und `VorstellungRepository` zur Datenbank
- **Für andere Module freigegeben:** nur `VorstellungUseCase` und sein Ergebnis `VorstellungErgebnis`

### Modul `reservierung`

Zeigt den Saalplan, reserviert Plätze für fünf Minuten und nimmt verbindliche Buchungen an.

| Endpunkt | Aufgabe | Erfolg | Fachliche Fehler |
|---|---|---|---|
| `GET /vorstellungen/{vorstellungId}/saalplan` | Alle Plätze mit ihrem Status | 200 | 404 `vorstellung-nicht-gefunden` |
| `POST /vorstellungen/{vorstellungId}/reservierungen` | Platz für fünf Minuten reservieren, liefert ID und Token | 201 | 404 `vorstellung-nicht-gefunden`<br>409 `platz-vergeben`<br>409 `vorstellung-begonnen` |
| `GET /reservierungen/{reservierungId}` | Stand der eigenen Reservierung | 200 | 404 `reservierung-nicht-gefunden`<br>410 `reservierung-abgelaufen` |
| `DELETE /reservierungen/{reservierungId}` | Eigene Reservierung vorzeitig freigeben | 204 | 404 `reservierung-nicht-gefunden`<br>409 `bereits-gebucht` |
| `POST /reservierungen/{reservierungId}/buchung` | Reservierung verbindlich buchen | 201 | 400 `angaben-ungueltig`<br>404 `reservierung-nicht-gefunden`<br>409 `bereits-gebucht`<br>410 `reservierung-abgelaufen` |

Alle Endpunkte unter `/reservierungen` verlangen das Token im Header `Reservierung-Token`, siehe
[Zugriff auf eine Reservierung](#zugriff-auf-eine-reservierung).

| Eingehender Port | Aufgabe | Aufgerufen von |
|---|---|---|
| `SaalplanUseCase` | Saalplan einer Vorstellung laden | Web-Adapter |
| `ReservierungUseCase` | Reservieren, ansehen, buchen, freigeben | Web-Adapter |

- **Ausgehende Ports:** `ReservierungRepository` zur Datenbank, `VorstellungPort` zum Modul `programm`
- **Für andere Module freigegeben:** nichts

Aggregate Root ist die `Reservierung`. Sie umfasst eine Menge von Plätzen; der Contract erlaubt derzeit genau einen.
Eine Reservierung lässt sich vorzeitig freigeben, eine Buchung nicht.

#### Zugriff auf `programm`

Der einzige direkte Zugriff liegt im Paket `reservierung.infrastructure.programm`: `ProgrammAdapter` implementiert den
`VorstellungPort`, ruft `VorstellungUseCase` auf und übersetzt `VorstellungErgebnis` mit `ProgrammMapper` in die eigene
`Vorstellung`. Auf die Tabellen von `programm` greift `reservierung` nicht zu.

| Use Case in `reservierung` | Wozu er die Vorstellung braucht |
|---|---|
| Saalplan laden | Prüfen, ob es sie gibt. Sonst sähe eine unbekannte Vorstellung wie ein leerer Saal aus. |
| Reservieren | Prüfen, ob es sie gibt und ob sie schon begonnen hat |
| Ansehen und buchen | Filmtitel und Beginn für die Antwort |

## 6 Laufzeitsicht

### Platz reservieren

```mermaid
sequenceDiagram
    actor Gast
    participant F as Frontend
    participant R as reservierung
    participant P as programm
    participant DB as PostgreSQL
    Gast->>F: wählt Platz und reserviert
    F->>R: POST /api/vorstellungen/{id}/reservierungen
    R->>P: Vorstellung suchen
    P-->>R: Filmtitel, Beginn
    R->>DB: Reservierungen der Vorstellung laden
    R->>R: Beginn und freie Plätze prüfen
    R->>DB: abgelaufene Reservierungen löschen
    R->>DB: Reservierung und Plätze einfügen
    alt Platz ist noch frei
        R-->>F: 201 mit ID, Token und Restzeit
        F-->>Gast: Countdown
    else ein anderer Gast war schneller
        DB-->>R: Unique Constraint verletzt, alles zurückgerollt
        R-->>F: 409 platz-vergeben
        F-->>Gast: Hinweis und aktueller Saalplan
    end
```

Alle Schritte in `reservierung` laufen in einer Transaktion.

### Verbindlich buchen

```mermaid
sequenceDiagram
    actor Gast
    participant F as Frontend
    participant R as reservierung
    participant DB as PostgreSQL
    Gast->>F: gibt seine Daten ein und bucht
    F->>R: POST /api/reservierungen/{id}/buchung mit Token
    R->>DB: Reservierung laden und sperren
    alt unbekannte ID oder falsches Token
        R-->>F: 404 reservierung-nicht-gefunden
    else schon gebucht
        R-->>F: 409 bereits-gebucht
    else Zeit ist um
        R-->>F: 410 reservierung-abgelaufen
    else gültig
        R->>DB: Status und Angaben des Gastes speichern
        R-->>F: 201 mit Vorstellung und Plätzen
        F-->>Gast: Bestätigung
    end
```

Bei 404 und 410 wählt der Gast erneut einen Platz. Bei 409 zeigt das Frontend die Bestätigung: Dann ging nur die Antwort
auf einen früheren Versuch verloren.

### Reservierung fortsetzen

Das Frontend merkt sich ID und Token der Reservierung im `sessionStorage`, sonst nichts. Nach dem Neuladen der Seite und bei
jeder Rückkehr in den Vordergrund fragt es damit `GET /api/reservierungen/{id}` nach dem Stand:

| Antwort | Folge |
|---|---|
| reserviert | Dateneingabe mit der Restzeit des Servers; Eingaben überstehen die Rückkehr, aber nicht das Neuladen |
| gebucht | Bestätigung |
| 404 oder 410 | Zugriff vergessen und Platz erneut wählen, nach dem Neuladen beginnend mit dem Film |
| keine Antwort | Zugriff behalten; der Countdown läuft weiter, nach dem Neuladen lässt sich die Abfrage wiederholen |

Eine neue Buchung verwirft den Zugriff.

### Reservierung freigeben

„Anderen Platz wählen“ löscht die Reservierung samt Plätzen über `DELETE /api/reservierungen/{id}` mit Token. Der Platz
ist sofort für alle frei. Eine schon gelöschte Reservierung (404) gilt im Frontend als freigegeben; ist sie schon gebucht
(409), zeigt es die Bestätigung.

## 7 Verteilungssicht

```mermaid
flowchart TB
    subgraph compose["Docker Compose"]
        app["<b>sitzplan-api</b><br/>[Container: Spring Boot, Java 27]<br/>Enthält das gebaute React-Frontend<br/>Port 8080"]:::system
        db[("<b>postgres</b><br/>[Container: PostgreSQL 16]<br/>Daten beider Module")]:::system
        lgtm["<b>otel-lgtm</b><br/>[Container: OpenTelemetry Collector, Grafana]<br/>Port 3000, nur lokal"]:::extern
    end
    app -->|"Liest und schreibt<br/>[JDBC]"| db
    app -->|"Sendet Traces und Metriken<br/>[OTLP/HTTP 4318]"| lgtm
    style compose fill:none,stroke:#8a8f94,stroke-dasharray:5 5
    classDef system fill:#1168bd,stroke:#5b9bd5,color:#ffffff
    classDef extern fill:#5f6368,stroke:#a0a4a8,color:#ffffff
```

`otel-lgtm` ist für Entwicklung und Demo gedacht, nicht für den Produktivbetrieb. Dasselbe gilt für die Swagger UI: Sie
ist standardmäßig aus, nur `docker-compose.yml` schaltet sie ein.

## 8 Querschnittliche Konzepte

### Schichtgrenzen

- Jedes Modul besteht aus den Ringen `domain`, `application` und `infrastructure`. Abhängigkeiten zeigen nur nach innen;
  ArchUnit-Tests prüfen das anhand der jMolecules-Annotationen an den Paketen.
- Innerhalb von `infrastructure` greift nur `persistence` auf Repositories zu, alle anderen Adapter nutzen Use Cases.
- `domain` und `application` kennen weder Adapter noch Spring Web; ein ArchUnit-Test prüft das. Das generierte
  `*ApiDelegate` implementiert deshalb der Web-Adapter, nicht der Use Case.

### Fehlerantworten

- Fehler sind `application/problem+json` nach RFC 9457. Fachliche Fehler haben einen eigenen `type`
  (`urn:holi:problem:<name>`), an dem das Frontend sie unterscheidet. Nur unerwartete Fehler (500) kommen im
  Standardformat von Spring Boot.
- Eingaben, die PostgreSQL ablehnen würde, müssen vorher scheitern: Der Datenbankfehler nennt den Wert und landet im
  Log. Die Domäne lehnt deshalb Steuerzeichen im Namen und Geburtsdaten vor 1900 ab.
- Regeln, die nur für neue Buchungen gelten, prüft `Reservierung.buche`, nicht das Value Object. Sonst ließen sich
  ältere Buchungen und damit der ganze Saalplan nicht mehr laden.
- Jedes Modul übersetzt seine eigenen Exceptions in einem `@RestControllerAdvice`. Exceptions überschreiten keine
  Modulgrenze.

### Modulgrenzen

- Ein Modul spricht ein anderes nur über einen eigenen ausgehenden Port in `application` an. Den implementiert ein
  Adapter in `infrastructure`, der den freigegebenen Use Case aufruft und das Ergebnis in eigene Typen übersetzt.
- Spring Modulith prüft, dass nur freigegebene Typen genutzt werden. Ein ArchUnit-Test prüft zusätzlich, dass
  `application` und `domain` gar keine Typen anderer Module kennen.

### Gleichzeitige Reservierungen

- Dass ein Platz je Vorstellung nur einmal vergeben ist, garantiert das Unique Constraint
  `uk_platz_je_vorstellung`. Die Prüfung im `Saalplan` davor liefert nur im Normalfall eine frühe Antwort.
- Ob ein Platz frei ist, wird nicht gespeichert, sondern aus den Reservierungen und der Uhrzeit berechnet. Eine
  abgelaufene Reservierung gilt sofort nicht mehr; gelöscht wird sie erst beim nächsten Reservieren.
- Buchen, Freigeben und das Löschen abgelaufener Reservierungen sperren dieselbe Zeile. Wer zuerst kommt, gewinnt; der
  andere sieht danach den neuen Stand. Die Uhrzeit liest das Buchen deshalb erst nach dem Warten auf die Sperre.

### Zugriff auf eine Reservierung

- Ansehen, Buchen und Freigeben verlangen das geheime Token der Reservierung im Header `Reservierung-Token`. Der Server
  gibt es nur einmal heraus, beim Reservieren, und speichert nur den Hash.
- Ein falsches Token führt zur selben Antwort wie eine unbekannte ID.

### Zeitangaben

- Zeitpunkte werden in UTC gespeichert und übertragen. Das Frontend zeigt sie in der Zeitzone des Browsers an.
- Spielzeiten zeigt das Frontend immer in der Ortszeit des Kinos (`Europe/Berlin`), weil sie an den Ort gebunden sind.
  Gäste aus anderen Zeitzonen könnten sich sonst in der Uhrzeit irren.
- Reine Datumsangaben wie das Geburtsdatum haben keine Zeitzone und werden nicht umgerechnet.

### Observability

- HTTP-Anfragen und Aufrufe zwischen Modulen erzeugen automatisch Spans. Ein mitgeschickter
  `traceparent`-Header wird fortgesetzt.
- Alle Anfragen werden aufgezeichnet. Bei hoher Last lässt sich der Anteil per Umgebungsvariable senken.
- Logs gehen auf die Konsole und enthalten Trace- und Span-ID.
- `domain` und `application` kennen weder Micrometer noch OpenTelemetry; ein ArchUnit-Test prüft das.
- Personenbezogene Daten dürfen nicht in Spans, Metriken oder Logs stehen. `DatenschutzTest` prüft das
  beim Buchen.

## 9 Architekturentscheidungen

### Onion- statt hexagonaler Architektur

- **Entscheidung:** Module folgen der vereinfachten Onion-Architektur von jMolecules mit drei Ringen. Ports bleiben als
  Interfaces erhalten, tragen aber keine eigene Annotation.
- **Alternativen:** Die hexagonale Regel von jMolecules verlangt eine Port-Annotation auch an Daten-Records, die ein Port
  zurückgibt, und prüft `domain` ohne eigene Markierung nicht.
- **Folge:** Die Onion-Regel erlaubt Zugriffe zwischen Adaptern und übergeht Klassen ohne Ring. Beides fangen eigene
  ArchUnit-Regeln ab.

### Module über eigene Ports und Adapter verbinden

- **Entscheidung:** Das nutzende Modul definiert den Port mit eigenen Typen, ein Adapter ruft das andere Modul auf.
- **Alternativen:** Der direkte Aufruf eines freigegebenen Use Case braucht weniger Code, bindet aber `application` und
  `domain` an die Schnittstelle des anderen Moduls.
- **Folge:** Ändert sich die Schnittstelle oder wird ein Modul zu einem eigenen Dienst, ist nur der Adapter betroffen.
  Dafür entstehen je Verbindung ein Port, ein Adapter und ein Mapper.

### Reservierung als Aggregate Root

- **Entscheidung:** Aggregate Root ist die `Reservierung` mit ihren Plätzen, nicht der Saal.
- **Alternativen:** Eine `Saalbelegung` je Vorstellung enthielte die Platzregel ganz, ließe aber alle Anfragen einer
  Vorstellung nacheinander laufen. Ein Aggregat je Platz bräuchte für mehrere Plätze mehrere Aggregate je Transaktion.
- **Folge:** Reservierungen behindern sich nicht. Dass kein Platz doppelt vergeben wird, reicht über das Aggregat hinaus
  und braucht die Datenbank. Regeln über mehrere Reservierungen, etwa „keine einzelne Lücke“, wären so nicht sicher
  durchsetzbar; dann ist der Zuschnitt neu zu bewerten.

### Doppelte Vergabe mit einem Unique Constraint verhindern

- **Entscheidung:** Ein Unique Constraint auf Vorstellung, Reihe und Platz entscheidet bei gleichzeitigen Anfragen.
- **Alternativen:** Eine Sperre je Vorstellung ließe alle Anfragen nacheinander laufen. Eine Prüfung nur in der Anwendung
  hat eine Lücke zwischen Prüfen und Speichern.
- **Folge:** Abgelaufene Reservierungen müssen vor dem Einfügen gelöscht werden. Das geschieht in derselben Transaktion,
  ein Aufräum-Job ist nicht nötig. Die abgelaufenen Zeilen bleiben bis dahin gespeichert, enthalten aber keine
  persönlichen Daten.

### Zugriff mit einem Token im Header

- **Entscheidung:** Ein zufälliges Token schützt die Reservierung. Das Frontend hält es im `sessionStorage` und schickt es
  im Header.
- **Alternativen:** Nur die ID genügt nicht, weil sie im Pfad steht und damit in Logs und Traces. Ein HttpOnly-Cookie wäre
  für Schadcode auf der Seite nicht lesbar, macht die Lösung aber aufwendiger.
- **Folge:** Eine Reservierung übersteht das Neuladen, aber nicht das Schließen des Tabs. Zu den Grenzen siehe Kapitel 11.

### REST-Controller API-First generieren

- **Entscheidung:** Der Contract `openapi/openapi.yaml` entsteht zuerst. Das `openapi-generator-maven-plugin` erzeugt
  daraus bei jedem Build die REST-Controller, die `*ApiDelegate`-Interfaces und die API-Modelle. Von Hand geschrieben
  wird nur die Implementierung des Delegates im Web-Adapter.
- **Alternativen:** Bei Code-First entsteht der Contract aus annotierten Controllern, etwa mit springdoc. Er folgt dann
  der Implementierung, statt sie vorzugeben. Von Hand geschriebene Controller müssten zusätzlich gegen den Contract
  geprüft werden.
- **Folge:** Backend und API-Client des Frontends beruhen auf demselben Contract. Generierter Code wird nicht
  bearbeitet und nicht eingecheckt. Der Contract bleibt bei OpenAPI 3.1.0, weil der eingesetzte Generator 3.2.0
  ablehnt.

### Frontend im Dockerfile bauen

- **Entscheidung:** `frontend/` ist ein eigenständiges npm-Projekt. Eine Node-Stufe im Dockerfile baut es, Spring Boot
  liefert das Ergebnis aus.
- **Alternativen:** Das `frontend-maven-plugin` baut alles mit Maven, bindet das Frontend aber daran und wird nicht aktiv
  gepflegt. Ein eigener Container bringt mehr Betrieb und Routing ohne aktuellen Nutzen.
- **Folge:** `mvn verify` prüft das Frontend nicht, dafür gibt es `npm run verify`. Zum Herauslösen braucht es
  einen eigenen Webserver, der `/api` weiterleitet, und Zugriff auf den Contract. CORS ist nicht nötig.

### API-Client mit Hey API

- **Entscheidung:** `@hey-api/openapi-ts` erzeugt den Client aus dem Contract.
- **Alternativen:** `openapi-typescript` ist nur noch im Wartungsmodus. Der OpenAPI Generator braucht Java, auch in einem
  später herausgelösten Frontend.
- **Folge:** Das Werkzeug ist noch vor Version 1.0. Die Version ist deshalb exakt festgelegt.

### Browser-Tests mit Playwright

- **Entscheidung:** Playwright testet die wichtigsten Abläufe gegen den Container, der ausgeliefert wird. Die Tests liegen
  in `frontend/e2e`.
- **Alternativen:** Cypress unterstützt WebKit nur experimentell. Nur `*IT` und Vitest ließen das Zusammenspiel von
  Oberfläche, API und Datenbank ungeprüft.
- **Folge:** Die Tests brauchen Docker und einen Browser. Bisher läuft nur Chromium, Safari und Firefox sind nicht
  abgedeckt.

### OpenTelemetry über den Starter von Spring Boot

- **Entscheidung:** `spring-boot-starter-opentelemetry` mit Micrometer.
- **Alternativen:** Der OpenTelemetry Java Agent erfasst mehr ohne Code, etwa SQL-Abfragen, muss aber neben der
  Anwendung ausgeliefert werden. Der Starter der OpenTelemetry-Community wird nicht von Spring Boot verwaltet.
- **Folge:** Versionen kommen aus Spring Boot. SQL-Abfragen erscheinen nicht als eigene Spans.

### Logs nicht per OTLP exportieren

- **Entscheidung:** Logs bleiben auf der Konsole.
- **Grund:** Spring Boot bringt keine Anbindung mit; der Logback-Appender von OpenTelemetry erscheint nur als
  Alpha-Version.

### CI mit GitHub Actions

- **Entscheidung:** Jeder Push löst Build, Prüfungen und Report aus, Pull Requests zusätzlich Mutationstests und
  Browser-Tests. OWASP
  Dependency Check und `npm audit` laufen nachts. Folgejobs übernehmen das `target`-Verzeichnis des Builds als Artefakt.
  Dependabot schlägt wöchentlich neue Versionen als Pull Requests vor.
- **Grund:** Langsame oder von außen abhängige Prüfungen bremsen so nicht jeden Push.
- **Folge:** Eine neue Schwachstelle fällt erst in der Nacht auf. Workflows teilen Artefakte nur innerhalb eines Laufs,
  deshalb baut ein Pull Request noch einmal selbst.

## 10 Qualitätsanforderungen

Die Szenarien beschreiben, was die Anwendung leisten soll. Umgesetzt sind alle; die Nachweise stehen unter der
Tabelle.

| Nr. | Merkmal | Situation | Erwartetes Verhalten | Quelle |
|---|---|---|---|---|
| Q1 | Korrektheit | Mehrere Gäste reservieren gleichzeitig denselben freien Platz einer Vorstellung. | Genau eine Anfrage hat Erfolg. Alle anderen erfahren, dass der Platz vergeben ist. | Aufgabe |
| Q2 | Korrektheit | Ein Gast will einen Platz reservieren, den ein anderer in den letzten fünf Minuten reserviert oder bereits gebucht hat. | Die Reservierung wird abgelehnt. | Aufgabe |
| Q3 | Korrektheit | Ein Gast schließt die Buchung erst nach Ablauf der fünf Minuten ab. | Die Buchung wird abgelehnt, der Gast wählt erneut einen Platz. | Aufgabe |
| Q4 | Verlässliche Auskunft | Eine Reservierung läuft ohne Buchung ab. | Der Platz gilt ab diesem Moment als frei und lässt sich wieder reservieren. | Aufgabe |
| Q5 | Verlässliche Auskunft | Ein Gast ruft den Saalplan auf oder lädt ihn neu. | Jeder Platz wird mit seinem Zustand zu diesem Zeitpunkt angezeigt: frei, reserviert oder gebucht. | Aufgabe |
| Q6 | Bedienbarkeit | Ein Gast bucht zum ersten Mal. | Er wird durch drei Schritte geführt: Film und Spielzeit, Sitzplatz, persönliche Daten. | Aufgabe |
| Q7 | Bedienbarkeit | Pflichtangaben fehlen oder sind ungültig. | Die Buchung wird nicht abgeschlossen, der Gast erfährt, welche Angabe fehlt oder falsch ist. | Abgeleitet |
| Q8 | Betreibbarkeit | Die Anwendung wird auf einem Rechner mit Docker gestartet. | `docker compose up --build` startet sie samt Datenbank ohne weitere Einrichtung. | Aufgabe |
| Q9 | Datenschutz | Ein Gast gibt persönliche Daten ein. | Die Daten erscheinen weder in Logs noch in Traces oder Metriken. | `AGENTS.md` |
| Q10 | Wartbarkeit | Eine Änderung verletzt Architekturgrenzen oder senkt die Testabdeckung unter 100 %. | Der Build schlägt fehl. | `AGENTS.md` |
| Q11 | Bedienbarkeit | Ein Gast bucht mit einem mobilen Endgerät. | Er kann alle Schritte ohne Einschränkung durchführen. | Projektvorgabe |

| Szenario | Nachweis |
|---|---|
| Q1, Q2, Q4 | `ReservierenIT` mit 20 parallelen Anfragen auf denselben Platz, `BuchenIT` |
| Q3 | `BuchenIT`, auch für Buchen gleichzeitig mit dem Verfall |
| Q5 | `SaalplanTest`, `SaalplanIT`, `BuchenIT` |
| Q6, Q11 | Browser-Tests in `frontend/e2e`, am Desktop und im Smartphone-Format von Chromium |
| Q7 | `BuchenTest`, `Dateneingabe.test.tsx` |
| Q8 | Browser-Tests laufen gegen den mit Docker Compose gestarteten Container |
| Q9 | `DatenschutzTest` |
| Q10 | ArchUnit-Tests und Jacoco in `mvn verify` |

Die Aufgabe nennt keine Werte für Antwortzeiten, gleichzeitige Nutzer, Verfügbarkeit und Barrierefreiheit. Ein
bereits geöffneter Saalplan kann wenige Sekunden alt sein, siehe Kapitel 11.

## 11 Risiken und technische Schulden

### Geöffneter Saalplan kann kurz veraltet sein

- **Risiko:** Der geöffnete Saalplan wird alle fünf Sekunden neu geladen. Dazwischen, bei fehlendem Netz oder im
  Hintergrund kann er veraltet sein.
- **Auswirkung:** Ein Gast wählt einen Platz, der inzwischen vergeben ist, und wird abgewiesen. Doppelt vergeben wird
  ein Platz dadurch nicht, das verhindert der Server (Q1, Q2).
- **Umgang:** Bewusst in Kauf genommen. Benachrichtigungen vom Server wären aktueller, aber aufwendiger.

### Token lässt sich ohne HTTPS mitlesen

- **Risiko:** Die Anwendung selbst spricht nur HTTP. Token und persönliche Daten wären im Netz lesbar.
- **Auswirkung:** Wer das Token kennt, kann die Reservierung buchen oder freigeben.
- **Umgang:** Im Betrieb ist HTTPS Voraussetzung, etwa über einen vorgeschalteten Reverse Proxy.

### Schadcode auf der Seite könnte das Token lesen

- **Risiko:** Der `sessionStorage` ist für jedes Skript der Seite lesbar (XSS).
- **Auswirkung:** Wie oben, begrenzt auf laufende Reservierungen. Zu einer Buchung liefert die API keine persönlichen Daten.
- **Umgang:** Bewusst in Kauf genommen. Die Seite bindet keine fremden Skripte ein; ein HttpOnly-Cookie würde das Risiko
  beseitigen.

### Vorstellungen reichen nur 14 Tage

- **Risiko:** Neue Vorstellungen entstehen nur beim Start der Anwendung.
- **Auswirkung:** Läuft der Container länger als 14 Tage, ist das Programm leer.
- **Umgang:** Neustart. Eine Verwaltung des Programms ist nicht Teil der Aufgabe.

### Ein Gast kann viele Plätze blockieren

- **Risiko:** Ohne Benutzerkonten lässt sich nicht verlässlich begrenzen, wie viele Reservierungen jemand parallel hält.
- **Auswirkung:** Plätze sind für jeweils fünf Minuten blockiert.
- **Umgang:** Bewusst in Kauf genommen.

## 12 Glossar

| Begriff | Bedeutung |
|---|---|
| Vorstellung | Ein Film zu einer bestimmten Spielzeit |
| Spielzeit | Beginn einer Vorstellung in der Ortszeit des Kinos |
| Sitzplatz | Reihe und Platznummer im Saal |
| Saalplan | Alle 200 Plätze einer Vorstellung mit ihrem Zustand |
| frei, reserviert, gebucht | Zustände eines Platzes, berechnet aus den Reservierungen und der Uhrzeit |
| Reservierung | Hält Plätze einer Vorstellung für fünf Minuten |
| Verfall | Ende einer Reservierung ohne Buchung; die Plätze sind sofort wieder frei |
| Freigeben | Vorzeitiges Ende einer Reservierung durch den Gast |
| Buchung | Verbindlich gewordene Reservierung mit den Angaben des Gastes; verfällt nicht |
| Token | Geheimer Schlüssel zu einer Reservierung |
