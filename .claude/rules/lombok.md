---
paths:
  - "src/**/*.java"
---

# Regeln für Lombok

Value Objects, IDs, Events und Ergebnisse von Use Cases sind Records und brauchen kein Lombok.

| Stelle | Annotation |
|---|---|
| Spring-Beans, deren Konstruktor nur Felder zuweist | `@RequiredArgsConstructor` |
| JPA-Entities | `@Getter`, `@Setter`, `@NoArgsConstructor(access = AccessLevel.PROTECTED)` |
| Aggregates und Entities in `domain` | `@Getter`; MapStruct erkennt bei Klassen nur `getX()`, nicht `x()` |
| Logging in Adaptern | `@Slf4j` |
| Testdaten mit vielen Feldern | `@Builder` |

Nicht erlaubt:

- `@Data`, `@SneakyThrows` und `@UtilityClass`; `lombok.config` lässt den Build dabei fehlschlagen.
- `@EqualsAndHashCode` an Aggregates und Entities. Gleichheit richtet sich dort nach der ID.
- `@Setter` und `@Builder` in `domain`. Objekte entstehen und ändern sich nur über fachliche Methoden.
- `@ToString` an Klassen mit personenbezogenen Daten.

Records mit personenbezogenen Daten MÜSSEN `toString()` ohne diese Daten überschreiben, weil die automatische Fassung
alle Felder ausgibt.
