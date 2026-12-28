# Wurmlochpack

Skyblock-Modpack für Minecraft 1.21.1 mit NeoForge 21.1.265. Du startest mit einem winzigen Wurmloch auf einer kleinen Insel und baust immer größere, bis du das Ewige Wurmloch öffnest, das jedes Item holt. Technik kommt aus AE2 mit Zusätzen, Mekanism ohne Reaktoren und der eigenen Mod [Wurmloch](../wurmloch), die auch Industrial Foregoing ersetzt.

## Spielen

1. `Wurmlochpack-<Version>.zip` herunterladen, nicht entpacken.
2. In der CurseForge-App „Create“, dann „Import“ wählen und die Datei auswählen. Die App lädt alle Mods selbst.
3. Beim Profil 6 bis 8 GB Arbeitsspeicher einstellen.
4. Neue Welt anlegen. Im Reiter „Welt“ öffnet „Anpassen“ die Auswahl der Startinsel (Wiese, Kirschhain, Winter).
5. Das Questbuch liegt im Inventar. Die Quests gibt es nur auf Deutsch.

Auf einem Server muss `allow-flight=true` und `level-type=skyblockbuilder\:skyblock` in `server.properties` stehen. Die Datei `lighty-…jar` gehört nur in den Client.

## Aufbau

| Stufe | Kapitel | Öffnet |
|---|---|---|
| 1 | Das winzige Loch | Rohstoffe von Hand, erster Strom, Raumpresse |
| 2 | Stahl und Chemie | Mekanism |
| 3 | Das digitale Lager | AE2, Extended AE, MEGA Cells |
| 4 und 5 | Riesige Löcher | Exotische Materie, Flux Networks, Nullpunkte |
| 6 | Das Ewige Wurmloch | acht Segmente und 2 Billionen FE |
| 7 | Nach dem Ende | Ewigkeitssplitter, Weltenbagger, Sternenherz |

Dazu Kapitel für die drei Rohstoffwege, die drei Stromwege, die kleinen Helfer, die großen Fabriken und das Zuhause. Zusammen 123 Quests.

Riesenschmelze, Prozessorfabrik und Chemiefabrik (ab Stufe 3) stehen in einem Rahmen, der von 5 x 5 bis 13 x 13 Blöcke wächst. Rohre und Kabel gehen an jeden Block der unteren Kante, Fertiges kommt aus den Messingblöcken. Die Leitzentrale zeigt alle geladenen Wurmloch-Maschinen und zählt mit einer ME-Schnittstelle oder Kiste daneben, was fürs nächste Segment fehlt.

Geplant sind 75 bis 100 Stunden. Das ist aus Kosten und Leistung gerechnet und nicht gespielt. Zum Nachstellen: `werkzeuge/rezepte.py` für die Mengen, `config/wurmloch-server.toml` in der Welt für Strom, Verbrauch und Ertrag.

## Ordner

- `mods.json`: Mods mit Projekt- und Dateinummer bei CurseForge
- `overrides/`: Einstellungen, KubeJS-Skripte, Inseln, Questbuch
- `werkzeuge/kapitel.py`: Inhalt der Quests, `questbuch.py` schreibt daraus das Buch
- `werkzeuge/rezepte.py`: Rezepte der Raumpresse, ersetzen die einfachen Rezepte der Mod
- `werkzeuge/insel.py`: Startinseln
- `werkzeuge/export.js`: auf einem Testserver als `z_export.js` nach `kubejs/server_scripts/` legen, schreibt Items und Rezepte heraus
- `werkzeuge/erreichbar.py`: prüft mit dem Export, ob jedes Quest-Item herstellbar ist
- `werkzeuge/kosten.py`: überschlägt, was Ringe und Segmente kosten

## Pack bauen

```
(cd ../wurmloch && ./gradlew build)
python3 werkzeuge/pack.py ausgabe ../wurmloch/build/libs/wurmloch-neoforge-1.21.1-0.3.0.jar schleichrohre-neoforge-1.21.1-0.1.0.jar --pruefen
```

`schleichrohre` ist eine eigene Mod aus einem anderen Ordner dieses Repos (siehe die offenen Pull Requests zu Himmelszucht).
