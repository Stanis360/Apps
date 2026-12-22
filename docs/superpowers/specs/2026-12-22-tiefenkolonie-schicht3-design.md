# Tiefenkolonie – Schicht 3: Die Glutkammern

**Status:** Entwurf am 2026-12-22 gezeigt, Stanis: „kannst einbauen“. Übernahme erst nach seinem Test. Entwurf mit Szene: https://claude.ai/artifact/RVqEx3rkFKGmdkqaumA8xS

Der Bohrer für alte Höhlen aus dem Entwurf gehört nicht dazu, er wird getrennt gebaut.

## Idee

Schicht 2 machte die Gegner gefährlicher, Schicht 3 macht den Boden gefährlich. Fast jede Gefahr trifft auch die Gegner, wer das nutzt, hat es leichter.

## Höhle

- Frei nach dem ersten Sieg über die Kristallkönigin. Größe 96 × 64, mehr als doppelt so viel Fläche wie Schicht 1 (Wunsch von Stanis).
- **Lava** ist eine eigene Feldart: kein Boden für Wegsuche, Adern, Geschütze und Gegner, aber offen für Schüsse. Jeder See hat rundum zwei Felder Ufer. Schaden 15 pro Sekunde.
- **18 Geysire**, Ausbruch alle 7 s, 1 s Warnung, Radius 80, 25 Schaden am Spieler, 120 am Gegner. Der Gegnerschaden wächst mit Gefahrenstufe und Tiefe.
- `checkCave` prüft zusätzlich: genug Lava, Lava weit genug von Start, Aufzug und Adern, Geysire erreichbar.

## Gegner

Leben × 2, Schaden × 2,2, Erfahrung × 1,6, sonst wie Schwärmer und Spucker, dazu:

- **Glutkäfer** (12 %): 60 Grundleben, Pfütze beim Tod (4 s, Radius 46).
- **Magmaspringer** (10 %): springt aus bis zu 270 Abstand, 0,8 s vom Ducken bis zur Landung, Radius 45, 14 Grundschaden.
- **Glutwurm:** 8750 Grundleben (17.500 in Schicht 3), gräbt 2,4 bis 6 s, warnt 1 s, bleibt 4 s oben und spuckt Lava. Neben einem Geysir (115) 3 s benommen, doppelter Schaden.

## Beute

- Glutstein: 2 je Ader, 15 vom Wurm. Dazu 50 Erz vom Wurm.
- Waffe und Rüstung Stufe 6 und 7: zusätzlich 40 und 80 Glutstein.
- Glutkern (Kern III): 15 Glutstein, Maschine läuft 2,5-mal so schnell.
- Spielstand Version 9 (neuer Lagerposten `glutstein`), ältere Stände laden mit 0.

## Endlosmodus

Boss der Schicht ist der Glutwurm, ab Tiefe 5 kommt die Kristallkönigin dazu. Die Wut gilt auch für ihn.

## Prüfung der Werte

Einfacher Testspieler (weicht aus, sammelt Kristalle), alle mit Waffe und Rüstung Stufe 5, je ein Lauf bis zum Bosssieg. Gezählt wurde, wie oft er gestorben wäre:

| Klasse (Höhle) | Schicht 2 | Schicht 3 |
|---|---|---|
| Soldat (11) | 6 | 6 |
| Soldat (12) | 12 | 4 |
| Soldat (13) | 7 | 5 |
| Tank (12) | 21 | 22 |
| Ingenieur | 7 (Höhle 11) | 6 (Höhle 12) |
| Geologe (11) | nicht gemessen | 11 |

Der Testspieler spielt viel schlechter als ein Mensch und Einzelläufe streuen stark, die Zahlen taugen nur für den Vergleich. Ergebnis: Mit Ausrüstung Stufe 5 ist Schicht 3 etwa so schwer wie Schicht 2, der Wurm fällt nach 37 bis 75 Sekunden. Käferzähmer und Brenner wurden nicht gemessen.

Zwei Werte aus dem Entwurf wurden dabei geändert:

- Erfahrung 1,6-fach statt 2,25-fach: Der Soldat stieg sonst bis Level 83 und wurde übermächtig.
- Gegnerleben 2-fach statt 2,5-fach (Wurm insgesamt unverändert): Schwärmer hielten sonst selbst mit Waffe Stufe 7 zwei Treffer aus, und der Testspieler starb öfter schon in den ersten 45 Sekunden. Jetzt genügt ab Waffe Stufe 6 ein Treffer des Soldaten.
