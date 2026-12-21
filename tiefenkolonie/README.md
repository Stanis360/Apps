# Tiefenkolonie

Survivors-Spiel mit Fabrik-Twist auf einem fremden Planeten. Konzept: `docs/superpowers/specs/2026-12-20-tiefenkolonie-design.md`.

**Stand: Einsatz und Fabrik spielbar und verbunden.** Drei Klassen (Soldat, Ingenieur, Geologe), eine Höhlen-Schicht, Schwärmer, Säure-Spucker und die Brutmutter als Boss.

## Steuerung

| Taste | Aktion |
|---|---|
| WASD / Pfeiltasten | Bewegen (die Waffe schießt automatisch) |
| 1 / 2 / 3 im Menü | Klasse wählen |
| T | Geschütz aufstellen (nur Ingenieur; ist das Limit voll, wird das älteste versetzt) |
| 1 / 2 / 3 | Verbesserung beim Level-up wählen |
| Esc | Pause |

- **Erz abbauen:** still neben einer blauen Erzader stehen.
- **Flüchten:** 3 Sekunden auf dem Aufzug stehen, dann behältst du die ganze Beute. Wer stirbt, verliert die Hälfte.
- **Erz** wächst etwa alle 40 Sekunden nach.
- **Boss:** kommt nach 6 Minuten. Mit `?schnell=1` hinter der Adresse schon nach 60 Sekunden.

## Basis und Fabrik

Das Spiel startet in der **Basis**. Konzept: `docs/superpowers/specs/2026-12-21-tiefenkolonie-fabrik-design.md`.

| Taste / Maus | Aktion |
|---|---|
| 1 – 7 | Förderband, Bohrmine, Schmelze, Lager, Werkbank, Waffenschmiede, Rüstungsschmiede wählen |
| Linksklick | bauen; Förderbänder mit gedrückter Maus ziehen; ohne Auswahl auf eine Schmiede: zeigt, was fehlt |
| Aufzug anklicken / Enter | in den Einsatz (Klassenwahl; Esc führt zurück) |
| R | Drehen |
| Rechtsklick | abreißen (Kosten kommen voll zurück) |
| Rechte Maus ziehen / WASD | Kamera verschieben |
| Mausrad | Zoom |
| Esc | Auswahl aufheben |

- **Kette:** Bohrmine → Schmelze → Barren. Werkbank: 2 Eisenbarren + 1 Kupferbarren → Waffenteil.
- **Schmieden:** Die Waffenschmiede sammelt Waffenteile, die Rüstungsschmiede Eisenbarren. Ist genug da und liegt genug **Kristallerz** im Lager, steigt die Stufe (bis 5): Waffe +20 % Schaden der Hauptwaffe, Rüstung +20 Leben je Stufe.
- **Kristallerz** gibt es nur aus Einsätzen: Die Erz-Beute kommt als Kristallerz ins Lager (bei Tod die Hälfte).
- Die Fabrik läuft auch während des Einsatzes weiter, solange das Spiel offen und sichtbar ist.
- Der Spielstand wird im Browser gespeichert (alle 10 Sekunden, beim Einsatz-Start, nach dem Ergebnis und beim Verlassen).

## Entwickeln

```bash
npm install
npm run dev      # Spiel lokal starten
npm test         # Spielregeln testen
npm run smoke    # automatischer Durchlauf im Browser
npm run build    # fertige Fassung in dist/
npm run build:artifact  # Fassung für den privaten Link (Phaser vom CDN) in dist-artifact/
```

Spielregeln liegen ohne Phaser in `src/logic/` (getestet), die Darstellung in `src/scenes/`, alle Texte in `src/texts/de.ts`.
