# Sternengießerei

Eine Metallgießerei unter freiem Himmel: Du baust einen großen Schmelztiegel, kippst Erz hinein und siehst das flüssige Metall hinter Glas leuchten. Über Zapfhähne und Rinnen läuft es in Formen. Aus einem Stück Roherz werden dabei bis zu vier Barren statt einem. Nachts fallen Sternschnuppen in den Tiegel, und aus ihrem Licht mischst du Legierungen, die es sonst nirgends gibt.

Mod für Minecraft 1.21.1 mit NeoForge ab 21.1. JEI wird unterstützt, ist aber nicht nötig.

## Installieren

`sternengiesserei-neoforge-1.21.1-0.2.0.jar` in den Ordner `mods` legen. Auf einem Server braucht sie der Server und jeder Spieler. Für den Leerenstahl gehört das **Schwarze Loch ab 0.2.0** dazu. Ohne diese Mod mischt ihn der Tiegel.

## So geht's los

1. Bau **Schmelzziegel**: 8 Steinziegel und 1 Kohle ergeben 8 Stück. Für den ersten Tiegel brauchst du 23 davon, dazu ein paar für Hahn und Gießtisch.
2. Bau ein **Tiegelherz**: 5 Schmelzziegel, 3 Eisenbarren und 1 Ofen.
3. Stell das Herz auf festen Boden und klick es mit den Schmelzziegeln in der Hand an. Der Tiegel baut sich dahinter von selbst auf. Wo noch Steine fehlen, siehst du durchsichtig, solange du Ziegel in der Hand hältst.
4. Rechtsklick auf den Tiegel öffnet das Menü. Leg **Erz** und **Kohle** hinein. Du kannst Erz auch von oben hineinwerfen.
5. Setz einen **Zapfhahn** außen an die Wand und einen **Gießtisch** darunter. Leere Formen gibt es an der Werkbank (4 Schmelzziegel ergeben 4), am **Steinsäger** machst du daraus eine **Barrenform**. Leg sie auf den Tisch.
6. Rechtsklick auf den Hahn öffnet ihn. Steht unter dem Tisch eine Kiste, landen die Barren von allein darin.

**Schmelzglas** (8 Glas und 1 Schmelzziegel ergeben 8) kann jeden Stein der Wand ersetzen. Klickst du das Herz mit Glas statt mit Ziegeln an, wird es gleich ein gläserner Tiegel.

## Der Tiegel

Innen darf er 1 × 1 bis 5 × 5 groß und bis zu 6 Blöcke hoch sein. Die Ecken darfst du weglassen, der Boden kann aus jedem festen Block bestehen. Größer heißt nur: mehr Platz. Schneller wird er durch Ausbauen.

| Stufe | Barren pro Sekunde | mit 8 Blasebälgen | Barren je Roherz | mit Sternenlicht | Roherz je Kohle | Platz je Block | kostet |
|---|---|---|---|---|---|---|---|
| 1 | 1 | 5 | 1,5 | 2 | 16 | 16 Barren | |
| 2 | 4 | 20 | 1,8 | 2,4 | 27 | 32 Barren | 16 Glutkupfer |
| 3 | 16 | 80 | 2 | 2,7 | 53 | 64 Barren | 32 Sternenstahl |
| 4 | 64 | 320 | 2,5 | 3,3 | 133 | 128 Barren | 48 Kometengold |
| 5 | 256 | 1280 | 3 | 4 | 400 | 256 Barren | 24 Novametall |

Bezahlt wird mit flüssigem Metall aus dem Tiegel, ein Klick im Menü genügt. Ein ganzer Erzblock zählt wie zwei Stück Roherz. Barren, Staub, Platten, Zahnräder und Metallblöcke lassen sich ebenfalls einschmelzen und geben genau das zurück, was in ihnen steckt.

- **Brennstoff** ist alles, was im Ofen brennt, und Lava aus Eimer oder Rohr.
- **Blasebälge** setzt du außen an die Wand. Jeder macht den Tiegel 50 % schneller, bis zu acht zählen. Ein **Mondbalg** zählt wie vier.
- **Trichter und Rohre** gehen an jeden Stein der Wand: Erz und Brennstoff hinein, flüssiges Metall hinein und heraus.
- **Reihenfolge**: Ein Klick auf eine Metallschicht im Menü legt sie nach unten. Ein Zapfhahn ohne Einstellung nimmt immer die unterste.
- Manche Metalle brauchen einen heißeren Tiegel. Was noch nicht geht, bekommt im Menü einen roten Rand.
- Flüssiges Metall ist heiß. Fall nicht hinein.
- Baust du das Herz ab, bleiben Stufe, Metall und Vorräte darin.

## Gießen

| Block | Was er macht |
|---|---|
| Zapfhahn | gießt nach unten, bis zu 6 Blöcke tief. Mit einem Barren in der Hand anklicken legt das Metall fest, ein Redstone-Signal hält ihn zu |
| Rinne | leitet Metall zu allem, was daneben oder darunter steht, und verzweigt sich von allein. Es bleibt nie etwas darin stehen |
| Gießtisch | gießt ein Teil nach dem anderen in die aufgelegte Form |
| Gießbecken | gießt ganze Metallblöcke, ohne Form |
| Gießrad | gießt am laufenden Band mit einer einzigen Form: 4 Teile pro Sekunde, ausgebaut 20, 100, 500 und 2000 |

Tisch, Becken und Rad legen Fertiges in die Kiste direkt darunter. Das Rad baust du aus, indem du es mit 8 Barren Sternenstahl, dann 8 Kometengold, dann 8 Novametall und zuletzt 16 Mondsilber in der Hand anklickst.

Formen gibt es für Barren, Klumpen, Platten, Zahnräder, Stäbe, Blöcke und vier Werkzeuge. Der Steinsäger macht aus jeder Form jede andere, sie nutzen sich nicht ab.

## Sternenlicht und Legierungen

Nachts fallen **Sternschnuppen** in jeden Tiegel, der oben offen ist. Bei 3 × 3 ist es im Schnitt alle 17 Sekunden eine, bei 5 × 5 alle 10. Sie werden zu flüssigem **Sternenlicht**, auf höheren Stufen zu mehr. Notfalls geben auch Glowstone und Netherstern welches ab. Sternenlicht holt ein Drittel mehr Metall aus Erz und steckt in den eigenen Legierungen:

| Legierung | ab Stufe | Zutaten | Werkzeug daraus |
|---|---|---|---|
| Glutkupfer | 1 | 2 Kupfer, 1 Eisen (ergibt 3) | Abgebautes kommt geschmolzen heraus, das Schwert setzt in Brand |
| Sternenstahl | 2 | 2 Eisen, 1 Glutkupfer, 50 mB Sternenlicht (ergibt 2) | repariert sich nachts von selbst, das Schwert schlägt dann härter zu |
| Kometengold | 3 | 3 Gold, 1 Sternenstahl, 100 mB Sternenlicht (ergibt 2) | gräbt 3 × 3 Blöcke, das Schwert trifft auch Monster daneben |
| Novametall | 4 | 1 Netherit, 2 Kometengold, 250 mB Sternenlicht (ergibt 1) | gräbt 3 × 3 Blöcke, das Schwert kann alles zusammen |

Im Menü schaltest du jede Legierung einzeln ein. Sie mischt sich dann, sobald alle Zutaten im Tiegel sind. Dazu kommen Netherit und, wenn eine andere Mod die Barren mitbringt, Bronze, Messing, Elektrum, Invar und Konstantan. Stahl kannst du einschmelzen und gießen, aber nicht mischen.

Spitzhacke, Axt, Schaufel und Schwert gießt du fertig auf dem Gießtisch.

## Die drei Sternenmetalle

Nach dem Novametall geht es weiter. Keines der drei wird gemischt, jedes entsteht auf seine eigene Art, immer eins zu eins.

| Metall | So entsteht es | Werkzeug daraus |
|---|---|---|
| **Mondsilber** | Novametall nachts unter freiem Himmel gießen, auf Tisch, Becken oder Rad | gräbt schneller als alles andere, das Schwert schlägt doppelt so schnell |
| **Blitzgold** | Mondsilber einschmelzen und direkt neben einer geladenen **Blitzspule** gießen, 2 Mio. FE je Barren | gräbt 3 × 3, alles springt ins Inventar, Blitze treffen Monster in der Nähe |
| **Leerenstahl** | Blitzgold in ein Schwarzes Loch werfen oder von oben hineinleiten, ab dem Stellaren Loch (Größe 3), 10 Mio. FE je Barren | gräbt 5 × 5, alles springt ins Inventar, das Schwert nimmt zusätzlich ein Zehntel des Lebens |

- Das gilt für Barren, Klumpen und Blöcke. Werkzeug und Bauteile bleiben beim Gießen, was sie sind.
- Willst du nachts reines Novametall, gieß unter einem Dach. Hahn und Rinne darüber stören den Mond nicht.
- Fehlt der Blitzspule Strom, wartet der Guss einfach. Das Schwarze Loch nimmt Blitzgold nur an, wenn Größe und Strom reichen, gefressen wird davon nichts.
- **Von allein**: Zapfhahn auf Novametall, Gießrad mit Kiste unter freiem Himmel. Das Mondsilber per Rohr zurück in den Tiegel, ein zweiter Hahn auf Mondsilber, Rad mit Blitzspule daneben. Von dort per Rohr oben ins Schwarze Loch, der Leerenstahl kommt an der Seite heraus.
- Alle Werkzeuge aus Sternenmetall sind unzerbrechlich.

Wofür sie gut sind:

| Block | Was er macht |
|---|---|
| Mondbalg | 6 Mondsilber, 1 Blasebalg, 2 Leder. Zählt wie vier Blasebälge, acht davon machen den Tiegel 17-mal so schnell |
| Gießrad Stufe 5 | 16 Mondsilber, 2000 Teile pro Sekunde |
| Blitzspule | 2 Mondsilber, Blitzableiter, Kupferblock, Redstoneblock, 2 Schmelzziegel. Fasst 200 Mio. FE |
| Blitzspeicher | 4 Blitzgold, 4 Redstoneblöcke, 1 Schmelzglas. Fasst 50 Mrd. FE |

**Blitzspeicher**, die sich berühren, sind ein einziger Speicher. Strom, der an einem Ende hineingeht, kommt am anderen sofort heraus, darum taugen sie auch als Leitung. Schleichen und Rechtsklick auf eine Seite lässt sie dort Strom abgeben, erkennbar am orangen Rahmen. Beim Abbauen bleibt der Strom darin.

### Wenn du Allthemodium aus einem Modpack nimmst

Ist die Mod Allthemodium nicht mehr installiert, werden ihre Sachen beim Laden der Welt von selbst zu Sternenmetall, in Kisten, im Inventar und als gesetzter Block: Allthemodium zu Mondsilber, Vibranium zu Blitzgold, Unobtainium zu Leerenstahl. Rohmetall, Staub, Platten, Stäbe und Zahnräder werden je zu einem Barren, Blöcke bleiben Blöcke, Werkzeug behält seine Verzauberungen. Rüstung und Hacken werden zu Netherit. Gesetzte Erzblöcke und die Pflanzen und Steine aus den Welten von Allthemodium verschwinden. Solange Allthemodium installiert ist, passiert nichts davon.

## Anpassen

- `config/sternengiesserei-server.toml`: Tempo, Brennstoff, Ausbeute, Zahl der Sternschnuppen, Schaden durch flüssiges Metall, und aus welcher Mod ein Barren kommt, wenn es ihn mehrfach gibt
- Datenpaket: Rezepte der Arten `sternengiesserei:melting` und `sternengiesserei:alloying`. Leerenstahl ist ein Rezept der Art `schwarzesloch:transform`. Vorlagen liegen in `data/sternengiesserei/recipe/`
- Erze, Barren, Staub, Platten, Zahnräder und Blöcke anderer Mods erkennt die Gießerei über die üblichen Tags (`c:ores/…`, `c:ingots/…` und so weiter) von selbst

## Entwickeln

```sh
python3 tools/assets.py       # Texturen, Modelle, Rezepte und Texte erzeugen
./gradlew build               # Mod bauen und Rechenregeln testen, Ergebnis in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
```

Alles, was `tools/assets.py` erzeugt, dort ändern und nicht von Hand. Die Texte stehen in `tools/lang.py`, alle Zahlen in `logic/FoundryMath.java`.
