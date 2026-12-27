# Schleichrohre

Kleine Rohre für alles: Gegenstände, Flüssigkeiten und Strom laufen durch dasselbe Rohr. Es liegt flach an der Wand oder verschwindet ganz in ihr. Im Rohr fliegt nie etwas herum, die Sachen gehen direkt von Gerät zu Gerät. Im englischen Spiel heißt die Mod „Sneaky Pipes“.

Mod für Minecraft 1.21.1 mit NeoForge ab 21.1. JEI wird unterstützt, ist aber nicht nötig.

## Installieren

`schleichrohre-neoforge-1.21.1-0.1.0.jar` in den Ordner `mods` legen. Auf einem Server braucht sie der Server und jeder Spieler.

## So geht's los

1. Bau **Schleichrohre**: Eisen, Kupfer, Eisen nebeneinander gibt 16 Stück. Dazu den **Rohrschlüssel**: zwei Eisen, ein Rohr, ein Kupfer.
2. Leg die Rohre mit Rechtsklick an Wand, Boden oder Decke, von der einen Kiste zur anderen. Um Ecken gehen sie von selbst.
3. Wo ein Rohr ein Gerät berührt, entsteht ein Ende. Jedes neue Ende **legt hinein** (orange).
4. Klick mit dem Rohrschlüssel auf das Ende an der Quelle und stell **Herausholen** ein (blau). Schon läuft es.

## Verstecken

- Schleichen und Rechtsklick auf einen Block legt das Rohr **in den Block**. Er sieht aus wie vorher. Das geht mit einfachen, vollen Blöcken wie Stein, Holz oder Ziegeln.
- Solange du den Rohrschlüssel hältst, leuchten versteckte Rohre durch die Wand. Rechtsklick öffnet auch dort das Menü.
- Schleichen und Rechtsklick mit dem Rohrschlüssel nimmt ein Rohr ab, die Wand bleibt stehen.

## Fünf Farben

Rechtsklick in die Luft wechselt die Farbe. Nur gleiche Farben verbinden sich, und alle fünf passen nebeneinander in einen Block. So laufen mehrere Leitungen dicht an dicht, ohne sich zu vermischen.

## Das Menü

| Knopf | Was er macht |
|---|---|
| Herausholen, Hineinlegen, Aus | was dieses Ende tut |
| Items, Flüssig, Strom | was hindurch darf. **Strom ist anfangs aus**, schalte ihn an beiden Enden ein. |
| Filter | neun Felder, auch aus JEI hineinziehen. Ein voller Eimer steht für seine Flüssigkeit. Leer heißt: alles. |
| Gleiches Item, Haargenau, Gleiche Art, Gleiche Mod | wie genau der Filter hinsieht. „Gleiche Art“ heißt: Ein Barren steht für alle Barren. |
| Nur diese, Alles außer | ob der Filter erlaubt oder verbietet |
| Vorrat halten | füllt nur bis zu dieser Menge auf, zum Beispiel immer 64 Kohle im Ofen |
| Liegen lassen | so viel bleibt an der Quelle zurück |
| Reihum, Nächstes zuerst, Zufällig | wer etwas bekommt |
| Vorrang | Ziele mit höherer Zahl werden zuerst gefüllt |
| Merken, Einsetzen | Einstellungen auf andere Enden übertragen |

Rechts stehen alle Geräte an der Leitung, mit Tempo oder „Voll“. Ein Klick darauf springt zu diesem Ende, ohne dass du hinlaufen musst.

## Schneller mit Pumpen

Die Pumpe kommt ins Feld „Tempo“ am Ende, das herausholt.

| Pumpe | Gegenstände pro Sekunde | Flüssigkeit pro Tick | Strom pro Tick |
|---|---|---|---|
| keine | 16 | 200 mB | 1.000 FE |
| Gold | 128 | 1.000 mB | 16.000 FE |
| Diamant | 640 | 5.000 mB | 256.000 FE |
| Netherit | 5.120 | 50.000 mB | 4.000.000 FE |

## Saugtrichter und Funkstück

- Der **Saugtrichter** sammelt ein, was im Umkreis von vier Blöcken herumliegt. Ein Rohr daran holt es von selbst ab. Mit Redstone-Signal macht er Pause.
- Zwei **Funkstücke** ersetzen ein beliebig langes Rohr, auch in eine andere Dimension. Klick mit dem Rohrschlüssel nacheinander auf beide. Alle fünf Farben gehen hindurch. Beide Seiten müssen geladen sein.

## Anpassen

`config/schleichrohre-server.toml`: Tempo der vier Stufen und Reichweite des Saugtrichters.

## Entwickeln

```sh
python3 tools/assets.py       # Texturen, Modelle, Rezepte und Texte erzeugen
./gradlew build               # Mod bauen und Verteilung testen, Ergebnis in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
```

Leitungen werden zur Laufzeit berechnet (`line/Lines`) und nicht gespeichert. Enden ohne Arbeit prüfen immer seltener nach, höchstens alle 30 Ticks.
