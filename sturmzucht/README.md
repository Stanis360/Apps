# Sturmzucht

Strom-Mod für Minecraft 1.21.1 mit NeoForge, gedacht für **All the Mods 10: To the Sky**. Du züchtest einen Sturm über deiner Insel und fängst seine Blitze als Strom ein.

## Installieren

1. In CurseForge das Profil von ATM10 Sky öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen.
3. Spiel starten. Auf einem Server muss die Datei dort ebenfalls in `mods` liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Sturmkessel** bauen: oben Kupferbarren, Eimer, Kupferbarren, in der Mitte Kupferbarren, Ofen, Kupferbarren, unten 3 Bruchstein.
2. Den Kessel auf einen Magmablock, ein Lagerfeuer oder Lava stellen. Das heizt kostenlos. Kohle und andere Brennstoffe gehen auch.
3. Einen Wassereimer hineinlegen oder mit ihm auf den Kessel klicken. Über dem Kessel wächst ein Wölkchen.
4. **Blitzmasten Mk1** bauen (ergibt 2): oben ein Blitzableiter, darunter Kupfer, Eisen, Kupfer, unten 3 Bruchstein. Zwei davon im Umkreis von 16 Blöcken aufstellen.
5. Ein Kabel an einen Mast oder an den Kessel anschließen. Der Strom ist überall derselbe.

Das Wölkchen ist nach gut 3 Minuten ausgewachsen.

## Den Sturm steuern

- **Wasser und Wärme** bestimmen zusammen die Größe. Mehr Wärme gibt viele schwache Blitze, mehr Wasser wenige starke. Der Strom bleibt gleich, du passt ihn damit an deine Masten an.
- **Staub** macht jeden Blitz stärker. Ohne Staub gibt es nur die Hälfte.
- **Zu wenig Masten:** Blitze gehen daneben. Der Strom ist verloren, und die Einschläge verletzen Spieler und Monster. Blöcke, Tiere und Dorfbewohner bleiben heil.
- **Zu schwache Masten:** Sie fangen den Blitz, aber der Rest verpufft.
- Fehlt Wasser oder Wärme, schrumpft der Sturm langsam. Baust du den Kessel ab, fängst du wieder bei null an.
- **Zwei Kessel:** Jeder Mast gehört zum nächsten Kessel im Umkreis.
- Zeitbeschleuniger wirken auf den Kessel nicht, sonst gäbe es beliebig viel Strom.

| Staub | Faktor |
|---|---|
| Sand, Kies, Ex-Deorum-Staub | 1 |
| Redstone, Glowstone | 3 |
| Quarz, Amethyst | 8 |
| Diamant, Smaragd | 15 |
| Netherstern, Staub aus Allthemodium, Vibranium oder Unobtainium | 25 |

| Mast | Höchstens pro Blitz | Blitze pro Sekunde |
|---|---|---|
| Mk1 | 20.000 FE | 0,5 |
| Mk2 | 500.000 FE | 0,7 |
| Mk3 | 20 Mio. FE | 1 |
| Mk4 | 200 Mio. FE | 2 |

## Ausbauen

- **Sturmherzen 2 bis 5** lassen den Sturm wachsen: Gewitter, Superzelle, Hurrikan, Ewiger Sturm.
- **Spannung** (bis 8): 25 % mehr Strom pro Blitz. **Blitze** (bis 8): 15 % mehr Blitze. **Sparen** (bis 5): 12 % weniger Verbrauch.
- **Heizspule:** Der Kessel heizt mit seinem eigenen Strom, wenn der Brennstoff leer ist. Dafür behält er eine kleine Reserve zurück, auch wenn deine Leitungen alles abziehen.
- **Herz aufrüsten:** Das nächste Sturmherz braucht das alte. Du kannst es herausnehmen, der Sturm wartet eine Minute, bevor er schrumpft, und der Strom bleibt erhalten.
- Rohre und Trichter können Wasser, Brennstoff und Staub nachfüllen. Regen füllt den Tank ebenfalls. Leere Eimer bleiben im Platz liegen, bis ein Rohr oder ein Trichter darunter sie abzieht. Einfacher ist ein Flüssigkeitsrohr.

## Balance

| Ausbau | Strom |
|---|---|
| Wölkchen ohne Staub | 40 FE/t |
| Wölkchen mit Sand | 80 FE/t |
| Gewitter mit Redstone | 1.500 FE/t |
| Superzelle mit Quarz | 25.000 FE/t |
| Hurrikan mit Diamant | 290.000 FE/t |
| Ewiger Sturm, alles voll | 20 Mio. FE/t |

Das sind Rechenwerte für ausgewachsene Stürme mit genug passenden Masten. Strom, Wachstum, Verbrauch und die Höhe der Wolke stehen in `config/sturmzucht-server.toml`, Donner und Wolkenbild in `config/sturmzucht-client.toml`. Der Staub liegt als Tag in `data/sturmzucht/tags/item/dust/`.

## Entwickeln

```sh
./gradlew build               # Mod bauen, liegt danach in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
```
