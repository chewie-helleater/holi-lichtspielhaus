---
paths:
  - "frontend/**"
---

# Regeln für das Frontend

- Das Backend nur über den generierten Client in `src/generated` aufrufen. Den Code dort nicht bearbeiten,
  sondern den Contract ändern und `npm run generate` ausführen.
- Nur relative Adressen verwenden. Frontend und `/api` teilen sich eine Adresse, CORS ist nicht nötig.
- Zeitpunkte kommen in UTC. Erst bei der Anzeige mit `Intl.DateTimeFormat` ohne feste Zeitzone umrechnen, damit die
  Einstellung des Browsers gilt. Ausnahme: Spielzeiten immer mit `timeZone: 'Europe/Berlin'` anzeigen, der Ortszeit
  des Kinos. Tests dafür mit einer abweichenden Browser-Zeitzone ausführen. Reine Datumsangaben nicht über `new Date(...)` umrechnen, sonst kann der Tag
  verrutschen.
- Versionen in `package.json` exakt eintragen. TypeScript bleibt unter 6.1, solange `typescript-eslint` das verlangt.
- Tests liegen neben der Komponente (`*.test.tsx`) und suchen Elemente wie Nutzer: über Rolle und Text, nicht über
  CSS-Klassen.
- Browser-Tests liegen in `e2e/*.e2e.ts` und decken nur die wichtigsten Abläufe ab. Fehlerfälle und Randwerte gehören in
  Vitest. Jeder Test läuft am Desktop und im Smartphone-Format.
- Browser-Tests laufen parallel gegen dieselbe Datenbank. Jeder Test DARF nur eigene, erfundene Daten verwenden und nicht
  vom Zustand anderer Tests abhängen. Keine festen Wartezeiten, sondern auf sichtbare Elemente warten.
- Vor `npm run e2e` den Container neu bauen, sonst testet Playwright einen alten Stand.
- 100 % Line- und Branch-Coverage ohne `src/generated`. Schwellen und Ausschlüsse nicht aufweichen.
- Personenbezogene Daten weder in die Browser-Konsole noch in den Browser-Speicher oder in Adressen schreiben.
