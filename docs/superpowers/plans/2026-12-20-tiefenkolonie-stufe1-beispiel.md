# Tiefenkolonie – Stufe 1, erstes spielbares Beispiel – Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ein im Browser spielbarer Survivors-Einsatz: eine Klasse (Soldat), eine Höhlen-Schicht, zwei Gegnertypen plus Boss, Level-ups, Geschütze, Erzadern und Flucht per Aufzug.

**Architecture:** Alle Spielregeln (Karte, Spawner, XP, Upgrades, Beute, Geschütz-Regeln) liegen als reine TypeScript-Module ohne Phaser in `src/logic/` und werden mit Vitest getestet. Die Phaser-Szenen in `src/scenes/` zeichnen nur, lesen Eingaben und rufen die Logik auf. Grafik sind zur Laufzeit erzeugte bunte Platzhalter-Formen; alle Texte liegen in `src/texts/de.ts`.

**Tech Stack:** Phaser 4.3, TypeScript 7, Vite 8, Vitest 5, Playwright (vorinstalliert, über `require('playwright')`) für einen Rauchtest.

**Spec:** `docs/superpowers/specs/2026-12-20-tiefenkolonie-design.md`

## Global Constraints

- Alles liegt im eigenen Ordner `tiefenkolonie/` im Repository; nichts außerhalb wird geändert (außer `README.md`, Task 9).
- Sprache im Spiel: Deutsch. **Kein Text im Code der Szenen**: jeder sichtbare Text kommt aus `src/texts/de.ts`.
- Stil: bunt und comic-haft, klare Farben, gut lesbar auch bei vielen Gegnern. Keine Grafik oder Namen aus bestehenden Spielen.
- Keine normale Munition: Waffen schießen automatisch und unbegrenzt.
- Ein Lauf dauert **10 Minuten**, danach kommt der **Boss**.
- Höhlenkarte begrenzt, unregelmäßig, **3–4 Bildschirme** groß, mit Säulen und Engstellen.
- Standardmäßig **3 Geschütze** pro Lauf (Spezifikation: 2–3).
- Tod: Man verliert einen Teil der Beute (hier: **50 %**). Flucht per Aufzug: volle Beute.
- `vite build` mit `base: './'`, damit `dist/` als statischer Ordner überall läuft.
- URL-Parameter `?schnell=1` verkürzt den Lauf auf 60 s (Boss nach 60 s) zum Testen; `?test=1` stellt `window.__tk` für den Rauchtest bereit.

## Review Focus

- **Gegner erscheinen in Wänden oder direkt auf dem Spieler** → Spawn nur auf Bodenfeldern mit Mindestabstand 400 px zum Spieler (Test in Task 2).
- **Viele Level-ups auf einmal** (großer XP-Gewinn) → jedes Level bringt eine eigene Auswahl, keins geht verloren (Test in Task 3, Warteschlange in Task 7).
- **Zu viele Gegner, Ruckeln** → höchstens 300 lebende Gegner, der Spawner hält sich daran (Test in Task 4).
- **Geschütz in die Wand oder über das Limit setzen** → wird abgelehnt, Hinweis erscheint (Test in Task 5).
- **Tab gewechselt oder Fenster verkleinert** → Spiel pausiert beim Verlassen des Tabs, skaliert mit `Scale.FIT` (Rauchtest in Task 8 prüft Pause per `Esc`).

---

### Task 1: Projektgerüst, Zufall und Werte

**Files:**
- Create: `tiefenkolonie/package.json`, `tiefenkolonie/tsconfig.json`, `tiefenkolonie/vite.config.ts`, `tiefenkolonie/index.html`, `tiefenkolonie/.gitignore` (`node_modules`, `dist`)
- Create: `tiefenkolonie/src/main.ts` (leeres Phaser-Spiel, 1280×720, `Scale.FIT`, `pixelArt: false`, Hintergrund `#1b1230`)
- Create: `tiefenkolonie/src/logic/rng.ts`, `tiefenkolonie/src/logic/balance.ts`, `tiefenkolonie/src/texts/de.ts`
- Test: `tiefenkolonie/tests/rng.test.ts`

**Interfaces:**
- Produces: `createRng(seed: number): () => number` (mulberry32, Werte in `[0,1)`); `pick<T>(rng, items: T[]): T`; `BALANCE` (const-Objekt mit allen Zahlen unten); `T` (const-Objekt mit allen Texten); `isFastMode(search: string): boolean`; `runLengthSec(fast: boolean): number` (600 bzw. 60).

Werte in `BALANCE` (Startwerte, dürfen beim Feinschliff geändert werden):
- Spieler: `hp 100`, `speed 200` px/s, `pickupRadius 60`
- Hauptwaffe „Bohrgewehr“: `damage 10`, `intervalMs 500`, `range 420`, `projectileSpeed 650`
- Schwärmer: `hp 12`, `speed 115`, `contactDps 8`, `xp 1`
- Säure-Spucker: `hp 30`, `speed 65`, `keepDistance 260`, `shotIntervalMs 2500`, `shotDamage 10`, `shotSpeed 260`, `xp 3`
- Brutmutter (Boss): `hp 3000`, `speed 70`, `contactDps 25`, `burstIntervalMs 3000`, `burstCount 12`, `shotDamage 12`, `oreDrop 25`
- Geschütz: `max 3`, `damage 8`, `intervalMs 400`, `range 300`, `hp 80`
- Erzader: `mineSeconds 2`, `orePerVein 5`, `mineRange 48`
- Aufzug: `extractSeconds 3`
- Spawner: `maxAlive 300`, `minSpawnDistance 400`
- Beute bei Tod: `deathKeepRatio 0.5`

- [ ] **Step 1:** In `tiefenkolonie/` `npm init`, installieren: `phaser@4.3.0`; dev: `typescript vite vitest`. Scripts: `dev` (`vite`), `build` (`vite build`), `test` (`vitest run`), `smoke` (`node tests/e2e/smoke.mjs`).
- [ ] **Step 2: Failing test** `tests/rng.test.ts`:
```ts
test('gleicher Seed, gleiche Folge', () => {
  const a = createRng(42), b = createRng(42);
  expect([a(), a(), a()]).toEqual([b(), b(), b()]);
});
test('Werte liegen in [0,1)', () => {
  const r = createRng(1);
  for (let i = 0; i < 1000; i++) { const v = r(); expect(v).toBeGreaterThanOrEqual(0); expect(v).toBeLessThan(1); }
});
test('Lauflänge', () => {
  expect(runLengthSec(false)).toBe(600);
  expect(runLengthSec(true)).toBe(60);
  expect(isFastMode('?schnell=1')).toBe(true);
  expect(isFastMode('')).toBe(false);
});
```
- [ ] **Step 3:** `npm test` → FAIL (Module fehlen).
- [ ] **Step 4:** `rng.ts`, `balance.ts`, `de.ts` (zunächst mit `title: 'Tiefenkolonie'`) umsetzen.
- [ ] **Step 5:** `npm test` → PASS; `npm run build` → erzeugt `dist/index.html` ohne Fehler.
- [ ] **Step 6:** Commit `tiefenkolonie: Projektgerüst, Zufall und Werte`.

### Task 2: Höhlenkarte

**Files:**
- Create: `tiefenkolonie/src/logic/cave.ts`, `tiefenkolonie/src/logic/caveLayout.ts`
- Test: `tiefenkolonie/tests/cave.test.ts`

**Interfaces:**
- Consumes: `createRng`, `BALANCE.spawner.minSpawnDistance`
- Produces:
  - `TILE = 32`
  - `type Tile = 'wall' | 'floor'`; `type TilePos = { x: number; y: number }`
  - `interface CaveMap { width: number; height: number; tiles: Tile[][]; playerStart: TilePos; elevator: TilePos; oreVeins: TilePos[] }` (`tiles[y][x]`)
  - `parseCave(rows: string[]): CaveMap` – Zeichen: `#` Wand, `.` Boden, `@` Start, `A` Aufzug, `E` Erzader (alle außer `#` sind Boden). Wirft einen Fehler, wenn Zeilen ungleich lang sind oder `@`/`A` nicht genau einmal vorkommen.
  - `isFloor(map, x, y): boolean` (außerhalb → `false`)
  - `allFloorConnected(map): boolean` (Flood-Fill, 4er-Nachbarschaft)
  - `pickSpawnTile(map, rng, avoidPx: {x:number;y:number}, minDistPx: number): TilePos | null` (Boden, Mittelpunkt mindestens `minDistPx` entfernt; `null` nach 200 Fehlversuchen)
  - `CAVE_1: string[]` – handgebaute Höhle **64×44 Felder** (2048×1408 px ≈ 3,1 Bildschirme), Rand komplett Wand, unregelmäßige Außenform, mindestens 6 Säulen und 2 Engstellen (3–4 Felder breit), 6 Erzadern, Aufzug nahe dem Start.

- [ ] **Step 1: Failing tests** in `cave.test.ts`:
  - `parseCave(['#####','#@.A#','#.E.#','#####'])` → `width 5`, `height 4`, `playerStart {x:1,y:1}`, `elevator {x:3,y:1}`, `oreVeins [{x:2,y:2}]`, `isFloor(m,2,2) === true`, `isFloor(m,0,0) === false`, `isFloor(m,-1,0) === false`.
  - `parseCave` wirft bei zwei `@` und bei ungleich langen Zeilen.
  - `allFloorConnected` → `false` für `['#####','#@#A#','#####']`.
  - `CAVE_1`: 44 Zeilen à 64 Zeichen, `allFloorConnected === true`, `oreVeins.length === 6`, alle Randfelder Wand.
  - `pickSpawnTile(CAVE_1-Karte, createRng(7), spielerPx, 400)` 500-mal: jedes Ergebnis ist Boden und mindestens 400 px vom Spieler entfernt.
- [ ] **Step 2:** `npm test` → FAIL.
- [ ] **Step 3:** `cave.ts` und `caveLayout.ts` umsetzen.
- [ ] **Step 4:** `npm test` → PASS.
- [ ] **Step 5:** Commit `tiefenkolonie: Höhlenkarte`.

### Task 3: Spielerwerte, Erfahrung, Level-up-Auswahl

**Files:**
- Create: `tiefenkolonie/src/logic/stats.ts`, `tiefenkolonie/src/logic/xp.ts`, `tiefenkolonie/src/logic/upgrades.ts`
- Modify: `tiefenkolonie/src/texts/de.ts` (Namen und Beschreibungen der Upgrades)
- Test: `tiefenkolonie/tests/xp.test.ts`, `tiefenkolonie/tests/upgrades.test.ts`

**Interfaces:**
- Produces:
  - `interface PlayerStats { maxHp; speed; damageMult; fireRateMult; pickupRadius; turretMax; turretDamageMult; orbitLasers; drones }` (alles `number`)
  - `baseStats(): PlayerStats` (Soldat; aus `BALANCE`, Multiplikatoren 1, `turretMax 3`, `orbitLasers 0`, `drones 0`)
  - `xpForLevel(level: number): number` = `5 + 4 * (level - 1)` (XP von Level `level` auf `level+1`)
  - `class XpTracker { level = 1; xp = 0; add(amount: number): number }` – gibt die Anzahl gewonnener Level zurück, Restpunkte bleiben erhalten
  - `type UpgradeId = 'schaden' | 'feuerrate' | 'tempo' | 'leben' | 'magnet' | 'kreiselLaser' | 'drohne' | 'geschuetzMehr' | 'geschuetzSchaden'`
  - `UPGRADES: Record<UpgradeId, { maxStacks: number }>` – `kreiselLaser 3`, `drohne 2`, `geschuetzMehr 2`, Rest `5`
  - `rollChoices(rng, owned: Partial<Record<UpgradeId, number>>, count = 3): UpgradeId[]` – verschiedene IDs, keine ausgereizten; weniger als `count`, wenn nicht genug übrig
  - `applyUpgrade(stats: PlayerStats, id: UpgradeId): PlayerStats` – neue Kopie: `schaden` `damageMult +0.2`, `feuerrate` `fireRateMult +0.15`, `tempo` `speed +20`, `leben` `maxHp +20`, `magnet` `pickupRadius +30`, `kreiselLaser` `orbitLasers +1`, `drohne` `drones +1`, `geschuetzMehr` `turretMax +1`, `geschuetzSchaden` `turretDamageMult +0.25`

- [ ] **Step 1: Failing tests:**
  - `xpForLevel(1) === 5`, `xpForLevel(3) === 13`.
  - `new XpTracker().add(4)` → `0`; danach `add(1)` → `1`, `level 2`, `xp 0`.
  - **Mehrere Level auf einmal:** `add(5 + 9 + 13 + 2)` von Level 1 → gibt `3` zurück, `level 4`, `xp 2`.
  - `rollChoices` liefert 3 verschiedene IDs; mit `owned = { kreiselLaser: 3, drohne: 2, geschuetzMehr: 2 }` kommen diese nie vor (200 Würfe); wenn alle außer zwei ausgereizt sind → Länge 2.
  - `applyUpgrade(baseStats(), 'geschuetzMehr').turretMax === 4` und `baseStats()` bleibt unverändert.
- [ ] **Step 2:** `npm test` → FAIL.
- [ ] **Step 3:** Module umsetzen.
- [ ] **Step 4:** `npm test` → PASS.
- [ ] **Step 5:** Commit `tiefenkolonie: Werte, Erfahrung, Level-ups`.

### Task 4: Gegner-Spawner und Zielwahl

**Files:**
- Create: `tiefenkolonie/src/logic/spawner.ts`, `tiefenkolonie/src/logic/targeting.ts`
- Test: `tiefenkolonie/tests/spawner.test.ts`, `tiefenkolonie/tests/targeting.test.ts`

**Interfaces:**
- Consumes: `createRng`, `pick`, `BALANCE.spawner`
- Produces:
  - `type EnemyKind = 'schwaermer' | 'spucker' | 'boss'`
  - `waveAt(tSec: number, runSec: number): { intervalMs: number; perSpawn: number; spuckerChance: number }` – Zeit wird relativ zu `runSec` gerechnet (`p = tSec / runSec`): `intervalMs` von 1200 linear auf 400, `perSpawn` von 3 linear auf 10 (gerundet), `spuckerChance` 0 bis `p = 0.3`, dann linear bis 0.35
  - `class Spawner { constructor(rng, runSec: number); update(dtMs: number, tSec: number, aliveCount: number): EnemyKind[] }` – gibt pro fälligem Intervall `perSpawn` Gegner zurück, nie so viele, dass `aliveCount + Ergebnis > maxAlive`; gibt genau einmal `'boss'` zurück, sobald `tSec >= runSec` (der Boss zählt nicht gegen das Limit); nach dem Boss weiter normale Gegner
  - `nearest<T extends {x:number;y:number}>(from: {x:number;y:number}, list: T[], range: number): T | null`

- [ ] **Step 1: Failing tests:**
  - `waveAt(0, 600)` → `{ intervalMs: 1200, perSpawn: 3, spuckerChance: 0 }`; `waveAt(600, 600).intervalMs === 400`, `.perSpawn === 10`.
  - Spawner, 600 s in Schritten von 16 ms simuliert mit `aliveCount = 0` → genau ein `'boss'`, erst bei `tSec >= 600`.
  - **Limit:** `update(5000, 300, 295)` liefert höchstens 5 Nicht-Boss-Gegner; `update(5000, 300, 300)` liefert `[]`.
  - Vor `p = 0.3` nie `'spucker'`.
  - `nearest({x:0,y:0}, [{x:100,y:0},{x:50,y:0},{x:500,y:0}], 300)` → `{x:50,y:0}`; mit `range 10` → `null`; leere Liste → `null`.
- [ ] **Step 2:** `npm test` → FAIL.
- [ ] **Step 3:** Module umsetzen.
- [ ] **Step 4:** `npm test` → PASS.
- [ ] **Step 5:** Commit `tiefenkolonie: Spawner und Zielwahl`.

### Task 5: Geschütz-Regeln, Erzabbau, Beute

**Files:**
- Create: `tiefenkolonie/src/logic/turrets.ts`, `tiefenkolonie/src/logic/loot.ts`
- Test: `tiefenkolonie/tests/turrets.test.ts`, `tiefenkolonie/tests/loot.test.ts`

**Interfaces:**
- Consumes: `CaveMap`, `isFloor`, `TILE`, `BALANCE`
- Produces:
  - `type PlaceResult = 'ok' | 'wand' | 'limit' | 'belegt'`
  - `canPlaceTurret(map, tile: TilePos, placed: TilePos[], max: number): PlaceResult` – `wand` wenn kein Boden, `limit` wenn `placed.length >= max`, `belegt` wenn ein Geschütz auf demselben Feld steht
  - `class MiningProgress { update(dtSec: number, playerMoving: boolean, inRange: boolean): boolean }` – zählt nur, wenn stillstehend und in Reichweite; Bewegen setzt auf 0 zurück; gibt einmal `true` zurück, wenn `mineSeconds` erreicht ist
  - `class ExtractProgress { update(dtSec: number, onElevator: boolean): boolean }` – wie oben mit `extractSeconds`, Verlassen setzt zurück
  - `lootAfterDeath(ore: number): number` = `Math.floor(ore * deathKeepRatio)`; `lootAfterExtract(ore: number): number` = `ore`

- [ ] **Step 1: Failing tests:**
  - `canPlaceTurret` → `'wand'` auf `#`, `'limit'` bei 3 gesetzten und `max 3`, `'belegt'` auf gleichem Feld, sonst `'ok'`.
  - `MiningProgress`: 1,5 s stehen, dann 0,1 s bewegen, dann 1,5 s stehen → noch kein `true`; weitere 0,5 s → `true`, danach nie wieder `true`.
  - `ExtractProgress`: 3 s auf dem Aufzug → `true`; 2 s, runter, 2 s → kein `true`.
  - `lootAfterDeath(25) === 12`, `lootAfterDeath(0) === 0`, `lootAfterExtract(25) === 25`.
- [ ] **Step 2:** `npm test` → FAIL.
- [ ] **Step 3:** Module umsetzen.
- [ ] **Step 4:** `npm test` → PASS.
- [ ] **Step 5:** Commit `tiefenkolonie: Geschütz-Regeln, Erzabbau, Beute`.

### Task 6: Spielbare Höhle – Bewegung, Hauptwaffe, Gegner

**Files:**
- Create: `tiefenkolonie/src/scenes/BootScene.ts` (erzeugt alle Platzhalter-Texturen per `Graphics.generateTexture`: Spieler grüner Kreis mit Helm-Streifen, Schwärmer kleines orangenes Dreieck, Spucker lila Kreis mit Auge, Boss großer roter Kreis mit Zacken, Geschoss gelb, Säure grün, XP-Kristall türkis, Erzader blau mit Glanz, Aufzug graues Quadrat mit Pfeil, Wand dunkelviolett, Boden braun-violett)
- Create: `tiefenkolonie/src/scenes/MenuScene.ts` (Titel, Klasse „Soldat“ mit Kurzbeschreibung, Taste/Klick „Einsatz starten“)
- Create: `tiefenkolonie/src/scenes/RunScene.ts`, `tiefenkolonie/src/scenes/ResultScene.ts`
- Create: `tiefenkolonie/src/debug.ts` (`installTestHook(game)` nur bei `?test=1`: `window.__tk = { state(): { scene: string; hp: number; level: number; enemies: number; timeSec: number; ore: number; turrets: number; paused: boolean; bossHp: number } }`, `bossHp` 0 solange kein Boss da ist)
- Modify: `tiefenkolonie/src/main.ts`, `tiefenkolonie/src/texts/de.ts`
- Test: `tiefenkolonie/tests/e2e/smoke.mjs`

**Interfaces:**
- Consumes: Tasks 1–5.
- Produces: `RunScene` hält den Zustand `{ stats: PlayerStats; hp: number; xp: XpTracker; ore: number; owned: Partial<Record<UpgradeId, number>>; timeSec: number; kills: number }` und sendet Events über `this.events`: `'hud'` (jeden Frame mit diesem Zustand), `'levelup'` (Anzahl Level). `ResultScene` erwartet Daten `{ outcome: 'flucht' | 'tod' | 'sieg'; ore: number; timeSec: number; kills: number; level: number }`.

Verhalten:
- Karte aus `CAVE_1`, Wände als statische Physik-Körper (Arcade Physics), Kamera folgt dem Spieler, begrenzt auf die Karte.
- Bewegung: WASD und Pfeiltasten, diagonal normalisiert.
- Bohrgewehr schießt alle `intervalMs / fireRateMult` auf den nächsten Gegner in `range` (`nearest`); Geschosse verschwinden an Wänden.
- Gegner über `Spawner` an `pickSpawnTile`-Feldern; Schwärmer laufen direkt auf den Spieler zu, Spucker halten `keepDistance` und schießen Säure. Gegner kollidieren mit Wänden.
- Tote Gegner lassen XP-Kristalle fallen; Kristalle im `pickupRadius` fliegen zum Spieler.
- HP 0 → `ResultScene` mit `outcome 'tod'` und `lootAfterDeath(ore)`.

- [ ] **Step 1: Rauchtest schreiben** `tests/e2e/smoke.mjs` (Node, `require('playwright')` über `createRequire`): startet `vite preview` auf Port 4173 nach `npm run build`, öffnet `/?test=1&schnell=1`, sammelt Konsolenfehler, drückt `Enter` im Menü, wartet 5 s, prüft `__tk.state().scene === 'run'`, `timeSec >= 4`, `enemies > 0`, keine Konsolenfehler; speichert `tests/e2e/smoke.png`; Exit-Code 1 bei Fehler.
- [ ] **Step 2:** `npm run smoke` → FAIL.
- [ ] **Step 3:** Szenen umsetzen.
- [ ] **Step 4:** `npm test && npm run smoke` → PASS; Screenshot ansehen: Höhle, Spieler, Gegner, Geschosse sind erkennbar.
- [ ] **Step 5:** Commit `tiefenkolonie: spielbare Höhle mit Gegnern` (Screenshot nicht committen, in `.gitignore`).

### Task 7: Level-up-Auswahl, Anzeige, Zusatzwaffen, Geschütze

**Files:**
- Create: `tiefenkolonie/src/scenes/HudScene.ts` (läuft parallel: Lebensbalken, XP-Balken mit Level, Uhr `mm:ss` bis zum Boss, Erz-Zähler, freie Geschütze `x/max`, kurze Hinweise wie „Hier kann kein Geschütz stehen“)
- Create: `tiefenkolonie/src/scenes/LevelUpScene.ts` (Overlay, pausiert `RunScene`, zeigt 3 Karten aus `rollChoices`, Auswahl per Klick oder Taste 1–3)
- Modify: `tiefenkolonie/src/scenes/RunScene.ts`, `tiefenkolonie/src/texts/de.ts`, `tiefenkolonie/tests/e2e/smoke.mjs`

Verhalten:
- `'levelup'` mit `n` Leveln → `n` Auswahlen **nacheinander**, keine geht verloren; erst danach läuft das Spiel weiter.
- **Kreisel-Laser:** pro Stufe ein Laser-Kugel, die im Radius 90 px um den Spieler kreist und Gegner bei Berührung trifft (15 Schaden, je Gegner höchstens alle 300 ms).
- **Drohne:** pro Stufe eine Drohne, die dem Spieler folgt und alle 800 ms auf den nächsten Gegner im Umkreis von 300 px schießt (6 Schaden).
- **Geschütz setzen:** Taste `T` setzt ein Geschütz auf das Feld des Spielers (`canPlaceTurret` mit `stats.turretMax`); bei Ablehnung Hinweis in der Anzeige. Geschütze schießen auf den nächsten Gegner in `range`, Schaden `damage * turretDamageMult`, haben `hp 80`, Gegner bei Berührung beschädigen sie, zerstört → verschwindet und der Platz bleibt verbraucht.

- [ ] **Step 1:** Rauchtest erweitern: im Lauf `__tk` um `grantXp(n)` ergänzen (nur bei `?test=1`); `grantXp(40)` → `LevelUpScene` aktiv, dreimal `1` drücken → zurück in `run`, `level >= 4`. `T` drücken → `turrets === 1`.
- [ ] **Step 2:** `npm run smoke` → FAIL.
- [ ] **Step 3:** Umsetzen.
- [ ] **Step 4:** `npm test && npm run smoke` → PASS; Screenshot zeigt Anzeige und Geschütz.
- [ ] **Step 5:** Commit `tiefenkolonie: Level-ups, Anzeige, Zusatzwaffen, Geschütze`.

### Task 8: Erzadern, Aufzug, Boss, Pause, Ergebnis

**Files:**
- Modify: `tiefenkolonie/src/scenes/RunScene.ts`, `tiefenkolonie/src/scenes/HudScene.ts`, `tiefenkolonie/src/scenes/ResultScene.ts`, `tiefenkolonie/src/texts/de.ts`, `tiefenkolonie/tests/e2e/smoke.mjs`

Verhalten:
- **Erzader:** Spieler steht still innerhalb `mineRange` → Fortschrittsring (`MiningProgress`), danach `+orePerVein` Erz, Ader wird abgebaut (verschwindet).
- **Aufzug:** auf dem Aufzug stehen → Ring (`ExtractProgress`), danach `ResultScene` mit `outcome 'flucht'` und voller Beute.
- **Boss** erscheint bei `runLengthSec`: läuft auf den Spieler zu, feuert alle `burstIntervalMs` `burstCount` Säure-Geschosse ringförmig, Lebensbalken oben in der Anzeige. Besiegt → `oreDrop` Erz und `ResultScene` mit `outcome 'sieg'`.
- **Pause:** `Esc` oder Tab verlassen (`visibilitychange`/`blur`) pausiert `RunScene` mit Overlay „Pause – Esc zum Weiterspielen“.
- **Ergebnis:** Titel je Ausgang („Geflüchtet“, „Gefallen – die Hälfte der Beute ist verloren“, „Schicht erobert“), Erz, Zeit, Kills, Level; „Neuer Einsatz“ → `MenuScene`.

- [ ] **Step 1:** Rauchtest erweitern: `__tk.teleport(tileX, tileY)` (nur `?test=1`); auf Aufzug teleportieren, 3,5 s warten → `scene === 'result'`. Neuer Lauf, `Esc` → `paused === true`, `Esc` → `false`. Neuer Lauf mit `schnell=1`, 61 s warten (Spieler per `__tk.setInvincible(true)` unverwundbar) → `__tk.state().bossHp > 0`.
- [ ] **Step 2:** `npm run smoke` → FAIL.
- [ ] **Step 3:** Umsetzen.
- [ ] **Step 4:** `npm test && npm run smoke` → PASS; Screenshot mit Boss ansehen.
- [ ] **Step 5:** Commit `tiefenkolonie: Erz, Aufzug, Boss, Pause, Ergebnis`.

### Task 9: Bauen, Kurzanleitung, Link

**Files:**
- Create: `tiefenkolonie/README.md` (Steuerung, `npm install`, `npm run dev`, `npm test`, `npm run smoke`, `npm run build`)
- Modify: `README.md` im Repository (Tiefenkolonie unter den Apps eintragen)

- [ ] **Step 1:** `npm test && npm run smoke && npm run build` → alles grün, `dist/` vorhanden.
- [ ] **Step 2:** Selbst einen vollen Lauf im `schnell`-Modus per Playwright mit Screenshots durchspielen und Auffälligkeiten (unlesbar, zu schwer, Fehler) beheben.
- [ ] **Step 3:** Commit `tiefenkolonie: Anleitung`.
- [ ] **Step 4:** `dist/` als privates Artefakt veröffentlichen (`publish_files`, Titel „Tiefenkolonie – Beispiel“) und Thomas den Link geben.
