# Wetterwerkstatt

Mod für Minecraft 1.21.1 mit NeoForge. Du fängst Wetter in Flaschen, rührst daraus neue Sorten an und lässt sie über deiner Insel frei. Solange ein Wetter anhält, hilft es dir: Felder wachsen schneller, Maschinen laufen kühler, Sternschnuppen bringen Erz. Später schießt eine Kanone die Flaschen von selbst in den Himmel.

Die Mod braucht keine andere Mod und keinen Strom.

## Installieren

1. In CurseForge das Profil öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen und das Spiel starten. Auf einem Server muss die Datei dort ebenfalls liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Wetterfänger** bauen: oben Kupferbarren, leer, Kupferbarren, in der Mitte ein Stock, unten Kupferbarren, Glasflasche, Kupferbarren.
2. Den Fänger unter freien Himmel stellen und mit leeren **Glasflaschen** anklicken. Alle 90 Sekunden ist eine voll. Mit leerer Hand holst du sie heraus.
3. Welches Wetter er fängt, bestimmt der **Block unter dem Fänger** (Tabelle unten).
4. Eine volle Flasche mit Rechtsklick **auf den Boden werfen**. Das Wetter hält 3 Minuten und reicht 16 Blöcke weit.

Der **Wetteralmanach** (Buch und Glasflasche) zeigt im Spiel alle Sorten, wie man sie bekommt und was sie bewirken. JEI zeigt alles ebenfalls.

## Die sechs Grundsorten

| Wetter | Block unter dem Fänger | Ohne besonderen Block | Was es bewirkt |
|---|---|---|---|
| Sonnenschein | Glowstone, Froschlicht, Goldblock | am Tag | Öfen arbeiten schneller, Tiere wachsen schneller |
| Regen | Wasser, Wasserkessel | wenn es regnet | Pflanzen und Setzlinge wachsen schneller, auch unter einem Dach |
| Rückenwind | Wolle | in der Nacht | schneller laufen, höher springen, weich fallen |
| Schneefall | Eis, Schneeblock | wenn es schneit | Maschinen, Planet und Laser laufen schneller, Feuer tut dir nichts |
| Nebel | Lagerfeuer, Moosblock | | es entstehen keine Monster, vorhandene sehen dich nicht |
| Gewitter | Blitzableiter, Redstoneblock | bei Gewitter | lädt Akkus im Inventar, Blitze treffen nur Monster |

Liegt das Wetter wirklich gerade über dem Fänger, auch ein selbst freigelassenes, fängt er **viermal so schnell**. Goldene, diamantene und Sternenfahne verdoppeln das Tempo jeweils noch einmal. Fahnen werden einfach auf den Fänger geklickt.

## Mischen im Mischkessel

Zwei Flaschen und eine Zutat hineinlegen, fertig. Eine Mischung kann alles, was ihre beiden Teile können, und dazu etwas Eigenes.

| Mischung | Aus | Zutat | Das Eigene daran |
|---|---|---|---|
| Regenbogen | Sonnenschein + Regen | Amethystscherbe | Erze und reife Felder geben oft doppelt (25 / 50 / 100 %) |
| Monsun | Regen + Rückenwind | Amethystscherbe | erntet reife Felder und sät neu |
| Schneesturm | Rückenwind + Schneefall | Amethystscherbe | Monster frieren und verlieren Leben |
| Polarlicht | Schneefall + Nebel | Amethystscherbe | laufend Erfahrung, Nachtsicht |
| Geistersturm | Nebel + Gewitter | Amethystscherbe | mehr Monsterbeute (50 / 75 / 100 %), doppelte Erfahrung, Monster entstehen wieder |
| Gluthitze | Gewitter + Sonnenschein | Amethystscherbe | was du abbaust, ist schon geschmolzen |
| **Goldregen** | Regenbogen + Monsun | Diamant | repariert deine Ausrüstung und hält dich satt |
| **Sternschnuppennacht** | Schneesturm + Polarlicht | Diamant | Sternschnuppen bringen Erz |
| **Sonnensturm** | Geistersturm + Gluthitze | Diamant | lädt Akkus zehnmal so schnell |

**Verstärken:** Zwei gleiche Flaschen und Glowstonestaub ergeben Stärke II, zwei davon und ein Glowstoneblock Stärke III.

## Wetterschale

In die offene Schale legst du Dinge, die sich im passenden Wetter verwandeln. Echtes Wetter zählt auch, am Tag also die Sonne. Beispiele: Betonpulver wird im Regen zu Beton, Kupfer setzt Patina an, Sand wird im Gewitter zu Glas, Redstone zu Glowstonestaub, ein nasser Schwamm trocknet in der Sonne, Eis wird im Schnee zu Packeis und blauem Eis, ein Apfel im Goldregen zum goldenen Apfel. Mit AE2 lädt ein Gewitter Certusquarz auf. Alle 56 Verwandlungen stehen in JEI.

Gewitter laden auch Akkus in der Schale. In einer Sternschnuppennacht landen die Sternschnuppen genau dort, mit einem Rohr darunter geht das Erz von selbst ins Lager.

## Wetterkanone

Neun Plätze für ein Programm. Mit **Dauer: an** schießt sie die Flaschen der Reihe nach, immer wenn ein Wetter endet. Ein Platz merkt sich seine Sorte, damit Rohre richtig nachfüllen. Ein Redstonesignal hält sie an, ein Komparator zeigt, wie lange das Wetter noch hält.

| | Aus der Hand | Kanone | Kanone voll ausgebaut |
|---|---|---|---|
| Umkreis | 16 Blöcke | 24 | 72 |
| Dauer | 3 Minuten | 6 | 18 |
| Flasche gespart | nie | nie | 60 % |

Je 4 Upgrades für Reichweite, Dauer und Sparen passen hinein. Mit den Pfeilen im Menü lässt sich der Umkreis kleiner stellen, damit mehrere Kanonen nebeneinander verschiedenes Wetter machen.

Über jeder Stelle hängt immer nur ein Wetter. Ein anderes löst das alte ab, dasselbe noch einmal verlängert es, höchstens auf das Dreifache.

## Wie stark ist das?

| | Stärke I | II | III |
|---|---|---|---|
| Anlagen schneller, Grundsorte | +25 % | +50 % | +75 % |
| Anlagen schneller, Mischung | +37 % | +75 % | +112 % |
| Anlagen schneller, Meisterwetter | +50 % | +100 % | +150 % |
| Zusätzlicher Wuchs, Grundsorte / Mischung / Meister | 1x / 2x / 3x | 2x / 4x / 6x | 3x / 6x / 9x |
| Strom für Akkus, Gewitter | 20 FE/t | 200 | 2.000 |
| Eine Sternschnuppe im Schnitt alle | 9 s | 6 s | 3 s |

Kraftwerke (Sturmkessel, Klangherz, Vulkankern) bekommen nur die Hälfte des Schubs. Im besten Fall bringen Sternschnuppen rund 3.600 Erze pro Stunde.

### Welche Anlagen mögen welches Wetter?

- **Sonnenschein:** alle Öfen, auch Iron Furnaces, Energieschmelzer von Mekanism, Stadt im Glas, Vulkanzucht
- **Regen:** Weltenbaum, Leviathan
- **Rückenwind:** Klangkraftwerk, Inselfang
- **Schneefall:** Mini-Planet und Laser, Maschinen und Fabriken von Mekanism, einige von Industrial Foregoing
- **Nebel:** Zeitriss, Albtraumfänger, Spiegelinsel
- **Gewitter:** Sturmzucht
- **Regenbogen:** Beutegolem
- **Polarlicht:** Sternweber
- **Geistersturm:** Schwarzes Loch, Monster-Spawner

Der Almanach zeigt nur, was wirklich installiert ist. Das Himmelsherz lässt sich absichtlich nicht beschleunigen, Maschinen von AE2 gehen technisch nicht.

## Einstellungen

- `config/wetterwerkstatt-client.toml`: Anzeige oben links, farbige Luft, Höhe der Wolken, Dichte von Regen und Schnee.
- `serverconfig/wetterwerkstatt-server.toml` in der Welt: Dauer, Tempo der Fänger, Schub für Anlagen und Kraftwerke, Wuchs, Sternschnuppen, Strom, Erfahrung, sichtbare Blitze.

Welche Anlagen ein Wetter antreibt, steht in den Block-Tags `wetterwerkstatt:likes/<wetter>`, die Fangblöcke in `wetterwerkstatt:floor/<wetter>`, Pflanzen in `wetterwerkstatt:grows`. Verwandlungen sind Rezepte vom Typ `wetterwerkstatt:weathering`, das Erz der Sternschnuppen steht in der Beutetabelle `wetterwerkstatt:gameplay/meteor`.

## Für die Entwicklung

- `./gradlew build` baut die Mod nach `build/libs/`, `./gradlew runGameTestServer` prüft sie im echten Spiel.
- `python3 tools/assets.py` erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte (braucht `numpy` und `Pillow`). Texte stehen in `tools/lang.py`, Symbole in `tools/bilder.py`. Erzeugte Dateien nicht von Hand ändern.
- Die Rechenregeln stehen in `logic/WeatherMath.java`, die Wirkungen in `world/CellEngine.java`, der Himmel in `client/SkyView.java`.
- Eigene Mods lehnen Zeitbeschleuniger über ein Feld `lastTick` ab. `world/Machines.java` umgeht das gezielt, damit das Wetter wirkt.
