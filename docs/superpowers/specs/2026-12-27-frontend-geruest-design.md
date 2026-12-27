# Design: Frontend-Gerüst

Status: freigegeben am 27.12.2026, danach um Ergebnisse des Vorversuchs ergänzt

## Ziel

Die Anwendung bekommt eine Weboberfläche. Frontend und Backend bilden zusammen ein Self-Contained System in
einem Container. Das Frontend soll sich später herauslösen lassen, ohne den React-Code umzubauen.

Dieses Design umfasst nur das Gerüst: eine Startseite, Build, Tests und Auslieferung.

**Nicht enthalten:** Buchungsschritte, Saalplan, Gestaltung, Seiten-Routing und CI-Pipeline. Der Buchungsablauf
bekommt ein eigenes Design.

## Geprüfte Wege

| Weg | Bewertung |
|---|---|
| Maven mit `frontend-maven-plugin` (eirslett) | Ein Build für alles, bindet das Frontend aber an Maven. Laut README nicht aktiv gepflegt. |
| **Node-Stufe im Dockerfile** | **Gewählt.** Beide Teile bauen unabhängig, ausgeliefert wird ein Container. |
| Eigener Container von Anfang an | Mehr Betrieb und Routing ohne aktuellen Nutzen. |

## Aufbau

```text
sitzplatzreservierung
├── openapi/openapi.yaml       gemeinsamer Contract
├── src/                       Backend
├── frontend/
│   ├── package.json           Skripte und Abhängigkeiten
│   ├── package-lock.json
│   ├── vite.config.ts         Build, Proxy, Testkonfiguration
│   ├── openapi-ts.config.ts   Generator für den API-Client
│   ├── index.html
│   └── src/
│       ├── main.tsx           Einstieg
│       ├── App.tsx            Startseite
│       └── generated/         API-Client, nicht bearbeiten, nicht im Git
├── .dockerignore
└── Dockerfile
```

**Technik:** React 19, TypeScript 6, Vite 8, npm. Node 26 im Docker-Image, lokal genügt Node 22.18 oder neuer.
TypeScript 7 geht noch nicht, weil `typescript-eslint` eine Version unter 6.1 verlangt.
Die genauen Versionen stehen in `package.json` und `package-lock.json`.

### API-Client

- `@hey-api/openapi-ts` erzeugt ihn aus `openapi/openapi.yaml`. Die Version wird exakt festgelegt, weil das
  Werkzeug noch vor 1.0 ist.
- TanStack Query kommt mit dem ersten Endpunkt dazu, vorher hat es keine Aufgabe.
- Der Contract hat noch keine Endpunkte. Ein Vorversuch mit einem Beispiel-Contract in OpenAPI 3.1 war
  erfolgreich: Der Client ließ sich übersetzen, auch der leere Contract funktioniert.

### Pfade

- Alle Endpunkte liegen unter `/api`. Das legt `servers: [{ url: /api }]` im Contract fest, Backend und Client
  lesen es von dort.
- Alles andere gehört dem Frontend, ausgenommen `/actuator` und die API-Dokumentation von springdoc.
- Das Frontend ruft nur relative Adressen auf. Deshalb braucht es kein CORS, auch nicht nach dem Herauslösen,
  solange ein Webserver `/api` weiterleitet.

### Build im Dockerfile

1. Node-Stufe: `npm ci`, API-Client erzeugen, `npm run build`.
2. Maven-Stufe: übernimmt das Ergebnis nach `src/main/resources/static` und baut das JAR.
3. Laufzeit-Stufe: unverändert, nur Java.

`.dockerignore` hält `node_modules`, `target` und `.git` aus dem Build heraus.

### Lokale Entwicklung

`npm run dev` startet das Frontend auf Port 5173 und leitet `/api` an `localhost:8080` weiter. Ein lokal mit Maven
gestartetes Backend liefert keine Oberfläche aus.

## Qualität

| Zweck | Befehl in `frontend/` |
|---|---|
| Alle Prüfungen | `npm run verify` |

`npm run verify` führt Typprüfung, ESLint, Tests mit Vitest, React Testing Library und happy-dom sowie den Build aus. Für das
Frontend gilt wie im Backend 100 % Line- und Branch-Coverage ohne generierten Code. Auch `main.tsx` zählt mit.

`mvn verify` prüft das Frontend nicht. Deshalb wird `npm run verify` ein eigenes Pflicht-Gate.

## Änderungen an den Vorgaben

- `AGENTS.md`: Technik, Verzeichnis, Befehl und Gate für das Frontend; der Client kommt aus dem Contract.
- `.claude/rules/frontend.md`: neue Regeln für `frontend/**`.
- `.claude/rules/openapi.md`: nach Änderungen auch den API-Client erzeugen.
- Skill `pr-vorbereiten`: `npm run verify` als Gate.
- Skill `rest-endpunkt-erstellen`: API-Client nach Contract-Änderungen neu erzeugen.
- `arc42/ARC42.md`: Entscheidung und Bausteine. `README.md`: Voraussetzungen und Start.

Module, Aggregates und Ports im Backend ändern sich nicht.

## Fertig, wenn

1. `docker compose up --build` unter `http://localhost:8080` die Startseite zeigt.
2. `/actuator/health` weiterhin `UP` meldet.
3. `mvn verify` und `npm run verify` erfolgreich sind.
4. Der Generator mit einem Beispiel-Contract in OpenAPI 3.1 einen Client erzeugt, der sich übersetzen lässt, und
   das generierte Backend dessen Endpunkt unter `/api` ablegt (im Vorversuch erfüllt).

## Später herauslösen

`frontend/` bekommt dann ein eigenes Dockerfile mit Webserver, der `/api` weiterleitet. Im Backend entfällt die
Node-Stufe. Der Contract muss für beide Seiten erreichbar bleiben, etwa als veröffentlichtes Artefakt.
