# Spiegelinsel

Mod zum Umkehren für Minecraft 1.21.1 mit NeoForge. Unter deiner Insel hängt sie noch einmal, auf dem Kopf und in Gegenfarben. Alle Maschinen, die oben stehen, tun unten das Gegenteil: Die Werkbank zerlegt, der Zaubertisch entzaubert, der Amboss macht Altes wieder neu.

## Installieren

1. In CurseForge das Profil öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen und das Spiel starten. Auf einem Server muss die Datei dort ebenfalls liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Spiegelkern** bauen: 4 Glas in die Ecken, 4 Eisenbarren an die Seiten, 1 Diamant in die Mitte.
2. Den Kern auf oder unter die Insel setzen. Nach wenigen Sekunden hängt das Spiegelbild darunter.
3. Eine **Werkbank** auf die Insel stellen, höchstens 8 Blöcke vom Kern entfernt. Mehr musst du nicht verbinden.
4. Den Kern anklicken und zum Beispiel eine alte Eisenrüstung hineinlegen. 60 % der Barren kommen zurück, der Rest wird zu **Schimmer**.
5. Ein Stromkabel anschließen, dann läuft alles viermal so schnell. Am Anfang reichen 4 FE/t.

Rohre, Trichter und ME-Exportbusse füttern **von oben**. Von den Seiten und von unten kommt nur Fertiges heraus. Eine Kiste neben dem Kern füllt sich von selbst.

Der Spiegel wirft dich außerdem zurück auf die Insel, wenn du ins Nichts fällst. Mit Schleichen fällst du durch. Gegenstände, die hinunterfallen, landen im Lager.

## Was die Maschinen unten tun

| Oben steht | Unten passiert |
|---|---|
| Werkbank | **Zerlegen:** Gebautes wird wieder zu Zutaten |
| Zaubertisch | **Entzaubern:** Jede Verzauberung wird ein eigenes Buch, der Gegenstand bleibt. Fluch des Verschwindens wird zu Reparatur, Fluch der Bindung zu Haltbarkeit III |
| Schmiedetisch | **Abschmieden:** Netherit, Schmiedevorlage und Rüstungsbesatz lösen sich ab |
| Amboss | **Auffrischen:** Abgenutztes wird neu, 1 Schimmer je 50 Haltbarkeit |
| Ofen | **Entbrennen:** Glas wird zu Sand, Stein zu Bruchstein |
| Heuballen | **Wiederbeleben:** 16 rohes Rindfleisch werden eine Kuh, 64 verrottetes Fleisch ein Dorfbewohner, jeweils als Spawn-Ei. Ist anfangs ausgeschaltet |
| Blitzableiter | **Verdichten:** 2.000 FE werden 1 Schimmer, sobald der Stromspeicher halb voll ist |
| Lesepult | **Abschreiben:** kopiert Seltenes für Schimmer, das Original bleibt. Zum Beispiel verzauberte Bücher, Totems, Elytren, Schmiedevorlagen, Köpfe und Schallplatten |

Mehrere gleiche Maschinen arbeiten zusammen. JEI zeigt unter „Umkehren“, was aus einem Gegenstand wird. Entzaubern, Auffrischen und Verdichten stehen dort nicht, weil sie mit allem Passenden gehen.

## Ausbauen

| Rahmen | Spiegel | Reichweite | Maschinen je Art | Umkehrungen pro Minute | Strom je Art |
|---|---|---|---|---|---|
| ohne | Taschenspiegel | 8 | 2 | 24 | 4 FE/t |
| 2 | Klarer Spiegel | 14 | 4 | 190 | 32 FE/t |
| 3 | Tiefer Spiegel | 20 | 6 | 1.150 | 190 FE/t |
| 4 | Weltenspiegel | 32 | 9 | 6.900 | 1.150 FE/t |
| 5 | Endloser Spiegel | 48 | 12 | 37.000 | 6.100 FE/t |
| 5, alles voll | Endloser Spiegel | 48 | 12 | 560.000 | 37.000 FE/t |

Das sind Rechenwerte für die volle Zahl an Maschinen einer Art. Beim Abschreiben ist es ein Viertel davon. Die Blitzableiter nehmen voll ausgebaut bis zu 19 Mio. FE/t zusätzlich.

- **Politur** (bis 5): je 5 Prozentpunkte mehr zurück. Voll ausgebaut sind es 93 %.
- **Tempo-Linse** (bis 8): je 25 % schneller. **Zwillingsspiegel** (bis 4): je 50 % schneller, zusätzlich.
- **Glanz-Linse** (bis 8): je 25 % mehr Schimmer. **Spar-Linse** (bis 5): je 12 % weniger Strom.
- **Rückgabe** (Regler): Weniger Zutaten zurück heißt mehr Schimmer.
- **Spiegelsplitter** sind 100 Schimmer zum Mitnehmen und stecken in fast allen Upgrades.
- **Tiefenglas** entsteht ab dem Tiefen Spiegel nebenbei, 1 Stück je 10.000 Schimmer. Es steckt in den großen Rahmen und im Zwillingsspiegel.
- **Handspiegel:** einmal auf den Kern klicken, danach bringt er dich von überall zurück.

Baust du den Kern ab, bleibt alles darin.

## Was sich nicht umkehren lässt

Aus Zerlegen und neu Bauen kommt nie mehr heraus, als hineinging. Darum sind gesperrt:

- Barren, Nuggets, Edelsteine, Staub, Farbstoffe, Erze und ihre Blöcke
- alles, was beim Bauen nur geteilt wird, etwa Bretter und Stöcke
- gepresste Blöcke, die sich von Hand wieder auspacken lassen, etwa Heuballen
- alles, was es auch im Ofen, durch Verdoppeln oder in einer Maschine mit eigener Rezeptart gibt
- Volles, zum Beispiel Rucksäcke mit Inhalt oder gefüllte Eimer

Gibt es mehrere Rezepte, zählt von jeder Zutat die kleinste Menge. Farbstoffe, rohes Erz und Werkzeug kommen als Zutat nie zurück.

## Anpassen

- `config/spiegelinsel-server.toml`: Tempo, Strom, Schimmer, Auffangen von Spielern und Gegenständen
- `config/spiegelinsel-client.toml`: Spiegelbild und gespiegelte Wesen ausschalten, Zeichenweite begrenzen
- Datenpaket, Gegenstands-Tags in `data/spiegelinsel/tags/item/`:
  - `nicht_umkehrbar`: lässt sich weder zerlegen noch abschmieden, entzaubern oder entbrennen
  - `kommt_nie_zurueck`: geht als Zutat immer verloren
  - `kostbar` und `gewoehnlich`: Passt in ein Rezept vieles, kommt Gewöhnliches zuerst und Kostbares zuletzt zurück
  - `nicht_reparierbar`: lässt sich nicht auffrischen
- Datenpaket, Block-Tags in `data/spiegelinsel/tags/block/spiegelt/`: welche Blöcke als welche Maschine zählen
- Preise zum Abschreiben: `data/spiegelinsel/data_maps/item/abschrift.json`. Was dort fehlt, lässt sich nicht kopieren, außer verzauberten Büchern
- Eigene Tiere: Rezepte vom Typ `spiegelinsel:life`

## Entwickeln

```sh
./gradlew build               # Mod bauen und Rechenregeln testen, Ergebnis in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
python3 tools/assets.py       # Texturen, Modelle, Rezepte, Tags und Texte neu erzeugen
```

Erzeugte Dateien nie von Hand ändern, nur `tools/assets.py`.
