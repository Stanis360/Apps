# Tiefenkolonie – Dash, Tank, Klassen-Boni, Skillbäume – Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dash für alle, eine vierte Klasse (Tank), je zwei unbegrenzte Klassen-Boni und ein dauerhafter Skillbaum je Klasse.

**Architecture:**
- Regeln liegen rein in `src/logic/`:
  - `dash.ts`
  - `stats.ts`: Rüstung, Wucht, Schadensberechnung
  - `upgrades.ts`: neue Klassen-Boni
  - `skills.ts`: Bäume, Punkte, Anwenden
  - `progressSave.ts`: Klassen-Fortschritt speichern
- Den Klassen-Fortschritt hält der `FactoryHost` neben der Fabrik und speichert ihn unter einem eigenen Schlüssel. Er wird zusammen gespeichert und zusammen zurückgesetzt.
- Szenen: `RunScene` (Dash, Kampfwerte), `HudScene` (Dash-Ring), `MenuScene` (4 Karten, Skillbaum-Knopf), neue `SkillTreeScene`, `ResultScene` (Klassen-Erfahrung).

**Tech Stack:** Phaser 4.3, TypeScript 7, Vitest 5, Playwright.

**Spec:** `docs/superpowers/specs/2026-12-21-tiefenkolonie-klassen-design.md`

## Global Constraints

- Alle Zahlen aus dem Konzept stehen in `BALANCE`.
- Dash:
  - Leertaste, 6000 ms Abklingzeit, 170 px in 150 ms.
  - Während des Dashs unverwundbar.
  - Wände halten ihn auf.
- Rüstung:
  - Schaden × (1 − Rüstung), Rüstung höchstens 0,75.
  - Tank: 180 Leben, 0,30 Rüstung, Tempo 175, Schaden ×0,9.
  - Wucht: +1 % Schaden je 5 maximale Leben über 100 (nur Tank).
- Klassen-Boni haben keine Obergrenze (`maxStacks: Infinity`). Werte laut Konzept-Tabelle.
- Skillbaum:
  - 6 Fähigkeiten je Klasse. Reihe 1 kostet 1 Punkt, Reihe 2 kostet 2, Reihe 3 kostet 3.
  - Reihe n braucht mindestens eine gekaufte Fähigkeit aus Reihe n−1.
  - 1 Skillpunkt je 5 Klassen-Erfahrung.
  - Klassen-Erfahrung je Einsatz = erreichtes Level − 1, bei Tod halbiert (abgerundet).
- „Spielstand zurücksetzen“ löscht auch den Klassen-Fortschritt.
- Alle Texte in `src/texts/de.ts`.

## Review Focus

- **Dash in eine Wand oder Ecke** → bleibt an der Wand, steckt nicht fest (Rauchtest Task 2).
- **Unbegrenzte Boni sehr oft gewählt** (z. B. 30× Kugelhagel) → kein Einbruch der Bildrate durch unbegrenzt viele Kugeln (Obergrenze Kugeln pro Schuss: 15, Drohnen: 12; Test Task 3).
- **Skill kaufen ohne Punkte oder ohne Vorgänger; Zurückholen** → abgelehnt bzw. alle Punkte zurück (Test Task 4).
- **Kaputter Klassen-Spielstand** → frischer Fortschritt, kein Absturz (Test Task 4).
- **Klassen-Erfahrung doppelt** → genau einmal je Einsatz (wie Kristallerz, `creditRun`) (Test Task 4).

---

### Task 1: Logik – Dash, Rüstung, Tank-Werte

**Files:**
- Create: `src/logic/dash.ts`
- Modify: `src/logic/balance.ts`, `src/logic/stats.ts`
- Test: `tests/dash.test.ts`, `tests/classes.test.ts`

**Interfaces:**
- `class Dash`:
  - `constructor(cooldownMs: number, durationMs: number)`
  - `tryStart(dx: number, dy: number): boolean` (bei (0,0) gilt die zuletzt gemerkte Richtung)
  - `remember(dx, dy)`
  - `update(dtMs)`
  - `active: boolean`, `ready: boolean`, `readyFrac: number` (0..1), `dir: {x, y}` (Einheitsvektor)
- `ClassId` + `'tank'`; `CLASSES` mit 4 Einträgen.
- `PlayerStats` neu:
  - `armor`, `mightPerHp: boolean`, `pierce`, `multishot`, `thorns`, `thornsMult`, `grenadeCount`
  - `grenadeRadiusMult`, `grenadeRangeMult`, `turretFireRateMult`, `turretHpMult`, `turretRegen`
  - `dashCooldownMult`, `dashKnock`, `adrenaline`, `lowHpArmor`, `oreXp`
- `weaponDamageMult(s: PlayerStats): number` (damageMult × Wucht)
- `damageTaken(s: PlayerStats, raw: number, hpFrac: number): number`

- [ ] Tests rot → grün:
  - Dash: Abklingzeit, Dauer, Richtung, Stillstand.
  - Tank-Startwerte.
  - Rüstung 0,3 → 70 % Schaden; Deckel 0,75.
  - Unbeugsam unter 30 % Leben.
  - Wucht bei 180 Leben = ×1,16 × 0,9.
  - Die anderen Klassen sind unverändert.

### Task 2: Einsatz – Dash, Rüstung, Tank spielbar

**Files:** `src/scenes/RunScene.ts`, `HudScene.ts`, `MenuScene.ts` (4 Karten, Taste 4), `BootScene.ts` (Tank-Textur), `texts/de.ts`, `debug.ts`, `tests/e2e/smoke.mjs`

- [ ] Rauchtest rot → grün:
  - Tank über Taste 4: 180 Leben.
  - Leertaste: Position springt um mindestens 100 px; `dashReady` ist danach false und nach 6 s wieder true.
  - Dash gegen die Wand: Spieler bleibt auf Boden (`mapInfo`-Feld unter dem Spieler ist Boden).
  - Konsole ohne Fehler.

### Task 3: Klassen-Boni

**Files:** `src/logic/upgrades.ts`, `src/scenes/RunScene.ts`, `texts/de.ts`; Test `tests/upgrades.test.ts`

- [ ] Tests rot → grün:
  - Jede Klasse bekommt genau ihre zwei neuen Boni im Pool (Tank: keine Geschütz- oder Granaten-Boni).
  - `maxStacks` ist Infinity.
  - Nach 50 Stapeln erscheinen die Boni weiter im Angebot.
  - `applyUpgrade`-Werte laut Tabelle; Koloss-Rüstung wird bei 0,75 gedeckelt.
  - `shotsPerVolley(stats)` ist höchstens 15, `droneCount(stats)` höchstens 12.
- [ ] Umsetzen im Einsatz:
  - Durchschlag (Kugel trifft n+1 Gegner)
  - Kugelhagel (Fächer, 70 %)
  - Schwarm
  - Überladung
  - Splittergranate (Ziele um den Zielpunkt)
  - Sprengmeister
  - Dornenpanzer (alle 500 ms Schaden an berührende Gegner)
  - Koloss

### Task 4: Skillbäume (Logik und Speichern)

**Files:** Create `src/logic/skills.ts`, `src/logic/progressSave.ts`; modify `src/logic/factoryHost.ts`; Tests `tests/skills.test.ts`, `tests/factoryHost.test.ts`

**Interfaces:**
- `SkillId`; `SKILLS: Record<ClassId, { id: SkillId; row: 1 | 2 | 3; cost: number }[]>`
- `interface ClassProgress { xp: Record<ClassId, number>; bought: Record<ClassId, SkillId[]> }`, `emptyProgress()`
- `skillPoints(p, c)`, `freePoints(p, c)`, `canBuy(p, c, id)`, `buy(p, c, id): boolean`, `refund(p, c)`
- `applySkills(stats, c, bought): PlayerStats`
- `runClassXp(level, outcome): number`
- `progressSave`: `PROGRESS_KEY = 'tiefenkolonie.klassen'`, `loadProgress(storage): ClassProgress` (kaputt → leer), `writeProgress(storage, p)`
- `FactoryHost`:
  - `progress: ClassProgress`
  - `creditRun(runId, crystal, classXp?: { classId, xp })`
  - `save()` speichert beides, `reset()` setzt beides zurück

- [ ] Tests rot → grün:
  - Punkte bei 0/4/5/14 Erfahrung.
  - Kaufen: Reihe 1 ok; Reihe 2 ohne Reihe 1 abgelehnt; ohne Punkte abgelehnt; doppelt abgelehnt.
  - Zurückholen gibt alle Punkte zurück.
  - Jede Fähigkeit wirkt laut Tabelle.
  - Klassen-Erfahrung: Level 12 → 11; Tod → 5.
  - Laden: kaputt → leer; gültig → gleich.
  - Doppelte Gutschrift → einmal.
  - Reset leert den Fortschritt.

### Task 5: Skillbaum-Bildschirm und Anbindung

**Files:** Create `src/scenes/SkillTreeScene.ts`; modify `MenuScene.ts` (Knopf und Taste K), `ResultScene.ts` (Zeile „+n Klassen-Erfahrung“), `RunScene.ts` (`applySkills` beim Start; Startdrohnen und Start-Boni), `main.ts`, `texts/de.ts`, `debug.ts`, Rauchtest

- [ ] Rauchtest rot → grün:
  - Mit 5 Erfahrung für den Ingenieur (`__tk.progress.give('ingenieur', 5)`) in der Klassenwahl: Taste 2, Taste K → Skillbaum.
  - Klick auf „Startdrohne“ → gekauft, 0 freie Punkte.
  - Esc → zurück. Einsatz als Ingenieur → `drones === 1` von Anfang an.
  - Nach dem Ergebnis ist die Klassen-Erfahrung gestiegen.
  - Bildschirmfoto des Baums ansehen.

### Task 6: README, Schlussprüfung, Version zum Ausprobieren
