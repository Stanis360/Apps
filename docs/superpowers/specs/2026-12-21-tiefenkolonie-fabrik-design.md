# Tiefenkolonie – Stufe 2: Fabrik (Konzept)

Stand: 2026-12-21 · Status: freigegeben am 2026-12-21
Baut auf: `docs/superpowers/specs/2026-12-20-tiefenkolonie-design.md` (Grundkonzept, Stufe 1 fertig)

## Worum es geht

Der Fabrik-Teil macht das Spiel besonders: Oben auf der Planetenoberfläche baut Thomas eine
Fabrik mit echten Förderbändern, wie in Factorio, aber vereinfacht. Sie verarbeitet Erz zu
Ausrüstung, die die Einsätze in der Mine stärker macht. Seltenes Kristallerz gibt es nur aus
den Einsätzen. So hängen Kampf und Fabrik zusammen.

## Entscheidungen von Thomas

- **Förderbänder vereinfacht, ohne Greifarme.** Ein Band, das in eine Maschine zeigt, liefert
  direkt hinein. Greifarme kommen eventuell später per Prestige.
- **Freie Kamera mit der Maus:** Ziehen verschiebt, Mausrad zoomt, Klick baut. Zusätzlich
  verschiebt **WASD** die Kamera. Eine Spielfigur in der Basis gibt es vorerst nicht.
- **Rohstoffe:** Eisen- und Kupfererz bauen Minen oben ab. **Kristallerz** (das blaue Erz aus
  der Höhle) gibt es nur über Einsätze.
- **Ketten:**
  ```
  Eisenerz  ─► Schmelze ─► Eisenbarren ─┐
  Kupfererz ─► Schmelze ─► Kupferbarren ─┴► Werkbank ─► Waffenteile
  Waffenteile + Kristallerz ─► Waffenschmiede ─► Waffe Stufe 2, 3 …
  Eisenbarren + Kristallerz ─► Rüstungsschmiede ─► Rüstung Stufe 2, 3 …
  ```
- **Waffen-Stufe** gibt allen Klassen mehr Schaden mit der Hauptwaffe, **Rüstungs-Stufe** mehr Leben.
- **Gebäude kosten Barren** aus dem Lager. Zum Start gibt es genug für eine erste kleine Fabrik.
- **Ablauf:**
  ```
  Spiel starten ─► Basis (bauen) ─► Aufzug anklicken ─► Klasse wählen ─► Einsatz
        ▲                                                                   │
        └────────── Ergebnis: Kristallerz landet im Lager ◄──────────────────┘
  ```
- **Technik:** Die Basis ist ein neuer Bereich im selben Phaser-Spiel. Die Fabrik-Regeln liegen
  getestet und getrennt von der Grafik. Die Fabrik rechnet in festen Takten (10 pro Sekunde).
- **Spielstand im Browser gespeichert.**
- **Später, nicht in dieser Fassung:** Verbrauchsgüter (Granaten, Heilpakete), Bohrer-Ausbau für
  Schicht 2 (braucht eine zweite Höhle), Strom, Greifarme, Spielfigur in der Basis.
- **Vorgehen:** Zuerst ein **kleines Beispiel** zum Ausprobieren (siehe „Stufen“), erst nach
  Thomas' Okay der Rest.

## Wie die Fabrik funktioniert

### Karte der Basis
- Raster aus **64 × 40 Feldern** à 32 px. Am Rand Felsen, sonst bebaubarer Boden.
- **Erzfelder:** zwei Eisenfelder und ein Kupferfeld, jeweils etwa 5 × 5 Felder, fest platziert
  in der Nähe des Starts. Erzfelder sind unendlich.
- Der **Aufzug** (2 × 2) steht fest in der Mitte und lässt sich weder abreißen noch versetzen.

### Gebäude

| Gebäude | Größe | Kosten (aus dem Lager) | Funktion |
|---|---|---|---|
| Förderband | 1 × 1 | 1 Eisenbarren | transportiert in eine von 4 Richtungen |
| Bohrmine | 2 × 2 | 8 Eisenbarren | muss mindestens 1 Erzfeld überdecken; 1 Erz alle 2 s |
| Schmelze | 2 × 2 | 10 Eisenbarren | 1 Erz → 1 Barren in 2 s |
| Werkbank | 2 × 2 | 10 Eisenbarren, 5 Kupferbarren | 2 Eisenbarren + 1 Kupferbarren → 1 Waffenteil in 3 s |
| Waffenschmiede | 2 × 2 | 20 Eisenbarren, 10 Kupferbarren | sammelt Waffenteile für die nächste Waffen-Stufe |
| Rüstungsschmiede | 2 × 2 | 20 Eisenbarren, 10 Kupferbarren | sammelt Eisenbarren für die nächste Rüstungs-Stufe |
| Lager | 2 × 2 | 10 Eisenbarren | nimmt alles an, was hineinfährt; alle Lager teilen sich einen Bestand |

Startbestand im Lager: **60 Eisenbarren, 20 Kupferbarren, 0 Kristallerz**. Dazu steht zu Beginn
schon ein Lager neben dem Aufzug.

### Bänder und Maschinen (die Regeln)
- Jedes Bandfeld trägt **höchstens 1 Teil**. Ein Teil wandert **alle 4 Takte ein Feld** weiter
  (2,5 Felder pro Sekunde) und wird dazwischen weich gleitend gezeichnet.
- Ein Teil rückt nur vor, wenn das Zielfeld frei ist; sonst staut es sich.
- **Einspeisen:** Ein Band darf von hinten und von beiden Seiten belegt werden (Zusammenführen).
  Bei Gleichstand kommt zuerst das Teil von hinten, dann abwechselnd die Seiten.
- **In eine Maschine:** Zeigt ein Band in eine Maschine, wird das Teil hineingegeben, wenn die
  Maschine es braucht und ihr Eingangsspeicher nicht voll ist (je Zutat höchstens 10). Sonst staut es.
- **Aus einer Maschine:** Eine Maschine (oder Mine) gibt ihre Erzeugnisse auf ein **angrenzendes
  Band, das von ihr weg zeigt**, ab. Gibt es mehrere, wird reihum verteilt. Der Ausgangsspeicher
  fasst 10; ist er voll, hält die Maschine an.
- Eine Schmelze erkennt am Eingang selbst, ob Eisen- oder Kupfererz kommt. Sie arbeitet immer
  das ab, was zuerst drin ist. Gemischt einspeisen ist erlaubt.
- Was eine Maschine nicht braucht, nimmt sie nicht an: Das Teil bleibt auf dem Band stehen.
- Das **Lager** nimmt alles an und gibt nichts aus.

### Schmieden und Ausrüstung
- Die Waffenschmiede sammelt Waffenteile über Bänder. Sind genug für die nächste Stufe da und
  liegt genug **Kristallerz im Lager**, kann man die nächste Stufe schmieden. Seit 22.12.2026 passiert
  das nie von selbst (Wunsch von Stanis): Man klickt die Schmiede an oder nimmt „Kristallerz verteilen“.
- Kosten je Stufe (von Stufe n auf n+1, n = 1 … 4, höchstens Stufe 5):
  - Waffe: `10 × 1,6^(n−1)` Waffenteile (gerundet) und `10 × 1,6^(n−1)` Kristallerz
  - Rüstung: `15 × 1,6^(n−1)` Eisenbarren (gerundet) und `10 × 1,6^(n−1)` Kristallerz
- Wirkung je Stufe über 1: **Waffe +20 % Schaden** für die Hauptwaffe, **Rüstung +20 Leben**.
- Gibt es mehrere Schmieden derselben Art, sammeln sie in denselben Topf.
- Der Topf nimmt nur so viel an, wie die nächste Stufe kostet. Ist er voll, staut sich das Band,
  bis genug Kristallerz im Lager ist. Bei Stufe 5 nimmt die Schmiede nichts mehr an.
- Wird die letzte Schmiede einer Art abgerissen, wandert ihr Topf ins Lager.

### Verbindung zum Einsatz
- Klick auf den Aufzug → Klassenwahl (wie bisher) → Einsatz.
- Nach dem Einsatz geht es zurück in die Basis. Die Erz-Beute aus dem Lauf, also volle Beute bei
  Flucht oder Sieg und die Hälfte bei Tod, kommt als **Kristallerz** ins Lager.
- Waffen- und Rüstungs-Stufe gelten im Einsatz von Anfang an.
- **Die Fabrik läuft auch während des Einsatzes weiter**, auch im Pausen- und Stufenaufstieg-Bildschirm,
  solange das Spiel offen ist. Bei geschlossenem Spiel oder Browser-Tab im Hintergrund steht sie still.

### Bedienung
- **Bauleiste** unten: Symbol, Name und Kosten jedes Gebäudes. Ein Gebäude ist ausgegraut, wenn das
  Lager nicht reicht. Klick wählt, Taste 1–7 auch.
- **Linksklick** setzt. **Bänder:** Mit gedrückter Maus ziehen legt eine Linie; die Richtung folgt
  der Zugrichtung. **R** dreht vor dem Setzen.
- **Rechtsklick** (ohne Ziehen) reißt ab und gibt die Kosten **voll zurück**. Was in der Maschine lag, kommt ins Lager.
- **Esc** bricht das Bauen ab.
- **Maus über einem Gebäude** zeigt Rezept, Fortschritt und Speicher.
- **Oben:** Lagerbestand (Eisenbarren, Kupferbarren, Kristallerz) sowie Waffen- und Rüstungs-Stufe.
- Klick auf eine Schmiede zeigt, was bis zur nächsten Stufe fehlt.
- Kamera: Ziehen mit gedrückter rechter oder mittlerer Maustaste oder WASD verschiebt, Mausrad zoomt
  (50 % bis 150 %).

### Spielstand
- Wird im Browser gespeichert: alle 10 Sekunden, beim Start eines Einsatzes und nach dem Ergebnis.
- Gespeichert werden Gebäude (Art, Lage, Richtung), Lagerbestand, Inhalt der Maschinen und
  Bänder sowie Ausrüstungs-Stufen. Dazu kommt eine Versionsnummer für spätere Umstellungen.
- Ohne Speicher (Browser erlaubt es nicht) läuft das Spiel trotzdem, nur ohne Fortschritt über
  Sitzungen hinweg.
- In der Basis gibt es eine Schaltfläche **„Spielstand zurücksetzen“** mit einer eigenen
  Sicherheitsabfrage im Spiel.

## Ziele, Nicht-Ziele, No-Gos

**Ziele:** Echtes Bauen mit sichtbarem Fluss. Die Fabrik macht die Einsätze spürbar stärker.
Die Einsätze werden durch Kristallerz für die Fabrik nötig.

**Nicht-Ziele (diese Fassung):** Strom, Greifarme, Verteiler/Weichen, Verbrauchsgüter,
Schicht 2, Spielfigur in der Basis, Angriffe auf die Basis, Produktion bei geschlossenem Spiel.

**No-Gos:**
- Die Fabrik fühlt sich wie ein Menü an.
- Bänder ruckeln oder verlieren Teile.
- Der Spielstand geht verloren.
- Das Spiel wird bei einer großen Fabrik langsam (Ziel: 1.000 Bandfelder und 100 Maschinen flüssig).

## Ansätze, die erwogen wurden
- **Bänder:** A) vereinfacht ohne Greifarme – **gewählt**; B) mit Greifarmen wie Factorio – zu
  fummelig und viel mehr Arbeit; C) ohne Bänder, Maschinen holen aus dem Lager – fühlt sich wie ein
  Menü an.
- **Bewegung in der Basis:** A) freie Kamera mit Maus plus WASD – **gewählt**; B) Spielfigur – mehr
  Laufwege, bringt ohne Angriffe auf die Basis wenig. Umschalten zwischen beiden später möglich.
- **Technik:** Basis im selben Spiel – **gewählt**; eigenes Fabrik-Spiel verworfen, weil Basis und
  Mine Lager und Ausrüstung teilen.

## Stufen

1. **Beispiel zum Ausprobieren:** Basis mit Kamera, Erzfeldern, Aufzug, Lager, Bändern, Bohrmine und
   Schmelze. Bauen, Abreißen, Fluss bis ins Lager, Speichern. Noch ohne Werkbank und Schmieden, noch
   ohne Verbindung zum Einsatz. Erreichbar über eine eigene Schaltfläche „Basis (Beispiel)“ im
   Startmenü; der bisherige Einsatz bleibt unverändert.
2. **Nach Thomas' Okay:** Werkbank, Schmieden, Ausrüstungs-Stufen, Ablauf Basis ↔ Einsatz,
   Kristallerz aus den Einsätzen.

## Mein Vorschlag, von Thomas noch nicht bestätigt
Alle Zahlen (Kosten, Takte, Kartengröße, Startbestand), die Größen der Gebäude, die Regel „gibt auf
ein Band ab, das von ihr weg zeigt“, das automatische Abbuchen von Kristallerz beim Schmieden und die
Bedienung im Detail. Ebenso: Schmiede-Topf nur bis zu den Kosten der nächsten Stufe; Fabrik steht
bei Tab im Hintergrund still; Beispiel über eigene Menü-Schaltfläche. Die Zahlen werden nach dem Ausprobieren angepasst.

## Dem Bauenden überlassen
Aufbau des Codes, Darstellung der Gebäude als Platzhalter-Formen, Speicherformat im Detail,
Rauchtest-Abläufe.
