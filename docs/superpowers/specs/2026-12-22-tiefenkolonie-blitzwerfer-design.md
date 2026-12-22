# Tiefenkolonie: Blitzwerfer (dritte neue Klasse nach dem Prestige)

Stand: 22.12.2026, von Stanis freigegeben („Ja, einbauen“). Entwurf zum Anfassen: https://claude.ai/artifact/GN58Fg3w2EAsF78M1R8j19

## Ziel
Die dritte Neugründung schaltet ihn gratis frei. Er ist **anders, nicht stärker**: gut gegen dichte Schwärme, schwach gegen Einzelne, beim Boss auf den Ableiter angewiesen.

| Wert | Zahl |
|---|---|
| Leben / Tempo | 95 / 200 |
| Blitz | jede Sekunde, 260 weit, 12 Schaden |
| Kette | 3 Sprünge, je höchstens 110 weit, jeder Sprung +15 % Schaden |
| Blitzableiter (T) | steht 6 s, alle 12 s bereit |

Waffenschaden, Feuerrate, Schmiede und Sterne wirken auf den Blitz.

**Ableiter:** Findet der Blitz keinen neuen Gegner, springt er über den Ableiter weiter, wenn dieser in Sprungweite steht. Von dort darf er auch schon Getroffene noch einmal treffen. Der Umweg kostet keinen Sprung.

### Karten
- Immer wieder: **Überspringen** (+1 Sprung, bis 12), **Hochspannung** (je Sprung weitere 5 %, ohne Grenze).
- Weitere: **Weiter Funke** (Sprungweite +20 %, 3×), **Lähmung** (0,2 s, 3×, Bosse nicht), **Elektrozaun** (15 Schaden pro Sekunde an Berührenden, ohne Grenze), **Volle Ladung** (jeder 6., 5., dann 4. Blitz doppelt).
- Meisterkarte: **Gewitter** (alle 4 s je 40 Schaden an 6 Gegnern).

### Skillbaum
1. Gummistiefel (Säure −25 %), Langer Arm (310 weit)
2. Fester Stand (Ableiter 9 s), Schnelllader (10 % öfter)
3. Doppelblitz (jeder 4. schlägt zweimal ein), Letzter Knall (Ableiter explodiert mit 80 Schaden)

## Entscheidungen beim Bauen
- Blitze gehen nicht durch Wände, auch nicht beim Springen. Nur das Gewitter kommt von oben.
- Der Panzer des Panzerkäfers hält Blitze nicht auf.
- Elektrozaun und Gewitter bleiben geladen, bis ein Gegner da ist.
- Klassenwahl: zwei Reihen mit vier Plätzen, eine achte Klasse passt noch hinein. Pfeil hoch und runter wechselt die Reihe.
- Kein neues Format im Spielstand.

## Ansätze
- **Kette als reine Funktion `traceChain` (gewählt):** ohne Phaser testbar, `LightningGun` zeichnet nur und verteilt Schaden.
- Kugeln mit vielen Querschlägern: nutzt Vorhandenes, fliegt aber sichtbar und kann danebengehen, also kein Blitz.
