# Tiefenkolonie: Schicht 5 „Das Urnest“ mit Roboterwerk

Stand 22.12.2026. Freigabe: „mach“ von Stanis, auf den Entwurf für Höhle 4 und 5. Zahlen stehen in `src/logic/balance.ts` und `src/logic/layers.ts`.

## Idee

Bisher kommen die Gegner nur vom Bildrand. Hier haben sie ein Zuhause, das man angreifen kann: Wer Nester zerstört, hat es leichter.

## Höhle

- 112 × 76 Felder, 11 Erzadern, 6 Brutnester. Mindestens 18 Felder zwischen zwei Nestern, 14 zum Start, 6 zu Aufzug und Adern.
- Passt eins der 6 Nester nicht, wird die Höhle neu gewürfelt. Nur die Ersatzhöhle hat keine.
- **Brutnest:** 250 Leben (hier 750), steht fest. Alle 5 Sekunden Schwärmer: erst 1, ab 75 Sekunden 2, ab 150 Sekunden 3. Schleim im Umkreis von 95 px, 35 % langsamer.
- Zerstört: 5 Bernstein, und die Wellen werden kleiner, bis 40 % ohne Nester.
- Die Waffe zielt bis 200 px aufs Nest, wenn kein Käfer näher als 70 px ist.

## Gegner

- **Teiler** (10 % der Welle): zerfällt in 3 Teilerlinge.
- **Amme** (4 %): heilt alle halbe Sekunde im Umkreis von 110 px, nicht sich selbst, keine Bosse und keine Nester. Hält Abstand wie der Spucker.

## Urmutter

36 000 Leben in 3 Abschnitten. Kein Treffer bringt sie über ein Abschnittsende hinaus.

1. Kugelring mit 12 Kugeln alle 2,6 Sekunden.
2. Säurestrahl: 1 Sekunde Zielen, die letzten 0,4 Sekunden steht die Richtung fest. Wände halten ihn auf.
3. Graben: Hügel folgt dem Spieler, 1 Sekunde Warnkreis, Ausbruch, oben ein Kugelring.

Zwischen den Abschnitten wächst neben ihr ein eigenes Nest (600 Leben, hier 1800), an dem sie trinkt: unverwundbar, heilt 0,6 % pro Sekunde, höchstens bis zum Anfang des letzten Abschnitts. Die Waffe zielt immer zuerst auf dieses Nest. Ist es zerstört, ist sie 4 Sekunden benommen und nimmt doppelten Schaden.

## Fabrik

- **Bernstein:** 2 je Ader, 5 je Nest, 25 vom Boss.
- **Roboterwerk** nach Boss 5: 80 Eisenbarren, 40 Stahl, 10 Bernstein. Ohne Strom und Band.
- **Grubenroboter:** Stufe 1 gräbt (20 Bauteile, 20 Bernstein), Stufe 2 schießt mit 25 % Schaden (30, 40), Stufe 3 rettet einmal je Einsatz (40, 60). Eine neue Kolonie beginnt ohne ihn.
- **Bohrer für Schicht 3** nach Boss 5: 1 Glutstein pro Minute, zuerst in den Glutofen.
- Spielstand Version 12. Ältere Stände laden mit 0 Bernstein und ohne Roboter.

## Messung

Ein automatischer Spieler (weicht aus, sammelt, greift Nester an, wird nach jedem Tod wiederbelebt), Waffe und Rüstung Stufe 9:

| Klasse | Tode je Einsatz | Sekunden bis zum Sieg über den Boss |
|---|---|---|
| Soldat (3 Läufe) | 4, 7, 3 | 78, 80, 24 |
| Tank (2) | 2, 0 | 132, 183 |
| Ingenieur (3) | 8, 18, 10 | 81, 94, 160 |

Zum Vergleich Schicht 4 mit Stufe 7: Soldat 2 und 3, Tank 0, Ingenieur 7 und 8 Tode. Jeder Lauf ist anders, die Zahlen sind grob. Geologe, Käferzähmer, Brenner und Blitzwerfer sind nicht gemessen.

Aus der Messung geändert: Nester hatten im Entwurf 1200 Leben und brüteten sofort 3 Schwärmer. Das überrannte schwache Klassen in den ersten 90 Sekunden, und Tank und Ingenieur schafften fast kein Nest. In einem Lauf kam der Tank nicht ans Nest der Urmutter heran, weil Käfer die Waffe ablenkten.
