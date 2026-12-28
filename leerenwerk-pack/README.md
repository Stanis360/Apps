# Leerenwerk

High-Tech-Skyblock für Minecraft 1.21.1 mit NeoForge 21.1.265. Du startest auf einer kleinen Plattform im Nichts, bohrst nach unten in die Leere und baust daraus eine Fabrik: viele Maschinen, lange Produktionsketten und AE2 im großen Stil. Es fängt einfach an und wird später knifflig. Abenteuer gibt es kaum.

## Spielen

1. `Leerenwerk-<Version>.zip` herunterladen, nicht entpacken.
2. In der CurseForge-App oben auf „Create“ klicken, dann auf „Import“, und die Datei wählen. Die App lädt alle Mods selbst.
3. Beim Profil 6 bis 8 GB Arbeitsspeicher einstellen.
4. Eine neue Welt anlegen. Sie ist von selbst eine Skyblock-Welt. Im Reiter „Welt“ öffnet „Anpassen“ die Auswahl der Startinsel.
5. Das Questbuch liegt im Inventar und führt dich durch den Anfang.

Auf einem eigenen Server muss in `server.properties` die Zeile `allow-flight=true` stehen. Die Datei der Lichtanzeige (`lighty-…jar`) gehört nur in den Client, auf dem Server verhindert sie den Start.

| Startinsel | |
|---|---|
| **Forschungsplattform** | Standard. Weiße Platten, Garten, Wasser, Werkbank-Ecke, Bruchstein-Maschine, freier Bohrplatz am Rand |
| **Allein im Nichts** | ein Baum, ein Fleck Erde und eine karge Kiste |
| **Verlassene Station** | Ruine mit Löchern, altem Lager und einem verwilderten Garten |
| **Grüne Kuppel** | Garten unter Glas mit Teich und Acker, dazu mehr Saatgut |

## Von einer älteren Version umsteigen

Die Welt bleibt erhalten. Die neue Zip als eigenes Profil importieren, dann im alten Profil den Ordner `saves` öffnen (Profil, drei Punkte, „Open Folder“) und die Welt in den Ordner `saves` des neuen Profils kopieren. Vorher eine Sicherung behalten.

## Was drin ist

- **Leerenwerk** (eigene Mod): der Leerenbohrer, rund 30 Maschinen, eigene Metalle, Erzverarbeitung und Kraftwerke bis zum Plasma, mit Geräuschen, Dampf und Funken
  - **Leitwarte**: Bildschirm bis 8 x 5 Blöcke mit Strom, Produktion und stehenden Maschinen, als Tablett auch unterwegs
  - **Akkubohrer und Reinraumanzug** mit 16 Modulen, Taste **O**
  - **Versandrampe**: Großaufträge mit zehn Rängen, dafür Sternsiegel und am Ende das Sternenherz mit endlosem Strom
- **Himmelsflügel** (eigene Mod): freier Flug mit Dashes statt Jetpack, wachsen in fünf Stufen, Taste **N**, Dash mit **Alt links**
- **Luftschloss** (eigene Mod): baut dir ganze Gebäude, das Material kommt aus Inventar, Kiste oder ME-Netz
- **Schleichrohre** und **Flickwerk** (eigene Mods): kleine Rohre für Gegenstände, Flüssigkeit und Strom; Reparieren an der Werkbank
- **AE2** mit Extended AE, Advanced AE, MEGA Cells, Applied Flux, AE2 Things, Wireless Terminals, ME Requester und mehr
- **Flux Networks**, Sophisticated Storage und Backpacks, Functional Storage, Ender Storage, Compact Machines
- Baublöcke: Chipped, Rechiseled, Chisel, FramedBlocks, Macaw's, Handcrafted, Glas- und Lichtblöcke in allen Farben
- Komfort: Building Gadgets, Baustab, Aufzüge, Wegsteine, FTB Chunks und Ultimine, JEI, Jade, Grabstein, Backups

## Was im Pack anders ist

- **Bruchstein → Kies → Sand** an der Werkbank oder Steinsäge, eins zu eins. Kein Sieben.
- **Beton** härtet auch in der Werkbank aus: acht Betonpulver um einen Wassereimer, der Eimer bleibt.
- **Alle 16 Farben** gehen ab der ersten Stunde: Schwarz aus zwei Kohlestücken, Rot, Gelb und Blau aus Blumen, Weiß aus Knochenmehl. Blumen vermehren sich mit doppelt Knochenmehl.
- **Setzlinge und Saatgut**: Eichensetzling plus Farbe ergibt jeden anderen Baum, Weizenkörner plus Farbe und Knochenmehl jede Feldfrucht.
- **Lehm** aus Sand, Erde und Wassereimer. **Netherrack**, Seelensand und Netherwarze gibt es ohne Nether.
- **Leder** aus verrottetem Fleisch, **Flux-Staub** aus acht Redstone um einen Obsidian, **Netherit-Vorlage** an der Werkbank.
- **Rettungsanker**: Kies im Ofen gibt einen Eisenklumpen. Langsam, aber niemand bleibt ohne Eisen stecken.
- **AE2-Pressen** haben kein Werkbankrezept, sie kommen aus dem Walzwerk.
- **Pflanzen wachsen beim Ducken** daneben schneller.
- **Grabstein**: Wer über dem Nichts stirbt, findet ihn dort, wo er zuletzt festen Boden hatte. Ein Sturz ins Nichts kostet höchstens drei Herzen.
- **Kompakträume** in fünf Größen, von der Kammer (5 Blöcke) bis zum Palast (45 Blöcke).
- **Maschinen laufen weiter**, auch wenn du weit weg bist: **M** öffnet die Karte, dort Chunks beanspruchen und dauerhaft laden, bis zu 100.
- **Dunkle Menüs** sind an, der Knopf „Dunkel“ unten links im Inventar schaltet sie um.
- **Lichtanzeige**: **F8** zeigt, wo Monster entstehen können.

## Bauen

```sh
python3 werkzeuge/insel.py       # Startinseln
python3 werkzeuge/bilder.py      # Schriftzug im Hauptmenü
sh werkzeuge/panorama.sh ordner  # Hintergrund im Hauptmenü aus sechs Bildschirmfotos
python3 werkzeuge/questbuch.py [export_items.json]   # Questbuch aus werkzeuge/kapitel/k*.py
python3 werkzeuge/erreichbar.py export_recipes.json mods-ordner [--quests] [--ohne-leerenwerk]
python3 werkzeuge/reihenfolge.py export_recipes.json mods-ordner [--lohn]   # nur Dinge verlangt, die vorher machbar sind? Karte ohne Kreuzungen?
python3 werkzeuge/pack.py --pruefen ausgabe/ eigene-mods/*.jar
```

Texte im Questbuch stehen als "Deutsch|English" oder als zwei Textblöcke mit gleich vielen Zeilen, `questbuch.py` bricht bei fehlender Übersetzung ab.

`werkzeuge/export.js` schreibt auf einem Testserver die beiden Exporte. `erreichbar.py` rechnet damit nach, was sich auf der kargsten Insel herstellen lässt.

Fremde Mods liegen nicht im Repo. `mods.json` nennt ihre Projekt- und Dateinummern bei CurseForge. Deutsche Texte für fremde Mods stehen in `overrides/kubejs/assets/<mod>/lang/`. Vorbelegte Tasten und Optionen gelten nur beim ersten Start und stehen in `overrides/config/defaultoptions/`.

Neue Maschinen gehören, wenn sie große Teile über ihrem Block zeichnen, in `blockEntityWhitelist` von `overrides/config/entityculling.json`, sonst verschwinden sie hinter Mauern.
