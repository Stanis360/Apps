# Bunkerwerk: gemeinsame Regeln für Code, Inhalt und Aussehen

Mod `bunkerwerk` für Minecraft 1.21.1, NeoForge 21.1.265, Java 21, AE2 19.2.17. Paket `io.github.stanis360.bunkerwerk`.
Alles wird neu geschrieben. Aus `leerenwerk` (Branch `origin/claude/project-thread-vaf7jg`) darf man nur nachsehen, wie eine Schnittstelle benutzt wird, nichts kopieren.
Kommentare, Namen von Inhalten und Texte sind deutsch, spieltexte immer auch englisch.

## Das Spiel in Kürze

Die ganze Welt ist massiver Stein. Man wacht in einem Bunker auf: Startraum, Kontrollzentrum, ein langer Gang mit neun verschlossenen Hallen, am Ende das große Tor.
Hallen: 1 zerlegen, 2 schmelzen, 3 mechanik (feste Reihenfolge), dann chemie, leben, baustoffe, recycling (frei wählbar, keine darf eine andere davon brauchen), 8 elektronik, 9 hochtechnik.
Jede Tür frisst Ware. In jeder offenen Halle gibt ein Pult den Bauplan der Halle (Item `bauplan_<halle>`), er bleibt beim Herstellen liegen und ist Zutat jeder Maschine dieser Halle.
Neun Meisterstücke `meister_<halle>` öffnen das große Tor. Dahinter steht die Weltmaschine.
Kein Sieben, keine Dorfbewohner, keine Pflichtbosse, keine Monster, keine Erze im Stein. Nether und Ende sind freiwillig: alles muss ohne sie herstellbar sein.
Jede Maschine hat genau einen erkennbaren Zweck, keine zwei machen dasselbe.

Ein ME-Kabel genügt: Maschinen, Anlagen, Türen und Kontrollzentrum hängen ohne Kanal am ME-Netz. Jede Maschine bietet dort ihre Rezepte von selbst an, legt Ergebnisse ab und zieht Strom aus den Akkus im selben Netz.
Vor dem ME-Netz helfen Trichter und die `leitung` (ein Rohr für Items, Flüssigkeit und Strom).

Startraum: die zwei Maschinen Brecher und Lichtbogenofen, Wasserquelle, kleines Beet unter Licht, Setzlinge, eine Kiste mit dem Nötigsten.
Start-Strom: Schwungrad (Kohle). Start-Rohstoffe: Tunnelbohrer (Erze und Kohle, seltener je weiter er kommt).
Startwerkstoff ohne Maschine: Bruchstein vom Graben, Kies und Sand von Hand (Rezept), Holz und Essen aus dem Beet.

## Ausbaustufen

Stufe 1 bis 5 mit 1, 4, 16, 64, 256 Aufträgen gleichzeitig. Ausgebaut wird mit `ausbau_2` bis `ausbau_5` (Rechtsklick).
Stufe 2 nach Halle 3, Stufe 3 nach den freien Hallen, Stufe 4 nach Elektronik, Stufe 5 nach Hochtechnik.

## Schnittstelle Inhalt

`tools/inhalt/*.py` ist die einzige Quelle. `python3 tools/daten.py` schreibt daraus nach `src/generated/resources`:

`bunkerwerk/inhalt.json` (liest der Java-Code beim Start):
```json
{"hallen":[{"id":"zerlegen","farbe":13198362,"preis":[{"item":"minecraft:iron_ingot","anzahl":128}]}],
 "maschinen":[{"id":"brecher","halle":"zerlegen","fe":20}],
 "gegenstaende":[{"id":"platte_eisen","art":"normal"}],
 "fluide":[{"id":"schwefelsaeure","farbe":15261754,"gas":false}],
 "bloecke":[{"id":"werkbeton","art":"voll","licht":0}],
 "bohrer":[{"ab":0,"funde":[{"item":"minecraft:raw_iron","gewicht":30}]}],
 "schrott":[{"item":"bunkerwerk:schrott","gewicht":50}],
 "brunnen":[{"ab":0,"fluid":"minecraft:water","menge":1000}],
 "brennwert":{"bunkerwerk:rohoel":40},
 "meister":["zerlegen"]}
```
- `art` bei Gegenständen: `normal`, `bauplan` (bleibt beim Herstellen liegen), `ausbau` (mit `stufe`).
- `art` bei Blöcken: `voll`, `glas`, `gitter`, `lampe`, `treppe`, `stufe`, `saeule`.
- `brennwert` ist FE je mB. Dieselblock nimmt `rohoel`, `diesel`, `biooel`; Gasturbine nimmt Gase.

Rezepte `data/bunkerwerk/recipe/<maschine>/<name>.json`, höchstens 6 Items und 2 Flüssigkeiten hinein, 4 Items und 2 Flüssigkeiten heraus:
```json
{"type":"bunkerwerk:verarbeitung","maschine":"brecher",
 "ein":[{"zutat":{"tag":"c:raw_materials/iron"},"anzahl":1}],"fluid_ein":[{"fluid":"minecraft:water","menge":100}],
 "aus":[{"item":"bunkerwerk:bruch_eisen","anzahl":2,"chance":1.0}],"fluid_aus":[],"zeit":100,"fe":20,"netz":true}
```
Leere Listen dürfen fehlen. `zeit` in Ticks, `fe` je Tick. `netz:false` heißt: das ME-Netz bekommt dieses Rezept nicht von selbst angeboten. Je Ergebnis soll es genau ein Rezept mit `netz:true` geben, und die Rezepte mit `netz:true` dürfen keinen Kreis bilden (zum Beispiel Barren → Staub → Barren).

Werkbankrezepte sind normale Minecraft-Rezepte. Außerdem schreibt `daten.py`: Sprache de_de/en_us (de_at und de_ch gleich), Tags (`c:ingots/…`, `c:plates/…`, `c:dusts/…`, `c:raw_materials/…`, `mineable/pickaxe`), Beutetabellen.

Feste Ids aus dem Java-Code: Maschinen `<id>`, Anlagen `tunnelbohrer schrottschacht tiefbrunnen schwungrad erdwaerme dieselblock gasturbine plasmakraftwerk akku tank weltmaschine`,
Blöcke `leitung hallentuer grosses_tor bauplanpult kommandopult grossbildschirm panzerbeton panzerglas hallenlampe anlagenteil`. Texte und Werkbankrezepte dafür kommen auch aus `daten.py`.
Nicht herstellbar: `hallentuer grosses_tor bauplanpult panzerbeton panzerglas hallenlampe anlagenteil weltmaschine`.

## Schnittstelle Aussehen

Maschinen: ein Block, Blockzustand `facing` (north/south/east/west) und `an` (true/false). Vorn ist Norden im Modell. Dateien:
- `assets/bunkerwerk/blockstates/<id>.json`, `models/block/maschine/<id>.json` und `<id>_an.json`, `models/item/<id>.json`
- Modelle aus Elementen, dürfen bis y=28 hoch sein und müssen auf x,z in 0..16 bleiben. Jede Maschine hat eine eigene, sofort erkennbare Form.
- Flächen mit `tintindex: 1` bekommen die Farbe der Ausbaustufe (kleine Leuchtleiste vorn). Im Item ist es Stufe 1.
- Bewegliche Teile: Modelle `models/block/teil/<name>.json`, dazu `assets/bunkerwerk/bewegung/<id>.json`:
```json
[{"modell":"bunkerwerk:block/teil/brecher_walze","art":"drehen","achse":"x","drehpunkt":[8,20,8],"tempo":180,"weg":0,"phase":0,"leuchtet":false}]
```
  `art`: `drehen` (tempo Grad je Sekunde), `heben` (weg in Pixeln entlang der Achse, tempo Hübe je Minute), `schwenken` (weg in Grad hin und her), `fest` (bewegt sich nicht, nur sichtbar solange sie läuft). Bewegt wird nur, solange die Maschine läuft, im Stand bleibt das Teil sichtbar stehen (außer `fest`).

Anlagen: füllen 3×3×3 Blöcke, der Kern sitzt in der Mitte. Modell deshalb von -16 bis 32 auf allen Achsen, gleiche Dateinamen und Zustände (`models/block/maschine/<id>.json`). Ausnahmen mit einem Block: `akku`, `tank`.

Stil: stillgelegter Industriebunker. Beton, dunkler Stahl, abgeriebene Farbe in der Hallenfarbe, Warnstreifen, kleine Lampen (aus rot, an grün). 16×16 Pixel je Fläche, klare Pixelkanten, Licht von oben, Kanten heller. Keine Farbverläufe über die ganze Fläche, kein Rauschen.

## Der Java-Kern

Schau dir die Klassen kurz an, sie sind klein:
- `Register`: `block(id, bau, eigenschaften, item)`, `be(id, bau, blöcke…)`, `geraet()`. Sonderblöcke meldet jeder Bereich in seiner Klasse an: `anlage/AnlagenRegister`, `welt/WeltRegister`, `zentrale/ZentralenRegister` (statische Felder, `laden()` wird früh gerufen).
- `me/WerksBE`: Grundlage aller Geräte. ME-Knoten ohne Kanal, `zustand()`, `meldung()`, `leistung()`, `fortschritt()`, `menueDaten(tag)` → Menü, `aktion(spieler, was, tag)` ← Menü, `insNetz`, `ausNetz`, `werk()`.
- `me/Werksnetz`: alle Geräte an einem ME-Netz und deren gemeinsamer Strom (`holen`, `laden`, `Stromlager`).
- `maschine/`: `Lager` (große Fächer), `Tanks`, `Strom`, `Rezept`, `Rezepte`, `MaschinenBE`, `MaschinenBlock`.
- `net/WerksMenu`: ein Menü für alle Geräte, 256×222, `daten` ist der letzte Stand. `net/Netz.druecken(menü, was, tag)` schickt einen Knopfdruck.
- `item/AusbauItem.Ausbaubar`, `anlage/Anlagen.kern(level, pos)` findet das Gerät hinter einem Füllblock.
- `client/Teile`: Zeichner für bewegliche Teile, `client/ClientStart`: Anmeldung auf der Spielerseite. Weitere Client-Anmeldung je Bereich in einer eigenen Klasse (`client/AnlagenClient`, `client/WeltClient`, `client/ZentralenClient`) mit `@EventBusSubscriber`.
- Fähigkeiten (Capabilities) je Bereich in einer eigenen Klasse mit `@EventBusSubscriber(bus = MOD)`.

Bewegungsdatei zusätzlich: `modell_aus` (freiwillig) ist das Modell im Stand. `heben`: `weg` ist der Weg von der Ruhelage bis zum Ende und zurück. `schwenken`: `weg` ist der Ausschlag nach beiden Seiten.

Übersetzen ohne die anderen zu stören: `./gradlew compileJava -q --project-cache-dir /tmp/gc-<bereich> -PausgabeIn=/tmp/bau-<bereich>` (eigener Ausgabeordner). Liegt ein Fehler in einer fremden Datei, kurz warten und nochmal.

## Zusammenarbeit

Alle arbeiten gleichzeitig im selben Ordner /home/user/Apps auf demselben Branch. Jeder fasst nur die Dateien an, die ihm gehören, und committet nur seine Pfade (`git add -- <pfade>` und `git commit -m … -- <pfade>`, bei „index.lock“ kurz warten und nochmal). Kein stash, kein reset, kein checkout, kein Branchwechsel, nie `git add -A`. Ausgabe-Ordner nie ganz löschen, nur eigene Dateien darin. Java-Dateien immer in übersetzbarem Zustand ablegen. Erzeugte Dateien unter `src/generated/resources` werden eingecheckt. Nichts pushen.
Rechner: 4 Kerne, mehrere arbeiten gleichzeitig. Kein Gradle-Daemon, keine Dauerläufer liegen lassen.
