---
name: rest-endpunkt-erstellen
description: Schritte und Packages für einen neuen oder geänderten REST-Endpunkt, vom OpenAPI-Contract über Delegate und Use Case bis zum Test. Verwenden, wenn ein Endpunkt geplant, angelegt, erweitert oder geändert wird.
---

# REST-Endpunkt erstellen

Beschreibt nur die Schritte für den Endpunkt. Design, Plan und TDD laufen nach `AGENTS.md` und superpowers;
im Plan ist der Endpunkt ein Task, die Schritte unten sind dessen Schritte.

## Zwei Interfaces, zwei Implementierungen

| Interface | Implementierung |
|---|---|
| `<modul>.infrastructure.web.generated.api.OrderApiDelegate` (generiert) | `<modul>.infrastructure.web.OrderApiDelegateImpl` |
| `<modul>.application.OrderUseCase` (selbst geschrieben) | `<modul>.application.OrderApplicationService` |

Der Use Case implementiert NIE das generierte Interface: Es enthält `ResponseEntity` und API-Modelle, damit
hinge `application` von `infrastructure` und Spring Web ab.

Aufrufkette: `OrderApiController` → `OrderApiDelegateImpl` → `OrderUseCase` → `OrderRepository`

## Schritte

Vor jeder Implementierung den passenden Test schreiben und fehlschlagen sehen.

1. **Contract:** `openapi/openapi.yaml` anpassen. Der Tag bestimmt den Namen des Delegates (`Order` →
   `OrderApiDelegate`), die `operationId` den Methodennamen.
2. **Generieren:** Neue Tags und Schemas in `pom.xml` bei der Ausführung des Moduls eintragen. Danach `mvn generate-sources` für das Backend, `npm run generate` in `frontend/` für den API-Client.
   Code unter `generated` nicht bearbeiten.
3. **Port:** Interface `OrderUseCase` in `application` anlegen oder erweitern, ohne generierte Typen. Domain-Typen in
   seinen Signaturen zunächst ohne Logik anlegen.
4. **Delegate:** `OrderApiDelegateImpl` in `infrastructure.web`: Eingabe übersetzen, Use Case aufrufen,
   Antwort übersetzen. Das Übersetzen liegt im MapStruct-Interface `OrderWebMapper`. Bei Commands steht hier
   `@Transactional`. Tests: Mapper als Unit-Test, Endpunkt mit `@WebMvcTest` und gemocktem `OrderUseCase`.
5. **Use Case:** `OrderApplicationService` in `application` als reine Integration nach IOSP, package-private.
   Repository-Interface in `domain` nach seinem Bedarf anlegen; im Test wird es gemockt.
6. **Domain:** Logik der Aggregates und Value Objects. Danach sind auch die Tests aus Schritt 5 grün.
7. **Persistenz:** bei Bedarf Liquibase-Changeset und Adapter in `infrastructure.persistence`.
8. **Frontend:** betroffene Oberfläche in `frontend/` anpassen, falls es eine gibt.
9. **End-to-End:** `*IT` mit `@SpringBootTest` für den Endpunkt, danach `mvn verify` und `npm run verify` in
   `frontend/`.
10. **Zeigen:** Ergebnis vorstellen und auf Freigabe warten, siehe `AGENTS.md`.

## Bei einem neuen Modul

- `package-info.java` wie im Paketbaum in `AGENTS.md` anlegen.
- Hat das Modul Endpunkte, braucht es in `pom.xml` eine eigene Generator-Ausführung mit eigenem `apiPackage` und
  `modelPackage`.

## Wenn ein anderes Modul den Use Case aufruft

Im angebotenen Modul:

- `OrderUseCase` mit `@NamedInterface("api")` freigeben, nicht das ganze Paket.
- Seine Signaturen enthalten dann keine Typen aus `domain`, sondern eigene Records in `application`, z. B.
  `OrderResult`, ebenfalls mit `@NamedInterface("api")`. Der Modulith-Test meldet Verstöße.
- Erwartbare Fälle wie „nicht gefunden“ über den Rückgabewert melden, z. B. `Optional`, nicht über eine Exception.

Im nutzenden Modul:

- In `application` einen eigenen Port anlegen, z. B. `OrderPort`, der nur eigene Typen verwendet.
- Ihn in `infrastructure.order` mit `OrderAdapter` implementieren. Nur dieser ruft `OrderUseCase` auf; `OrderMapper`
  übersetzt das Ergebnis. Ein ArchUnit-Test meldet Verstöße. Vorbild: `reservierung.infrastructure.programm`.
