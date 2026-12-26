# Lagerkrake

Eine Krake im Fass verbindet deine Kisten. In jeden Kistenhaufen legt sie einen Arm, holt heraus, was du suchst, und bastelt an der Werkbank jedes Rezept, das du ihr zeigst. Gedacht für den Anfang, ohne Strom und lange vor einem ME-Netz.

Mod für Minecraft 1.21.1 mit NeoForge ab 21.1. JEI wird unterstützt, ist aber nicht nötig.

## Installieren

`lagerkrake-neoforge-1.21.1-0.1.1.jar` in den Ordner `mods` legen. Auf einem Server braucht sie der Server und jeder Spieler.

## So geht's los

1. Bau die **Lagerkrake**: ein Fass in die Mitte, eine Truhe darunter, ein Lockmittel darüber und links und rechts je drei Holzstufen. Als Lockmittel geht Fisch, Brot, Samen, ein Apfel, Seetang oder verrottetes Fleisch.
2. Bau den **Zeigestock**: ein Brett und zwei Stöcke, schräg gelegt.
3. Stell das Fass zwischen deine Kisten und klick mit dem Zeigestock rechts auf eine Kiste. Die Krake greift hinein. Kisten, die sich berühren, sind gleich mit dabei. Noch ein Klick, und sie lässt los.
4. Rechtsklick auf das Fass zeigt alles, was in den Kisten liegt.
5. Stell eine normale **Werkbank** neben das Fass, höchstens zwei Blöcke entfernt. Dann kann die Krake basteln.

Mit dem Zeigestock in der Hand leuchten alle Kisten auf, die dazugehören. Bei mehreren Kraken klick zuerst auf das Fass, das gemeint ist.

## Das Lagerfenster

| Klick auf einen Gegenstand | Was passiert |
|---|---|
| Links | ein Stapel an den Mauszeiger |
| Rechts | ein halber Stapel |
| Umschalttaste und Klick | ein Stapel ins Inventar |
| Mittlere Maustaste, oder Klick bei „Nichts da“ | basteln lassen (nur mit grünem Plus) |

- Hältst du etwas in der Hand, legt ein Klick in die Liste es ins Lager. Rechtsklick legt nur eins hinein.
- Umschalttaste und Klick im Inventar räumt den Stapel weg. Der Knopf mit dem Pfeil räumt alles weg, wovon schon etwas im Lager liegt. Die Schnellleiste bleibt.
- Neues kommt zuerst dorthin, wo schon Gleiches liegt.
- Die Suche findet Namen, mit `@mekanism` alles aus einer Mod.
- Rechts oben ist eine Werkbank. Sie füllt sich nach jedem Basteln aus den Kisten nach. Das Plus in JEI legt ein Rezept hinein.

## Automatisch basteln

1. Leg ein Rezept auf die Werkbank im Fenster, am schnellsten mit dem Plus in JEI, und klick auf **Rezept merken**. Fehlende Zutaten stehen blass im Feld, merken geht trotzdem.
2. Klick unten auf das gelernte Rezept.
3. **Basteln** macht 1, 8 oder 64 Stück, mit Umschalttaste zehnmal so viele.
4. **Vorrat** hält immer so viele bereit. Strg geht in 16er-Schritten, Umschalttaste in 64er-Schritten.

Es geht jedes Rezept, das an einer Werkbank geht. Kennt die Krake auch die Rezepte der Zwischenteile, macht sie die zuerst: Aus Stamm und Kohle werden Bretter, Stöcke und dann Fackeln. Fehlt etwas, sagt sie, was. Geschmolzen wird nicht, und Maschinen bedient sie auch nicht.

Anderes Holz nimmt sie von selbst, wenn das Rezept es erlaubt. Benanntes und Verzaubertes verbastelt sie nie ungefragt.

## Füttern

Klick mit Fisch auf das Fass, dann wächst die Krake. Schleichen gibt den ganzen Stapel. Kabeljau und Lachs zählen 4, gebraten 5, Tropen- und Kugelfisch 8, verrottetes Fleisch 1.

| Stufe | Futter insgesamt | Arme (Kistenhaufen) | Kisten zusammen | Reichweite | Ein Handgriff |
|---|---|---|---|---|---|
| 1 | | 6 | 24 | 8 Blöcke | 1,5 Sekunden |
| 2 | 40 | 12 | 64 | 12 Blöcke | 0,75 Sekunden |
| 3 | 200 | 20 | 128 | 16 Blöcke | 0,4 Sekunden |
| 4 | 800 | 32 | 256 | 24 Blöcke | 0,2 Sekunden |

Hungern kann sie nicht. Mit Farbstoff färbst du sie um. Baust du das Fass ab, behält sie Größe, Farbe und Rezepte.

## Welche Kisten gehen

- Truhen, Fässer und Doppeltruhen, dazu Kisten und Fässer aus Sophisticated Storage und Schubladen aus Functional Storage
- Andere Blöcke mit Fächern gehen auch, dann aber jeder mit einem eigenen Arm. Öfen, Trichter und Braustände lehnt sie ab.
- Eine Lagersteuerung (Sophisticated Storage, Functional Storage) braucht nur einen Arm. Kisten derselben Mod zählen dann nur noch über die Steuerung, sonst stünde alles doppelt da.
- Trichter und Rohre können in das Fass hineinliefern, die Krake verteilt es. Heraus holt nur sie selbst.

## Anpassen

- `config/lagerkrake-server.toml`: Tempo und Wachstum
- Datenpaket: Futter in `data/lagerkrake/data_maps/item/food.json`, Lockmittel im Tag `lagerkrake:lures`, Kisten in `lagerkrake:chests` und `lagerkrake:no_chest`, Steuerungen in `lagerkrake:controllers`, Werkbänke in `lagerkrake:workbenches`

## Entwickeln

```sh
python3 tools/assets.py       # Texturen, Modelle, Rezepte und Texte erzeugen
./gradlew build               # Mod bauen und Zahlen testen, Ergebnis in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
```

Alles, was `tools/assets.py` erzeugt, dort ändern und nicht von Hand. Die Texte stehen in `tools/lang.py`.
