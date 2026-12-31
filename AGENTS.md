# Reservierung Constitution

Online-Sitzplatzreservierung für das Holi Lichtspielhaus. Die Aufgabenstellung steht in
`Kino-Sitzplatzreservierung.pdf`.

Detailregeln je Schicht stehen in `.claude/rules/`, projekteigene Abläufe in `.claude/skills/`. Den
Entwicklungsablauf steuert das Plugin superpowers. Alle drei konkretisieren diese Konstitution; bei
Widersprüchen gilt die Konstitution.

## Core Principles

### I. API-Contract-First
Die Umsetzung jeder fachlichen Änderung MUSS mit dem aktualisierten OpenAPI-Contract
(`openapi/openapi.yaml`) beginnen. Controller-Schnittstellen MÜSSEN aus dem OpenAPI-Contract
generiert oder direkt dagegen validiert werden, bevor Implementierungsdetails in Adaptern starten.
**Rationale**: Ein verbindlicher Contract reduziert Integrationsfehler und hält Dokumentation
und Laufzeitverhalten konsistent.

### II. TDD und 100% Coverage
Tests MÜSSEN vor der Implementierung geschrieben werden (Red-Green-Refactor). Alle
Packages MÜSSEN 100% Line- und Branch-Coverage im Jacoco-Report erreichen; ausgenommen ist nur
generierter Code. Unit-Tests, Controller-Slice-Tests, Repository-Slice-Tests und End-to-End-Integrationstests MÜSSEN für
betroffene Änderungen vorliegen. ArchUnit-Regeln MÜSSEN die Architekturgrenzen prüfen.
Für das Frontend gilt dieselbe Coverage, gemessen mit Vitest. Die wichtigsten Abläufe der Oberfläche MÜSSEN Browser-Tests
mit Playwright abdecken.
**Rationale**: Hohe Änderbarkeit und geringe Regressionsrate erfordern reproduzierbare,
automatisierte Qualitätsnachweise auf allen Ebenen.

### III. Domänenfokussierte Modulgrenzen
Das System MUSS entlang klarer Geschäftsdomänen segmentiert sein. Module oder Services
DÜRFEN nur über explizite Schnittstellen miteinander kommunizieren; implizite Kopplung über
interne Implementierungsdetails ist verboten.

Braucht ein Modul ein anderes, MUSS es dafür einen eigenen ausgehenden Port in `application` definieren, der nur eigene
Typen verwendet. Ein Adapter in `infrastructure.<anderes modul>` implementiert den Port, ruft den freigegebenen Use Case
auf und übersetzt dessen Ergebnis. `application` und `domain` DÜRFEN keine Typen anderer Module verwenden, auch keine
freigegebenen; ein ArchUnit-Test prüft das. Auch Exceptions gehören dem Modul, das sie wirft, und DÜRFEN die Modulgrenze
nicht überschreiten: Ein freigegebener Use Case meldet erwartbare Fälle wie „nicht gefunden“ über seinen Rückgabewert.
**Rationale**: Strikte Domänengrenzen begrenzen Seiteneffekte und ermöglichen unabhängige
Weiterentwicklung.

### IV. Onion-Architektur
Fachlogik MUSS im Core liegen und DARF keine technischen Adapter-Details kennen. Ein- und
Ausgabewege MÜSSEN über Ports (Interfaces) modelliert und durch Adapter implementiert werden.

Jedes Modul besteht aus drei Ringen. Abhängigkeiten zeigen nur nach innen: `infrastructure` → `application` → `domain`.
Jeder Ring MUSS in seiner `package-info.java` mit der passenden jMolecules-Annotation markiert sein; sie gilt auch für
alle Unterpakete. Innerhalb von `infrastructure` DARF nur `persistence` Repositories verwenden, alle anderen Adapter
gehen über die Use Cases.

Basispaket ist `holi.lichtspielhaus`; dort liegt die Spring-Boot-Hauptklasse. Jedes direkte
Unterpaket ist ein Spring-Modulith-Modul und MUSS wie folgt aufgebaut sein (Klassennamen
beispielhaft):

```text
holi.lichtspielhaus.<modul>              z. B. holi.lichtspielhaus.reservierung
├── application                          <-- Application-Ring (Use Cases: Interfaces und Implementierungen)
│   ├── package-info.java                (@ApplicationRing)
│   ├── OrderUseCase.java                (Interface: Port für eingehende Adapter)
│   ├── OrderApplicationService.java     (implements OrderUseCase, package-private)
│   └── CustomerPort.java                (Interface: ausgehender Port zu einem anderen Modul)
├── domain                               <-- Domain-Ring, DDD-Kern (Aggregates, Value Objects, Domain Services)
│   ├── package-info.java                (@DomainRing)
│   ├── Order.java                       (implements AggregateRoot)
│   ├── OrderId.java                     (implements Identifier)
│   ├── Money.java                       (implements ValueObject)
│   ├── OrderPricingService.java         (@Service aus jMolecules)
│   └── OrderRepository.java             (Interface, extends Repository: Port zur Persistenz)
└── infrastructure                       <-- Infrastructure-Ring, Adapter (Web, DB, Messaging)
    ├── package-info.java                (@InfrastructureRing)
    ├── web
    │   ├── OrderApiDelegateImpl.java    (implements OrderApiDelegate, ruft OrderUseCase auf)
    │   ├── OrderWebMapper.java          (MapStruct-Interface: API-Modelle <-> Domain)
    │   └── generated                    (aus dem OpenAPI-Contract, nicht bearbeiten)
    │       ├── api                      (OrderApi, OrderApiController, OrderApiDelegate)
    │       └── model                    (Request- und Response-Modelle)
    ├── customer                         <-- je genutztem Modul ein Paket
    │   ├── CustomerAdapter.java         (implements CustomerPort, ruft CustomerUseCase des anderen Moduls auf)
    │   └── CustomerMapper.java          (MapStruct-Interface: Ergebnis des anderen Moduls -> Domain)
    └── persistence
        ├── OrderJpaEntity.java
        ├── OrderPersistenceMapper.java  (MapStruct-Interface: JPA-Entity <-> Domain)
        └── OrderPersistenceAdapter.java
```

Das generierte `OrderApiDelegate` MUSS der Web-Adapter implementieren, nie der Use Case. Die Schritte für
einen neuen Endpunkt beschreibt der Skill `rest-endpunkt-erstellen`.

Ports und Events, die andere Module nutzen dürfen, liegen in `application` und MÜSSEN einzeln mit
`@NamedInterface("api")` am Typ freigegeben werden. Alles andere bleibt modulintern. Aufrufen DÜRFEN sie nur Adapter in
`infrastructure` des nutzenden Moduls, siehe Prinzip III.

**Rationale**: Diese Trennung verbessert Testbarkeit, Austauschbarkeit und Wartbarkeit.

### V. Domain Driven Design (DDD)
Artefakte des DDD MÜSSEN mit jMolecules umgesetzt werden: Aggregate Roots, Entities, Value Objects,
Identifier, Repositories und Domain Events über die Interfaces, Domain Services über die Annotation.
Fachlogik gehört zuerst in Aggregates und Value Objects; Domain Services sind nur für Logik da,
die zu keinem einzelnen Objekt gehört.
**Rationale**: Die Fachlichkeit bleibt im Modell sichtbar und lässt sich automatisiert prüfen.

### VI. Technische Exzellenz und Nachweisbarkeit
Der Technologie- und Prüfstack unter „Verbindliche Architektur- und Qualitätsstandards“ ist
verbindlich. Merge in den Main-Branch ist nur zulässig, wenn Build, Tests und konfigurierte
Qualitäts-Gates erfolgreich sind.
**Rationale**: Ein einheitlicher Technologie- und Prüfstack reduziert Betriebsrisiken und
verhindert Qualitätsdrift.

### VII. Clean Code und SOLID-Prinzipien
Alle neuen und refaktorierten Klassen MÜSSEN folgende Prinzipien einhalten — Verstöße sind
Ablehnungsgrund im Code-Review:

- SOLID: Single Responsibility, Open/Closed, Liskov Substitution, Interface Segregation,
  Dependency Inversion
- Single Level of Abstraction, Principle of Least Astonishment, Information Hiding
- Law of Demeter; Tell, Don't Ask; Favor Composition over Inheritance
- **Keine statischen Methoden**, auch nicht privat oder in Tests: Sie lassen sich nicht ersetzen und erschweren das
  Testen. Erlaubt sind Factory-Methoden, die den eigenen Typ liefern, Builder sowie Methoden, bei denen Java oder ein
  Framework `static` verlangt (z. B. `main`, `@BeforeAll`, `@DynamicPropertySource`). Hilfslogik gehört in das
  passende Objekt oder in eine eigene Klasse.
- **Separation of Concerns**: Lesen, Parsen, Validieren, Erstellen von Domain-Objekten und
  Persistieren MÜSSEN in getrennten Klassen liegen. Ausgenommen sind Invarianten: Die prüft das
  Domain-Objekt selbst beim Erzeugen.
- **Integration Operation Segregation Principle (IOSP)**: Jede Klasse ist entweder eine
  *Integration* (koordiniert nur Aufrufe, enthält keine eigene Logik) oder eine *Operation*
  (enthält Logik, ruft keine anderen Services auf). Use-Case-Implementierungen in `application`
  SIND Integrationen.

**Rationale**: Konsequente Anwendung dieser Prinzipien hält den Code lesbar, testbar und wartbar;
sie sind Voraussetzung für nachhaltige Änderbarkeit und messbare Qualität.

## Verbindliche Architektur- und Qualitätsstandards
Die folgenden Standards gelten projektweit und sind nicht optional:

- Sprache und Laufzeit: Java 27, Spring Boot, Spring Modulith, Hibernate Validator.
- API-Vertrag: OpenAPI 3.1.0 mit OpenAPI Generator. Alle Endpunkte liegen unter `/api`.
- Frontend: React, TypeScript und Vite als eigenständiges npm-Projekt in `frontend/`. Es DARF das Backend nur
  über den aus dem Contract generierten Client aufrufen. Ausgeliefert wird es im Container des Backends.
- Persistenz: PostgreSQL ist der Standard und braucht kein Spring-Profil; H2 nur für lokale
  Tests/Entwicklung. Schemaänderungen ausschließlich über Liquibase.
- Zeitangaben: Zeitpunkte MÜSSEN in UTC gespeichert und übertragen werden. Nur das Frontend rechnet sie zur Anzeige
  in die Zeitzone des Browsers um. Ausnahme: Spielzeiten erscheinen immer in der Ortszeit des Kinos
  (`Europe/Berlin`). Reine Datumsangaben wie das Geburtsdatum haben keine Zeitzone und werden nie umgerechnet.
- Tests: JUnit, WireMock, `@SpringBootTest`, `@WebMvcTest`, `@DataJpaTest`,
  Testcontainers, Jacoco, PITest; im Frontend Vitest und Playwright.
- Observability: OpenTelemetry über Spring Boot und Micrometer; Traces und Metriken gehen per OTLP raus.
  Personenbezogene Daten (Name, Geburtsdatum, E-Mail-Adresse, Telefonnummer) DÜRFEN weder in Spans und
  Metriken noch in Logs stehen.
- Betriebsartefakte: Maven Build, Docker-/docker-compose-Distribution, GitHub Actions.
- Sicherheits- und Qualitätsprüfungen: OWASP Dependency Check, SonarQube, ArchUnit, PMD,
  Checkstyle, SpotBugs; im Frontend ESLint und `npm audit`. Ausgelieferte npm-Pakete DÜRFEN keine bekannten
  Schwachstellen haben.
- Mapping: Objekte zwischen Schichten oder Modulen MÜSSEN mit MapStruct übersetzt werden, in jeder Schicht. Kein Mapping
  ist das Verpacken eines einzelnen Werts (z. B. `new OrderId(wert)`) und das Zusammenfassen ganzer Domain-Objekte in
  einem Ergebnis. Die Details stehen in `.claude/rules/mapping.md`.
- Schichtgrenzen: `application` und `domain` DÜRFEN keine Typen aus `org.springframework.web..`,
  `org.springframework.http..` oder `infrastructure` verwenden.
- Transaktionsgrenze: `@Transactional` DARF nicht in `application..` platziert werden;
  für API-initiierte Commands MUSS die Annotation im eingehenden Adapter
  (`infrastructure.web` / Delegate) liegen.

Ausnahmen MÜSSEN im Plan dokumentiert, technisch begründet und vom Reviewer explizit
freigegeben werden.

## Befehle

| Zweck | Befehl |
|---|---|
| Unit- und Slice-Tests | `mvn test` |
| Alle Tests, Coverage, Checkstyle, PMD, SpotBugs | `mvn verify` |
| Report zu Tests und statischer Analyse (`target/site/index.html`) | `mvn clean test site` |
| Alle Prüfungen des Frontends (in `frontend/`) | `npm run verify` |
| Frontend lokal starten (in `frontend/`) | `npm run dev` |
| Browser-Tests gegen den laufenden Container (in `frontend/`) | `npm run e2e` |
| Nur CI: Mutationstests (Schwelle 94 %) | `mvn verify -Pmutation-tests` |
| Nur CI: OWASP Dependency Check (braucht `NVD_API_KEY`) | `mvn verify -Powasp` |
| Nur CI: Schwachstellen in ausgelieferten npm-Paketen (in `frontend/`) | `npm audit --omit=dev` |
| SonarQube (braucht einen Server) | `mvn verify sonar:sonar` |
| Anwendung mit Datenbank starten | `docker compose up --build` |

Integrationstests mit Testcontainers enden auf `IT`, laufen erst in `mvn verify` und brauchen Docker.

Agenten DÜRFEN die mit „Nur CI“ gekennzeichneten Prüfungen NICHT selbst starten, auch nicht in Plänen, Subagenten oder
zur Verifikation. Sie laufen nachträglich in GitHub Actions: Mutationstests bei jedem Pull Request, die beiden anderen
nachts. Ausnahme: Der Nutzer verlangt es ausdrücklich.

## Dokumentation
- `arc42/ARC42.md`: Architekturdokumentation nach arc42. Bei jedem Schritt ist zu prüfen, ob hier
  etwas angepasst oder ergänzt werden muss.
- `README.md`: Kurzbeschreibung des Projekts und seiner technischen Grundpfeiler sowie Anleitung für
  Einrichtung, lokalen Start, Tests, Build und Docker/Docker-Compose.

## Delivery- und Review-Workflow
Änderungen MÜSSEN den Ablauf Design -> Contract -> Test -> Implementierung -> Verifikation einhalten:

1. **Design** (`docs/superpowers/specs/`): beschreibt auch die API-Änderung und die betroffenen Module,
   Aggregates, Ports und Adapter.
2. **Plan** (`docs/superpowers/plans/`): ist nach Anforderungen geschnitten, nicht nach Schichten, und begründet
   Ausnahmen von dieser Konstitution. Aufbau siehe unten.
3. **Umsetzung** nach TDD, von außen nach innen (top-down).
4. **Verifikation**: Skill `pr-vorbereiten`, bevor ein Branch gemergt oder ein Pull Request erstellt wird.

### Aufbau des Plans

1. **Vorbereitung** (ein Task): Branch und Arbeitsordner anlegen, `mvn verify` und `npm run verify` müssen vor der
   ersten Änderung erfolgreich sein.
2. **Je Anforderung ein Task**, in der Regel je Endpunkt. Nicht betroffene Schritte entfallen:
   1. Contract anpassen und Code generieren
   2. `infrastructure.web` mit Unit-Tests und `@WebMvcTest`, der Use Case ist dabei gemockt
   3. `application`
   4. `domain`
   5. weitere Adapter, z. B. `infrastructure.persistence` mit Liquibase-Changeset
   6. `frontend`
   7. End-to-End-Test (`*IT`) mit `@SpringBootTest`, per HTTP durch den Controller,
      und bei geänderter Oberfläche ein Browser-Test mit Playwright
3. **Dokumentation und Gates** (ein Task): Skill `arc42-pflegen`, bei Bedarf `README.md`, danach Skill `pr-vorbereiten`.
4. **Gesamtprüfung des Branches** (ein Task): Review aller Änderungen. Nach Korrekturen die Gates wiederholen.

Dabei gilt:

- Jeder Task liefert etwas, das sich ansehen und ausprobieren lässt. Ist eine Anforderung dafür zu groß, wird sie
  fachlich geteilt, nicht nach Schichten.
- Keine Tasks auf Vorrat: Gemeinsame Grundlagen wie Fehlerbehandlung oder Tabellen entstehen in dem Task, der sie zuerst
  braucht, und nur im nötigen Umfang.
- Braucht ein Schritt Typen einer inneren Schicht, legt er nur deren Signaturen an. Tests in `application` dürfen rot
  bleiben, bis der Schritt `domain` fertig ist. Tests dafür nicht abschalten.
- Am Ende jedes Tasks MÜSSEN `mvn verify` und, falls betroffen, `npm run verify` und `npm run e2e` erfolgreich sein. Innerhalb des Tasks
  genügen die Tests der bearbeiteten Schicht, weil Coverage und Anwendungsstart erst mit allen Schichten stimmen.
- Nach jedem Task für eine Anforderung anhalten: kurz zeigen, was neu ist und wie man es ausprobiert, und auf die
  Freigabe des Nutzers warten. Das geht der Vorgabe von superpowers vor, ohne Pause durchzuarbeiten.

Kleine Änderungen ohne fachliche Auswirkung brauchen kein Design-Dokument und keinen Plan.

Jeder Pull Request MUSS enthalten:

1. Referenz auf Design und aktualisierten Contract.
2. Nachweis der betroffenen Teststufen (Unit/Core, Slice, Integration).
3. Architekturbegründung bei neuen Ports, Adaptern, Modulen oder Abweichungen von dieser Konstitution.
4. Ergebnis der verpflichtenden Qualitäts-Gates.

Fehlende Nachweise führen zur Ablehnung des Pull Requests.

## Governance
Diese Konstitution hat Vorrang vor abweichenden Teamkonventionen.
