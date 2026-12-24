# Luftschloss

NeoForge-Mod für Minecraft 1.21.1. Ein Bauplan erzeugt Gebäude aus Vorlagen, Reglern, einem Wunschsatz oder einer eigenen Zeichnung, zeigt sie als Vorschau in der Welt und baut sie gegen Material auf.

## Bedienung

| Eingabe mit dem Bauplan in der Hand | Wirkung |
| --- | --- |
| Schleichen + Rechtsklick | Menü öffnen |
| Schleichen + Rechtsklick auf Kiste oder ME-Gerät | als Materiallager verbinden |
| Rechtsklick | Vorschau zeigen, dann festhalten, dann bauen |
| Linksklick | Vorschau lösen, dann ausblenden |
| Schleichen + Mausrad | drehen |
| Pfeiltasten | verschieben |
| Alt + Mausrad, Bild auf/ab | Höhe |

Das Menü hat fünf Reiter:

- **Vorlagen:** 101 fertige Gebäude in acht Gruppen (Riesige Basen, Strom, Erze, Lager und ME, Maschinen, Labor und Chemie, Mobs und Farmen, Häuser).
- **Anpassen:** 29 Gebäudearten, 15 Stile, Akzentfarbe, Breite, Tiefe, Höhe, Dachform, Keller und Extras. „Würfeln“ macht eine neue Variante, „Überrasch mich“ ein ganz neues Gebäude. Mausrad über einem Regler ändert ihn um eins.
- **Blöcke:** Lichtblock (Simply Light, Luminax, Seelaterne, Leuchtstein, Pilzlicht) und je ein Betonmuster für Wände, Rahmen und Böden. Mit Chisel Reborn und Chipped sind es 52 Muster in allen 16 Farben. Ohne diese Mods bleibt der Beton glatt, und Seelaternen leuchten.
- **Zeichnen:** Grundriss 48×48, die Zahl ist die Zahl der Stockwerke.
- **Material:** was gebraucht wird und was da ist.

Oben im Textfeld geht jeder Text, Enter würfelt. Erkannte Angaben gelten, der Rest ist Zufall:

| Angabe | Beispiele |
| --- | --- |
| Art, Stil, Farbe | schwarze Fabrik mit Lila, Labor in Grau, bunte Halle |
| Maße in Blöcken | 30 breit, 40 lang, 18 hoch, Länge 40, 30x40, 30x40x18 |
| Stockwerke | 3 Stockwerke |
| Keller | mit Keller, ohne Keller |
| Licht | Simply Light, Luminax, farbiges Licht, Seelaternen, Glowstone |
| Betonmuster der Wände | Platten, Fliesen, Paneele, Lamellen, Mauerwerk, glatt; „Warnstreifen“ kommen an den Rahmen |
| Dach | Flachdach, Satteldach, Walmdach, Spitzdach, Zinnen, Sheddach (Sägezahn), Tonnendach, Glasdach |

Sheddach, Tonnendach und Glasdach gibt es bei Fabrik, Lagerhaus und Maschinenhalle.

## Regeln

- Jeder Block kostet sein eigenes Item. Bezahlt wird aus Inventar, verbundener Kiste oder ME-Netz.
- Beton mit Muster kostet gewöhnlichen Beton der gleichen Farbe, die Baustelle meißelt selbst. Schon gemeißelter Beton zählt mit. Rückgängig gibt gewöhnlichen Beton zurück.
- Fehlt etwas, wächst der Rest weiter und die Baustelle wartet. Nachgelegtes Material wird von selbst verbaut, auch nach einem Neustart.
- Für Lichtblöcke, Laub und Gras nimmt die Mod auch Ersatz (zum Beispiel Erde statt Gras).
- Rückgängig gibt das Material zurück und stellt den alten Boden wieder her. Was inzwischen umgebaut wurde, bleibt stehen. Fünf Gebäude lassen sich zurücknehmen.
- Kisten und Maschinen im Weg werden nie überbaut. Andere Blöcke im Weg werden ersetzt, ohne etwas fallen zu lassen.
- Im Kreativmodus ist alles kostenlos.

Einstellungen (Server-Config): `free` (Standard `false`) und `build_seconds` (Standard 10).

## Technik

Der Bauplan speichert nur einen `Plan` (Art, Stil, Maße, Würfelzahl, Zeichnung). `build/Generator` macht daraus auf Client und Server denselben `Model`. `job/Site` ist eine Baustelle, `job/Sites` speichert sie mit der Welt. AE2 ist freiwillig (`compat/MeSource`).

Fabriken und Basen kommen aus `build/Industry`: Die Einerstelle der Würfelzahl wählt die Bauform, die Zehnerstelle die Fassade. `build/Cellar` gräbt den Keller, `build/Lighting` setzt Lampen, wo es sonst dunkel genug für Monster wäre.

`build/Finisher` tauscht ganz zum Schluss Lampen und Beton gegen die Auswahl aus `plan/Finish`. Ein weiteres Muster ist eine Zeile in `plan/Carving`, ein weiterer Lichtblock eine in `plan/Lamp`, dazu je ein Name in `tools/lang.py`. Neue Einträge immer hinten anhängen, die Nummer geht übers Netz. Baustellen von vor 0.3 laden mit `Finish.CLASSIC`.

Neue Vorlage: eine Zeile in `plan/Template.java` und ein Name in `tools/lang.py`, danach `python3 tools/lang.py`.

## Bauen und testen

```
./gradlew build              # jar in build/libs, mit Unit-Tests
./gradlew runGameTestServer  # Bezahlen, Kiste, Rückgängig, Neustart, jede Ebene erreichbar, keine dunklen Ecken
```

Liegen AE2 und GuideME in `run/mods`, läuft der Test mit dem ME-Netz mit. Mit Chisel Reborn, Chipped, Simply Light und Luminax (samt Bibliotheken) prüft er auch die Muster und Lampen. Rechiseled und Chisel Chipped Integration vertragen den Testspieler nicht, die gehören dafür nicht in den Ordner.
