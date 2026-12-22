# Tiefenkolonie – Ausbau der Fabrik: Titan, Quarz, Labor

**Status:** gebaut in der Nacht vom 22. auf den 23.12.2026. Auftrag von Stanis: „erweiter das game nach deinem ermessen … du hast freie hand“. Alle Zahlen sind Startwerte von Claude.

## Idee

Nach fünf Höhlen fehlte der Fabrik ein neues Ziel. Zwei neue Erze liegen in den bisher leeren Ecken, zwei Maschinen verarbeiten sie weiter, und das Labor macht daraus Module. Module sind eine Wahl: Es gibt sieben, aber höchstens drei Steckplätze.

## Erze

| Erz | Wo | Schmelze macht daraus |
|---|---|---|
| Titanerz | Gebiet Nordost, 6 × 6 | Titanbarren |
| Quarz | Gebiet Südwest, 6 × 6 | Glas |

Die Preise der Gebiete bleiben (20 und 30 Leuchterz). Wer dort schon gebaut hat, behält seine Gebäude.

## Maschinen (Seite 2 der Bauleiste)

| | Kosten | Wirkung |
|---|---|---|
| Teiler (1 × 1) | 4 Eisenbarren | gibt Teile reihum an Bänder, Teiler und Maschinen ringsum weiter; volle Ausgänge überspringt er |
| Kreuzung (1 × 1) | 4 Eisenbarren | zwei Bänder laufen übereinander, auch mehrere Kreuzungen hintereinander |
| Elektronikwerk | 30 Eisen-, 20 Kupferbarren | 2 Kupferbarren + 1 Glas → Schaltkreis in 5 s |
| Legierungsofen | 40 Eisenbarren, 15 Stahl | 1 Titanbarren + 1 Stahl → Titanstahl in 6 s |
| Labor (eins je Kolonie) | 40 Eisenbarren, 20 Stahl, 10 Titanbarren | baut Module und Steckplätze |

Elektronikwerk und Legierungsofen nehmen Kerne auf und brauchen Strom wie die anderen Maschinen.

## Module

Stufe 1, 2, 3 kosten 20, 50, 120 Schaltkreise und 10, 30, 80 Titanstahl.

| Modul | je Stufe |
|---|---|
| Feuerleitrechner | +10 % Schaden |
| Titanplatten | 5 % weniger Schaden |
| Nanoweste | 0,5 Leben pro Sekunde |
| Servobeine | +12 Lauftempo |
| Titanbohrer | 25 % schneller abbauen |
| Erzscanner | +20 % Erz je Ader |
| Startpaket | 1 Level-up-Karte zu Beginn |

- Steckplätze: der erste ist gratis, der zweite kostet 40 Schaltkreise und 30 Leuchterz, der dritte 100 Schaltkreise und 30 Glutstein.
- Tauschen ist kostenlos. Nichts wird von selbst verbraucht.
- Module gelten ab dem nächsten Einsatz und gehen bei einer neuen Kolonie verloren, wie der Grubenroboter.

## Technik

- `src/logic/modules.ts` (Werte, Wirkung), `PRODUCERS` in `factory.ts` (Rezepte; eine neue Maschine ist dort ein Eintrag), `src/scenes/LabPanel.ts` (Auswahl).
- Kreuzungen speichern nichts: `Factory.across` überspringt sie in Laufrichtung.
- Der Teiler ist einen Takt früher dran als ein Band, damit der Durchsatz gleich bleibt. `dir` merkt sich beim Teiler den letzten Zulauf, damit zwei Zuläufe abwechseln.
- Spielstand Version 13. Ältere Stände laden ohne Module und mit 0 neuen Teilen.
