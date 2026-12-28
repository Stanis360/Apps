# Bunkerwerk

Ein Technik-Pack für Minecraft 1.21.1 mit NeoForge 21.1.265. Die ganze Welt ist massiver Stein. Du wachst in einem alten Bunker auf, holst mit dem Tunnelbohrer Rohstoffe aus dem Fels und bringst Halle für Halle wieder zum Laufen, bis sich am Ende das große Tor öffnet. Monster gibt es keine.

## Spielen

1. `Bunkerwerk-<Version>.zip` herunterladen und nicht entpacken.
2. In der CurseForge-App auf „Create“, dann auf „Import“ klicken und die Datei wählen. Die App lädt alle Mods selbst.
3. Dem Profil 6 bis 8 GB Arbeitsspeicher geben.
4. Beim ersten Start stellt der Globus im Hauptmenü die Sprache um. Alles Eigene gibt es deutsch und englisch, einzelne fremde Mods nur englisch.
5. Eine neue Welt anlegen. Das Questbuch liegt im Inventar.

## Inhalt

- **Bunkerwerk** (eigene Mod): der Bunker, neun Hallen mit ihren Maschinen, das Kontrollzentrum und die Weltmaschine
- **Lebendes Werkzeug** (eigene Mod): ein einziges Werkzeug, das Metall frisst und mitwächst
- **AE2** mit Extended AE, Advanced AE, MEGA Cells, Applied Flux, AE2 Things, Wireless Terminals und ME Requester
- **Lager**: Sophisticated Storage und Backpacks, Functional Storage, Ender Storage, Flux Networks für Strom über weite Wege
- **Bauen**: Chipped, Rechiseled, Chisel, FramedBlocks, Macaw's, Handcrafted, Supplementaries, viele Glas- und Lichtblöcke, Building Gadgets, Baustab
- **Komfort**: JEI, Jade, FTB Quests, FTB Chunks, FTB Ultimine, Wegsteine, Aufzüge, Grabstein, Sicherungen

Andere Mods mit eigenen Maschinen sind mit Absicht nicht dabei.

## Gut zu wissen

- **Weiterlaufen lassen**: **M** öffnet die Karte. Dort Chunks beanspruchen und dauerhaft laden, bis zu 256. Sie laufen auch weiter, wenn du offline bist.
- **Dunkle Menüs** sind an. Der Knopf unten links im Inventar schaltet um.
- **Wegsteine** kosten nichts und haben keine Wartezeit.
- **Grabstein**: Darauf ducken, dann ist alles wieder da.
- **Sicherungen** der Welt entstehen alle zwei Stunden im Ordner `simplebackups`, höchstens acht Stück und 10 GB.
- **Saatgut** für Kohl, Tomaten, Zwiebeln, Reis und Flachs: Weizenkörner, Knochenmehl und eine Farbe an der Werkbank.

| Taste | |
|---|---|
| Z | Menü des Lebenden Werkzeugs |
| ^ halten | mehrere Blöcke auf einmal abbauen (Ultimine), bis zu 256 |
| B | Rucksack öffnen |
| N | Magnet an und aus |
| Y | Gegenstand in Kisten der Umgebung suchen |
| O | Shader wählen |

Buchstaben meinen die Lage auf einer englischen Tastatur, auf einer deutschen sind Y und Z vertauscht.

## Bauen

Nötig sind Python 3.11 mit Pillow und NumPy, zum Testen dazu Java 21, Xvfb und Mesa.

```sh
python3 werkzeuge/menuebilder.py                 # Schriftzug und Rundumbild im Hauptmenü
python3 werkzeuge/questbuch.py items.json        # Questbuch aus werkzeuge/quests/NN_name.py
python3 werkzeuge/rezepte.py rezepte.json        # Werkbankrezepte, die sich gegenseitig verdecken
python3 werkzeuge/pack.py bunkerwerk.jar lebendeswerkzeug.jar    # fertiges Pack nach ausgabe/
```

`mods.json` nennt die fremden Mods mit ihren Nummern bei CurseForge. `pack.py` fragt für jede nach, ob es die Datei gibt. Alles unter `overrides/` landet so im Spielordner. Tasten und Optionen in `overrides/config/defaultoptions/` gelten nur beim allerersten Start.

## Testen

Beide Skripte laden Mods, Spiel und NeoForge beim ersten Mal nach `/tmp/bw-test` und zeigen ohne Angabe ihre ganze Hilfe. Die eigenen Jars kommen als Parameter dazu. Es läuft immer nur ein Minecraft: Ist schon eins da, warten die Skripte.

```sh
werkzeuge/testserver.sh start --neu bunkerwerk.jar lebendeswerkzeug.jar
werkzeuge/testserver.sh befehl 'forceload query'
werkzeuge/testserver.sh export /tmp/export       # items.json und rezepte.json
werkzeuge/testserver.sh fehler
werkzeuge/testserver.sh stop

werkzeuge/testclient.sh start bunkerwerk.jar lebendeswerkzeug.jar
werkzeuge/testclient.sh welt probe ueberleben    # neue Welt anlegen und betreten
werkzeuge/testclient.sh befehl 'tp @s 0 64 0'
werkzeuge/testclient.sh blick 90 10
werkzeuge/testclient.sh benutze                  # Rechtsklick auf das, was man ansieht
werkzeuge/testclient.sh liste                    # Knöpfe und Plätze des offenen Menüs
werkzeuge/testclient.sh foto /tmp/bild.png
werkzeuge/testclient.sh stop
```

Der Client läuft unsichtbar und hört auf eine kleine Hilfs-Mod (`werkzeuge/testhilfe`), die nur im Testordner liegt. Gezeichnet wird ohne Grafikkarte, deshalb sind drei bis fünf Bilder je Sekunde in der Welt normal. Nach einem Klick hilft `warte 20` (eine Sekunde), bis das Fenster offen ist.

Bei der Einrichtung lässt `testumgebung.py` einen Schritt des NeoForge-Installers weg und holt dieselben Dateien von `piston-meta.mojang.com`, weil `launchermeta.mojang.com` auf dem Baurechner gesperrt ist.
