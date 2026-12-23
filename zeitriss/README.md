# Zeitriss-Mine

Mod für Minecraft 1.21.1 mit NeoForge. Ein Zeitanker reißt ein Loch in die Vergangenheit, und aus der Landschaft dahinter fliegen Blöcke heraus. Je länger der Riss offen bleibt, desto tiefer reicht er und desto wertvoller wird die Beute. Er wird aber auch immer unruhiger. Du sicherst rechtzeitig, oder er bricht zusammen und ein Teil der Beute ist weg.

Die Mod liefert in einem Skyblock alle Rohstoffe vom ersten Kupfer bis Unobtainium und ist damit eine Alternative zum Mini-Planeten. Für den Anfang reichen Holz, Bruchstein und Holzkohle.

## Ablauf

1. **Zeitanker** bauen (4 Stämme in die Ecken, 4 Bruchstein, Holzkohle in die Mitte) und aufstellen. Er braucht nach oben Luft: am Anfang 5 Blöcke, auf Stufe 5 rund 21. Der Rahmen ist nur gezeichnet, dort stehen keine echten Blöcke.
2. Rechtsklick öffnet das Menü. **Schleichen und Rechtsklick mit leerer Hand** öffnet und sichert sofort.
3. Vor dem Riss tauchen **Zeitknoten** auf. Anklicken, schlagen oder abschießen beruhigt den Riss und gibt Zeitsplitter. Platzt ein Knoten, bebt der Riss.
4. Ab **Tiefe 100** gibt das Sichern das **Relikt** der Epoche und öffnet die nächste. Das gilt für die ganze Welt.
5. Ein Zusammenbruch lässt 40 % der Beute übrig, danach ruht der Riss 45 Sekunden. Der Insel passiert nie etwas.

Ab 75 % Unruhe kommen schwache Monster aus dem Riss. Sie verschwinden, sobald er zugeht, und bei laufendem Uhrwerk kommen keine.

## Epochen

| Epoche | ab Stufe | Unruhe | wichtigste Funde |
|---|---|---|---|
| Grünzeit | 1 | 1,0 | Kohle, Kupfer, Eisen, Zinn, Zink, Sand, Lehm, Setzlinge, Samen |
| Eiszeit | 1 | 1,2 | Blei, Silber, Nickel, Aluminium, Salz, Lapis, Packeis, später Osmium |
| Glutzeit | 1 | 1,45 | Quarz, Gold, Redstone, Schwefel, Glowstone, Netherrack, ab Stufe 4 antiker Schrott |
| Urmeer | 2 | 2,1 | Osmium, Uran, Fluorit, Certusquarz, Himmelsstein, Diamant, Prismarin |
| Kristallzeit | 3 | 3,2 | Amethyst, Diamant, Smaragd, Platin, Iridium, Endstein |
| Anbeginn | 4 | 4,8 | antiker Schrott, Platin, Iridium, ab Stufe 5 Allthemodium, nach einer Zeitenwende Vibranium und Unobtainium |

Erze anderer Mods erscheinen nur, wenn die Mod da ist. Was genau wo liegt, zeigt das Menü unter „Funde“.

## Ausbau

| Rahmen | Rezept in der Mitte | bringt |
|---|---|---|
| Stufe 2 | Relikt der Glutzeit | doppelte Ausbeute, Diamanten, Urmeer |
| Stufe 3 | Relikte des Urmeers | Kristallzeit, Platin, Iridium |
| Stufe 4 | Relikte der Kristallzeit | Anbeginn, 2 Zeitschleifen |
| Stufe 5 | Relikte des Anbeginns, Netherit | 6 Zeitschleifen, Allthemodium, Zeitenwende |

- **Zeitpfeiler** Mk1 bis Mk3: bis zu 4 Stück im Umkreis von 12 Blöcken halten den Riss ruhig. Bei mehreren Ankern gehört ein Pfeiler zum nächsten.
- **Upgrades**: Sog (bis 8, je +25 % Blöcke), Tiefe (bis 5), Glück (bis 5), Fangnetz (bis 3, je +15 % gerettete Beute), Knotenfänger (bis 3, drei lösen alle Knoten).
- **Uhrwerk**: öffnet und sichert von selbst bei der eingestellten Unruhe. Kommt mit Material der Stufe 1 aus, die Mine läuft also früh allein.
- **Zeitschleifen**: Eine leere Spule nimmt eine gesicherte Ernte auf und wiederholt sie für immer mit einem Viertel der Geschwindigkeit. Gleiche Schleifen lassen sich in der Werkbank stapeln, bis 16 Lagen. „Bestes“ ersetzt schwache Lagen durch bessere Ernten.
- **Zeitenwende**: Wendezünder einlegen, im Anbeginn auf Stufe 5 mindestens Tiefe 150 erreichen und den Riss absichtlich zusammenbrechen lassen. Das gibt die fünffache Beute, mindestens 4 Ewige Augenblicke und dauerhaft +25 % Ausbeute, bis zu 8 Mal.

Eine Öffnung bis 25 % kostet nichts. Darüber braucht der Riss Strom, aus Brennstoff im Anker (10 FE pro Brenn-Tick) oder aus einer Leitung. Schleifen brauchen immer Strom.

Gerechnete Erzmenge pro Stunde bei Dauerbetrieb: Stufe 1 rund 800, Stufe 3 rund 24.000, Stufe 5 rund 144.000 (ohne Zeitenwenden und Schleifen).

## Automatisieren

Truhen, Rohre und ME-Schnittstellen direkt am Anker werden von selbst gefüllt. Leitungen dürfen auch herausziehen und Brennstoff einfüllen. Redstone an öffnet, Redstone aus sichert. Ein Komparator liest die Unruhe. Beim Abbauen bleibt alles im Anker.

## Für Modpacks

- Gegenstände: `zeitriss:anchor`, `frame_tier_2` bis `frame_tier_5`, `stabilizer_mk1` bis `mk3`, `clockwork`, `pull_upgrade`, `depth_upgrade`, `fortune_upgrade`, `net_upgrade`, `catcher_upgrade`, `loop_spool`, `turning_igniter`, `time_shard`, `relic_green`, `relic_ice`, `relic_ember`, `relic_sea`, `relic_crystal`, `relic_origin`, `eternal_moment` (nur aus einer Zeitenwende). Rezepte heißen wie ihr Gegenstand.
- Funde: `data/zeitriss/zeitriss/epochs/<name>.json`. Ein Eintrag hat `blocks` oder `items` (Kennung oder `#tag`, das erste vorhandene zählt), `weight`, dazu wahlweise `depth`, `min_tier` (6 heißt erst nach einer Zeitenwende), `count` und `filler`.
- Fortschritte: `root`, `first_harvest`, `collapse`, `relic`, `frame`, `clockwork`, `loop`, `all_epochs`, `turning`.
- Einstellungen für Ausbeute, Unruhe, Strom, Schleifen, Ruhezeit und Echos in `zeitriss-server.toml`. Die Landschaft im Riss lässt sich in `zeitriss-client.toml` abschalten.
- Zeitbeschleuniger wirken nicht, der Anker rechnet höchstens einmal pro Spieltick.

## Entwickeln

```
python3 tools/assets.py && python3 tools/lang.py   # Texturen, Modelle, Rezepte, Funde, Texte
./gradlew build                                     # jar in build/libs, dazu Unit-Tests
./gradlew runGameTestServer                         # Spieltests
```

Erzeugte Dateien nie von Hand ändern. Von Hand gemacht sind nur die Shader und die sechs Bilder in `textures/gui/epoch` (Aufnahmen aus dem Spiel). Alle Balance-Formeln stehen in `logic/RiftMath.java`, die Landschaften in `client/PastScene.java`.
