---
paths:
  - "src/**/*.java"
---

# Regeln für Mapping

- Objekte zwischen Schichten oder Modulen immer mit MapStruct übersetzen, nie Feld für Feld von Hand. Das gilt auch für
  private Methoden; der ArchUnit-Test erkennt sie nicht.
- Kein Mapping und deshalb ohne Mapper erlaubt: einen einzelnen Wert verpacken (`new OrderId(wert)`) und ganze
  Domain-Objekte in einem Ergebnis zusammenfassen.
- Der Mapper liegt in der Schicht, die ihn braucht. In `domain` gibt es keine Mapper.
- Mapper MÜSSEN mit MapStruct (`@Mapper`) umgesetzt sein und auf `Mapper` enden. Nur dann nehmen JaCoCo und PITest die
  generierten `*MapperImpl` aus; ein ArchUnit-Test prüft die Annotation.
- Ein Mapper ist ein Interface. Was MapStruct nicht erzeugen kann, steht in einer `default`-Methode.
- Eine abstrakte Klasse ist die Ausnahme, etwa wenn der Mapper eine andere Bean braucht. Grund als Kommentar angeben.
- Mapper übersetzen nur. Validierung und Fachlogik gehören nicht hinein.
- Als Spring-Bean registriert MapStruct sie automatisch. Nicht zugeordnete Zielfelder brechen den Build ab; bewusst
  ausgelassene mit `@Mapping(target = "…", ignore = true)` kennzeichnen.
