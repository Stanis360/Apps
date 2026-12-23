# Vulkanzucht

Strom-Mod für Minecraft 1.21.1 mit NeoForge, gedacht für das eigene Modpack **Himmelszucht**. Du züchtest einen Vulkan neben deiner Insel und holst Strom aus seinem Druck und seinen Ausbrüchen.

## Installieren

1. In CurseForge das Profil des Modpacks öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen.
3. Spiel starten. Auf einem Server muss die Datei dort ebenfalls in `mods` liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Schlotkern** bauen: oben Bruchstein, Eisenbarren, Bruchstein, in der Mitte Kupferbarren, Ofen, Kupferbarren, unten Bruchstein, Redstone, Bruchstein.
2. Zum Rand der Insel schauen und den Kern setzen. Der Vulkan wächst in dieser Richtung neben der Insel.
3. Bruchstein in einen der beiden Futterplätze links legen.
4. **Dampfturbine Mk1** bauen: oben Kupfer, Eisen, Kupfer, in der Mitte Kupfer, Redstone, Kupfer, unten 3 Bruchstein. Höchstens 16 Blöcke vom Kern entfernt aufstellen.
5. **Lavakelche** bauen: oben Eisen, leer, Eisen, in der Mitte Eisen, Kupfer, Eisen, unten 3 Bruchstein. Zwei Stück reichen am Anfang.
6. Einen Flux-Stecker oder ein Kabel an eine Turbine, einen Kelch oder den Kern setzen. Der Strom ist überall derselbe.

Nach etwa einer Minute bricht der Vulkan zum ersten Mal aus. Steht das Ventil auf Turbinen, dauert es länger.

## Das Prinzip: Jeder Ausbruch legt eine Schicht auf den Berg

Leg vor dem Ausbruch ein Material in den gelb umrandeten Schichtplatz. Daraus wird die nächste Schicht, und die wirkt für immer. Du siehst sie auch am Berg.

| Material | Hitze | Dampf | Wucht | Futter |
|---|---|---|---|---|
| nichts (Schlacke) | +4 % | | | |
| Basalt, Schwarzstein | +10 % | | | |
| Kupfer | +2 % | +10 % | | |
| Eisen | +2 % | | +10 % | |
| Redstone | | +20 % | | |
| Quarz, Amethyst | | | +20 % | |
| Gold | +8 % | | | -3 % |
| Obsidian | +18 % | | | |
| Diamant, Smaragd | +30 % | | | |
| Netherit, Netherstern, Allthemodium, Vibranium, Unobtainium | +30 % | +12 % | +12 % | |

**Hitze** bringt mehr Druck. **Dampf** macht Turbinen stärker, **Wucht** macht Ausbrüche stärker. Such dir eins davon aus und mische es mit Hitze. Ist der Berg ausgewachsen, ersetzt „Umschichten“ bei jedem Ausbruch die einfachste Schicht.

## Steuern

- **Regler „Turbinen“:** So viel Druck geht stetig in die Turbinen. Der Rest staut sich bis zum Ausbruch. Bei 100 % gibt es keine Ausbrüche und der Berg wächst nicht.
- **Ausbrüche** bringen ein Viertel mehr Strom als Dampf, wenn du alle Bomben fängst. Jeder Kelch fängt höchstens sechs pro Ausbruch.
- **Verirrte Bomben** verletzen Spieler und Monster. Blöcke, Tiere und Dorfbewohner bleiben immer heil.
- **Zünden** löst den Ausbruch ab 80 % Druck sofort aus.
- **Norden, Osten, Süden, Westen, Unten:** So wechselst du den Standort. Mit den Knöpfen daneben rückst du den Berg höher, tiefer, näher oder weiter weg. Unter einer Spiegelinsel rückt er von selbst tiefer.
- **Ohne Futter** ruht der Vulkan. Er schrumpft nie. Auch wenn du den Kern abbaust, behält er seinen Berg.
- Zeitbeschleuniger wirken auf den Kern nicht, sonst gäbe es beliebig viel Strom.

| Futter | So viel wert wie |
|---|---|
| Bruchstein, Stein, Erde, Sand, Kies, Netherrack | 1 Bruchstein |
| Basalt, Schwarzstein, Tiefenschiefer, Kohle | 4 |
| Magmablock, Obsidian, Kohleblock, Lohenstaub | 16 |
| Lohenrute | 64 |

## Ausbauen

- **Glutherzen 2 bis 5** lassen den Berg höher wachsen: 8, 13, 19 und 26 Schichten. Das nächste Glutherz braucht das alte.
- **Glutsplitter** stecken in jeder vierten gefangenen Bombe. **Vulkanglas** steckt selten darin, ab dem Schichtvulkan (Stufe 3).
- **Hitzekern** (bis 8): 25 % mehr Druck. **Blasebalg** (bis 8): Ausbrüche kommen 15 % schneller. **Sparrost** (bis 5): 12 % weniger Futter.
- **Selbstfütterung:** Ist das Futter leer, hält sich der Vulkan mit 5 % seines Stroms am Leben.
- **Kaldera** (bis 10 Mal, ab Glutherz 3): Der volle Berg stürzt mit einem riesigen Ausbruch ein. Die obere Hälfte ist weg, dafür bleibt er für immer 20 % heißer. Ab der vierten brauchst du Glutherz 4, ab der siebten Glutherz 5.

| Turbine | Höchstens |
|---|---|
| Mk1 | 400 FE/t |
| Mk2 | 10.000 FE/t |
| Mk3 | 300.000 FE/t |
| Mk4 | 10 Mio. FE/t |

Mehrere Turbinen zählen zusammen.

## Automatisieren

Rohre und Trichter füllen Futter und Schichtmaterial nach und holen Glutsplitter und Vulkanglas ab. Nebenbei entsteht Lava, die du mit Eimer oder Flüssigkeitsrohr abholst. Ein Komparator am Kern zeigt den Druck.

## Balance

| Ausbau, Regler auf Turbinen | Strom |
|---|---|
| Frisches Loch | 40 FE/t |
| Fumarole mit Basalt | 170 FE/t |
| Schlackenkegel mit Basalt und Redstone, 2 Hitzekerne | 1.400 FE/t |
| Schichtvulkan mit Obsidian und Redstone, 4 Hitzekerne | 15.000 FE/t |
| Riesenvulkan mit Diamant und Redstone, 6 Hitzekerne, 3 Kalderen | 375.000 FE/t |
| Weltenschmelze mit Diamant und Redstone, 8 Hitzekerne, 6 Kalderen | 7 Mio. FE/t |
| Weltenschmelze, alles voll | 20 Mio. FE/t |

Das sind Rechenwerte aus den Formeln in `logic/VolcanoMath.java`.

## Anpassen

- `config/vulkanzucht-server.toml`: Strom, Tempo, Futter, Nebenprodukte, Schaden durch Bomben.
- `config/vulkanzucht-client.toml`: Lautstärke, Kamerawackeln, Vulkan und Rauch ausschalten.
- Futter und Schichtmaterial liegen als Tags in `data/vulkanzucht/tags/item/futter/` und `schicht/`.
- Flux Networks begrenzt Stecker im Auslieferungszustand auf 800.000 FE/t. Im Modpack Himmelszucht ist das schon hochgesetzt, sonst `defaultLimit` in dessen Server-Einstellungen erhöhen.

## Entwickeln

```sh
./gradlew build               # Mod bauen, liegt danach in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
python3 tools/assets.py       # Texturen, Modelle, Rezepte, Tags und Texte neu erzeugen
```

Erzeugte Dateien nie von Hand ändern, sondern `tools/assets.py`.
