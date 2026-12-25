# Ameisenstaat

Ein Volk Ameisen hinter Glas arbeitet für dich: Es schmilzt, sortiert, baut, erntet und sammelt. Du gräbst Kammern, züchtest Königinnen und schließt Kisten oder Rohre direkt an die Wand an. Die Ameisen laufen dabei immer sichtbar in ihren Gängen und nie über die Insel.

Mod für Minecraft 1.21.1 mit NeoForge ab 21.1. JEI und AE2 werden unterstützt, sind aber nicht nötig.

## Installieren

`ameisenstaat-neoforge-1.21.1-0.1.0.jar` in den Ordner `mods` legen. Auf einem Server braucht sie der Server und jeder Spieler.

## So geht's los

1. Bau ein **Ameisennest**: 5 Bretter, 2 Glas und 1 Erde. Dazu **Ameisenglas**: 6 Bretter, 2 Glas und 1 Erde ergeben 6 Stück.
2. Stell das Nest hin und setz Ameisenglas daneben, darüber und darunter, alles mit der gleichen Seite nach vorne. Auf Stufe 1 gehören bis zu 12 Felder zum Staat, das Nest zählt mit. Glas, hinter dem keine Erde zu sehen ist, kommt erst mit einer höheren Stufe dazu.
3. Rechtsklick mit **Zucker** auf das Nest lockt eine Königin an. Nach ein paar Sekunden zieht sie mit vier Ameisen ein.
4. Rechtsklick auf die Wand öffnet das Menü. Klick links auf ein Stück Erde neben der Königin und wähl rechts eine Kammer. Gut für den Anfang: **Pilze**, **Brut** und **Schmelzen**.
5. Stell eine **Kiste** direkt an die Wand und leg Erz hinein. Die Barren landen in derselben Kiste.

## Kammern

| Kammer | Was sie tut | Kostet | Bester Platz (25 % schneller) |
|---|---|---|---|
| Gang | verbindet Kammern | nichts | |
| Brut | mehr Ameisen, dazu Königinnengelee zum Ausbauen | 2 Zucker | neben der Königin |
| Pilze | Futter fürs ganze Volk | 4 Laub | neben der Königin |
| Schmelzen | ersetzt Öfen: alle Rezepte aus Ofen, Schmelzofen und Räucherofen, ohne Brennstoff | 16 Bruchstein | ganz unten |
| Sortieren | räumt Kisten auf „Holen“ leer und bringt alles dorthin, wo schon Gleiches liegt | 1 Truhe | neben Ernte oder Sammeln |
| Bauen | baut ein Werkbankrezept, auf Wunsch nur bis zu einem Vorrat | 1 Werkbank | neben einer Schmelzkammer |
| Ernten | erntet reife Pflanzen rund um das Nest, ein Samen bleibt im Feld | 4 Samen | ganz oben |
| Sammeln | holt herumliegende Gegenstände in Kisten | 2 Fäden | ganz oben |

Ernten und Sammeln wirken von der Wand aus im Umkreis von 8 bis 32 Blöcken, je nach Stufe. Dafür verlässt keine Ameise das Glas.

Die **Schmelzkammer** nimmt normalerweise nur Erze. Anderes, zum Beispiel Sand, zeigst du ihr im Menü, oder du stellst sie auf „Alles“.

Jede Kammer lässt sich bis Stufe 5 ausbauen, aber nie weiter als das Nest selbst. Das Volk verteilt sich von allein; mit „Normal“, „Zuerst“ und „Pause“ sagst du, was zuerst kommt.

| Nest | Felder | Ameisen je Kammer | geschmolzen je volle Kammer (ohne Gaben) |
|---|---|---|---|
| Stufe 1 | 12 | 8 | rund 14 pro Minute |
| Stufe 2 | 24 | 20 | rund 36 pro Minute |
| Stufe 3 | 40 | 50 | rund 90 pro Minute |
| Stufe 4 | 60 | 140 | rund 250 pro Minute |
| Stufe 5 | 96 | 400 | rund 720 pro Minute |

Mit einer guten Königin wird daraus ein Vielfaches: Eine Feuerameisen-Kaiserin schafft auf Stufe 5 mehr als 100 Teile pro **Sekunde** in einer einzigen Kammer.

Hungrige Ameisen arbeiten nur noch mit einem Viertel der Kraft, aber keine stirbt. Futter kommt aus Pilzkammern, aus dem Futterfach oder aus angeschlossenen Kisten (Brot, Weizen, Beeren und Ähnliches). Zutaten für ein eingestelltes Rezept fressen sie nicht weg.

## Kisten und Rohre

Jede Kiste, die die Wand berührt, gehört dazu, auch weitere Kisten direkt daneben. Im Menü unter **Kisten** stellst du ein:

- **Beides** (normal): Material holen und Fertiges hineinlegen
- **Holen**: Kiste leerräumen, zum Beispiel die Kiste unter einem Bohrlaser
- **Bringen**: Fertiges und Sortiertes kommt zuerst hierher
- **Aus**: nicht anfassen. Maschinen und andere Blöcke mit Fächern sind anfangs aus.

In die neun Felder darunter legst du, was in die Kiste gehört. Ohne Liste reicht es, je ein Stück in die Kiste zu legen.

**Rohre und Trichter** gehen an jedes Stück Glas, das zum Staat gehört. Hinein kommt alles in den Eingang, heraus kommt nur Fertiges.

**AE2**: Eine **ME-Schnittstelle** am Glas ist wie eine Kiste mit dem ganzen Netz darin, im Menü auf „Beides“ stellen. Ein **Musterverteiler** am Glas lässt die Ameisen Aufträge aus dem Netz bauen und schmelzen, die Ergebnisse gehen zurück ins Netz.

## Königinnen

| Art | Lockmittel | Gabe |
|---|---|---|
| Wiesenameise | Zucker | keine |
| Blattschneider | Laub | Ernte und Pilze 50 % schneller |
| Weberameise | Faden | Bauen 50 % schneller |
| Wanderameise | Feder | Sortieren und Sammeln 50 % schneller |
| Feuerameise | Lohenstaub oder Magmacreme | Schmelzen 50 % schneller |
| Honigtopfameise | Honigflasche oder Honigwabe | 50 % mehr Gelee |

Jede Königin hat vier Eigenschaften von 1 bis 10: **Fleiß**, **Fruchtbarkeit**, **Genügsamkeit** und **Zusammenhalt**. Lock mit einem anderen Mittel eine zweite Königin an und schick beide auf **Hochzeitsflug**. Die Tochter erbt von beiden, oft etwas besser, und trägt die Gaben beider Arten (die zweite halb so stark). Sind alle vier Eigenschaften auf 10, wird sie **Kaiserin**: alles noch einmal 25 % schneller. Das dauert im Schnitt gut 30 Flüge.

Baust du das Nest ab, bleibt alles darin: Volk, Königinnen, Kammern und Lager.

## Anpassen

- `config/ameisenstaat-server.toml`: Arbeitstempo, Hunger, Wachstum, Graben, Gelee
- Datenpaket: Futter in `data/ameisenstaat/data_maps/item/ant_food.json`, Lockmittel in den Tags `ameisenstaat:lures/<art>`, was als Erz gilt in `ameisenstaat:smelts_like_ore`, welche Blöcke Kisten sind in `ameisenstaat:chests` und `ameisenstaat:no_chest`, was nie geerntet wird in `ameisenstaat:no_harvest`

## Entwickeln

```sh
python3 tools/assets.py       # Texturen, Modelle, Rezepte und Texte erzeugen
./gradlew build               # Mod bauen und Rechenregeln testen, Ergebnis in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
```

Alles, was `tools/assets.py` erzeugt, dort ändern und nicht von Hand. Die Texte stehen in `tools/lang.py`. Die Tests mit AE2 und Pipez laufen nur, wenn die Mods in `run/mods` liegen.
