# Sternweber

Magie-Mod für Minecraft 1.21.1 mit NeoForge. Du fängst Sternschnuppen, hängst sie als Sterne über deine Insel und verbindest sie zu Sternbildern. Form und Farbe des Sternbilds ergeben den Zauber. Es gibt nur einen Block und einen Stab, keine Rituale und keine Aufbauten.

## Installieren

1. In CurseForge dein Profil öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen.
3. Spiel starten. Auf einem Server muss die Datei dort ebenfalls in `mods` liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Sternwebstuhl** bauen: oben Kupferbarren, Glas, Kupferbarren, in der Mitte Faden, normaler Webstuhl, Faden, unten 3 Bretter.
2. Hinstellen. Der Himmel hängt in der Richtung, in die du beim Aufstellen schaust.
3. Rechtsklick öffnet das Menü. Nach ein paar Sekunden kommt die erste Sternschnuppe.
4. Unten eine Farbe wählen und auf die Karte klicken: Der Stern hängt am Himmel.
5. Von einem Stern zum anderen ziehen verbindet sie, noch einmal ziehen trennt sie. Rechtsklick nimmt einen Stern ab.
6. Drei Sterne im Kreis sind dein erstes Sternbild, ein Dreieck. Mit Violett kannst du fliegen.

Ein **Köder** im Reiter Vorrat lockt eine bestimmte Farbe an und doppelt so viele Sterne.

## Formen

Es zählt nur, wie die Sterne verbunden sind. Wo sie stehen, ist egal.

| Form | So verbinden | Webstuhl | Sternenstab |
|---|---|---|---|
| Dreieck | 3 Sterne im Kreis | Segen für Spieler in Reichweite | Segen für 5 Minuten, überall |
| Ring | 4 oder mehr im Kreis | verwandelt Gegenstände im Vorrat | verwandelt, was am Boden liegt |
| Krone | 1 in der Mitte, 3 oder mehr außen | lässt Gegenstände regnen | Meteorschauer mit Beute |
| Sanduhr | 2 Kreise teilen sich 1 Stern | lässt die Zeit schneller laufen | 10 Sekunden Zeitraffer an einer Stelle |
| Kette | 3 oder mehr in einer Linie | trifft Monster in Reichweite | Blitz, der weiterspringt |
| Drachen | ein Kreis mit einem Schweif | nichts | erschafft eine neue Insel |

## Farben

| Farbe | Köder | Dreieck | Ring | Krone | Sanduhr | Kette |
|---|---|---|---|---|---|---|
| Rot | Redstone, Kohle | Stärke, Feuerschutz | schmilzt alles | Redstone, Lohenruten, Netherit | Öfen | Feuer |
| Gold | Gold, Leuchtsteinstaub | schneller abbauen | veredelt Metalle | Gold, Erfahrung | Maschinen | Erfahrung, seltene Beute |
| Grün | Setzlinge, Knochenmehl | Heilung, kein Hunger | Erde, Holz, Leder | Schleim, Smaragde | Pflanzen | Gift |
| Blau | Lapis, Eis, Fisch | Tempo, Wasseratmung | Kies, Sand, Ton | Lapis, Diamanten | Tiere | Einfrieren |
| Violett | Amethyst, Obsidian | Fliegen | Endstein, Enderperlen | Enderperlen, Shulkerschalen | Monster-Spawner | Beute in den Webstuhl |
| Weiß | Quarz, Eisen, Wolle | Nachtsicht, Schutz | verzaubert | Quarz, Ghasttränen, Nethersterne | Kristalle | hart gegen Untote |

Seltene Köder wie Lohenruten, Enderperlen oder Goldblöcke locken Sterne an, die zwei Größen größer sind. Auch Früchte vom Weltenbaum sind Köder, etwa Enderfrüchte für große violette Sterne. Alle Verwandlungen stehen im Buch: Ring wählen und auf eine Farbe klicken. Bessere Beute der Kronen gibt es ab Stufe 4 und 8.

## Ausbauen

- **Verschmelzen:** Drei gleiche Sterne werden von selbst zu einem größeren, bis Größe 15. Mit „Aufwerten“ tauscht der Webstuhl Sterne am Himmel selbst gegen größere.
- **Sternenlicht:** Jeder Stern gibt Licht, nachts doppelt so viel. Damit kaufst du sechs Kräfte: mehr Platz, mehr und größere Sternschnuppen, Leuchtkraft, Zauberkraft, Reichweite.
- **Sternenstab:** Goldbarren, Lapis und 2 Stöcke. Rechtsklick auf den Webstuhl verbindet ihn. Schleichen und Mausrad wechselt den Zauber. Er kostet Licht aus dem Webstuhl.
- **Neuer Himmel:** Ab 50 Mio gesammeltem Licht kannst du von vorn beginnen. Dafür gibt es Urlicht, je Punkt für immer 20 % mehr Kraft und Licht, und dein Himmel bekommt farbige Nebel.
- **Automatisch:** Rohre füllen Köder und Zutaten nach. Kisten und Rohre am Webstuhl bekommen die Ausgabe.

Beim Abbauen nimmt der Webstuhl seinen Himmel, das Licht und den Vorrat mit.

## Balance

Werte ohne gekaufte Zauberkraft, mit der kleinsten Form.

| Stufe | Krone, Würfe pro Minute | Ring, Verwandlungen pro Minute | Kette, Schaden |
|---|---|---|---|
| 1 | 8 | 15 | 4 |
| 3 | 34 | 63 | 8 |
| 5 | 143 | 268 | 18 |
| 8 | 1.246 | 2.336 | 54 |
| 10 | 5.270 | 9.882 | 113 |
| 15 | 193.996 | 363.742 | 726 |

Der erste neue Himmel dauert in der Simulation etwa 1 Stunde und 15 Minuten, wenn man ständig optimal kauft, im Spiel eher länger. Sehr hohe Kronen begrenzt am Ende, wie schnell Rohre und Kisten die Ausgabe abnehmen. Eine Sanduhr gibt einer Maschine höchstens 10 zusätzliche Ticks pro Tick und nimmt sich nur wenig Rechenzeit, bei sehr vielen Maschinen wird sie deshalb schwächer. Planet, Sturmkessel, Weltenbaum, Stadt im Glas und Schwarzes Loch beschleunigt sie nicht, sie haben ihr eigenes Tempo.

Licht, Tempo, Mengen und Grenzen stehen in `config/sternweber-server.toml`, die Anzeige in `config/sternweber-client.toml`. Für ein Modpack lassen sich per Datenpaket ändern: Köder (`tags/item/bait` und `rich_bait`), Beute (`loot_table/rain`), Verwandlungen (Rezepte vom Typ `sternweber:weaving`) und was die Sanduhr nicht beschleunigt (`tags/block/not_accelerated`).

## Entwickeln

```sh
./gradlew build               # Mod bauen, liegt danach in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
python3 tools/assets.py       # Texturen, Modelle, Rezepte und Texte neu erzeugen
```
