---
paths:
  - "openapi/**"
---

# Regeln für den OpenAPI-Contract

- `openapi: 3.1.0` verwenden. Der eingesetzte Generator (7.28.0) lehnt 3.2.0 ab.
- Jede Operation braucht einen Tag und eine `operationId`: Aus Tags entstehen die `*ApiDelegate`-Interfaces,
  aus der `operationId` die Methodennamen.
- Eingaben im Contract einschränken (Pflichtfelder, Längen, Formate, Wertebereiche); daraus entsteht die
  Validierung.
- Zeitpunkte als `format: date-time` in UTC (`2027-01-15T19:30:00Z`), reine Datumsangaben als `format: date`.
- Auch Fehlerantworten beschreiben.
- Alle Pfade gelten relativ zu `/api` (`servers`); `/api` nicht in den Pfaden wiederholen.
- Nach Änderungen `mvn generate-sources` ausführen. Der Code landet je Modul in
  `holi.lichtspielhaus.<modul>.infrastructure.web.generated`. Den Client des Frontends erzeugt `npm run generate` in
  `frontend/`.
- Neue Tags und Schemas in `pom.xml` bei der Generator-Ausführung des Moduls eintragen (`apisToGenerate`,
  `modelsToGenerate`), sonst entsteht dafür kein Code.
