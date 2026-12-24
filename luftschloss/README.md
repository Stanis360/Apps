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

Das Menü hat vier Reiter:

- **Vorlagen:** 101 fertige Gebäude in acht Gruppen (Riesige Basen, Strom, Erze, Lager und ME, Maschinen, Labor und Chemie, Mobs und Farmen, Häuser).
- **Anpassen:** 29 Gebäudearten, 15 Stile, Akzentfarbe, Breite, Tiefe, Höhe, Dachform, Keller und Extras. „Würfeln“ macht eine neue Variante, „Überrasch mich“ ein ganz neues Gebäude. Mausrad über einem Regler ändert ihn um eins.
- **Zeichnen:** Grundriss 48×48, die Zahl ist die Zahl der Stockwerke.
- **Material:** was gebraucht wird und was da ist.

Oben im Textfeld geht jeder Text, Enter würfelt. Erkannte Angaben gelten, der Rest ist Zufall:

| Angabe | Beispiele |
| --- | --- |
| Art, Stil, Farbe | schwarze Fabrik mit Lila, Labor in Grau, bunte Halle |
| Maße in Blöcken | 30 breit, 40 lang, 18 hoch, Länge 40, 30x40, 30x40x18 |
| Stockwerke | 3 Stockwerke |
| Keller | mit Keller, ohne Keller |
| Dach | Flachdach, Satteldach, Walmdach, Spitzdach, Zinnen, Sheddach (Sägezahn), Tonnendach, Glasdach |

Sheddach, Tonnendach und Glasdach gibt es bei Fabrik, Lagerhaus und Maschinenhalle.

## Regeln

- Jeder Block kostet sein eigenes Item. Bezahlt wird aus Inventar, verbundener Kiste oder ME-Netz.
- Fehlt etwas, wächst der Rest weiter und die Baustelle wartet. Nachgelegtes Material wird von selbst verbaut, auch nach einem Neustart.
- Für Laternen, Laub und Gras nimmt die Mod auch Ersatz (zum Beispiel Erde statt Gras).
- Rückgängig gibt das Material zurück und stellt den alten Boden wieder her. Was inzwischen umgebaut wurde, bleibt stehen. Fünf Gebäude lassen sich zurücknehmen.
- Kisten und Maschinen im Weg werden nie überbaut. Andere Blöcke im Weg werden ersetzt, ohne etwas fallen zu lassen.
- Im Kreativmodus ist alles kostenlos.

Einstellungen (Server-Config): `free` (Standard `false`) und `build_seconds` (Standard 10).

## Technik

Der Bauplan speichert nur einen `Plan` (Art, Stil, Maße, Würfelzahl, Zeichnung). `build/Generator` macht daraus auf Client und Server denselben `Model`. `job/Site` ist eine Baustelle, `job/Sites` speichert sie mit der Welt. AE2 ist freiwillig (`compat/MeSource`).

Fabriken und Basen kommen aus `build/Industry`: Die Einerstelle der Würfelzahl wählt die Bauform, die Zehnerstelle die Fassade. `build/Cellar` gräbt den Keller, `build/Lighting` setzt Lampen, wo es sonst dunkel genug für Monster wäre.

Neue Vorlage: eine Zeile in `plan/Template.java` und ein Name in `tools/lang.py`, danach `python3 tools/lang.py`.

## Bauen und testen

```
./gradlew build              # jar in build/libs, mit Unit-Tests
./gradlew runGameTestServer  # Bezahlen, Kiste, Rückgängig, Neustart, jede Ebene erreichbar, keine dunklen Ecken
```

Liegen AE2 und GuideME in `run/mods`, läuft der Test mit dem ME-Netz mit.
