---
paths:
  - "src/**/application/**/*.java"
---

# Regeln für `application`

Use-Case-Implementierungen sind reine Integrationen nach IOSP.

- Jeder Use Case ist ein Interface (`*UseCase`); die Implementierung ist package-private.
- Reihenfolge für Commands: **Daten laden → Domain-Objekte erstellen → Validieren → Daten speichern**.
  „Validieren“ meint Regeln über mehrere Objekte hinweg; Invarianten prüft das Domain-Objekt beim Erzeugen.
- Abfragen laden Daten über einen Port und geben sie zurück.
- Aufgerufen werden nur Ports, Aggregates, Domain Services und MapStruct-Mapper.
- Ergebnisse für andere Module übersetzt ein Mapper in `application`. Er übersetzt nur; das Laden bleibt im Use Case.
- Keine Schleifen, Bedingungen oder Berechnungen. Solche Logik gehört in Aggregates oder Value Objects,
  sonst in einen Domain Service.
- Kein `@Transactional`; die Transaktionsgrenze liegt im eingehenden Adapter.
- Andere Module nur über einen eigenen ausgehenden Port (`*Port`) ansprechen, der eigene Typen verwendet. Keine Typen
  anderer Module importieren, auch keine mit `@NamedInterface` freigegebenen.
- Keine Typen aus `org.springframework.web..` und keine transport-nahen Datentypen.
