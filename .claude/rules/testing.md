---
paths:
  - "src/test/**"
---

# Regeln für Tests

- Test zuerst schreiben und einmal fehlschlagen sehen, dann implementieren.

| Stufe | Mittel | Name | Datenbank |
|---|---|---|---|
| Unit/Core (`domain`, `application`) | JUnit, ohne Spring-Kontext | `*Test` | keine |
| Controller-Slice | `@WebMvcTest` + MockMvc | `*Test` | keine |
| Repository-Slice | `@DataJpaTest` | `*Test` | H2 |
| End-to-End | `@SpringBootTest` + Testcontainers | `*IT` | PostgreSQL |
| Browser | Playwright, siehe Regeln für das Frontend | `*.e2e.ts` | PostgreSQL |
| Architektur | ArchUnit, jMolecules-Regeln, Spring Modulith `verify()` | `*Test` | keine |

- Verhalten, das von PostgreSQL abhängt (z. B. Sperren bei parallelen Reservierungen), MUSS ein `*IT` abdecken.
- WireMock ersetzt externe HTTP-APIs.
- 100 % Line- und Branch-Coverage in allen Packages (außer generiertem Code), PITest-Schwelle 94 %
  (Mutationstests laufen nur in der CI).
  Schwellen und Ausschlüsse nicht aufweichen, um einen Build grün zu bekommen.
