# Tiefenkolonie – Strom für die Fabrik

**Status:** freigegeben am 2026-12-22 (Stanis: „Ja, nach dem Prestige“). Entwurf zum Ausprobieren: https://claude.ai/artifact/WCwS982ZhG5u96RucaHYjx

## Vorgaben von Stanis

- Strom verteilt sich von selbst, keine Strommasten und Kabel.
- Eine Kette mit mehreren Stufen statt „ein Förderer, eine Maschine“: fördern, verbrennen, Strom machen.
- Zahlen mit Einheit: Megawatt.

## Regeln

| | Kosten | Wirkung |
|---|---|---|
| Heizkessel (2 × 2) | 15 Eisen-, 5 Kupferbarren | nimmt Kohle vom Band, Dampf für 2 Dampfgeneratoren |
| Dampfgenerator (2 × 2) | 15 Eisen-, 10 Kupferbarren | 6 MW, muss mit einer Kante am Heizkessel stehen |

- Bohrmine, Schmelze, Werkbank und Hochofen brauchen je 1 MW, solange sie arbeiten.
- Bonus: +50 % des Grundtempos × min(1, verfügbar / gebraucht). Er zählt zum Leuchtkern dazu (Kern II mit Strom: 2,5-fach). „Flotte Maschinen“ wirkt auf die Summe.
- Voll ausgelastet verbrennt ein Heizkessel 1 Kohle in 2 s, bei weniger Bedarf entsprechend weniger. Eine Kohlemine reicht so für 12 MW.
- Stehen mehrere Heizkessel an einem Dampfgenerator, wird der Dampf so verteilt, dass möglichst viele laufen.
- Ohne Strom arbeitet alles im normalen Tempo.

## Technik

- Der Bedarf eines Takts ist die Zahl der Maschinen, die im Takt davor gearbeitet haben. Angezeigt wird die Spitze der letzten 2 s, damit die Zahl nicht flackert.
- Fortschritt zählt in 1/200 Takten (vorher 1/2), weil sich das Tempo bei Strommangel von Takt zu Takt ändert. Spielstand Version 8, ältere Stände werden umgerechnet.
- Strom selbst wird nicht gespeichert, er ergibt sich aus Gebäuden und Kohle.

## Nicht-Ziele

Kabel, Rohre, Batterien, Maschinen, die ohne Strom stehen bleiben.
