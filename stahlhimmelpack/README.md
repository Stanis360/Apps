# Stahlhimmel

Skyblock-Modpack für Minecraft 1.21.1 mit NeoForge 21.1.265, Thema Industrie. Aus Bruchstein wird in immer größeren Maschinen jedes Metall, bis die Weltmaschine läuft. Dazu AE2 mit Zusätzen, Flux Networks und viel Deko. Die Maschinen kommen aus der eigenen Mod [`stahlhimmel`](../stahlhimmel).

## Spielen

1. `Stahlhimmel-<Version>.zip` herunterladen, nicht entpacken.
2. In der CurseForge-App „Create“, dann „Import“ wählen und die Datei auswählen. Die App lädt alle Mods selbst.
3. Beim Profil 6 bis 8 GB Arbeitsspeicher einstellen.
4. Neue Welt anlegen. Im Reiter „Welt“ öffnet „Anpassen“ die Auswahl der Startinsel (Wiese, Kirschhain, Winter).
5. Das Questbuch liegt im Inventar. Die Quests gibt es nur auf Deutsch.

Auf einem Server muss `allow-flight=true` und `level-type=skyblockbuilder\:skyblock` in `server.properties` stehen. Die Datei `lighty-…jar` gehört nur in den Client.

## Aufbau

| Stufe | Kapitel | Neu |
|---|---|---|
| 1 | Dampf | Meißel, Brecher, Waschtrommel, Bronze |
| 2 | Niederspannung, Das digitale Lager | Zentrifuge, Montagetisch, Stahl, AE2 |
| 3 | Mittelspannung | Säuren, Nickel, Chrom, Edelstahl, erste große Anlagen, Flux Networks |
| 4 | Hochspannung | Titan, Wolfram, Prozessorfabrik, Schaltkreisfabrik |
| 5 | Höchstspannung | Iridium, acht Kerne, Weltmaschine |

Geplant sind 120 bis 150 Stunden. Das ist gerechnet und nicht gespielt.

## Ordner

- `mods.json`: Mods mit Projekt- und Dateinummer bei CurseForge
- `overrides/`: Einstellungen, KubeJS-Skripte, Inseln, Questbuch
- `werkzeuge/kapitel.py`: Inhalt der Quests, `questbuch.py` schreibt daraus das Buch
- `werkzeuge/insel.py`: Startinseln
- `werkzeuge/export.js`: auf einem Testserver als `z_export.js` nach `kubejs/server_scripts/` legen, schreibt Items und Rezepte heraus
- `werkzeuge/erreichbar.py`: prüft mit dem Export, ob jedes Quest-Item herstellbar ist und ab welcher Stufe

## Pack bauen

```
(cd ../stahlhimmel && ./gradlew build)
python3 werkzeuge/pack.py ausgabe ../stahlhimmel/build/libs/stahlhimmel-neoforge-1.21.1-0.1.0.jar --pruefen
```
