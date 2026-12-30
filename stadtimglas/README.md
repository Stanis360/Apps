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

Auch im Stadtmenü zeigen die JEI-Tasten (R und U) Rezept und Verwendung.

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

## Teile, die nur die Stadt kann

Diese vier Teile gibt es in keiner Werkbank. Sie stehen beim Aussuchen ganz vorne, mit goldenem Feld.

| Teil | Ab Stufe | Material | Arbeit |
|---|---|---|---|
| Winzgetriebe (2 Stück) | Kleinstadt | 4 Eisen, 4 Kupfer, 1 Gold, 4 Redstone | 240 |
| Winzlinse | Stadt | 4 Glas, 2 Amethyst, 4 Quarz, 1 Diamant | 1.200 |
| Uhrwerksherz | Großstadt | 4 Winzgetriebe, 2 Winzlinsen, 2 Goldblöcke, 4 Redstone-Blöcke, 8 Smaragde, 1 Uhr | 40.000 |
| Meisterwerk | Metropole | 16 Uhrwerksherzen, 32 Winzlinsen, 64 Winzgetriebe, 16 Smaragdblöcke, 4 Netherit, 1 Netherstern, 8 Kuchen | 2.000.000 |

An großen Teilen baut die Stadt über längere Zeit. Der Auftrag zeigt den Fortschritt in Prozent, und kleine Aufträge laufen daneben weiter. Ohne ein Pack, das die Teile verwendet, sind sie nur zum Sammeln da.

## Was es zu sehen gibt

- Ab der Stadt fahren Straßenbahn und Autos, darüber ziehen Wolken. Ab der Großstadt gibt es Hochhäuser in vielen Formen.
- Nachts gehen Fenster, Laternen und Leuchtreklamen an, am Rand fliegen Glühwürmchen.
- Regnet es draußen, schneit es unter dem Glas.
- Nach einem erfüllten Wunsch gibt es Feuerwerk.

## Automatisieren

- Rohre, Trichter und Kabel passen an jede Stelle der Kuppel.
- Hinein geht alles. Gewöhnliches Essen landet zuerst in der Speisekammer.
- Heraus kommt nur, wofür es einen Auftrag gibt. So holt kein Rohr das Baumaterial wieder ab.
- Strombedarf: 5 FE/t je Einwohner mit Strom, mal Stufe. Eine große Metropole braucht rund 50.000 FE/t.
- Baust du die Kuppel ab, bleibt die ganze Stadt im Gegenstand erhalten.

### Applied Energistics 2

Ein **ME-Kabel** an eine beliebige Stelle der Kuppel legen, mehr braucht es nicht (kein Kanal, kein Storage Bus). Das Zeichen neben „Ausbauen“ im Menü zeigt, ob die Verbindung steht.

- **Ein Lager für beide:** Das Lager der Stadt steht im ME-Terminal. Fehlt der Stadt Material für einen Auftrag, holt sie es aus dem ME-Netz. Bauen, Ausbauen und Wünsche nehmen von dort, was im Lager und in der Tasche fehlt.
- **Auftragsmengen** zählen beides zusammen. Liegen schon 64 Truhen im ME-Netz, baut die Stadt keine weiteren 64. Ein Auftrag auf ∞ verbraucht, was da ist, bis das Fach der Stadt voll ist.
- **Bestellen im Terminal:** alles, was nur die Stadt kann (ab der passenden Stufe), und alles, was auf ihrer Auftragsliste steht. Muster braucht man dafür nicht, nur einen Crafting Storage im Netz.
- Was ein laufender Auftrag braucht, zeigt das Terminal nicht. Eingelegtes wandert nie von selbst in die Stadt. Essen für die Speisekammer kommt weiter von Hand oder per Rohr.
- Die Stadt hängt immer nur an einem Netz und leitet nichts weiter. Zwei getrennte Netze an derselben Kuppel bleiben getrennt. Soll ein Kabel die Stadt nur streifen, hilft ein Kabelanker.

Ohne Kabel geht es auch: einen **Musterverteiler** direkt an die Kuppel setzen und Muster hineinlegen. Die Stadt baut dann auf Bestellung aus dem ME-Netz und gibt das Ergebnis an den Verteiler zurück. Es gehen Werkbank-Muster und Verarbeitungsmuster, auch für die vier eigenen Teile.

- Der Verteiler aus **Extended AE** geht genauso.
- Der eigene Verteiler aus **Advanced AE** legt das Material bei Verarbeitungsmustern nur ins Lager. Mit ihm braucht die Stadt einen festen Auftrag, und ein Importbus holt das Ergebnis ab. Einfacher ist der normale Verteiler.

## Einstellen

Tempo, Hunger, Strom, Wünsche und Handelsreichweite stehen in `config/stadtimglas-server.toml`. Auf schwachen Rechnern hilft `show_life = false` in `config/stadtimglas-client.toml`.

Für Packs: Wünsche liegen in `data/stadtimglas/city_wishes/`, Geschenke in `data/stadtimglas/loot_table/gifts/`. Beides lässt sich per Datenpaket ändern.

Eigene Stadtrezepte gehen auch per Datenpaket oder KubeJS (`event.custom`). `tier` ist die kleinste Stadtstufe von 1 bis 5, `work` die Arbeit:

```json
{
  "type": "stadtimglas:city",
  "ingredients": [{ "tag": "c:ingots/iron", "count": 4 }],
  "tier": 2,
  "work": 240,
  "result": { "id": "stadtimglas:gearbox", "count": 2 }
}
```

## Entwickeln

```sh
./gradlew build               # Mod bauen, liegt danach in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
python3 tools/assets.py       # Texturen, Modelle, Rezepte und Texte neu erzeugen (braucht numpy und Pillow)
```
