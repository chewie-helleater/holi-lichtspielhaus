---
paths:
  - "src/**/infrastructure/**/*.java"
  - "src/main/resources/db/**"
---

# Regeln für `infrastructure`

## Web (`infrastructure.web`)

- Delegates implementieren die generierten `*ApiDelegate`-Interfaces. Code in `generated` nie bearbeiten,
  sondern `openapi/openapi.yaml` ändern.
- `@Transactional` für API-initiierte Commands liegt am Delegate.
- Transport-nahe Datentypen (generierte Modelle, `byte[]`) vor dem Aufruf eines Ports in anwendungsnahe
  Typen überführen.
- Zeitpunkte in Antworten mit Offset `Z` ausgeben. Eingaben mit anderem Offset in `Instant` umwandeln.
- Fachlogik nur über die `*UseCase`-Interfaces aufrufen, nie über deren Implementierungen, Repositories oder
  `infrastructure.persistence`. Das gilt für alle Adapter außer der Persistenz; ein ArchUnit-Test prüft es.

## Persistenz (`infrastructure.persistence`)

- JPA-Entities sind von Domain-Objekten getrennt und verlassen dieses Paket nicht.
- Der Persistence Adapter implementiert das Repository-Interface aus `domain`.
- Schemaänderungen nur über neue Liquibase-Changesets; bereits ausgeführte Changesets nicht ändern.
- Spalten für Zeitpunkte sind `timestamp with time zone`, für reine Datumsangaben `date`.
- Changesets müssen auf PostgreSQL und H2 laufen.

## Andere Module (`infrastructure.<anderes modul>`)

- Nur hier Use Cases anderer Module aufrufen. Der Adapter implementiert den `*Port` aus `application` und übersetzt das
  Ergebnis per Mapper in eigene Typen; fremde Typen verlassen das Paket nicht.
- Je genutztem Modul ein Paket mit dessen Namen, z. B. `reservierung.infrastructure.programm`.

## Observability

- Eigene Messpunkte nur hier, nie in `domain` oder `application`, und über Micrometer
  (`ObservationRegistry`), nicht über die OpenTelemetry-API.
- HTTP-Anfragen und Aufrufe zwischen Modulen werden automatisch erfasst; dafür keine eigenen Spans anlegen.
- Werte mit vielen Ausprägungen (z. B. eine Reservierungs-ID) nur als `highCardinalityKeyValue`, sonst
  wächst die Zahl der Metriken unkontrolliert.
