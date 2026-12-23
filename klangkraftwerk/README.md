# Klangkraftwerk

Strom-Mod für Minecraft 1.21.1 mit NeoForge, gedacht für unser Skyblock-Modpack Himmelszucht. Klingende Kristalle spielen dein Lied, und je besser es klingt, desto mehr Strom kommt heraus. Es gibt keinen Brennstoff und keinen Verbrauch.

## Installieren

1. In CurseForge das Profil öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen.
3. Spiel starten. Auf einem Server muss die Datei dort ebenfalls in `mods` liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Klangherz** bauen: oben Glas, Kupferbarren, Glas, in der Mitte Kupferbarren, Eisenbarren, Kupferbarren, unten 3 Bruchstein.
2. **Glaskristalle** bauen (ergibt 2): oben in der Mitte Glas, darunter Glas, Kupferbarren, Glas, unten Bruchstein, Kupferbarren, Bruchstein. Drei davon im Umkreis von 8 Blöcken aufstellen, am Boden, an der Wand oder an der Decke.
3. Das Herz spielt sofort los. Ein Kabel oder ein Flux-Stecker darf ans Herz oder an jeden Kristall, der Strom ist überall derselbe.
4. Rechtsklick aufs Herz und auf dem Rad Töne anklicken. Ergibt sich ein Klang, landet er im Klangbuch.

Das Ganze steht dir nicht im Weg: Ohne einen weiteren Handgriff läuft es für immer weiter.

## Klänge und Lied

- **24 Klänge** lassen sich entdecken, von der Quinte bis zur Tonleiter. Jeder neue bringt dauerhaft 4 % mehr Strom, auch wenn du ihn nicht spielst. Das Klangbuch gibt zu jedem einen Tipp, und das Rad sagt, wenn nur ein Ton danebenliegt.
- Jeder Klang ist eine Figur auf dem Rad. Du kannst sie drehen, sie bleibt derselbe Klang.
- **Das Lied** besteht aus bis zu 8 Takten mit je einem Klang. Verschiedene Klänge bringen je 20 % Bonus. Haben zwei Takte hintereinander einen Ton gemeinsam, gibt es bis zu 50 % dazu.
- Baust du das Klangherz ab, merkt es sich dein Lied. Upgrades und Splitter fallen daneben heraus, gespeicherter Strom und Resonanz sind weg.
- Ein Klang mit fünf Tönen braucht fünf Kristalle.
- **Resonanz:** Je länger das Lied läuft, desto mehr Strom, bis zum Doppelten. Eine Änderung kostet 3 %, ein neuer Klang bringt 25 %. Schläge mit dem **Klangklöppel** bringen je 5 %.
- Der **Dirigent** schreibt auf Knopfdruck das beste Lied aus allem, was du kennst.

## Ausbauen

| Resonanzkern | Kristalle | Töne je Takt | Takte |
|---|---|---|---|
| ohne | 3 | 3 | 2 |
| 2: Klingen | 6 | 4 | 3 |
| 3: Chor | 9 | 5 | 4 |
| 4: Sinfonie | 12 | 6 | 6 |
| 5: Sphärenklang | 16 | 7 | 8 |

- **Kristalle** gibt es aus Glas, Quarz, Lapis, Diamant und als Sternkristall. Sie wachsen beim Spielen und verdoppeln dabei ihren Strom. Ein Glaskristall braucht 3 Minuten, ein Sternkristall 15.
- **Klangsplitter** werfen reife Kristalle ab. Sie sammeln sich im Klangherz, Rohre und Trichter holen sie ab. Du brauchst sie für fast alles ab Stufe 2.
- **Verstärker** (bis 8): je 25 % mehr Strom. **Echo** (bis 8): je 15 % mehr, wird damit malgenommen. **Wachstum** (bis 5): 30 % schnelleres Wachstum und mehr Splitter.
- Ein besserer Kristall lässt sich mit Rechtsklick direkt gegen einen alten tauschen.
- Mit jeder Stufe wird es schöner: Lichtbalken ab Stufe 3, Himmelsleuchten ab Stufe 4, zwölf Klangsphären auf Stufe 5.

## Musik leiser machen

Unten rechts im Menü des Klangherzens ist ein Regler, ganz links ist die Musik aus. Sie startet mit 30 % und ist nur in der Nähe zu hören. Bei mehreren Herzen spielt nur das nächste.

## Balance

| Ausbau | Strom |
|---|---|
| 3 Glaskristalle, nur die Quinte | 60 FE/t |
| Resonanzkern 2 mit Quarz | 1.500 FE/t |
| Resonanzkern 3 mit Lapis | 25.000 FE/t |
| Resonanzkern 4 mit Diamant | 290.000 FE/t |
| Resonanzkern 5, alles voll | 20 Mio. FE/t |

Das sind gerundete Rechenwerte für reife Kristalle, volle Resonanz und ein passendes Lied, dieselben Stufen wie bei der Sturmzucht. Direkt nach dem Aufstellen ist es rund ein Viertel. Zeitbeschleuniger wirken auf das Klangherz nicht.

Strom, Wachstum und Resonanz stehen in `config/klangkraftwerk-server.toml`. Lautstärke, Saiten und Himmelslichter stehen in `config/klangkraftwerk-client.toml`.

## Entwickeln

```sh
./gradlew build               # Mod bauen, liegt danach in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
python3 werkzeuge/assets.py src/main/resources                                 # Texturen, Modelle, Rezepte, Texte
python3 werkzeuge/toene.py src/main/resources/assets/klangkraftwerk/sounds     # Töne
```
