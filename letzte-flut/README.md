# Letzte Flut

Kleines Survival-Spiel für den PC (Arbeitstitel). Du strandest auf einer Insel, das Meer steigt jede Nacht. Bau ein Boot, bevor nach der dritten Nacht alles unter Wasser steht. Konzept: `docs/superpowers/specs/2026-12-22-letzte-flut-design.md`.

**Stand: erste Version.** Eine zufällige Insel, drei Nächte, höchstens 13,5 Minuten je Runde.

## Steuerung

| Taste | Aktion |
|---|---|
| WASD / Pfeiltasten | laufen |
| Linksklick halten | schlagen: sammeln und kämpfen (Leertaste zielt selbst) |
| 1 – 3 | Steinaxt, Spitzhacke, Speer herstellen |
| 4 – 9 | Palisade, Tor, Feuer, Boot, Steinmauer, Stachelfalle wählen, dann Linksklick |
| E | Kiste öffnen, Boot beladen, reparieren, ablegen |
| F | essen (Fleisch nur am Feuer) |
| Rechtsklick | Bauen abbrechen oder abreißen (halbe Kosten zurück) |
| Esc / M | Pause / Ton |

## Regeln

- **Flut:** Die helle gestrichelte Linie am Boden zeigt, wie weit das Wasser in der nächsten Nacht kommt. Links am Pegel siehst du, wie hoch du stehst.
- **Boot:** Rumpf, Mast, Segel. Für Mast und Segel braucht man Wrackteile, die nach jeder Nacht am Ufer liegen. Deshalb gelingt die Flucht frühestens an Tag 3.
- **Krabben** greifen dich und das Boot an. Ein zerbissenes Boot hat ein Leck und muss mit 10 Holz geflickt werden.
- **Kisten:** Drei je Insel, zwei davon mit Bauplänen (Steinmauer, Stachelfalle), die man für immer behält.

## Entwickeln

```bash
npm install
npm run dev             # Spiel lokal starten
npm test                # Spielregeln testen, ein automatischer Spieler spielt 8 Inseln durch
npm run build && npm run smoke   # Durchlauf im echten Browser (braucht Playwright)
npm run build:artifact  # alles in einer Datei: dist-artifact/index.html
```

Regeln ohne Browser: `src/logic/` (alle Zahlen in `balance.ts`, Inseln in `islands.ts`). Darstellung: `src/render/`. Anzeigen: `src/ui/`. Texte: `src/texts/de.ts`.
Nach einem Umbau des Spielstands die Nummer am Ende von `GAME_KEY` in `save.ts` erhöhen.
