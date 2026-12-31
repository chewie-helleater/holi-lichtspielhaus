# Design: Online-Sitzplatzreservierung

Status: freigegeben am 30.12.2026

Grundlage: `Kino-Sitzplatzreservierung.pdf`, Konstitution in `AGENTS.md`, Frontend-Gerüst
(`2026-12-27-frontend-geruest-design.md`).

„(Vorschlag)“ markiert Festlegungen, die nicht aus der Aufgabe oder aus dem Gespräch stammen.

## Ziel

Gäste des Holi Lichtspielhauses buchen in drei Schritten einen Sitzplatz:

1. Film und Spielzeit wählen.
2. Einen freien Platz wählen und fünf Minuten lang reservieren.
3. Persönliche Daten eingeben und verbindlich buchen.

Auch bei parallelen Anfragen darf ein Platz nie doppelt vergeben werden. Die Anwendung gibt jederzeit korrekt Auskunft,
ob ein Platz frei, reserviert oder gebucht ist.

## Umfang

**Ziele**

- Heute genau ein Platz je Buchung. Modell, Tabellen und Contract führen aber von Anfang an eine Menge von Plätzen.
- Bei mehreren Plätzen gilt alles oder nichts: Ist ein gewünschter Platz schon vergeben, wird keiner reserviert. Gebucht
  wird immer die ganze Reservierung.

**Nicht-Ziele**

- Admin-Oberfläche, Bezahlung, Benutzerkonten, E-Mail-Versand, echtes Kinoplanungssystem.
- Altersfreigabe: Das Geburtsdatum wird erfasst, aber nicht geprüft. (Vorschlag)
- Begrenzung, wie viele Reservierungen ein Gast parallel hält; ohne Konten nicht verlässlich. (Vorschlag)
- Eine Reservierung nach dem Schließen des Tabs oder auf einem anderen Gerät fortsetzen. Der Platz wird nach Ablauf
  frei. (Ein Neuladen im selben Tab übersteht sie.)

**Misserfolg** wäre: ein doppelt vergebener Platz, ein teilweise gebuchter Wunsch oder eine Anzeige, die einen
abgelaufenen Platz noch als reserviert führt.

## Fachliche Regeln

| Regel | Festlegung |
|---|---|
| Saal | Ein Saal, 10 Reihen mit je 20 Plätzen (200 Plätze) |
| Reservierungsdauer | 5 Minuten; gültig, solange `jetzt < gueltigBis` |
| Verfall | Gilt sofort, berechnet aus `gueltigBis`; kein Aufräum-Job (Vorschlag) |
| Abbrechen oder neu wählen | Der Platz wird sofort frei (Vorschlag) |
| Spielzeit | Reservieren nur für noch nicht begonnene Vorstellungen; eine rechtzeitig angelegte Reservierung darf auch nach Beginn gebucht werden (Vorschlag) |
| Zugriff | Ansehen, freigeben und buchen nur mit dem geheimen Token der Reservierung |
| Pflichtangaben | Name, Geburtsdatum, E-Mail, Zustimmung zu AGB und Datenschutz (Lesart der Aufgabe) |
| Freiwillig | Telefonnummer, Newsletter (Lesart der Aufgabe) |

## Geprüfte Wege: das Aggregate Root

| Weg | Vorteil | Nachteil |
|---|---|---|
| A: `Saalbelegung` je Vorstellung, enthält alle Reservierungen | Platzregel liegt ganz im Aggregat | Anfragen einer Vorstellung laufen nacheinander; Kundendaten brauchen ein zweites Aggregat |
| **B: `Reservierung`** | **Klein, entspricht der Sprache der Gäste, Abschluss ändert ein Aggregat, keine Wartezeiten** | **Platzregel über Reservierungen hinweg sichert die Datenbank** |
| C: ein Aggregat je Platz und Vorstellung | Höchste Parallelität | Mehrere Plätze hießen mehrere Aggregate je Transaktion |

**Gewählt: B** (Entscheidung des Auftraggebers; empfohlen war im Gespräch A).

Damit die Platzregel trotzdem im Modell sichtbar ist, prüft sie die Domäne (`Saalplan`), und ein Unique Constraint
garantiert sie bei Gleichzeitigkeit. Regeln über mehrere Reservierungen (z. B. „keine einzelne Lücke“) wären mit B
nicht sicher durchsetzbar; kommen sie, ist der Zuschnitt neu zu bewerten.

## Module

| Modul | Verantwortung |
|---|---|
| `holi.lichtspielhaus.programm` | Filme und Vorstellungen, nur lesend |
| `holi.lichtspielhaus.reservierung` | Saalplan, Reservieren, Freigeben, Buchen |

`reservierung` definiert für Vorstellungen einen eigenen ausgehenden Port (`VorstellungPort`) mit eigenen Typen. Ein
Adapter in `reservierung.infrastructure.programm` ruft dafür den mit `@NamedInterface("api")` freigegebenen Use Case von
`programm` auf. Dieser nimmt eine `UUID` und liefert einen Record mit Filmtitel und Beginn oder, bei unbekannter
Vorstellung, ein leeres Ergebnis. Den Fehler (404) meldet `reservierung` selbst.

Beide Module haben Endpunkte. `programm` braucht deshalb eine eigene Ausführung des OpenAPI-Generators.

## Domäne

### `reservierung`

| Typ | Art | Inhalt und Verhalten |
|---|---|---|
| `Reservierung` | Aggregate Root | ID, `VorstellungId`, `TokenHash`, nicht leere Menge von `Sitzplatz`, `gueltigBis`, Status, nach dem Buchen `Gast` und `Zustimmungen`. Lässt sich für eine begonnene Vorstellung nicht anlegen. `buche(gast, zustimmungen, jetzt)` lehnt abgelaufene und bereits gebuchte ab. `restdauer(jetzt)` lehnt abgelaufene ab. `pruefeZugriff(token)` lehnt ein falsches Token ab, immer vor allen anderen Prüfungen. |
| `ReservierungId` | Identifier | Zufällige UUID. Benennt die Reservierung, berechtigt aber zu nichts. |
| `ZugriffsToken` | Value Object | 256 Bit aus `SecureRandom`; `toString` gibt den Wert nicht aus |
| `TokenHash` | Value Object | SHA-256 des Tokens; nur er wird gespeichert. Ein langsames Passwort-Verfahren ist beim zufälligen Token unnötig. |
| `VorstellungId` | Value Object | Verweis in das Modul `programm` |
| `Vorstellung` | Value Object | ID, Filmtitel, Beginn; was `reservierung` über eine Vorstellung wissen muss |
| `Sitzplatz` | Value Object | Reihe 1–10, Platz 1–20 |
| `ReservierungStatus` | Enum | `RESERVIERT`, `GEBUCHT` |
| `Gast` | Value Object | Name, Geburtsdatum (`LocalDate`), E-Mail, optional Telefonnummer |
| `Zustimmungen` | Value Object | AGB und Datenschutz müssen zugestimmt sein, Newsletter frei |
| `Saalplan` | Value Object | Entsteht aus den Reservierungen einer Vorstellung und `jetzt`; 200 `Platzbelegung`; `pruefeFrei(plaetze)` |
| `Platzbelegung` | Value Object | `Sitzplatz` und `PlatzStatus` (`FREI`, `RESERVIERT`, `GEBUCHT`) |
| `ReservierungRepository` | Repository | nach Vorstellung laden, nach ID ohne oder mit Sperre laden, anlegen, speichern, löschen, abgelaufene einer Vorstellung entfernen |

Ob ein Platz frei ist, wird **nicht am Platz gespeichert**: Es hängt von Vorstellung und Uhrzeit ab und würde beim Ablauf
veralten. Die Oberfläche bekommt das Attribut `status` je Platz aus dem berechneten `Saalplan`.

### `programm`

| Typ | Art | Inhalt |
|---|---|---|
| `Film` | Aggregate Root | ID, Titel |
| `Vorstellung` | Aggregate Root | ID, `FilmId`, Beginn (`Instant`) |

### Ports und Adapter

| Modul | Eingehender Port | Eingehende Adapter | Ausgehender Port → Adapter |
|---|---|---|---|
| `programm` | `ProgrammUseCase` (Liste), `VorstellungUseCase` (eine Vorstellung, für andere Module freigegeben), `SpielplanUseCase` (Vorstellungen anlegen) | `web`, Start-Runner | `FilmRepository`, `VorstellungRepository` → `persistence` |
| `reservierung` | `ReservierungUseCase` (reservieren, ansehen, freigeben, buchen), `SaalplanUseCase` | `web` | `ReservierungRepository` → `persistence`; `VorstellungPort` → `programm` |

Die Uhrzeit kommt aus einer injizierten `java.time.Clock`. Die Use Cases bleiben reine Integrationen.

## API

Alle Pfade unter `/api`, Fehler als `application/problem+json`. Fehler mit gleichem Statuscode unterscheiden sich im
`type`.

| Operation | Anfrage | Antwort | Fehler |
|---|---|---|---|
| `GET /filme` | – | Filme mit ihren kommenden Vorstellungen (`id`, `beginn`) | – |
| `GET /vorstellungen/{vorstellungId}/saalplan` | – | je Platz `reihe`, `platz`, `status` | 404 |
| `POST /vorstellungen/{vorstellungId}/reservierungen` | `plaetze[]`, `minItems: 1`, `maxItems: 1` | 201: `reservierungId`, `token`, `gueltigBis`, `restSekunden`, `plaetze` | 400, 404, 409 (vergeben, begonnen) |
| `GET /reservierungen/{reservierungId}` | Header `Reservierung-Token` | 200: `status`, Vorstellung (`id`, `filmTitel`, `beginn`), `plaetze`, `restSekunden` (nur `RESERVIERT`); keine Gastdaten | 400, 404, 410 (abgelaufen) |
| `DELETE /reservierungen/{reservierungId}` | Header `Reservierung-Token` | 204 | 400, 404, 409 (gebucht) |
| `POST /reservierungen/{reservierungId}/buchung` | Header `Reservierung-Token`; `name`, `geburtsdatum`, `email`, `telefonnummer?`, `agbAkzeptiert`, `datenschutzAkzeptiert`, `newsletter` | 201: Vorstellung, Plätze | 400, 404, 409 (gebucht), 410 (abgelaufen) |

**Zugriff:** Der Server gibt das Token nur einmal heraus, in der 201-Antwort des Reservierens. Der Header ist ein
Pflichtparameter im Contract; fehlt er, kommt 400. Ein falsches Token führt zur selben 404-Antwort wie eine unbekannte
ID, damit niemand erfährt, ob es die Reservierung gibt. Die ID darf dadurch in Pfad, Logs und Traces stehen.

Für mehrere Plätze wird später nur `maxItems` angehoben.

## Persistenz und Gleichzeitigkeit

Tabellen `reservierung` (mit Gastdaten und Token-Hash) und `reservierung_platz` (mit `vorstellung_id`), dazu
`film` und `vorstellung`. Unique Constraint auf `reservierung_platz (vorstellung_id, reihe, platz)`.

**Reservieren** läuft in einer Transaktion (am Delegate):

1. Reservierungen der Vorstellung laden, `Saalplan.pruefeFrei` (verständliche Ablehnung im Normalfall).
2. Abgelaufene Reservierungen der Vorstellung per Bulk-Delete entfernen, Plätze per Cascade. Ein Löschen über den
   JPA-Kontext genügt nicht, weil Hibernate Inserts vor Deletes ausführt.
3. Neue Reservierung samt Plätzen in fester Reihenfolge (Reihe, Platz) einfügen und flushen; die Reihenfolge verhindert
   Deadlocks.
4. Verletzt ein Platz den Constraint, übersetzt der Adapter das in `PlatzBereitsVergeben`; die Transaktion wird ganz
   zurückgerollt (alles oder nichts).

**Buchen und Freigeben** laden die Zeile in `reservierung` mit `SELECT … FOR UPDATE`. Wer wartet, sieht danach den
echten Zustand, und die Domänenregeln liefern die richtige Antwort, etwa 409 beim doppelt abgeschickten Buchen. Eine
Versionsspalte ist nicht nötig.

**Buchen gegen Verfall:** Das Bulk-Delete filtert auf `status = RESERVIERT and gueltig_bis <= jetzt` und wartet auf
dieselbe Zeilensperre. Gewinnt das Buchen, überspringt das Delete die Zeile. Gewinnt das Delete, findet das Buchen
nichts mehr (404).

## Ausgangsdaten (Vorschlag)

- Drei erfundene Filme per Liquibase.
- Beim Start legt die Anwendung fehlende Vorstellungen für die nächsten 14 Tage an (täglich 15:00, 17:30 und 20:15 Uhr
  `Europe/Berlin`, Filme im Wechsel). Feste Termine im Changeset würden veralten. Läuft der Container länger als
  14 Tage, hilft ein Neustart.

## Oberfläche

Eine Seite mit drei Schritten, ohne Routing. TanStack Query kommt hinzu.

- Saalplan als Raster 10 × 20; die drei Zustände sind nicht nur an der Farbe erkennbar. Er wird alle 5 Sekunden neu
  geladen. (Vorschlag)
- Ab der Reservierung läuft ein Countdown. Die Oberfläche bildet einen Endzeitpunkt (`Date.now()` beim Absenden der
  Anfrage + `restSekunden`) und berechnet die Restzeit bei jedem Takt und bei `visibilitychange` neu aus
  Endzeitpunkt − `Date.now()`; sie zählt nie selbst herunter. So stimmt die Anzeige auch nach Hintergrund oder
  Ruhezustand, und eine falsch gehende Browser-Uhr stört nicht, weil nur die Differenz zählt. Maßgeblich bleibt der
  Server. Ein Vitest-Test stellt die Uhr vor, ohne Takte auszulösen.
- Läuft die Zeit nach einem gescheiterten Buchungsversuch ab, fragt die Oberfläche den Server nach dem Stand, denn die
  Buchung kann angekommen sein. Ohne Antwort sagt sie, dass der Stand unklar ist. (Nach der Gesamtprüfung ergänzt)
- Bei Ablauf sowie 410 oder 404 beim Buchen geht es mit derselben Meldung zurück zur Platzwahl. 404 entsteht, wenn die
  abgelaufene Reservierung schon gelöscht ist.
- 409 „vergeben“: Saalplan neu laden. 409 „begonnen“: zurück zur Wahl der Spielzeit. 409 „gebucht“ beim Buchen:
  Bestätigung anzeigen. Während des Sendens ist der Knopf gesperrt.
- `reservierungId` und Token liegen im `sessionStorage`, sonst nichts; keine Gastdaten. Beim Laden der Seite und bei jeder
  Rückkehr in den Vordergrund ruft die Oberfläche damit `GET /reservierungen/{reservierungId}` auf:
  - `RESERVIERT`: Dateneingabe mit frischem Countdown; nach einem Neuladen ist das Formular leer.
  - `GEBUCHT`: Bestätigung.
  - 404 oder 410: beides verwerfen, Meldung „abgelaufen“, zurück zur Platzwahl.

  Beides wird auch beim Freigeben (404 gilt dabei als erledigt) und beim Start einer neuen Buchung verworfen.
- Spielzeiten in Ortszeit des Kinos.

## Datenschutz und Sicherheit

- Name, Geburtsdatum, E-Mail, Telefonnummer und Token stehen nicht in Logs, Spans, Metriken oder Fehlermeldungen.
- Im Betrieb ist HTTPS Voraussetzung, sonst lässt sich das Token mitlesen.
- Bekannte Grenze: Schadcode auf der Seite (XSS) könnte das Token aus dem `sessionStorage` lesen. Ein HttpOnly-Cookie
  würde das verhindern, wurde aber zugunsten der einfacheren Lösung verworfen.

## Nachweis

Teststufen nach Konstitution. Zusätzlich `*IT` gegen PostgreSQL für: viele parallele Anfragen auf denselben Platz
(genau eine gewinnt), überlappende Mengen mehrerer Plätze (alles oder nichts; der Test ruft den Delegate direkt auf und
umgeht so `maxItems: 1`, die Transaktionsgrenze bleibt die echte) und Buchen gleichzeitig mit Verfall.

Eigene Tests belegen außerdem, dass Ansehen, Freigeben und Buchen mit falschem Token dieselbe 404-Antwort liefern wie mit
unbekannter ID und dass das Token nicht in den Spans steht.

Playwright deckt den Buchungsablauf ab, auch ein Neuladen während der Reservierung; jeder Test nutzt eigene Plätze.

## Dem Umsetzenden überlassen

Zuschnitt der Plan-Tasks, Klassennamen der Adapter, Längengrenzen der Eingaben, Gestaltung der Oberfläche.

## Fertig, wenn

1. `docker compose up --build` unter `http://localhost:8080` den vollständigen Buchungsablauf zeigt.
2. Die Parallelitätstests erfolgreich sind.
3. `mvn verify`, `npm run verify` und `npm run e2e` erfolgreich sind.
4. `arc42/ARC42.md` und `README.md` den Stand beschreiben.
