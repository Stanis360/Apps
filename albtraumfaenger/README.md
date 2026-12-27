# Albtraumfänger

Mod für Minecraft 1.21.1 mit NeoForge, gedacht für das eigene Modpack **Himmelszucht**. Du fängst im Schlaf Albträume, besiegst sie mit Geschick und bekommst dafür Fähigkeiten, die für immer bleiben. Oder du zähmst sie, dann arbeiten sie für dich.

## Installieren

1. In CurseForge das Profil des Modpacks öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen.
3. Spiel starten. Auf einem Server muss die Datei dort ebenfalls in `mods` liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Traumfänger** bauen: oben Stock, Faden, Stock, in der Mitte Faden, Wolle, Faden, unten 3 Holzbretter.
2. Höchstens 8 Blöcke neben ein Bett stellen. Vor dem Fänger etwas freien Boden lassen, denn dort wird gekämpft.
3. Eine **Angst** ins Netz legen, zum Beispiel eine Kohle, und schlafen. Das geht auch am Tag, dann vergeht keine Zeit.
4. Nach dem Aufwachen zappelt ein Albtraum im Netz. Anklicken weckt ihn.
5. **Schlag die Schatten zurück**, die er wirft. Jeder Treffer zählt gleich, auch mit leerer Hand.
6. Ist er erschöpft, hast du die Wahl: **Linksklick löst ihn auf** und gibt Traumsplitter, **Rechtsklick zähmt ihn**.

## Das Prinzip: Mut statt Leben

Im Kampf verlierst du nie Leben oder Sachen, nur Mut. Rüstung und Waffen helfen nicht. Ist der Mut weg, entwischt der Albtraum und du bekommst einen Splitter als Trost. Jeder **Teddybär** im Traumfänger gibt einen Mut mehr, bis zu 3.

| Angst | Weckt man mit | Angriff | Gabe für dich | Arbeit, wenn gezähmt |
|---|---|---|---|---|
| Dunkelheit | Kohle, Tinte, Obsidian | Schatten von allen Seiten | Du siehst im Dunkeln | Wächter: keine Monster in der Nähe |
| Tiefsee | Seetang, Fisch, Prismarin | Welle, drüberspringen | Atmen und schnell schwimmen unter Wasser | Strudel: sammelt Sachen in die Kiste |
| Feuer | Fackel, Magma, Lohenstaub | Glut, raus aus den Kreisen | Feuer und Lava tun nichts | Heizer: Öfen brennen ohne Brennstoff und schneller |
| Höhe | Feder, Leiter, Enderperle | Sturm, rein ins helle Licht | Kein Fallschaden, Rettung aus dem Nichts | Träger: bringt Sachen in eine andere Kiste |
| Stille | weiße Wolle, Schnee, Sculk | Er lauscht, nicht bewegen | Monster beachten dich erst, wenn du angreifst | Hirte: vermehrt Tiere |
| Hunger | verrottetes Fleisch, Knochen | Maul saugt dich an, weglaufen | Nie wieder hungrig | Erntehelfer: erntet und sät neu |

Eine **Gabe** bekommst du, wenn du die Angst ab Tiefe 10 besiegst. Sie bleibt auch nach dem Tod. Im Menü des Traumfängers kannst du jede Gabe an- und ausschalten.

## Tiefer träumen

Die Tiefe stellst du im Menü ein. Tiefer heißt: stärkerer Albtraum, mehr Beute, fleißigere Helfer.

| Netz | Tiefe bis | Ängste gleichzeitig |
|---|---|---|
| Einfaches Netz (am Anfang dabei) | 5 | 1 |
| Silbernes Netz (mit Eisen) | 12 | 1 |
| Goldenes Netz | 25 | 2 |
| Diamantnetz | 50 | 2 |
| Mondnetz (mit Netherit) | 100 | 3 |

- Ein Traum aus **mehreren Ängsten** mischt Aussehen und Angriffe und gibt mehr Beute. Gezähmt kann er alle Arbeiten zugleich.
- **Albtraumperlen** gibt es ab Tiefe 20. Du brauchst sie für die beiden besten Netze.
- Wer lange **wach bleibt**, träumt heftiger: 20 % mehr Splitter je Tag ohne Schlaf, höchstens doppelt so viele.

| Tiefe | Kosten je Angst | Treffer nötig | Splitter | Perlen |
|---|---|---|---|---|
| 5 | 1 | 4 | 5 | 0 |
| 12 | 2 | 6 | 9 | 0 |
| 25 | 4 | 8 | 17 | 1 |
| 50 | 7 | 12 | 32 | 2 |
| 100, drei Ängste | 13 | 20 | 124 | 7 |

## Automatisieren

- **Kuschelkissen** auf eine Kiste stellen und den gezähmten Albtraum darauf setzen. Er arbeitet sofort. Rechtsklick mit leerer Hand zeigt, was er tut oder was ihm fehlt. Geduckt nimmst du ihn wieder mit.
- **Traumfaden** für den Träger: erst die Zielkiste anklicken, dann das Kissen.
- **Nachtwache:** Leg einen gezähmten Albtraum in den Traumfänger. Alle zwei Minuten bringt er halb so viele Splitter, wie ein Kampf in seiner Tiefe gibt.
- Rohre und Trichter füllen Ängste nach und holen Splitter ab. Ein Komparator zeigt mit 15, dass ein Albtraum im Netz hängt.
- Mit Traumsplittern baust du außerdem Traumlichter in sechs Farben, Traumziegel, Traumglas und Wolkenblöcke, auf denen man weich landet.

Wird der Traumfänger abgebaut, fällt alles heraus, was darin liegt. Nur ein Albtraum, der noch im Netz hängt, ist dann weg.

## Anpassen

- `config/albtraumfaenger-server.toml`: Kämpfe ausschalten, Schlafen am Tag, Menge der Splitter, Tempo der Nachtwache, Obergrenze für Tiere, Rettung aus dem Nichts.
- `config/albtraumfaenger-client.toml`: Traumhimmel ausschalten.
- Womit man welche Angst weckt, steht als Tag in `data/albtraumfaenger/tags/item/angst/`.
- JEI zeigt alles über den Traumfänger unter „Ängste“.

## Entwickeln

```sh
./gradlew build               # Mod bauen, liegt danach in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
python3 tools/assets.py       # Texturen, Modelle, Rezepte, Tags und Texte neu erzeugen
```

Alle Zahlen stehen in `logic/DreamMath.java`. Erzeugte Dateien nie von Hand ändern, sondern `tools/assets.py`.
