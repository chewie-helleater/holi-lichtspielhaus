---
paths:
  - "src/**/domain/**/*.java"
---

# Regeln für `domain`

## jMolecules-Typen

| Baustein | Vorgabe |
|---|---|
| Aggregate Root | implementiert `org.jmolecules.ddd.types.AggregateRoot` |
| Entity | implementiert `org.jmolecules.ddd.types.Entity` |
| Value Object | implementiert `org.jmolecules.ddd.types.ValueObject` |
| ID eines Aggregates oder einer Entity | implementiert `org.jmolecules.ddd.types.Identifier` |
| Repository (Port) | Interface, erweitert `org.jmolecules.ddd.types.Repository` |
| Domain Event | implementiert `org.jmolecules.event.types.DomainEvent` |
| Domain Service | annotiert mit `org.jmolecules.ddd.annotation.Service` |

`@Service` aus jMolecules ist nicht die gleichnamige Spring-Annotation und registriert allein keine Bean.

## Modellierung

- Keine Typen aus Spring, JPA, Jackson, Micrometer, OpenTelemetry oder `infrastructure`.
- Aggregates und Value Objects prüfen ihre Invarianten beim Erzeugen; ungültige Instanzen DARF es nicht geben.
- Zeitpunkte sind `Instant`, reine Datumsangaben `LocalDate`, reine Uhrzeiten `LocalTime`, Zeitspannen `Duration`;
  kein `LocalDateTime`.
- Zustandsänderungen laufen über fachlich benannte Methoden, nicht über Setter.
- Domain Services sind Operations nach IOSP: Sie enthalten Logik und rufen keine anderen Services auf.
