# Architekturdokumentation: Online-Sitzplatzreservierung

Stand: Projektgerüst. Kapitel ohne Inhalt werden mit den ersten Features gefüllt.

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
C4Context
    Person(gast, "Gast", "Reserviert und bucht einen Sitzplatz")
    System(reservierung, "Online-Sitzplatzreservierung", "Spring-Boot-Anwendung")
    System_Ext(otel, "Observability-Plattform", "Empfängt Traces und Metriken")
    Rel(gast, reservierung, "Nutzt", "HTTP")
    Rel(reservierung, otel, "Sendet Traces und Metriken", "OTLP/HTTP")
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
| `reservierung` | Saalplan, Reservierungen für fünf Minuten und verbindliche Buchungen. Holt Angaben zur Vorstellung über den eigenen `VorstellungPort`; dessen Adapter ruft `programm` auf. |

Eine Reservierung lässt sich vorzeitig freigeben, eine Buchung nicht.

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

„Anderen Platz wählen“ löscht die Reservierung samt Plätzen über `DELETE /api/reservierungen/{id}` mit Token. Der Platz ist
sofort für alle frei. Eine schon gelöschte Reservierung (404) gilt im Frontend als freigegeben; ist sie schon gebucht
(409), zeigt es die Bestätigung.

## 7 Verteilungssicht

```mermaid
C4Deployment
    Deployment_Node(compose, "Docker Compose") {
        Container(app, "sitzplan-api", "Spring Boot, Java 27, enthält das gebaute React-Frontend", "Port 8080")
        ContainerDb(db, "postgres", "PostgreSQL 16", "Reservierungsdaten")
        Container(lgtm, "otel-lgtm", "OpenTelemetry Collector, Grafana", "Port 3000, nur lokal")
    }
    Rel(app, db, "Liest und schreibt", "JDBC")
    Rel(app, lgtm, "Sendet Traces und Metriken", "OTLP/HTTP 4318")
```

`otel-lgtm` ist für Entwicklung und Demo gedacht, nicht für den Produktivbetrieb.

## 8 Querschnittliche Konzepte

### Schichtgrenzen

- Jedes Modul besteht aus den Ringen `domain`, `application` und `infrastructure`. Abhängigkeiten zeigen nur nach innen;
  ArchUnit-Tests prüfen das anhand der jMolecules-Annotationen an den Paketen.
- Innerhalb von `infrastructure` greift nur `persistence` auf Repositories zu, alle anderen Adapter nutzen Use Cases.
- `domain` und `application` kennen weder Adapter noch Spring Web; ein ArchUnit-Test prüft das. Das generierte
  `*ApiDelegate` implementiert deshalb der Web-Adapter, nicht der Use Case.

### Fehlerantworten

- Fehler sind `application/problem+json` nach RFC 9457. Fachliche Fehler haben einen eigenen `type`
  (`urn:holi:problem:<name>`), an dem das Frontend sie unterscheidet.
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
- Buchen, Freigeben und das Löschen abgelaufener Reservierungen sperren dieselbe Zeile. Wer zuerst kommt, gewinnt; der andere sieht
  danach den neuen Stand. Die Uhrzeit liest das Buchen deshalb erst nach dem Warten auf die Sperre.
- Zu jeder Reservierung gehört ein geheimes Token. Der Server gibt es nur einmal heraus und speichert nur den Hash.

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
- Personenbezogene Daten dürfen nicht in Spans, Metriken oder Logs stehen. `DatenschutzTest` prüft Spans und Logs beim
  Buchen.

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

Die Szenarien beschreiben, was die Anwendung leisten soll. Umgesetzt sind davon bisher nur Q8 und Q10.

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

Die Aufgabe nennt keine Werte für Antwortzeiten, gleichzeitige Nutzer, Verfügbarkeit und Barrierefreiheit. Ein
bereits geöffneter Saalplan kann wenige Sekunden alt sein, siehe Kapitel 11.

## 11 Risiken und technische Schulden

### Geöffneter Saalplan kann kurz veraltet sein

- **Risiko:** Der geöffnete Saalplan wird alle fünf Sekunden neu geladen. Dazwischen, bei fehlendem Netz oder im
  Hintergrund kann er veraltet sein.
- **Auswirkung:** Ein Gast wählt einen Platz, der inzwischen vergeben ist, und wird abgewiesen. Doppelt vergeben wird
  ein Platz dadurch nicht, das muss der Server verhindern (Q1, Q2).
- **Umgang:** Bewusst in Kauf genommen. Benachrichtigungen vom Server wären aktueller, aber aufwendiger.

## 12 Glossar

Noch offen.
