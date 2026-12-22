# Tiefenkolonie – 20 neue Klassen-Boni

**Status:** freigegeben am 2026-12-22 (Stanis: „Ja, alle 20“). Entwurf zum Antippen: https://claude.ai/artifact/JaAhK8swksiv6nkgq8fV2H

## Auswahl beim Level-up

- Mindestens eine Karte gehört zur eigenen Klasse. Vorher gingen Soldat und Tank bei etwa 4 von 10 Aufstiegen leer aus.
- Meisterkarte: auf Level 8 sicher dabei, danach zufällig, einmal je Einsatz.
- Alle alten Karten und Skillbäume bleiben unverändert.

## Karten

| Klasse | Karte | Wirkung je Stufe | Stufen |
|---|---|---|---|
| Soldat | Schwachstelle | Schüsse (auch der Drohnen): +10 % Chance auf doppelten Schaden | 5 |
| | Querschläger | Kugel springt auf 1 weiteren sichtbaren Gegner über, je Sprung 60 % des Schadens | 3 |
| | Blutrausch | +10 % Feuerrate, 3 s nach jedem besiegten Gegner (verlängert sich, addiert sich nicht) | 5 |
| | Großwildjäger | +20 % Schaden an Bossen und Panzerkäfern | ∞ |
| | **Kugelsturm** | Dash feuert 16 Kugeln rundum | 1 |
| Ingenieur | Frostmunition | Geschütztreffer bremsen 1 s um 20 %, Bosse um 10 % | 3 |
| | Schutzfeld | 15 % weniger Schaden bis 120 px um ein Geschütz | 3 |
| | Drohnen-Tuning | Drohnen +25 % Schaden | ∞ |
| | Selbstzerstörung | Zerstörte oder versetzte Geschütze explodieren, 60 Schaden | ∞ |
| | **Zwillingsläufe** | Geschütze schießen auf zwei Gegner zugleich | 1 |
| Geologe | Glutboden | Explosionen lassen 3 s Glut zurück, 10 Schaden/s | ∞ |
| | Erzhunger | +3 % Schaden je abgebauter Ader im Einsatz, auf alles | ∞ |
| | Steinhaut | Schild +25 je abgebauter Ader, sammelt sich an | ∞ |
| | Druckwelle | Explosionen stoßen weg und betäuben 0,5 s | 3 |
| | **Aderbombe** | Abgebaute Ader explodiert mit dreifachem Granatenschaden | 1 |
| Tank | Stampfer | Alle 4 s Druckwelle (130 px), 20 Schaden | ∞ |
| | Lebensraub | +1 Leben je besiegtem Gegner | 3 |
| | Säurespiegel | +25 % Chance, Säure mit dreifachem Schaden zurückzuwerfen | 4 |
| | Gedränge | +2 % Schaden je Gegner bis 150 px, höchstens 10 Gegner | ∞ |
| | **Rammbock** | Dash macht 60 Schaden und ist je Treffer 0,5 s früher bereit, höchstens 3 s | 1 |

## Bremsen gegen Ausnutzen

- **Selbstzerstörung:** Ein versetztes Geschütz explodiert erst nach 3 s Standzeit. Sonst wäre schnelles Drücken von T eine Waffe.
- **Rammbock:** höchstens 3 s je Dash. Sonst wäre man in einer Gegnermenge dauernd unverwundbar.
- **Glut:** mehrere Flächen übereinander zählen nur einmal; Splitterflieger fliegen darüber.
- **Druckwelle:** Bosse werden weder gestoßen noch betäubt.

Alle festen Werte stehen in `src/logic/balance.ts`, die Werte je Stufe in `src/logic/upgrades.ts`.
