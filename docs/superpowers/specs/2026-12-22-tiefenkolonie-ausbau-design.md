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
| Ausgabe | 20 Eisenbarren, 10 Stahl | legt eine gewählte Ware aus dem Lager aufs Band; 30 Stück bleiben immer liegen |
| Elektronikwerk | 30 Eisen-, 20 Kupferbarren | 2 Kupferbarren + 1 Glas → Schaltkreis in 5 s |
| Legierungsofen | 40 Eisenbarren, 15 Stahl | 1 Titanbarren + 1 Stahl → Titanstahl in 6 s |
| Labor (eins je Kolonie) | 40 Eisenbarren, 20 Stahl, 10 Titanbarren | baut Module und Steckplätze |
| Handelsposten (einer je Kolonie) | 30 Eisen-, 15 Kupferbarren | Aufträge: Ware gegen Beute |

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

## Ausgabe

Titan, Quarz und Kohle liegen in drei verschiedenen Ecken. Ohne Ausgabe bräuchte jede Kette ein sehr langes Band. Sie gibt nur aus, was der Spieler wählt: Eisen-, Kupfer-, Titanbarren, Kohle, Stahl oder Glas.

## Aufträge

- Drei Plätze: klein, mittel, groß (Warenwert 60, 120, 240; Lohn 8, 18, 40 Kristallerz). Vier von zehn zahlen stattdessen 2, 4 oder 8 Stück seltene Beute aus einer Schicht, deren Boss besiegt ist.
- Bestellt wird nur, was die Kolonie mit ihren Gebieten herstellen kann und was ins Lager passt.
- Freie Plätze füllen sich nach einem Einsatz ab 2 Minuten oder nach einem Sieg. So bleibt der Einsatz die Hauptquelle, eine laufende Fabrik allein bringt keine Beute.
- Je 5 Lieferungen gibt es 10 % mehr Lohn, höchstens 50 %. Der Lohn zählt nicht für Sterne.
- Geliefert und abgelehnt wird nur auf Klick.

## Technik

- `src/logic/modules.ts` (Werte, Wirkung), `PRODUCERS` in `factory.ts` (Rezepte; eine neue Maschine ist dort ein Eintrag), `src/logic/orders.ts`, `src/logic/dispenser.ts`; die drei Fenster bauen auf `src/scenes/ListPanel.ts` auf.
- Kreuzungen speichern nichts: `Factory.across` überspringt sie in Laufrichtung.
- Der Teiler ist einen Takt früher dran als ein Band, damit der Durchsatz gleich bleibt. `dir` merkt sich beim Teiler den letzten Zulauf, damit zwei Zuläufe abwechseln.
- Spielstand Version 13. Ältere Stände laden ohne Module und Aufträge und mit 0 neuen Teilen.

## Messung der Module (22.12.2026)

Ein einfacher Testspieler (weicht aus, sammelt, baut ab, wählt Karten zufällig) spielte ohne Bild und im Zeitraffer. Module jeweils auf Stufe 3.

| Einsatz | Ausrüstung | Module | Siege | mittlere Zeit |
|---|---|---|---|---|
| Höhle 1, Soldat | 2 | keine | 1 von 24 | 266 s |
| Höhle 1, Soldat | 3 | keine | 0 von 24 | 275 s |
| Höhle 1, Soldat | 2 | ein Modul (Feuerleit, Platten, Nanoweste, Servobeine oder Startpaket) | 0 bis 2 von 24 | 262 bis 299 s |
| Höhle 1, Soldat | 2 | Feuerleit, Platten, Startpaket | 3 von 24 | 319 s |
| Höhle 1, Soldat | 2 | Platten, Nanoweste, Servobeine | 4 von 24 | 294 s |
| Höhle 3, Tank | 7 | keine | 6 von 12 | 297 s |
| Höhle 3, Tank | 8 | keine | 6 von 12 | 295 s |
| Höhle 3, Tank | 7 | Feuerleit, Platten, Startpaket | 9 von 12 | 391 s |
| Höhle 3, Tank | 7 | Platten, Nanoweste, Servobeine | 8 von 12 | 324 s |

Drei volle Module helfen, machen den Einsatz aber nicht zum Selbstläufer. Bei so wenigen Läufen ist das nur eine grobe Richtung, einzelne Module liegen im Rauschen. Die Werte bleiben deshalb. Nicht gemessen: Titanbohrer, Scanner, die übrigen Klassen und der Lohn der Aufträge. Höhle 5 schafft der Testspieler nicht (vor dem Boss tot).
