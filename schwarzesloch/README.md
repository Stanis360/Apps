# Schwarzes Loch

Mod für Mob-Beute für Minecraft 1.21.1 mit NeoForge. Ein Schwarzes Loch frisst deinen Überschuss, und die Schatten gefangener Mobs liefern dir endlos ihre Beute. Sie ersetzt Mods, in denen man Mobs scannt, tötet und dann automatisiert.

## Installieren

1. In CurseForge das Profil öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen und das Spiel starten. Auf einem Server muss die Datei dort ebenfalls liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Loch-Sockel** bauen: oben Obsidian, Enderperle, Obsidian, in der Mitte Eisenbarren, Redstoneblock, Eisenbarren, unten 3 Obsidian.
2. Mit einem Stapel Bruchstein auf den Sockel klicken. Ab 64 Stück entsteht das Loch. Hingeworfener Bruchstein wird auch eingesaugt, Ausrüstung bleibt liegen.
3. **Schattenglas** bauen (4 Stück aus 4 Glas und 1 Kohle) und damit auf einen Mob klicken. Der Mob bleibt am Leben, du nimmst nur seinen Schatten mit.
4. Den Schatten in den Sockel klicken und ein Stromkabel anschließen. 5 FE/t reichen am Anfang.
5. Eine Kiste neben den Sockel stellen. Die Beute kommt von selbst.

Rohre, Trichter und ME-Exportbusse füttern **von oben**. Von den Seiten und von unten kommt nur Beute heraus, dort passt auch ein ME-Speicherbus. Für große Löcher ist er die beste Wahl: Er sieht die ganze Beute auf einmal, eine ME-Schnittstelle schafft nur rund 2.000 Stück pro Sekunde.

## Ausbauen

| Haltering | Loch | Masse | Schatten | Mobs pro Minute | Strom |
|---|---|---|---|---|---|
| ohne | Mikroloch | 64 | 1 | 7 | 4 FE/t |
| 2 | Kleines Loch | 1.500 | 2 | 53 | 44 FE/t |
| 3 | Stellares Loch | 15.000 | 4 | 530 | 530 FE/t |
| 4 | Riesenloch | 120.000 | 6 | 4.000 | 4.700 FE/t |
| 5 | Quasar | 1 Mio. | 9 | 36.000 | 48.000 FE/t |
| 5, alles voll | Quasar | | 9 | 1,3 Mio. | 2,8 Mio. FE/t |

Das sind Rechenwerte für Mobs mit 20 Leben. Stärkere Mobs brauchen ein größeres Loch: Endermen ein Kleines, der Wither ein Riesenloch, der Wärter einen Quasar. Sie dauern auch länger: Ein Mob mit 40 Leben braucht doppelt so lange wie ein Zombie, ein Boss noch einmal zehnmal so lange. Der Stromverbrauch pro Umlaufbahn bleibt dabei gleich.

Eisengolems lassen sich nicht einfangen. Metalle in großen Mengen sind die Aufgabe des Mini-Planeten.

- **Nähe zum Loch** (Regler): bis zu 4 Mal so schnell, jeder Mob kostet dann aber auch bis zu 4 Mal so viel Strom.
- **Schatten steigen auf**, je mehr das Loch verarbeitet, von Stufe 1 bis 10. Auf Stufe 10 gibt es 2,8 Mal so viel Beute.
- **Sog** (bis 8): 25 % mehr Mobs. **Zwillingshorizont** (bis 4): je 50 % mehr, zusätzlich zum Sog. **Plünderung** (bis 5): wie die Verzauberung. **Sparen** (bis 5): 12 % weniger Strom und Masse.
- **Glück** (bis 8): Seltene Beute fällt viel öfter. Witherskelettschädel steigen voll ausgebaut von 2,5 % auf rund 19 %.
- **Zeitlinse** (bis 4): Maschinen in der Nähe laufen schneller, beim Quasar mit vier Linsen 21 Mal so schnell. Kostet 25 FE pro zusätzlichem Tick. Kraftwerke und AE2 beschleunigt sie nicht.
- **Dunkle Materie** entsteht ab dem Stellaren Loch, 1 Stück pro 2.500 gefressener Masse. Sie steckt in den großen Halteringen und Upgrades. Mit Mekanism wird daraus auch Polonium und Plutonium, ganz ohne Reaktor.

- **Verwandlungen**: Manches frisst das Loch nicht, sondern gibt es verwandelt als Beute zurück. Mit der Sternengießerei wird so aus Blitzgold **Leerenstahl**, ab dem Stellaren Loch und für 10 Mio. FE je Barren. Reicht der Strom nicht, nimmt das Loch das Blitzgold gar nicht erst an.

## Beute sortieren

- Linksklick nimmt einen Stapel, Umschalt-Klick legt ihn ins Inventar.
- **Rechtsklick** auf eine Sorte: Ab jetzt frisst das Loch sie gleich wieder, und sie zählt als Masse.
- **XP** sammelt sich im Sockel. Ein Klick gibt bis zu 10 Level.
- Baust du den Sockel ab, bleibt alles darin: Masse, Beute, Schatten und Upgrades.

## Kollisionen

Zwei Schatten ergeben einen neuen, beide bleiben dir erhalten. So kommst du ohne Nether-Reise und ohne Bosskampf an jeden Mob. Die Liste steht im Menü unter „Kollision“, zum Beispiel:

- Skelett + Creeper = Lohe
- Skelett + Lohe = Witherskelett
- Witherskelett + Ghast = Wither
- Shulker + Wither = Enderdrache

## Anpassen

- `config/schwarzesloch-server.toml`: Beute, Strom, Masseverbrauch, Erfahrung, Zeitlinse
- `config/schwarzesloch-client.toml`: Loch, Mobs und Brummen ausschalten
- Datenpaket: Masse je Gegenstand in `data/schwarzesloch/data_maps/item/masse.json`, Kollisionen als Rezepte vom Typ `schwarzesloch:fusion`, Verwandlungen als Rezepte vom Typ `schwarzesloch:transform` (`ingredient`, `result`, `stage`, `energy`), zusätzliche Beute in `loot_table/extra/<mod>/<mob>.json`, gesperrte Mobs im Tag `schwarzesloch:kein_schatten`

## Entwickeln

```sh
./gradlew build               # Mod bauen und Rechenregeln testen, Ergebnis in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
```
