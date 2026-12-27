---
paths:
  - "frontend/**"
---

# Regeln für das Frontend

- Das Backend nur über den generierten Client in `src/generated` aufrufen. Den Code dort nicht bearbeiten,
  sondern den Contract ändern und `npm run generate` ausführen.
- Nur relative Adressen verwenden. Frontend und `/api` teilen sich eine Adresse, CORS ist nicht nötig.
- Versionen in `package.json` exakt eintragen. TypeScript bleibt unter 6.1, solange `typescript-eslint` das verlangt.
- Tests liegen neben der Komponente (`*.test.tsx`) und suchen Elemente wie Nutzer: über Rolle und Text, nicht über
  CSS-Klassen.
- 100 % Line- und Branch-Coverage ohne `src/generated`. Schwellen und Ausschlüsse nicht aufweichen.
- Personenbezogene Daten weder in die Browser-Konsole noch in den Browser-Speicher oder in Adressen schreiben.
