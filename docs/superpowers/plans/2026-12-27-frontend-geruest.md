# Frontend-Gerüst: Umsetzungsplan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Eine React-Startseite, die im selben Container wie das Backend ausgeliefert wird und ihren API-Client aus dem Contract erzeugt.

**Architecture:** `frontend/` ist ein eigenständiges npm-Projekt. Das Dockerfile baut es in einer Node-Stufe und legt das Ergebnis in die statischen Ressourcen von Spring Boot. Oberfläche und Endpunkte unter `/api` teilen sich eine Adresse.

**Tech Stack:** React, TypeScript, Vite, Vitest, React Testing Library, happy-dom, ESLint, Hey API, Docker

**Spec:** [2026-12-27-frontend-geruest-design.md](../specs/2026-12-27-frontend-geruest-design.md)

## Global Constraints

- Versionen exakt ohne `^` eintragen. Zusammen geprüft: `react`/`react-dom` 19.3.1, `vite` 8.4.6, `@vitejs/plugin-react` 6.4.0, `typescript` 6.0.3, `@hey-api/openapi-ts` 0.99.0, `vitest`/`@vitest/coverage-v8` 5.1.2, `happy-dom` 21.0.4, `@testing-library/react` 16.3.3, `@testing-library/dom` 10.4.2, `@testing-library/jest-dom` 8.0.0, `eslint` 10.17.0, `@eslint/js` 10.0.1, `typescript-eslint` 8.77.0, `eslint-plugin-react-hooks` 7.1.1, `@types/react` 19.3.4, `@types/react-dom` 19.3.0, `@types/node` 22.20.8.
- TypeScript bleibt unter 6.1 (Vorgabe von `typescript-eslint`).
- Node `^22.18.0 || ^24.0.0 || >=26.0.0`; Docker-Image `node:26-alpine`.
- 100 % Line- und Branch-Coverage; ausgenommen nur `src/generated`, Testdateien und Test-Setup.
- `frontend/src/generated`, `node_modules`, `dist` und `coverage` kommen nicht ins Git.
- Kein Routing, kein TanStack Query, keine Gestaltung, keine CI-Pipeline.
- Umsetzung auf dem Branch `frontend-geruest`. Wird ein `git commit` abgelehnt, den Befehl an den Nutzer geben.

## Review Focus

- Unbekannte Adresse unter `/api`: Antwort 404, nicht die HTML-Seite (Task 2, Schritt 5).
- `node_modules` und `dist` vom Entwicklerrechner: dürfen nicht ins Image gelangen (Task 2, Schritt 3).
- `package-lock.json` von macOS: `npm ci` muss auch im Linux-Image funktionieren (Task 2, Schritt 5).
- Contract geändert, Client veraltet: jeder Build erzeugt ihn neu (Task 1, Schritt 6).
- `#root` fehlt in `index.html`: verständlicher Fehler statt leerer Seite (Task 1, Schritt 2).

---

### Task 1: Eigenständiges Frontend mit Prüfungen

**Files:**
- Modify: `openapi/openapi.yaml`, `.gitignore`
- Create: `frontend/package.json`, `frontend/package-lock.json`, `frontend/tsconfig.json`, `frontend/vite.config.ts`, `frontend/openapi-ts.config.ts`, `frontend/eslint.config.js`, `frontend/index.html`, `frontend/src/main.tsx`, `frontend/src/App.tsx`
- Test: `frontend/src/test-setup.ts`, `frontend/src/App.test.tsx`, `frontend/src/main.test.tsx`

**Interfaces:**
- Produces: `npm run build` schreibt nach `frontend/dist`; `npm run verify` ist das Gate; `export function App()` in `App.tsx`.

- [ ] **Step 1: Contract und Projekt einrichten**

In `openapi/openapi.yaml` vor `paths` ergänzen:

```yaml
servers:
  - url: /api
```

In `.gitignore` ergänzen:

```text
# Frontend
frontend/node_modules/
frontend/dist/
frontend/coverage/
frontend/src/generated/
```

`package.json`: `name` `lichtspielhaus-frontend`, `private`, `type: module`, `engines.node` wie oben, Versionen wie oben (nur `react` und `react-dom` unter `dependencies`) und diese Skripte:

```json
{
  "generate": "openapi-ts",
  "dev": "npm run generate && vite",
  "typecheck": "tsc --noEmit",
  "lint": "eslint . --max-warnings 0",
  "test": "vitest run --coverage",
  "build": "npm run generate && npm run typecheck && vite build",
  "verify": "npm run build && npm run lint && npm run test"
}
```

`openapi-ts.config.ts`: `defineConfig({ input: '../openapi/openapi.yaml', output: 'src/generated' })`.

`vite.config.ts`:

```ts
import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react()],
  server: { port: 5173, strictPort: true, proxy: { '/api': 'http://localhost:8080' } },
  test: {
    environment: 'happy-dom',
    setupFiles: './src/test-setup.ts',
    coverage: {
      include: ['src/**/*.{ts,tsx}'],
      exclude: ['src/generated/**', 'src/test-setup.ts', 'src/**/*.test.{ts,tsx}'],
      thresholds: { lines: 100, branches: 100 },
    },
  },
});
```

`tsconfig.json`: `target` ES2023, `lib` ES2023/DOM/DOM.Iterable, `module` ESNext, `moduleResolution` bundler, `jsx` react-jsx, `strict`, `noUnusedLocals`, `noUnusedParameters`, `noUncheckedIndexedAccess`, `skipLibCheck`, `noEmit`, `types: ["vite/client"]`; `include`: `src`, `vite.config.ts`, `openapi-ts.config.ts`.

`eslint.config.js`: `defineConfig` mit `globalIgnores(['dist', 'coverage', 'src/generated'])`, `js.configs.recommended`, `tseslint.configs.recommended`, `reactHooks.configs.flat.recommended`.

`index.html`: `lang="de"`, Viewport-Meta, Titel `Holi Lichtspielhaus`, `<div id="root"></div>`, Modul-Skript `/src/main.tsx`.

`src/test-setup.ts`: importiert `@testing-library/jest-dom/vitest` und ruft `afterEach(cleanup)` auf.

Danach `npm install` in `frontend/` ausführen.

- [ ] **Step 2: Fehlschlagende Tests schreiben**

`App.test.tsx`:

```tsx
test('zeigt den Namen des Kinos als Überschrift', () => {
  render(<App />);
  expect(screen.getByRole('heading', { level: 1, name: 'Holi Lichtspielhaus' })).toBeInTheDocument();
});
```

`main.test.tsx`:

```tsx
beforeEach(() => {
  vi.resetModules();
  document.body.innerHTML = '';
});

test('zeigt die App im Element #root', async () => {
  document.body.innerHTML = '<div id="root"></div>';
  await act(() => import('./main'));
  expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Holi Lichtspielhaus');
});

test('meldet ein fehlendes Element #root', async () => {
  await expect(import('./main')).rejects.toThrow('Element #root fehlt in index.html');
});
```

- [ ] **Step 3: Fehlschlag prüfen**

Run: `npm test` in `frontend/`
Expected: FAIL, `./App` und `./main` lassen sich nicht auflösen.

- [ ] **Step 4: `App.tsx` und `main.tsx` umsetzen**

`App()` zeigt in `<main>` die Überschrift und den Satz „Hier kannst du bald deinen Sitzplatz reservieren.“
`main.tsx` sucht `#root`, wirft sonst `Error('Element #root fehlt in index.html')` und rendert `<App />` in `StrictMode`.

- [ ] **Step 5: Gate ausführen**

Run: `npm run verify`
Expected: Build, ESLint und 3 Tests erfolgreich, Coverage 100 %.

- [ ] **Step 6: Erzeugung des Clients prüfen**

`frontend/src/generated` löschen und `npm run build` ausführen.
Expected: Das Verzeichnis ist wieder da, `client.gen.ts` enthält `baseUrl: '/api'`, `git status` zeigt es nicht an.

- [ ] **Step 7: Commit**

```bash
git add openapi/openapi.yaml .gitignore frontend && git commit -m "Frontend-Gerüst mit React und generiertem API-Client anlegen"
```

### Task 2: Auslieferung im gemeinsamen Container

**Files:**
- Create: `.dockerignore`
- Modify: `Dockerfile`

**Interfaces:**
- Consumes: `npm run build` und `frontend/dist` aus Task 1.
- Produces: Image, das die Startseite unter `/` ausliefert.

- [ ] **Step 1: Ausgangslage prüfen**

Run: `docker compose up --build -d`, dann `curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/`
Expected: 404, es gibt noch keine Startseite.

- [ ] **Step 2: Node-Stufe ergänzen**

Im `Dockerfile` vor der Maven-Stufe:

```dockerfile
FROM node:26-alpine AS frontend
WORKDIR /workspace/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY openapi ../openapi
COPY frontend ./
RUN npm run build
```

In der Maven-Stufe nach `COPY src ./src`:

```dockerfile
COPY --from=frontend /workspace/frontend/dist ./src/main/resources/static
```

- [ ] **Step 3: `.dockerignore` anlegen**

Einträge: `.git`, `.idea`, `.claude`, `target`, `docs`, `frontend/node_modules`, `frontend/dist`, `frontend/coverage`, `frontend/src/generated`.

- [ ] **Step 4: Neu bauen und starten**

Run: `docker compose up --build -d`
Expected: `npm ci` und beide Builds erfolgreich, alle Container laufen.

- [ ] **Step 5: Auslieferung prüfen**

| Adresse auf Port 8080 | Erwartet |
|---|---|
| `/` | 200, HTML mit `<div id="root">` |
| die in der Seite genannte Datei unter `/assets/` | 200, JavaScript |
| `/actuator/health` | `UP` |
| `/api/gibt-es-nicht` | 404, kein HTML der Startseite |

Zusätzlich die Startseite im Browser öffnen: Überschrift sichtbar, keine Fehler in der Konsole. Danach `docker compose down`.

- [ ] **Step 6: Commit**

```bash
git add Dockerfile .dockerignore && git commit -m "Frontend im gemeinsamen Container ausliefern"
```

### Task 3: Vorgaben und Dokumentation

**Files:**
- Create: `.claude/rules/frontend.md`
- Modify: `AGENTS.md`, `.claude/rules/openapi.md`, `.claude/skills/pr-vorbereiten/SKILL.md`, `.claude/skills/rest-endpunkt-erstellen/SKILL.md`, `arc42/ARC42.md`, `README.md`

**Interfaces:**
- Consumes: Befehle und Pfade aus Task 1 und 2.

- [ ] **Step 1: `AGENTS.md` ergänzen**

- Standards: Frontend mit React, TypeScript und Vite in `frontend/`. Es DARF das Backend nur über den aus dem Contract generierten Client aufrufen. Endpunkte liegen unter `/api`.
- Abschnitt II: Coverage-Vorgabe gilt auch für das Frontend, dort mit Vitest gemessen.
- Befehle: `npm run verify` (alle Prüfungen) und `npm run dev` (lokaler Start), jeweils in `frontend/`.
- Umsetzungsschritte: nach `infrastructure.web` den Schritt `frontend` einfügen.

- [ ] **Step 2: Regeln und Skills anpassen**

- `rules/frontend.md` mit `paths: ["frontend/**"]`: `src/generated` nicht bearbeiten; nur relative Adressen, kein CORS; Versionen exakt; TypeScript unter 6.1; Tests suchen Elemente wie Nutzer über Rolle und Text; keine personenbezogenen Daten in Konsole oder Browser-Speicher.
- `rules/openapi.md`: nach Änderungen zusätzlich `npm run generate` in `frontend/`.
- `pr-vorbereiten`: bei Änderungen an `frontend/` oder am Contract zusätzlich `npm run verify`.
- `rest-endpunkt-erstellen`, Schritt 2: zusätzlich `npm run generate` in `frontend/`.

- [ ] **Step 3: `README.md` und `arc42/ARC42.md` ergänzen**

- README: Technik, Node als Voraussetzung, lokaler Start des Frontends unter `http://localhost:5173`, Gate. Hinweis: Ein mit Maven gestartetes Backend zeigt keine Oberfläche.
- arc42 über den Skill `arc42-pflegen`: Baustein Frontend, ein gemeinsamer Container und die Entscheidung für den Build im Dockerfile samt Alternativen und späterem Herauslösen.

- [ ] **Step 4: Gesamtprüfung**

Run: `mvn verify` und `npm run verify`
Expected: beide erfolgreich.

- [ ] **Step 5: Commit**

```bash
git add AGENTS.md README.md arc42 .claude/rules .claude/skills && git commit -m "Vorgaben und Dokumentation um das Frontend ergänzen"
```
