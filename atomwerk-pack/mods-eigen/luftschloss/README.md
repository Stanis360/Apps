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

- **Vorlagen:** 119 fertige Gebäude in neun Gruppen (Reinraum-Fabriken, Riesige Basen, Strom, Erze, Lager und ME, Maschinen, Labor und Chemie, Mobs und Farmen, Häuser).
- **Anpassen:** 44 Gebäudearten (das Enderauge schaltet zwischen Reinraum-Fabriken und den anderen um), 16 Stile, Akzentfarbe, Breite, Tiefe, Höhe, Dachform, Keller und Extras. „Würfeln“ macht eine neue Variante, „Überrasch mich“ ein ganz neues Gebäude. Mausrad über einem Regler ändert ihn um eins.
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

## Reinraum-Fabriken

18 Vorlagen für das Pack Leerenwerk, von der Starterhalle (796 Blöcke) bis zum Komplettwerk (rund 31.500). Der Stil „Reinraum“ nimmt die Blöcke der Mod `leerenwerk`. Fehlt sie, stehen dort Beton, gefärbtes Glas und Seelaternen.

- Weiße Plätze mit Warnstreifen sind frei für Maschinen, davor liegt immer ein Gang.
- Unter den dunklen Gittern liegt der Kabelkanal, einen Block tief. Gitter abbauen, Kabel hineinlegen, Gitter wieder drauf. Er verbindet alle Plätze, geht in Ecken auch nach oben und endet offen unter der Haustür. Dort schließt das nächste Gebäude an.
- Die Türen öffnen sich über Trittplatten.
- Beim Gewächshaus-Modul liegen links Plätze, rechts Beete mit Wasser. Im ME-Rechenzentrum passt in die Glashalle ein Controller mit 7×7×7 Blöcken, in die Regale kommen Laufwerke.
- Die Bohrplattform gehört mit dem Steuerhaus an den Inselrand. Hinten hängt sie über dem Nichts, das Loch in der Mitte ist 3×3 groß und frei bis nach unten.
- In die Halle der Weltmaschine passt in der Mitte eine Anlage mit 15×15 Blöcken Grundfläche und 20 Blöcken Höhe.
- Wünsche: „Reinraum“, „Chemiehalle“, „Rechenzentrum“, „Reinraum-Lager“, „Bohrplattform“, „Halle der Weltmaschine“ und so weiter.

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

Reinraum-Fabriken kommen aus `build/Cleanroom`, die Block-Ids stehen in `plan/Clean`. Jedes `Model` kennt dort seine Stellplätze (`pads`) und Kabelkanäle (`cables`), `job/Inspector` prüft sie in den Tests. Neue Arten, Stile und Gruppen hängen hinten an den Enums, `Template.Group.SHOWN` bestimmt die Reihenfolge in der Anzeige.

Bilder der Reinraum-Vorlagen:

```
LUFTSCHLOSS_EXPORT=/tmp/modelle ./gradlew test --tests '*ModelExport'
node tools/bilder/bild.js /tmp/modelle <Ordner mit node_modules/three> 384x216 halle.png='clean_starter?az=-35&el=24'
```

`build/Finisher` tauscht ganz zum Schluss Lampen und Beton gegen die Auswahl aus `plan/Finish`. Ein weiteres Muster ist eine Zeile in `plan/Carving`, ein weiterer Lichtblock eine in `plan/Lamp`, dazu je ein Name in `tools/lang.py`. Neue Einträge immer hinten anhängen, die Nummer geht übers Netz. Baustellen von vor 0.3 laden mit `Finish.CLASSIC`.

Neue Vorlage: eine Zeile in `plan/Template.java` und ein Name in `tools/lang.py`, danach `python3 tools/lang.py`.

## Bauen und testen

```
./gradlew build              # jar in build/libs, mit Unit-Tests
./gradlew runGameTestServer  # Bezahlen, Kiste, Rückgängig, Neustart, jede Ebene erreichbar, keine dunklen Ecken
```

Liegen AE2 und GuideME in `run/mods`, läuft der Test mit dem ME-Netz mit. Mit Chisel Reborn, Chipped, Simply Light und Luminax (samt Bibliotheken) prüft er auch die Muster und Lampen. Rechiseled und Chisel Chipped Integration vertragen den Testspieler nicht, die gehören dafür nicht in den Ordner.
