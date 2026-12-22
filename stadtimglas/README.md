# Stadt im Glas

Mod für Minecraft 1.21.1 mit NeoForge, gedacht für Skyblock-Packs wie **All the Mods 10: To the Sky**. Unter einer Glaskuppel lebt eine winzige Stadt. Du gibst ihr Material und Aufträge, und sie baut dir, was du brauchst.

## Installieren

1. In CurseForge das Profil öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen.
3. Spiel starten. Auf einem Server muss die Datei dort ebenfalls in `mods` liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Stadt im Glas** bauen: oben 3 Glas, in der Mitte Glas, Bett, Glas, unten Bretter, Werkbank, Bretter.
2. Auf eine freie Fläche von 3 x 3 Blöcken stellen. Zwei Wohnhäuser und eine Werkstatt stehen schon.
3. Rechtsklick auf die Kuppel, Reiter **Lager**: Essen mit Umschalt-Klick hineinlegen. Nach ein paar Sekunden ziehen die ersten Leute ein.
4. Material dazulegen, zum Beispiel Holzstämme.
5. Reiter **Aufträge**, „Neuer Auftrag“: Truhe suchen und anklicken. Mit + und − stellst du ein, wie viele immer auf Lager sein sollen.

Grün hinterlegt ist, wofür das Material wohl schon da ist.

Mit **JEI** geht es noch schneller: Bei offenem Reiter „Aufträge“ den Gegenstand aus JEI auf ein Auftragsfeld ziehen. Oder das Rezept ansehen und dort auf **+** drücken, dann baut die Stadt genau nach diesem Rezept.

Zwischenschritte erledigen die Leute selbst. Für einen Kolben reichen Stämme, Bruchstein, Eisen und Redstone.

## Die Stadt ausbauen

Im Reiter **Stadtplan** rechts ein Gebäude wählen und links auf einen freien Platz klicken. Wer zieht, baut gleich mehrere. Rechtsklick reißt ab. Material kommt aus dem Lager oder aus deinem Inventar.

| Gebäude | Wirkung |
|---|---|
| Wohnhaus | Platz für Einwohner |
| Werkstatt | baut alles, was in die Werkbank passt |
| Schmelzhütte | schmilzt ohne Brennstoff, macht Ruß |
| Bauernhof | macht Einwohner satt |
| Park | macht Häuser bis zwei Plätze weiter glücklicher |
| Markt | bringt Smaragde und holt fehlendes Material aus anderen Städten mit Markt |
| Kraftwerk | mit Strom arbeiten die Leute viermal so schnell, macht Ruß |

Ruß stört nur Häuser direkt daneben. Am besten kommen Schmelzhütten und Kraftwerke zusammen in eine Ecke.

**Zufriedenheit** bestimmt das Arbeitstempo. Sie steigt durch bis zu fünf verschiedene Speisen, durch Parks und durch erfüllte **Wünsche**. Für einen Wunsch gibt es außerdem ein Geschenk.

| Stufe | Kuppel | Bauplätze | Leute je Haus | Einwohner für den Ausbau | Bonus auf rohes Erz | Platz je Fach |
|---|---|---|---|---|---|---|
| Dorf | 3 x 3 | 8 | 4 | | | 1.024 |
| Kleinstadt | 5 x 5 | 28 | 6 | 16 | 25 % | 4.096 |
| Stadt | 7 x 7 | 56 | 10 | 80 | 50 % | 16.384 |
| Großstadt | 9 x 9 | 88 | 18 | 250 | 75 % | 65.536 |
| Metropole | 13 x 13 | 148 | 32 | 700 | 100 % | 262.144 |

Was der nächste Ausbau kostet, steht am Knopf „Ausbauen“.

## Automatisieren

- Rohre, Trichter und Kabel passen an jede Stelle der Kuppel.
- Hinein geht alles. Gewöhnliches Essen landet zuerst in der Speisekammer.
- Heraus kommt nur, wofür es einen Auftrag gibt. So holt kein Rohr das Baumaterial wieder ab.
- Strombedarf: 5 FE/t je Einwohner mit Strom, mal Stufe. Eine große Metropole braucht rund 50.000 FE/t.
- Baust du die Kuppel ab, bleibt die ganze Stadt im Gegenstand erhalten.

## Einstellen

Tempo, Hunger, Strom, Wünsche und Handelsreichweite stehen in `config/stadtimglas-server.toml`. Auf schwachen Rechnern hilft `show_life = false` in `config/stadtimglas-client.toml`.

Für Packs: Wünsche liegen in `data/stadtimglas/city_wishes/`, Geschenke in `data/stadtimglas/loot_table/gifts/`. Beides lässt sich per Datenpaket ändern.

## Entwickeln

```sh
./gradlew build               # Mod bauen, liegt danach in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
python3 tools/assets.py       # Texturen, Modelle, Rezepte und Texte neu erzeugen (braucht numpy und Pillow)
```
