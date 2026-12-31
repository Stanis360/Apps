# Stahlhimmel

Skyblock-Modpack für Minecraft 1.21.1 mit NeoForge 21.1.265, Thema Industrie. Aus Bruchstein wird in immer größeren Maschinen jedes Metall, bis die Weltmaschine läuft. Dazu AE2 mit Zusätzen, Flux Networks und viel Deko. Die Maschinen kommen aus der eigenen Mod [`stahlhimmel`](../stahlhimmel), dazu gehört das [Lebende Werkzeug](lebendeswerkzeug), eine Spitzhacke, die Metall frisst und mitwächst.

## Spielen

1. `Stahlhimmel-<Version>.zip` herunterladen, nicht entpacken.
2. In der CurseForge-App „Create“, dann „Import“ wählen und die Datei auswählen. Die App lädt alle Mods selbst.
3. Beim Profil 6 bis 8 GB Arbeitsspeicher einstellen.
4. Neue Welt anlegen. Im Reiter „Welt“ öffnet „Anpassen“ die Auswahl der Startinsel (Wiese, Kirschhain, Winter).
5. Das Questbuch liegt im Inventar. Quests und eigene Texte gibt es auf Deutsch und Englisch, je nach Sprache im Spiel.

Auf einem Server muss `allow-flight=true` und `level-type=skyblockbuilder\:skyblock` in `server.properties` stehen. Die Datei `lighty-…jar` gehört nur in den Client.

## Aufbau

| Stufe | Kapitel | Neu |
|---|---|---|
| 1 | Dampf | Meißel, Brecher, Waschtrommel, Bronze |
| 2 | Niederspannung, Das digitale Lager | Zentrifuge, Montagetisch, Stahl, AE2 |
| 3 | Mittelspannung | Säuren, Nickel, Chrom, Edelstahl, erste große Anlagen, Flux Networks |
| 4 | Hochspannung | Titan, Wolfram, Prozessorfabrik, Schaltkreisfabrik, Montagehalle |
| 5 | Höchstspannung | Iridium, Großbauteile, acht Kerne, Weltmaschine |
| danach | Nach der Weltmaschine | Weltsplitter, Weltchips, Sternkern |

Dazu ein zweites AE2-Kapitel (Das große Netz), drei Rohstoffwege, drei Stromwege, alle Erzketten, die großen Anlagen, das Lebende Werkzeug und Zuhause. Zusammen 181 Quests.

Geplant sind 120 bis 150 Stunden. Das ist gerechnet und nicht gespielt, siehe `../stahlhimmel/tools/spielzeit.py`.

## Ordner

- `mods.json`: Mods mit Projekt- und Dateinummer bei CurseForge
- `overrides/`: Einstellungen, KubeJS-Skripte, Inseln, Questbuch
- `lebendeswerkzeug/`: die Mod mit dem Lebenden Werkzeug. Welche Metalle es im Pack frisst, steht in `overrides/kubejs/data/lebendeswerkzeug`
- `werkzeuge/kapitel.py` und `kapitel_en.py`: Inhalt der Quests auf Deutsch und Englisch, `questbuch.py` schreibt daraus das Buch
- `werkzeuge/aufbau.py`: die Aufbau-Bilder in den Quests. `szene` schreibt Befehle zum Nachbauen (dafür `Szene.java` in die Mod kopieren: erst Boden und Blöcke, dann Kabel, dann Enden laden), `fotos` die Kameraplätze (1920 x 1080, Sichtfeld 30, F1), `bilder <Fotos> <assets aus der Minecraft-Jar>` macht daraus die Texturen
- `werkzeuge/logo.py`: Logo für den Startbildschirm
- `werkzeuge/insel.py`: Startinseln
- `werkzeuge/export.js`: auf einem Testserver als `z_export.js` nach `kubejs/server_scripts/` legen, schreibt Items und Rezepte heraus
- `werkzeuge/erreichbar.py`: prüft mit dem Export, ob jedes Quest-Item herstellbar ist und ab welcher Stufe

## Pack bauen

```
(cd ../stahlhimmel && ./gradlew build)
(cd lebendeswerkzeug && ./gradlew build)
python3 werkzeuge/pack.py ausgabe ../stahlhimmel/build/libs/stahlhimmel-neoforge-1.21.1-0.2.0.jar lebendeswerkzeug/build/libs/lebendeswerkzeug-neoforge-1.21.1-0.2.0.jar --pruefen
```
