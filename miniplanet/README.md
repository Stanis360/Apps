# Mini-Planet

Mod für Minecraft 1.21.1 mit NeoForge, gedacht für **All the Mods 10: To the Sky**. Statt zu sieben züchtest du einen Planeten aus echten Blöcken, der über deiner Insel schwebt.

## Installieren

1. In CurseForge das Profil von ATM10 Sky öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen.
3. Spiel starten. Auf einem Server muss die Datei dort ebenfalls in `mods` liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Planeten-Anker** bauen: 4 Bruchstein in die Ecken, 3 Stämme oben, links und rechts, 1 Erde unten, 1 Kohle oder Holzkohle in die Mitte.
2. Anker hinstellen. Der Planet wächst **13 Blöcke darüber**, dort muss frei sein (am Anfang 7 Blöcke breit, später 15).
3. Bruchstein, Erde oder Kies in die drei Futterplätze links legen. Der Planet beginnt zu wachsen.
4. Hochbauen und mit der Spitzhacke abbauen. Er wächst nach, solange Futter da ist.
5. Mit **Hitze** und **Druck** bestimmst du, welche Erze wachsen. Die Vorschau im Menü zeigt die Chancen. Der Knopf **Karte** zeigt alle Erze auf einmal, ein Klick auf ein Erz stellt beide Regler passend ein. Bis 10 ist beides kostenlos, darüber braucht der Anker Kohle, Lava oder Strom.

| Hitze / Druck | Gut für |
|---|---|
| 10 / 10 | Kohle, Ton, Moos |
| 50 / 4 | Sand |
| 4 / 40 | Kies |
| 25 / 14 | Kupfer |
| 35 / 26 | Eisen, Zinn |
| 60 / 40 | Gold, Redstone |
| 84 / 20 | Quarz, Glowstone |
| 8 / 58 | Lapis |
| 52 / 92 | Diamant (ab Kernstufe 2) |

## Ausbauen

- **Kernstufen 2 bis 5:** größerer Planet, schnelleres Wachstum, neue Erze. Allthemodium gibt es ab Stufe 5 bei 100 / 100, aber selten.
- **Wachstum** (bis 8), **Erzader** (bis 8) und **Verdichtung** (bis 5) kommen in die rechten Plätze im Anker.
- **Bohrlaser Mk1 bis Mk4** im Umkreis von 16 Blöcken um den Anker aufstellen, Kiste direkt daneben. Strom holen sie sich vom Anker.
- **Glückslinse** (bis 3 pro Laser) und **Schmelzlinse** per Rechtsklick in den Laser setzen. Mit der Schmelzlinse wird taubes Gestein wieder zu Futter. Schleichen und Rechtsklick mit leerer Hand holt die Linsen heraus.
- Wer den Anker abbaut, lässt auch den Planeten verschwinden. Selbst gebaute Blöcke bleiben stehen.
- Trichter und Rohre können Futter und Brennstoff in den Anker legen. Komprimierte Blöcke zählen 9-, 81- und 729-fach.

## Monde und Ring (ab Kernstufe 3)

**Orbitstation** im Umkreis von 16 Blöcken um den Anker aufstellen, Kiste daneben. Hinein passen vier Monde, jede Sorte einmal:

| Mond | Bringt | Hilft dem Planeten |
|---|---|---|
| Eismond | Eis, Lapis, Diamanten, Meeresschätze | Laser 10 % schneller pro Stufe |
| Glutmond | Lohenstaub, Glowstone, Quarz, Netherwarzen | 12 % weniger Energie pro Stufe |
| Moosmond | Samen, Setzlinge, Ton, Schleim, Pflanzen | 5 Masse pro Sekunde und Stufe |
| Kristallmond | Amethyst, Enderperlen, Smaragde | ein Erzader-Upgrade pro Stufe |

Monde fressen überschüssige Masse vom Planeten und wachsen bis Stufe 5. Jede Stufe verdoppelt die Ausbeute. Ab Kernstufe 4 passen dazu bis zu 16 **Ringsegmente**, die zufällige Erze liefern. Pro Planet arbeitet eine Station.

## Supernova (Kernstufe 5)

1. Planet auswachsen lassen, Hitze und Druck beide auf mindestens 95 stellen.
2. 1,5 Mio. FE im Anker sammeln (Kohle und Lava reichen, solange der Zünder drin liegt) und einen **Supernova-Zünder** in den mittleren Einzelplatz legen. Er zündet von selbst.
3. Der Planet fällt zusammen und explodiert. Deine Insel und selbst gebaute Blöcke bleiben heil.

Danach liegt im Anker Beute aus 20.000 Erzblöcken (jede weitere Supernova 10.000 mehr) und mindestens 4 **Sternenreste**. Kiste oder Rohr an den Anker stellen, um alles abzuholen. Der Kern wird dauerhaft 25 % schneller, bis zu achtmal. Das bleibt auch beim Abbauen des Ankers erhalten. Die Monde bringen ab jetzt bessere Beute.

Nach jeder Supernova kühlt der Kern 20 Minuten ab, erst dann zündet die nächste. Der Planet wächst in der Zeit weiter, Laser und Kapsel gehen auch. Ein eingelegter Zünder wartet, das Menü zeigt die Restzeit. Einstellbar mit `nova_rest_minutes`, 0 schaltet die Pause ab.

## Planetenschale: Strom aus dem Planeten

**Schalensteuerung** neben den Anker stellen und bis zu 96 Platten einlegen. Gold ist 5-mal, Diamant 25-mal und Stern 500-mal so stark wie Kupfer. Heiße Planeten liefern bis zu 20-mal so viel wie kalte. Es zählt die Hitze, mit der die Blöcke gewachsen sind, nicht die aktuelle Reglerstellung.

- **Geschlossen** gibt mehr Strom, versperrt aber den Bohrlasern den Weg. **Offen** ist es umgekehrt.
- Ab 75 Grad überhitzt die Schale und liefert nur noch die Hälfte. Bis zu 4 **Schalenkühler** helfen.
- Der Anker wird automatisch versorgt, der Rest geht über Kabel oder Flux Networks weiter.
- Zeitbeschleuniger aus anderen Mods wirken auf Schale, Orbitstation und Sonnenwiege nicht.
- Voll mit Sternenplatten: 2 Mio. FE/t, nach acht Supernovas 10 Mio. FE/t.

## Dein eigenes Sonnensystem

1. Leere **Planetenkapsel** in den mittleren Einzelplatz eines Ankers legen. Sie fängt den ausgewachsenen Planeten samt Hitze, Druck, Erzader-Upgrades und Supernova-Stufe ein. Das geht erst nach der ersten Supernova (für Modpacks abschaltbar mit `capsule_needs_nova = false`, dann passt jeder ausgewachsene Planet hinein und liefert je nach Kernstufe weniger). Der Kern bleibt im Anker, der nächste Planet wächst sofort nach.
2. **Sonnenwiege** bauen, 26 Blöcke darüber und ringsum viel Platz lassen. Mit 100.000 Masse füttern, dann zündet die Sonne.
3. Bis zu 6 volle Kapseln einlegen. Die Planeten kreisen sichtbar um die Sonne und liefern Erz, ohne dass ein Block abgebaut werden muss. Jeder braucht dafür 50 Masse pro Sekunde.

Nur hier wachsen Erze von Vibranium (Hitze 100, Druck 88) und Unobtainium (88 / 100). Winzige Mengen davon bringt sonst nur der Kristallmond nach einer Supernova.

Die Kapsel merkt sich die Hitze und den Druck, mit denen der Planet **gewachsen** ist. Stell beide Regler also ein, bevor er wächst. Den Wert siehst du, wenn du im Anker-Menü auf den Planeten zeigst.

## Mischplanet: von jedem Erz etwas (nach der ersten Supernova)

1. **Mischkristall** bauen: Sternenrest in die Mitte, ringsum je ein Block Eisen, Gold, Diamant, Smaragd, Redstone, Kupfer und Lapis, dazu ein Amethystblock.
2. Mit dem Kristall in der Hand den Anker **rechtsklicken**. Er wird verbraucht, der Anker kann ab jetzt für immer mischen, auch nach dem Abbauen.
3. Im Anker-Menü schaltet der Knopf neben den Reglern zwischen **Gezielt** und **Gemischt** um. Die Vorschau blättert dann durch alle Erze. Ein Klick auf ein Erz in der Karte stellt wieder gezielt ein.

- Gemischt wächst jedes Erz, das die Kernstufe hergibt, egal wie Hitze und Druck stehen. Seltene Erze sind dabei etwas häufiger, als es ihr Gewicht vorgibt.
- Dafür trägt der Planet nur 80 % so viel Erz, und von jedem einzelnen kommt viel weniger als auf einem gezielt eingestellten: bei Eisen etwa ein Zehntel.
- Jeder Block kostet mindestens so viel Energie wie bei Hitze 60 und Druck 60.
- Umschalten verändert nur neue Blöcke. Ein fertiger Planet wird erst bunt, wenn die Laser die alten Blöcke abgebaut haben.
- In der Planetenkapsel bleibt ein Mischplanet gemischt und liefert im Sonnensystem jedes Erz, auch ein wenig Vibranium und Unobtainium.

## Balance

| Ausbau | Neue Blöcke pro Stunde | davon Erz |
|---|---|---|
| Kernstufe 1, ohne Upgrades | 2.400 | 530 |
| Kernstufe 3, je 4 Upgrades | 36.000 | 18.000 |
| Kernstufe 5, alles voll | 130.000 | 101.000 |
| dasselbe nach 8 Supernovas | 389.000 | 303.000 |
| dasselbe als Mischplanet, nach 8 Supernovas | 389.000 | 243.000, verteilt auf alle Erze |
| Sonnensystem, 6 Planeten ohne Upgrades (Nova 1) | 1.080.000 | alles Erz |
| Sonnensystem, alles voll | 13.997.000 | alles Erz |

Das sind Rechenwerte bei gut passender Hitze und passendem Druck, ohne Glück. Zum Vergleich: Ein Sieb von Hand kommt mit Fadennetz und durchgehend Kies auf rund 540 Erze pro Stunde.

Tempo, Erzanteil, Kosten, Strom und Ausbeute der Monde stehen in `config/miniplanet-server.toml`. Die Erze liegen als Datenpaket in `data/miniplanet/planet_ores/default.json`.

## Für Modpacks

- `miniplanet:planet_fruit` (Gegenstands-Tag, von Haus aus leer): Rechtsklick damit auf den Anker erhöht den Erzanteil dauerhaft um 3 %, höchstens zehnmal.
- `miniplanet:blend_crystal` schaltet den Mischplaneten frei. Das Rezept braucht einen Sternenrest, kommt also von selbst erst im Endspiel.
- `miniplanet:star_remnant` gibt es nur aus Supernovas und eignet sich als Zutat für das Endspiel.
- Mondbeute: `data/miniplanet/loot_table/moon/`, mit dem Zusatz `_nova` erst nach einer Supernova.

## Entwickeln

```sh
./gradlew build               # Mod bauen, liegt danach in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
```
