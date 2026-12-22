# Tiefenkolonie – Schicht 2 und zufällige Höhlen (Projekt A)

**Status:** Entwurf, wartet auf Freigabe durch Thomas.
**Danach:** Projekt B (Fabrik für Leuchterz: Raffinerie, Labor, Module). Nicht Teil dieses Konzepts.

## Warum

Nach dem ersten Sieg über die Brutmutter fehlt ein Ziel. Schicht 2 ist dieses Ziel:

- Sie soll sich gefährlicher anfühlen, mit **mehr Gegnern auf einmal und gefährlicheren Gegnern**.
- Ohne Fabrik soll sie kaum zu schaffen sein. Erst mit geschmiedeter Ausrüstung und Skillpunkten wird sie machbar. So bekommt die Fabrik einen echten Zweck.

Jede Höhle wird **zufällig erzeugt**, auch in Schicht 1, damit jeder Einsatz wieder neu ist (Thomas' Wunsch).

## Ziele

1. **Zufällige Höhlen** für jede Schicht, bei jedem Einsatz neu, fair und immer lösbar.
2. **Schicht 2: Die Kristallgrotten.**
   - Größere Höhle als Schicht 1.
   - Etwa doppelt so viele Gegner gleichzeitig.
   - Gegner mit 50 % mehr Leben und Schaden.
   - Zwei neue Gegnerarten und ein neuer Boss.
   - Neue Beute: Leuchterz.
3. **Freischalten:** Schicht 2 öffnet sich nach dem ersten Sieg über die Brutmutter. Schicht 1 bleibt spielbar.
4. **Schichten als Tabelle:** Jede Schicht ist ein Eintrag mit Höhlenwerten, Gegnermischung, Stärke, Boss und Beute. Eine weitere Schicht ist dann vor allem ein neuer Eintrag.

## Nicht-Ziele

- Fabrik-Gebäude für Leuchterz, Module und Ausrüstungs-Slots. Das ist Projekt B.
- Prestige.
- Neue Klassen und neue Fähigkeiten.
- Neue Grafiken über Platzhalter-Formen hinaus.

## Anti-Ziele (das wäre ein Fehlschlag, auch wenn es technisch läuft)

- Eine Höhle, in der Start, Aufzug oder eine Erzader nicht erreichbar sind, oder in der Gegner festhängen.
- Eine Höhle, die sich jedes Mal gleich anfühlt, also nur verrauschter Brei ohne Hallen und Engstellen.
- Schicht 2 ist mit frischer Klasse leicht zu schaffen.
- Schicht 2 ist mit guter Ausrüstung immer noch unfair, zum Beispiel weil Splitterflieger ohne Vorwarnung aus der Wand kommen.
- Das Spiel ruckelt bei vielen Gegnern.

## Zufällige Höhlen

**Wie gebaut wird:**

- Zellulärer Automat: Zufallsrauschen, dann mehrere Glättungsrunden.
- Danach mit Flood-Fill nur das größte zusammenhängende Bodengebiet behalten und den Rest zu Wand machen.
- Ein Seed (Zahl) bestimmt die Höhle vollständig, damit Tests und Fehlersuche sie wiederholen können.

**Regeln, die jede erzeugte Höhle erfüllt (in Tests geprüft):**

- Alle Bodenfelder hängen zusammen. Das prüft die vorhandene Funktion `allFloorConnected`.
- Ein Rand von mindestens 1 Feld Wand rundum.
- **Startplatz:** eine freie Fläche von mindestens 5×5 Feldern um den Start, damit man nicht in einer Ecke beginnt.
- **Aufzug:**
  - Er ist mindestens 40 % der Höhlenbreite oder -höhe vom Start entfernt, gemessen als Laufweg.
  - Es gibt eine freie Fläche von 3×3 Feldern um ihn.
- **Gangbreite:** Jeder Gang ist mindestens 2 Felder breit. Einzelne 1-Feld-Durchlässe werden aufgeweitet, weil der Spieler (Kreis mit 13 px Radius, Feld 32 px) und die Gegner dort sonst hängen bleiben.
- **Bodenanteil:** Der Boden macht 40–60 % der Fläche aus, damit es offene Hallen gibt und nicht nur Gänge.
- **Erzadern:** Startadern sind über die Höhle verteilt, mit mindestens 6 Feldern Abstand zueinander und zum Start. Nachwachsen funktioniert wie bisher.
- **Neuer Versuch:** Erfüllt eine Höhle eine Regel nicht, wird mit dem nächsten Seed neu erzeugt. Nach 20 Fehlversuchen gibt es eine einfache Ersatzhöhle (große Halle), damit der Einsatz nie hängt.

**Was die Schichten unterscheidet (Werte je Schicht in der Tabelle):**

- Größe:
  - Schicht 1 etwa 64×44 Felder, wie bisher.
  - Schicht 2 etwa 84×56 Felder.
- Füllgrad und Glättung, also wie offen die Höhle wirkt.
- **Kristallsäulen (nur Schicht 2):** einzelne Wandblöcke von 1×1 oder 2×2 Feldern in großen Hallen. Sie dienen als Deckung, und Schüsse bleiben an ihnen hängen. Sie dürfen keinen Gang verschließen, die Verbindungsregeln gelten auch nach dem Setzen.

Die bisherige gezeichnete Höhle (`CAVE_1`) wird im Spiel nicht mehr benutzt. Sie darf als Testkarte bleiben.

## Schicht 2: Die Kristallgrotten

**Stärke:**

- Gegner haben 1,5× Leben und 1,5× Schaden. Das gilt für Kontakt- und Schussschaden.
- Gleichzeitig erlaubte Gegner: 2× so viele wie in Schicht 1.
- Neue Gegner kommen etwa doppelt so oft. Das regeln `perSpawn` und das Spawn-Intervall in der Tabelle.
- Gegner geben 1,5× Erfahrung. Mehr Levelaufstiege bedeuten auch mehr Klassen-Erfahrung für den Skillbaum.
- Die Einsatzlänge bleibt 6 Minuten bis zum Boss.

**Gegnermischung:** Schwärmer und Spucker wie bisher, dazu:

- **Panzerkäfer:**
  - Langsam (etwa 50), viel Leben (etwa 120 vor dem Schicht-Faktor), Kontaktschaden etwa 12.
  - Treffer von vorne machen nur 50 % Schaden. „Vorne“ heißt: innerhalb von ±60° seiner Laufrichtung. Von der Seite oder von hinten trifft voll.
  - Durchschlag ignoriert den Panzer **nicht**. Er macht den Käfer nur zu einem Ziel von mehreren in einer Reihe.
  - Dornen und Schulterstoß treffen voll.
  - *Von Thomas bestätigt:* Der Panzer gilt für alle Geschosse: Gewehr, Drohnen und Geschütze. „Vorne“ wird dabei an der Flugrichtung des Geschosses gemessen. Granaten, Kreisel-Laser, Dornen und Schulterstoß treffen immer voll. So sind Geologe und Tank die natürliche Antwort auf Käfer.
  - Gut zu erkennen: ein breiter Rücken mit hellem Schild vorne.
  - Wird nach etwa 20 % der Einsatzzeit häufiger.
- **Splitterflieger:**
  - Fliegt geradeaus über Wände auf den Spieler zu. Er braucht keinen Weg über Bodenfelder.
  - Kommt in Schwärmen zu 5–8 Stück.
  - Schnell (etwa 170), wenig Leben (etwa 8), Kontaktschaden etwa 6.
  - **Vorwarnung:** Bevor ein Schwarm erscheint, blinkt etwa 1 Sekunde lang ein Warnzeichen am Bildschirmrand in seiner Richtung. Fair bleiben ist ein Anti-Ziel-Punkt.
  - Bis zu 1 Schwarm etwa alle 20 Sekunden, später häufiger.
  - Die Auto-Waffe darf ihn treffen, auch wenn er gerade über einer Wand ist. Die Kugeln der Waffe bleiben aber wie bisher an Wänden hängen.

**Boss: Kristallkönigin** (nach 6 Minuten, wie die Brutmutter):

- Etwa 6000 Leben vor dem Schicht-Faktor. Langsam.
- **Säulen:** Alle etwa 8 Sekunden wachsen 3–4 Kristallsäulen um den Spieler aus dem Boden:
  - Zuerst 1 Sekunde Vorwarnung (Riss auf dem Boden), dann werden sie zu Wand.
  - Nach 10 Sekunden zerfallen sie wieder.
  - Sie wachsen nie auf dem Feld des Spielers, nie auf dem Aufzug und nie so, dass der Spieler eingesperrt ist. Die Verbindungsprüfung muss bestehen, sonst entfällt die Säule.
  - Die Wegfindung der Gegner berücksichtigt die Säulen.
- **Strahl:** Alle etwa 5 Sekunden zielt sie 1 Sekunde lang mit einer sichtbaren Linie auf den Spieler und schießt dann einen breiten Strahl in diese Richtung.
  - Hoher Schaden (etwa 35 vor dem Faktor).
  - Ausweichen per Dash oder Seitschritt.
  - Der Strahl geht nicht durch Wände.
- Bei einem Sieg lässt sie wie die Brutmutter Beute fallen, zusätzlich Leuchterz.

**Beute:**

- Erzadern in Schicht 2 geben wie bisher Erz (als Kristallerz gutgeschrieben) **und zusätzlich Leuchterz**, etwa 2 pro Ader.
- Leuchterz zählt wie Erz bei Flucht ganz und bei Tod zur Hälfte.
- Nach dem Einsatz kommt Leuchterz als eigener Posten ins Lager (`leuchterz`). Das Ergebnis zeigt „+n Leuchterz ins Lager“.
- In Projekt A hat Leuchterz noch keinen Verwendungszweck. Das Lager zeigt bei der Mausinfo „wird später für Module gebraucht“.

**Schwierigkeit:**

- Ziel: Mit Waffe und Rüstung auf Stufe 3 und etwa 4–6 Skillpunkten ist Schicht 2 gut machbar.
- Mit frischer Klasse (Stufe 1, keine Punkte) stirbt man meist vor dem Boss.
- Die Werte oben sind Startwerte. Sie liegen alle in `balance.ts`, damit sie nach dem ersten Spielen nachgestellt werden können.

## Freischalten und Auswahl

- Neue Fortschrittsangabe `bossesBeaten`: eine Menge der besiegten Schichten.
  - Sie wird mit dem Fortschritt gespeichert.
  - „Spielstand zurücksetzen“ löscht sie.
- Ein Sieg über die Brutmutter trägt Schicht 1 ein. Damit ist Schicht 2 frei.
- Die Regel gilt für alle gleich: Auch bestehende Spielstände müssen die Brutmutter erst besiegen (von Thomas so entschieden).
- **Klassenwahl:**
  - Unter den Klassenkarten steht die Schicht mit Namen: „Schicht 1 · Die Höhlen“ oder „Schicht 2 · Die Kristallgrotten“.
  - Taste S oder ein Klick wechselt die Schicht.
  - Ist Schicht 2 gesperrt, steht dort „Schicht 2: besiege zuerst die Brutmutter“, ausgegraut.
  - Die gewählte Schicht wird wie die zuletzt gewählte Klasse gemerkt.
- Der Untertitel im Menü und die Anzeige im Einsatz nennen die aktuelle Schicht.

Grobe Ansicht der Klassenwahl:

```
            Tiefenkolonie
        Schicht 2 · Die Kristallgrotten   ◀ S ▶
 [1 Soldat] [2 Ingenieur] [3 Geologe] [4 Tank]
        Klasse wählen: 1 – 4 · Schicht: S
           [ Einsatz starten ]
```

## Umbau des Einsatzes

**Neue Schicht-Tabelle `LAYERS`:**

- Eintrag je Schicht: Name, Höhlenwerte (Größe, Füllgrad, Säulen), Gegner-Faktoren (Leben, Schaden, Erfahrung, maxAlive, Spawnrate), Gegnermischung über die Zeit, Boss-Art und Beute (Leuchterz pro Ader).
- Der Einsatz bekommt `layer` als Startwert, so wie heute `classId`.

**Gegnerarten:**

- `EnemyKind` wird um `panzerkaefer`, `splitterflieger` und `koenigin` erweitert.
- Bewegung, Schaden und Zeichnung je Art laufen über kleine Funktionen oder eine Tabelle, nicht über weitere if-Ketten im Einsatz.

**Flieger:**

- Eigene, einfache Bewegung: direkt auf den Spieler zu, ohne Wandkollision.
- Kontaktschaden wie die anderen Gegner.

**Bestehende Systeme bleiben:**

- Flowfield-Wegfindung, Erz-Nachwachsen, Geschütze (nur auf Bodenfeldern), Dash, Boni und Skillbaum.
- Wenn die Säulen der Königin das Flowfield ändern, wird es neu berechnet.

**Leistung:**

- Bei 600 gleichzeitigen Gegnern soll das Spiel im Testbrowser flüssig laufen.
- Falls das nicht hält, wird `maxAlive` für Schicht 2 gesenkt. Ein flüssiges Spiel ist wichtiger als die genaue Zahl.

**Spielstand:**

- Fabrik-Spielstand Version 3: neuer Lagerposten `leuchterz`. Ältere Spielstände werden übernommen (Leuchterz 0).
- Klassen-Fortschritt: das neue Feld `bossesBeaten`. Ältere Spielstände laden mit leerer Menge.

**Testzugang:**

- `?seed=123` erzeugt eine feste Höhle.
- `?schicht=2` startet direkt in Schicht 2, nur zusammen mit `?test=1`.
- Debug-Hooks zum Freischalten und für die Höhlenprüfung.

## Wege, die erwogen wurden

1. **Schichten als Tabelle, Karten von Hand gezeichnet.** Geringes Risiko, aber jede Höhle ist immer gleich.
2. **Eigene Szene je Schicht.** Am schnellsten, aber jede weitere Schicht stapelt Sonderfälle.
3. **Zufällige Höhlen plus Schichten als Tabelle.** **Gewählt von Thomas**, weil jeder Einsatz neu wirken soll. Der Mehraufwand liegt in den Fairness-Regeln und ihren Tests.

## Dem Bauenden überlassen

- Genaue Glättungsregeln des zellulären Automaten und die Werte für Füllgrad und Runden je Schicht, solange die Regeln oben erfüllt sind.
- Formen und Farben der neuen Gegner und der Königin (Platzhalter-Formen im Comic-Stil wie bisher).
- Wie die Vorwarnung der Splitterflieger und der Säulen genau aussieht, solange sie gut sichtbar ist und etwa 1 Sekunde vorher kommt.
- Aufteilung in Dateien und Hilfsfunktionen.

## Tests

**Regeln (Vitest):**

- 500 Seeds je Schicht erfüllen alle Höhlenregeln.
- Der gleiche Seed ergibt die gleiche Höhle.
- Ersatzhöhle bei Fehlschlag.
- Panzer-Winkel: vorne halber Schaden, hinten voll.
- Gegnermischung je Schicht und Zeit.
- Freischalten und Speichern von `bossesBeaten`.
- Übernahme alter Spielstände (v2 auf v3, alter Fortschritt).
- Leuchterz-Gutschrift einmal je Einsatz, bei Tod die Hälfte.

**Rauchtest im Browser:**

- Schicht 2 ist gesperrt, nach dem Freischalten wählbar.
- Ein Einsatz in Schicht 2 erzeugt eine größere Höhle mit Säulen.
- Panzerkäfer und Splitterflieger erscheinen.
- Die Warnung vor einem Fliegerschwarm erscheint vorher.
- Die Königin erscheint mit `?schnell=1` und lässt Säulen wachsen.
- Nach einer Flucht liegt Leuchterz im Lager.
- Bildschirmfotos ansehen.
- Keine Konsolenfehler.
