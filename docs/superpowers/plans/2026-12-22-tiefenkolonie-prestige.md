# Bauplan Prestige

Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-prestige-design.md`

1. `src/logic/prestige.ts`: Zustand, Sternenbaum, Kaufregeln, Gefahr-Faktoren, Beute, Laden/Speichern, Rückrechnung. Tests: `tests/prestige.test.ts`.
2. `factory.ts`: `beltTicks` und `machineBoost` als Werte der Fabrik. Fortschritt bleibt ganzzahlig, Spielstand-Version bleibt 7.
3. `factoryHost.ts`: Prestige laden, gutschreiben, gründen, kaufen.
4. `RunScene`, `LevelUpScene`, `layers.ts`: Gefahr, Sternenkraft, Vierte Wahl, Zweite Chance, Beute.
5. `StarTreeScene` neu, Knopf in `BaseHudScene`, Gefahr-Auswahl in `MenuScene`, Hinweis in `ResultScene` und `HudScene`.
6. Rauchtest, README, spielbare Fassung.
