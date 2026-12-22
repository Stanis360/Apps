# Tiefenkolonie – Schicht 4: Die Magnethallen und das Montagewerk

**Status:** Entwurf am 2026-12-22 gezeigt, Stanis: „Ja, Höhle 4 zuerst“. Übernahme erst nach seinem Test. Entwurf mit Szene: https://claude.ai/artifact/RXiE6VTSwAHoph33A2WfXJ

Schicht 5 (Urnest) aus demselben Entwurf gehört nicht dazu, sie kommt danach.

## Idee

In Schicht 3 ist der Boden gefährlich, in Schicht 4 bewegt er dich. Magnetfelsen ziehen alle heran, auch den Boss, und genau das ist der Weg, ihn zu besiegen.

## Höhle

- Frei nach dem ersten Sieg über den Glutwurm. Größe 104 × 70, 16 Magnetfelsen (mindestens 75 % müssen Platz finden).
- **Magnetfelsen:** ein Wandfeld mit zwei Feldern Boden ringsum. 5 s Ruhe, 1 s Warnung, 2 s Zug (Radius 135, Spieler 120, Gegner 170 Pixel pro Sekunde), dann Knall: 25 Schaden am Spieler, 150 am Gegner. Der Gegnerschaden wächst mit Gefahrenstufe und Tiefe.

## Gegner

Leben × 2,5, Schaden × 2,6, Erfahrung × 1,7, sonst wie Schwärmer und Spucker, dazu:

- **Rollassel** (10 %): 45 Grundleben, zielt 0,8 s, rollt 1 s mit Tempo 430, 16 Grundschaden. Nach einem Aufprall an der Wand 3 s benommen, doppelter Schaden.
- **Kugelfänger** (7 %): 55 Grundleben, biegt Schüsse im Umkreis von 115 zu sich.
- **Eisenkoloss:** 8000 Grundleben (20.000 in Schicht 4). Mit Platten kommen 30 % des Schadens an. Zieht ein Magnetfelsen ihn heran, reißen sie für 8 s ab, dazu 2 s benommen. Stampfen (1 s Warnung, Radius 125), Plattenwurf (3 Stück, kommen zurück).

## Beute

- Magneterz: 2 je Ader, 15 vom Koloss. Dazu 60 Erz vom Koloss.
- Der Bohrer für Schicht 2 kostet zusätzlich 30 Magneterz.

## Montagewerk

- Frei nach dem Eisenkoloss, eins je Kolonie, 60 Eisenbarren, 30 Stahl, 10 Magneterz.
- 2 Stahl (Band) + 1 Magneterz (Lager) → 1 Bauteil in 20 s bei 10 MW. Weniger Strom: langsamer. Ohne Strom steht es.
- Reihenfolge beim Strom: Montagewerk zuerst, aus freier Kohle, dann Glutofen, dann der Kohle der Maschinen.
- Waffe und Rüstung Stufe 8 und 9: 20 und 40 Bauteile, dazu Kristallerz wie die Stufen davor.
- Stiefel: 10, 20, 30 Bauteile, Dash je Stufe 1 s früher (6 s auf 3 s).
- **Abweichung von den Stufen davor:** Stufe 8 und 9 werden angeklickt und bestätigt. Sonst nähme die Schmiede Bauteile weg, die für Stiefel gedacht sind.
- Spielstand Version 11 (Posten `magneterz` und `bauteil`, Feld `boots`), ältere Stände laden mit 0.

## Prüfung der Werte

Einfacher Testspieler (weicht aus, sammelt Kristalle, lockt den Koloss an Magnetfelsen), je ein Lauf bis zum Bosssieg. Gezählt wurde, wie oft er gestorben wäre. Ausrüstung: Schicht 3 mit Stufe 6, Schicht 4 mit Stufe 7.

| Klasse (Höhle) | Schicht 3 | Schicht 4 | Boss Schicht 3 | Boss Schicht 4 |
|---|---|---|---|---|
| Soldat (11) | 3 | 3 | 63 s | 47 s |
| Soldat (13) | 6 | 2 | 64 s | 61 s |
| Tank (12) | 0 | 0 | 88 s | 168 s |
| Ingenieur (12) | 5 | 8 | 60 s | 184 s |

Der Testspieler spielt anders als ein Mensch und Einzelläufe streuen stark, die Zahlen taugen nur für den Vergleich. Ergebnis: Schicht 4 ist mit Stufe 7 etwa so schwer wie Schicht 3 mit Stufe 6, nur dauert der Koloss für Tank und Ingenieur deutlich länger. Die anderen vier Klassen wurden nicht gemessen.
