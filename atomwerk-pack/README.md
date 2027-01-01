# Atomwerk

Skyblock-Modpack für Minecraft 1.21.1 mit NeoForge 21.1.265, Thema Atome. Ein Spalter zerlegt Bruchstein in Atome, ein Ring trägt sie im Kreis, Fänger holen heraus, was gebraucht wird. Dazu Mekanism, AE2 mit Zusätzen, Extreme Reactors, Flux Networks und viel Deko.

## Spielen

1. `Atomwerk-<Version>.zip` herunterladen, nicht entpacken.
2. In der CurseForge-App „Create“, dann „Import“ wählen und die Datei auswählen. Die App lädt alle Mods selbst.
3. Beim Profil 6 bis 8 GB Arbeitsspeicher einstellen.
4. Neue Welt anlegen. Im Reiter „Welt“ öffnet „Anpassen“ die Auswahl der Startinsel (Versuchsfeld, Kirschhain, Kaltlabor).
5. Das Questbuch liegt im Inventar, Texte gibt es auf Deutsch und Englisch.

### Von einer älteren Fassung umsteigen

Neue ZIP genauso importieren, das gibt ein zweites Profil. Dann aus dem Ordner des alten Profils (in der App: drei Punkte, „Open Folder“) den Weltordner unter `saves` in den Ordner `saves` des neuen Profils kopieren. Vorhandene Ringe, Maschinen und Questfortschritt bleiben.

Auf einem Server muss `allow-flight=true` und `level-type=skyblockbuilder\:skyblock` in `server.properties` stehen. Die Datei `lighty-…jar` gehört nur in den Client.

## Ordner

- `mods.json`: Mods mit Projekt- und Dateinummer bei CurseForge
- `overrides/`: Einstellungen, KubeJS-Skripte, Inseln, Questbuch
- `mods-eigen/`: Luftschloss (fertige Gebäude), Himmelsflügel, Lebendes Werkzeug. Welche Metalle sie im Pack wollen, steht in `overrides/kubejs/data`
- `werkzeuge/kapitel.py` und `kapitel_en.py`: Inhalt der Quests, `questbuch.py` schreibt daraus das Buch
- `werkzeuge/aufbau.py`: Aufbau-Bilder für die Quests (`szene`, `fotos`, `bilder`)
- `werkzeuge/insel.py`: Startinseln, `logo.py`: Logo für den Startbildschirm
- `werkzeuge/export.js`: auf einem Testserver als `z_export.js` nach `kubejs/server_scripts/` legen, schreibt Items und Rezepte heraus
- `werkzeuge/szene/`: startet den Client mit dem ganzen Pack, spielt ein Drehbuch ab und macht Bildschirmfotos
- `werkzeuge/erreichbar.py`: prüft mit dem Export, ob jedes Quest-Item herstellbar ist

## Pack bauen

Erst `./gradlew build` in `../atomwerk` (eigene Maschinen, Inhalte kommen aus `werkzeuge/inhalt.py`) und in jedem Ordner unter `mods-eigen`, dann:

```
python3 werkzeuge/pack.py ausgabe ../atomwerk/build/libs/*.jar mods-eigen/*/build/libs/*.jar --pruefen
```
