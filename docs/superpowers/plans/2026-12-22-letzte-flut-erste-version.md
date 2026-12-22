# Letzte Flut, erste Version: Bauplan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans.

**Goal:** Eine Insel von Strandung bis Abfahrt spielbar im Browser.
**Architecture:** Reine Spielregeln in `letzte-flut/src/logic/` (Zustand als JSON, `update(game, input, dt)`), Darstellung in `src/render/`, Anzeigen als HTML in `src/ui/`.
**Tech Stack:** TypeScript, Vite, Vitest, Canvas 2D, Web Audio, Playwright für den Durchlauf.
**Spec:** `docs/superpowers/specs/2026-12-22-letzte-flut-design.md`

## Global Constraints
- Alle Texte Deutsch, in `src/texts/de.ts`. Alle Zahlen in `src/logic/balance.ts` und `islands.ts`.
- `tiefenkolonie/` und andere Branches bleiben unberührt.

## Review Focus
- Wasser schließt den Spieler ein: Er kann schwimmen, verliert dabei Leben (sim.test).
- Mauer auf sich selbst, eine Krabbe oder ins Wasser setzen: wird abgelehnt (build.test).
- Insel ohne genug Material: Test über 30 Seeds (island.test).
- Boot wird zerstört: Baufortschritt des aktuellen Teils weg, Boot bleibt (sim.test).
- Defekter oder alter Spielstand: neues Spiel statt Absturz (save.test).

## Tasks
- [x] 1 Insel: `makeIsland(def, seed)` mit Höhen, Objekten, Kisten, Startplatz.
- [x] 2 Zustand und Regeln: `newGame`, `update`, `seaLevel`, Hunger, Sammeln, Kampf.
- [x] 3 Bauen: `canPlace`, `place`, `craft`, `interact`, `demolish`.
- [x] 4 Krabben: `flowField` mit Mauern als teurem Weg, Angriff, Rückzug am Morgen.
- [x] 5 Automatischer Spieler schafft die Insel auf mehreren Seeds (`bot.test`).
- [x] 6 Darstellung: Gelände, Wasser, Figuren, Nachtlicht.
- [x] 7 Anzeigen, Eingabe, Ton, Menü, Pause, Ende.
- [x] 8 Browser-Durchlauf, README, Veröffentlichung als privater Link.
