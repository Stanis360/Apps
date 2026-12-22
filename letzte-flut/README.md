# Letzte Flut

Kleines Survival-Spiel für den PC (Arbeitstitel). Du strandest auf einer Insel, das Meer steigt jede Nacht. Bau ein Boot, bevor nach der letzten Nacht alles unter Wasser steht. Konzept: `docs/superpowers/specs/2026-12-22-letzte-flut-design.md`.

**Stand: zwei Inseln.** Strand (drei Nächte, höchstens 13,5 Minuten) und Dschungel (vier Nächte, höchstens 18 Minuten). Jede Insel ist zufällig.

## Steuerung

| Taste | Aktion |
|---|---|
| WASD / Pfeiltasten | laufen |
| Linksklick halten | schlagen: sammeln und kämpfen (Leertaste zielt selbst) |
| 1 – 3 | Steinaxt, Spitzhacke, Speer herstellen |
| 4 – 9 | Palisade, Tor, Feuer, Boot, Steinmauer, Stachelfalle wählen, dann Linksklick |
| 0 / Q | Schleuder herstellen (ab dem Dschungel) / Stein zur Maus schießen |
| E | Kiste öffnen, Boot beladen, reparieren, ablegen |
| F | essen (Fleisch nur am Feuer) |
| Rechtsklick | Bauen abbrechen oder abreißen (halbe Kosten zurück) |
| Esc / M | Pause / Ton |

## Regeln

- **Flut:** Die helle gestrichelte Linie am Boden zeigt, wie weit das Wasser in der nächsten Nacht kommt. Links am Pegel siehst du, wie hoch du stehst.
- **Boot:** Rumpf, Mast, Segel. Für Mast und Segel braucht man Wrackteile, die nach jeder Nacht am Ufer liegen. Deshalb gelingt die Flucht frühestens am letzten Tag.
- **Krabben** greifen dich und das Boot an. Ein zerbissenes Boot hat ein Leck und muss mit 10 Holz geflickt werden.
- **Kisten:** Drei am Strand, vier im Dschungel, je zwei davon mit Bauplänen (Steinmauer, Stachelfalle), die man für immer behält.
- **Nächste Insel:** Wer entkommt, nimmt sein Werkzeug und die Baupläne mit, das Material bleibt zurück. Wer im Dschungel stirbt, beginnt ihn mit dem mitgebrachten Werkzeug neu. Der Strand beginnt immer ohne Werkzeug.
- **Dschungel:** Urwaldriesen (nur mit Steinaxt) geben Hartholz fürs Boot und die Schleuder. Dickicht versperrt Wege und gibt Fasern.
- **Spuckfrösche** halten Abstand und spucken auf dich und das Boot. Die lila Kehle warnt vorher. Mauern und Bäume fangen die Spucke ab.

## Entwickeln

```bash
npm install
npm run dev             # Spiel lokal starten
npm test                # Spielregeln testen, ein automatischer Spieler spielt je 8 Strand- und Dschungelinseln durch
npm run build && npm run smoke   # Durchlauf im echten Browser (braucht Playwright)
npm run build:artifact  # alles in einer Datei: dist-artifact/index.html
```

Regeln ohne Browser: `src/logic/` (alle Zahlen in `balance.ts`, Inseln in `islands.ts`). Darstellung: `src/render/`. Anzeigen: `src/ui/`. Texte: `src/texts/de.ts`.
Nach einem Umbau des Spielstands die Nummer am Ende von `GAME_KEY` in `save.ts` erhöhen.
