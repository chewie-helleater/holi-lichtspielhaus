# Architekturdokumentation: Online-Sitzplatzreservierung

Stand: Projektgerüst. Kapitel ohne Inhalt werden mit den ersten Features gefüllt.

## 1 Einführung und Ziele

Gäste des Holi Lichtspielhauses reservieren online einen Sitzplatz und buchen ihn verbindlich. Wichtigstes
Qualitätsziel ist Korrektheit bei parallelen Anfragen: Ein Platz darf nie doppelt vergeben werden.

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

- Modularer Monolith mit Spring Modulith, je Modul hexagonal aufgebaut
- API-Contract zuerst, Schnittstellen werden daraus generiert

## 5 Bausteinsicht

Noch keine fachlichen Module. Geplant ist als erstes Modul `reservierung`.

## 6 Laufzeitsicht

Noch keine fachlichen Abläufe.

## 7 Verteilungssicht

```mermaid
C4Deployment
    Deployment_Node(compose, "Docker Compose") {
        Container(app, "sitzplan-api", "Spring Boot, Java 27", "Port 8080")
        ContainerDb(db, "postgres", "PostgreSQL 16", "Reservierungsdaten")
        Container(lgtm, "otel-lgtm", "OpenTelemetry Collector, Grafana", "Port 3000, nur lokal")
    }
    Rel(app, db, "Liest und schreibt", "JDBC")
    Rel(app, lgtm, "Sendet Traces und Metriken", "OTLP/HTTP 4318")
```

`otel-lgtm` ist für Entwicklung und Demo gedacht, nicht für den Produktivbetrieb.

## 8 Querschnittliche Konzepte

### Schichtgrenzen

- `domain` und `application` kennen weder Adapter noch Spring Web; ein ArchUnit-Test prüft das. Das generierte
  `*ApiDelegate` implementiert deshalb der Web-Adapter, nicht der Use Case.

### Observability

- HTTP-Anfragen und Aufrufe zwischen Modulen erzeugen automatisch Spans. Ein mitgeschickter
  `traceparent`-Header wird fortgesetzt.
- Alle Anfragen werden aufgezeichnet. Bei hoher Last lässt sich der Anteil per Umgebungsvariable senken.
- Logs gehen auf die Konsole und enthalten Trace- und Span-ID.
- `domain` und `application` kennen weder Micrometer noch OpenTelemetry; ein ArchUnit-Test prüft das.
- Personenbezogene Daten dürfen nicht in Spans, Metriken oder Logs stehen.

## 9 Architekturentscheidungen

### OpenTelemetry über den Starter von Spring Boot

- **Entscheidung:** `spring-boot-starter-opentelemetry` mit Micrometer.
- **Alternativen:** Der OpenTelemetry Java Agent erfasst mehr ohne Code, etwa SQL-Abfragen, muss aber neben der
  Anwendung ausgeliefert werden. Der Starter der OpenTelemetry-Community wird nicht von Spring Boot verwaltet.
- **Folge:** Versionen kommen aus Spring Boot. SQL-Abfragen erscheinen nicht als eigene Spans.

### Logs nicht per OTLP exportieren

- **Entscheidung:** Logs bleiben auf der Konsole.
- **Grund:** Spring Boot bringt keine Anbindung mit; der Logback-Appender von OpenTelemetry erscheint nur als
  Alpha-Version.

## 10 Qualitätsanforderungen

Noch offen.

## 11 Risiken und technische Schulden

Noch offen.

## 12 Glossar

Noch offen.
