# Tiefenkolonie: Brenner (zweite neue Klasse nach dem Prestige)

Stand: 22.12.2026, von Stanis freigegeben („Ja, einbauen“). Entwurf zum Anfassen: https://claude.ai/artifact/FY1qHddknwiXNNbjAdpTEF

## Ziel
Die zweite Neugründung schaltet ihn gratis frei. Er ist **anders, nicht stärker**: Er muss nah ran und seine Hitze im Blick behalten.

| Wert | Zahl |
|---|---|
| Leben / Tempo | 110 / 200 |
| Flamme | 20 Schaden pro Sekunde an allen im Kegel, 130 weit, rund 46° breit |
| Brand | 6 Schaden pro Sekunde, 3 s nach der letzten Berührung |
| Hitze | nach 5 s Dauerfeuer voll, dann 1,5 s Ausfall; ohne Ziel in 2 s kalt |
| Hitzestoß (T) | ab 30 % Hitze, bis zu 60 Schaden im Umkreis von 150, setzt in Brand, danach kalt |

Waffenschaden, Schmiede und Sterne wirken auf alles, Feuerrate nur auf die Flamme.

### Karten
- Ohne Grenze: **Brandsatz** (Brand +3 pro Sekunde), **Druckventil** (Hitzestoß +25).
- Je 3×: **Lange Düse** (+15 % Reichweite), **Funkenflug** (Feuer springt beim Tod 45 je Karte weit), **Kühlrippen** (15 % langsamer heiß), **Hitzeschild** (8 % weniger Schaden, solange die Flamme läuft).
- Meisterkarte: **Feuerwalze** (Hitzestoß lässt 4 s brennenden Boden zurück, 30 Schaden pro Sekunde).

### Skillbaum
1. Schutzanzug (+20 Leben), Zunder (Brand 4,5 s)
2. Schnellkühlung (Ausfall 0,8 s), Breite Düse (ein Drittel breiter)
3. Rückstoß (Hitzestoß schiebt weg und betäubt 1 s, nicht bei Bossen), Verbrannte Erde (Brennende 15 % langsamer, Bosse halb so viel)

## Entscheidungen beim Bauen
- Die Flamme zielt von selbst auf den nächsten sichtbaren Gegner und geht nicht durch Wände. Der Hitzestoß wirkt wie Explosionen auch hinter Ecken.
- Die Flamme umgeht den Panzer des Panzerkäfers.
- Gegner direkt am Körper trifft die Flamme immer, sonst wäre er mitten im Schwarm wehrlos.
- Brennen stapelt sich nicht, es verlängert sich nur. Mehrere Feuerflächen übereinander zählen einmal.
- Die Hitze steht auch als Balken über dem Kopf.
- Klassenwahl: sechs schmalere Karten in einer Reihe. Für eine siebte Klasse braucht es eine zweite Reihe.
- Kein neues Format im Spielstand.

## Ansätze
- **Eigene Waffe als Klasse `Flamethrower` (gewählt):** Regeln testbar in `logic/flame.ts`, `RunScene` bleibt schlank.
- Viele kurze Kugeln im Fächer: nutzt Vorhandenes, kostet aber Leistung und trifft ungleichmäßig.

## Nicht dabei
Blitzwerfer (Idee für die 3. Neugründung, nicht freigegeben).
