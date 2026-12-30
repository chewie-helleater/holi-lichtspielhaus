---
name: pr-vorbereiten
description: Prüft die Qualitäts-Gates und stellt die Pflichtnachweise für einen Pull oder Merge Request zusammen. Verwenden, wenn die Umsetzung fertig ist und bevor ein Branch gemergt, ein PR/MR erstellt oder seine Beschreibung geschrieben wird; bei superpowers vor finishing-a-development-branch.
---

# Pull Request vorbereiten

1. Änderungen gegenüber dem Main-Branch ansehen.
2. Gates ausführen:
   - immer `mvn verify`
   - bei Änderungen an `frontend/` oder am Contract zusätzlich `npm run verify` in `frontend/`
   - bei Änderungen, die die Oberfläche oder die API betreffen, zusätzlich Browser-Tests: Container mit
     `docker compose up --build --wait sitzplan-api` neu bauen, dann `npm run e2e` in `frontend/`
   - Mutationstests, OWASP Dependency Check und `npm audit` NICHT ausführen, sie laufen in der CI
3. Prüfen, ob Contract, `arc42/ARC42.md` und `README.md` zu den Änderungen passen.
4. Beschreibung mit den vier Pflichtnachweisen schreiben:

```markdown
## Design und Contract
<Link zum Design-Dokument, geänderte Stellen im Contract oder „keine API-Änderung“>

## Teststufen
<Unit/Core, Slice, Integration: was ist neu oder geändert?>

## Architektur
<Begründung für neue Ports, Adapter, Module oder Abweichungen, sonst „keine“>

## Qualitäts-Gates
<Ergebnis je Gate; nicht ausgeführte Gates mit Grund nennen. Mutationstests: „laufen in der CI dieses Pull Requests“,
OWASP und npm audit: „laufen nachts in der CI“>
```

Schlägt ein Gate fehl, die Ursache beheben oder melden. Pushen und den PR/MR erst auf ausdrücklichen Wunsch erstellen.
