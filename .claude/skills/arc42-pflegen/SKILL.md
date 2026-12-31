---
name: arc42-pflegen
description: Erstellt oder aktualisiert die Architekturdokumentation arc42/ARC42.md. Verwenden nach Änderungen an Modulen, Ports, Adaptern, Schnittstellen, Technologie oder Betrieb und wenn nach arc42, C4- oder Sequenzdiagrammen gefragt wird.
---

# arc42 pflegen

1. `arc42/ARC42.md` lesen. Ist die Datei leer, die zwölf arc42-Kapitel anlegen.
2. Betroffene Kapitel bestimmen:

| Änderung | Kapitel |
|---|---|
| Fachliche Ziele, Qualitätsziele | 1 Einführung und Ziele, 10 Qualitätsanforderungen |
| Vorgaben | 2 Randbedingungen |
| Externe Schnittstellen | 3 Kontextabgrenzung |
| Grundlegende Ansätze | 4 Lösungsstrategie |
| Module, Ports, Adapter | 5 Bausteinsicht |
| Abläufe | 6 Laufzeitsicht |
| Docker, Datenbank, Umgebungen | 7 Verteilungssicht |
| Übergreifende Regeln (Transaktionen, Fehler, Validierung) | 8 Querschnittliche Konzepte |
| Entscheidungen mit Alternativen | 9 Architekturentscheidungen |
| Bekannte Schwächen | 11 Risiken und technische Schulden |
| Neue Fachbegriffe | 12 Glossar |

3. Nur diese Kapitel ändern.

## Diagramme

- Struktur als C4-Diagramm: Kontext in Kapitel 3, Container und Komponenten in Kapitel 5.
- C4-Diagramme als Mermaid-`flowchart` schreiben, nicht mit `C4Context`, `C4Component` oder `C4Deployment`: Die zeichnen
  Pfeile und Beschriftungen immer dunkelgrau, im dunklen Farbschema sind sie unlesbar. Aufbau und Farben (`classDef`)
  von den vorhandenen Diagrammen übernehmen.
- Abläufe als Sequenzdiagramm in Kapitel 6.

## Inhalt

- Nur beschreiben, was im Code oder Contract existiert. Geplantes als geplant kennzeichnen.
- Noch offene Kapitel mit einem kurzen Hinweis stehen lassen, nicht mit Fülltext.
