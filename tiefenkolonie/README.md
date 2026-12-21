# Tiefenkolonie

Survivors-Spiel mit Fabrik-Twist auf einem fremden Planeten. Konzept: `docs/superpowers/specs/2026-12-20-tiefenkolonie-design.md`.

**Stand: Stufe 1 spielbar, Fabrik als erstes Beispiel.** Drei Klassen (Soldat, Ingenieur, Geologe), eine Höhlen-Schicht, Schwärmer, Säure-Spucker und die Brutmutter als Boss.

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

## Basis (Beispiel)

Im Menü oben rechts **„Basis (Beispiel)“** oder Taste **B**. Konzept: `docs/superpowers/specs/2026-12-21-tiefenkolonie-fabrik-design.md`.

| Taste / Maus | Aktion |
|---|---|
| 1 / 2 / 3 / 4 | Förderband, Bohrmine, Schmelze oder Lager wählen (nochmal drücken hebt auf) |
| Linksklick | bauen; Förderbänder mit gedrückter Maus ziehen |
| R | Drehen |
| Rechtsklick | abreißen (Kosten kommen voll zurück) |
| Rechte Maus ziehen / WASD | Kamera verschieben |
| Mausrad | Zoom |
| Esc | Auswahl aufheben |

- Bohrminen stehen auf den Erzfeldern (lila: Eisen, grün: Kupfer) und geben Erz auf Bänder ab, die von ihnen weg zeigen.
- Ein Band, das in eine Maschine zeigt, liefert hinein. Die Schmelze macht aus Erz Barren, das Lager nimmt alles an.
- Der Spielstand wird im Browser gespeichert (alle 10 Sekunden und beim Verlassen).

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
