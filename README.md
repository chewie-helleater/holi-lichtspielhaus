# Holi Lichtspielhaus: Online-Sitzplatzreservierung

Gäste wählen Film und Spielzeit, reservieren einen Sitzplatz für fünf Minuten und schließen die Buchung
mit ihren persönlichen Daten ab. Die Aufgabenstellung steht in `Kino-Sitzplatzreservierung.pdf`.

**Stand:** Projektgerüst mit Build, Qualitäts-Gates und Observability. Fachliche Funktionen fehlen noch.

## Technik

- Java 27, Spring Boot 4.2, Spring Modulith, hexagonale Architektur mit jMolecules
- API-Contract in `openapi/openapi.yaml`, daraus generierte Schnittstellen
- Frontend mit React, TypeScript und Vite in `frontend/`, API-Client aus dem Contract generiert
- PostgreSQL mit Liquibase, H2 für Tests
- OpenTelemetry für Traces und Metriken

Die Entwicklungsregeln stehen in `AGENTS.md`, die Architektur in `arc42/ARC42.md`.

## Voraussetzungen

- JDK 27 und Maven 3.10
- Node 22.18, 24 oder 26 für die Arbeit am Frontend
- Docker für den Start mit Docker Compose und für Integrationstests

## Starten mit Docker Compose

```bash
docker compose up --build
```

| Dienst | Adresse |
|---|---|
| Anwendung | http://localhost:8080 |
| Zustand der Anwendung | http://localhost:8080/actuator/health |
| Grafana (Traces und Metriken) | http://localhost:3000 |

## Lokal starten

Die Anwendung braucht eine erreichbare PostgreSQL-Datenbank:

```bash
DB_URL=jdbc:postgresql://localhost:5432/holi_lichtspiel DB_USER=holi_lichtspiel DB_PASSWORD=holi_lichtspiel mvn spring-boot:run
```

Das so gestartete Backend zeigt keine Oberfläche. Das Frontend läuft daneben unter http://localhost:5173 und leitet
`/api` an Port 8080 weiter:

```bash
cd frontend && npm ci && npm run dev
```

## Tests und Build

| Zweck | Befehl |
|---|---|
| Unit- und Slice-Tests | `mvn test` |
| Backend: vollständiger Build mit allen Qualitäts-Gates | `mvn verify` |
| Report zu Tests, Coverage, Checkstyle, PMD und SpotBugs (`target/site/index.html`) | `mvn clean test site` |
| Frontend: alle Prüfungen (nach `npm ci` in `frontend/`) | `npm run verify` |
| Docker-Image bauen | `docker compose build` |

## CI mit GitHub Actions

| Auslöser | Workflow | Inhalt | Artefakt |
|---|---|---|---|
| jeder Push | `ci.yml` | Build, `mvn verify`, Frontend-Prüfungen, Report | `reports` |
| Pull Request | `pull-request.yml` | Build, Mutationstests | `mutation-report` |
| jede Nacht, auch von Hand startbar | `nightly.yml` | OWASP Dependency Check, `npm audit` | `owasp-report` |

Der Report entsteht auch, wenn Prüfungen fehlschlagen. Zum Ansehen `reports` herunterladen und
`backend/site/index.html` öffnen. Der nächtliche Lauf braucht das Repository-Secret `NVD_API_KEY`.

Dependabot schlägt jeden Montag neue Versionen als Pull Requests vor (`.github/dependabot.yml`).

## Observability

Lokal werden Trace-IDs in die Logs geschrieben, aber keine Daten verschickt. Diese Umgebungsvariablen schalten
den Export ein; in `docker-compose.yml` sind sie gesetzt:

| Variable | Bedeutung |
|---|---|
| `OTEL_EXPORTER_OTLP_ENDPOINT` | OTLP-Empfänger, z. B. `http://localhost:4318`; schaltet den Export der Traces ein |
| `MANAGEMENT_OTLP_METRICS_EXPORT_ENABLED` | `true` schaltet den Export der Metriken ein |
| `MANAGEMENT_TRACING_SAMPLING_PROBABILITY` | Anteil aufgezeichneter Anfragen, Standard `1.0` |
