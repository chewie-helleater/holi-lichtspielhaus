---
name: pr-vorbereiten
description: Prüft die Qualitäts-Gates und stellt die Pflichtnachweise für einen Pull oder Merge Request zusammen. Verwenden, wenn die Umsetzung fertig ist und bevor ein Branch gemergt, ein PR/MR erstellt oder seine Beschreibung geschrieben wird; bei superpowers vor finishing-a-development-branch.
---

# Pull Request vorbereiten

1. Änderungen gegenüber dem Main-Branch ansehen.
2. Gates ausführen:
   - immer `mvn verify`
   - bei Änderungen an `frontend/` oder am Contract zusätzlich `npm run verify` in `frontend/`
   - bei Änderungen an `domain` oder `application` zusätzlich `mvn verify -Pmutation-tests`
   - bei Änderungen an Abhängigkeiten in `pom.xml` zusätzlich `mvn verify -Powasp`
   - bei Änderungen an Abhängigkeiten in `frontend/` zusätzlich dort `npm audit --omit=dev`. Funde in
     Entwicklungswerkzeugen (`npm audit`) nennen, sie blockieren aber nicht.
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
<Ergebnis je Gate; nicht ausgeführte Gates mit Grund nennen>
```

Schlägt ein Gate fehl, die Ursache beheben oder melden. Pushen und den PR/MR erst auf ausdrücklichen Wunsch erstellen.
