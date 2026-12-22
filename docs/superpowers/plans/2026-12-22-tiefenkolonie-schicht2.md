# Schicht 2 und zufällige Höhlen – Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Zufällig erzeugte Höhlen für beide Schichten, dazu Schicht 2 „Die Kristallgrotten“ mit Panzerkäfer, Splitterflieger, Kristallkönigin und Leuchterz. Schicht 2 ist nach dem ersten Sieg über die Brutmutter freigeschaltet.

**Architecture:**
- Reine Regeln liegen in `src/logic/` (Vitest):
  - Höhlengenerator
  - Schicht-Tabelle
  - Panzerwinkel
  - Säulen- und Strahlprüfung der Königin
  - Speicherstände
- `RunScene` liest alles aus `LAYERS[layer]` und erzeugt die Karte mit `generateCave`.
- Die gezeichnete Höhle `CAVE_1` bleibt nur als Testkarte.

**Tech Stack:** Phaser 4.3, TypeScript, Vite, Vitest, Playwright-Rauchtest (`npm run smoke`, Port 4173, nie zwei gleichzeitig).

**Spec:** `docs/superpowers/specs/2026-12-22-tiefenkolonie-schicht2-design.md`

## Global Constraints

- Alle sichtbaren Texte stehen in `src/texts/de.ts` (Deutsch).
- Alle Spielwerte stehen in `src/logic/balance.ts`. Startwerte laut Spec:
  - Schicht 2: Gegner ×1,5 Leben, ×1,5 Schaden, ×1,5 Erfahrung, 2× maxAlive, Spawnrate ×2.
  - Panzerkäfer: Tempo 50, Leben 120, Kontaktschaden 12, Panzer ±60° vorne = 50 % Schaden.
  - Splitterflieger: Tempo 170, Leben 8, Kontaktschaden 6, Schwärme zu 5–8, etwa alle 20 s, Warnung 1 s vorher.
  - Königin: Leben 6000.
    - Säulen alle 8 s, 3–4 Stück, 1 s Vorwarnung, zerfallen nach 10 s.
    - Strahl alle 5 s, 1 s Ziellinie, Schaden 35.
  - Leuchterz: 2 pro Ader.
- Größe der Höhlen:
  - Schicht 1: 64×44 Felder.
  - Schicht 2: 84×56 Felder.
- Einsatzlänge bleibt 6 Minuten (`?schnell=1`: 60 s).
- Spielstände:
  - Fabrik bekommt Version 3 mit Lagerposten `leuchterz`. v1- und v2-Stände werden übernommen.
  - Der Klassen-Fortschritt bekommt das Feld `bossesBeaten`; alte Stände laden mit `[]`.
  - Kein Freischalten für alte Stände (Thomas: „Regel gilt für alle gleich“).
- Panzer:
  - Gilt für alle Geschosse aus `bullets` (Gewehr, Drohnen, Geschütze).
  - „Vorne“ heißt: Die Flugrichtung des Geschosses kommt aus ±60° der Laufrichtung des Käfers.
  - Granaten, Laser, Dornen und Schulterstoß treffen immer voll.
- Kommits enden mit den zwei Attributionszeilen (Co-Authored-By, Claude-Session) und werden danach gepusht.

## Review Focus

- **Säule sperrt den Spieler ein oder verdeckt den Aufzug:**
  - Eine Säule darf nie entstehen, wenn danach der Spieler abgeschnitten oder ein Gegner-Spawnfeld unerreichbar wäre.
  - Sie darf nie auf dem Spieler, dem Aufzug, einer Erzader oder einem Geschütz stehen.
  - Test: Task 6.
- **Splitterflieger stirbt über einer Wand:**
  - Sein Erfahrungs-Kristall muss auf dem nächsten Bodenfeld landen, nicht in der Wand.
  - Test: Task 5 (`nearestFloor`).
- **Gespeicherte Schicht-Wahl ist gesperrt:**
  - Beispiel: Erst Schicht 2 gewählt, dann den Spielstand zurückgesetzt.
  - Das Menü fällt auf Schicht 1 zurück und startet nie eine gesperrte Schicht.
  - Test: Task 4 (Rauchtest).
- **Ungültiger Seed in der Adresse** (`?seed=abc`, `?seed=-5`): Es wird eine zufällige Höhle erzeugt, kein Absturz. Test: Task 1 (`parseSeed`).
- **Erzader, Geschütz oder Gegner landen in einer Wand:**
  - Nach dem Erzeugen liegen alle Startadern und Spawnfelder auf Boden, der mit dem Start verbunden ist.
  - Test: Task 1 (Regelprüfung über 500 Seeds).

---

### Task 1: Höhlengenerator

**Files:**
- Create: `src/logic/caveGen.ts`
- Modify: `src/logic/cave.ts`
- Test: `tests/caveGen.test.ts`

**Interfaces:**
- Produces:
  - `interface CaveGenParams { width: number; height: number; fill: number; smoothSteps: number; pillars: number; veins: number }`
  - `generateCave(p: CaveGenParams, seed: number): CaveMap` gibt nie eine Höhle zurück, die die Regeln verletzt.
    - Ablauf: Rauschen, Glätten (4-5-Regel), größtes Gebiet behalten, 1-Feld-Durchlässe aufweiten, Säulen setzen, Start, Aufzug und Adern setzen.
    - Bei einem Fehlschlag kommt der nächste Seed dran (`seed + 1`).
    - Nach 20 Fehlversuchen: `fallbackCave(p)`.
  - `fallbackCave(p: CaveGenParams): CaveMap` ist eine große Halle mit Rand, Start links, Aufzug rechts und Adern verteilt.
  - `checkCave(m: CaveMap, p: CaveGenParams): string | null` gibt den Namen der ersten verletzten Regel zurück, sonst `null`.
  - `parseSeed(search: string): number | null` liest `?seed=` und gibt nur ganze Zahlen ≥ 0 zurück, sonst `null`.
  - In `cave.ts`: `allFloorConnected(map: CaveMap, from: TilePos = map.playerStart): boolean` (neuer optionaler Parameter).
  - In `cave.ts`: `floorDistance(map: CaveMap, from: TilePos): Int32Array`, Laufweg in Feldern per Breitensuche, −1 = unerreichbar.

- [ ] **Step 1: Tests schreiben**
  - Regel-Namen für `checkCave`:
    - `'rand'` (Rand mindestens 1 Feld Wand)
    - `'verbunden'`
    - `'startplatz'` (5×5 Boden um den Start)
    - `'aufzugplatz'` (3×3)
    - `'aufzugweg'` (Laufweg ≥ 0,4 × max(width, height))
    - `'gang'` (kein Bodenfeld mit Wand links und rechts oder oben und unten zugleich)
    - `'boden'` (Bodenanteil 0,40–0,60)
    - `'adern'` (genau `p.veins` Adern auf Boden, paarweise und zum Start ≥ 6 Felder Abstand)
  - `test('500 Seeds Schicht 1 und 2 erfüllen alle Regeln')`: Für die Parameter `LAYERS[1].cave` und `LAYERS[2].cave` (Werte bis Task 2 lokal im Test nachgebaut, dann umstellen) gilt `checkCave(generateCave(p, s), p) === null` für `s` von 0 bis 499.
  - `test('gleicher Seed, gleiche Höhle')`: `JSON.stringify` beider Ergebnisse ist gleich.
  - `test('anderer Seed, andere Höhle')`: Seed 1 und Seed 2 unterscheiden sich.
  - `test('Ersatzhöhle bei unmöglichen Werten')`: Bei `fill: 0.99` gilt `checkCave(generateCave(p, 0), p) === null`.
  - `test('Schicht 2 hat Säulen')`: In mindestens 90 % von 100 Seeds steht mindestens 1 Wandblock komplett frei, mit Boden auf allen 8 Nachbarfeldern eines 1×1- oder 2×2-Blocks.
  - `test('parseSeed')`:
    - `'?seed=42'` ergibt `42`.
    - `'?seed=abc'`, `'?seed=-5'`, `'?seed=1.5'` und `''` ergeben `null`.
- [ ] **Step 2: Tests laufen lassen**
  - Run: `cd tiefenkolonie && npx vitest run tests/caveGen.test.ts`
  - Expected: FAIL (Modul fehlt).
- [ ] **Step 3: `caveGen.ts` umsetzen**
  - Zufall über `createRng(seed)` aus `rng.ts`.
  - Start und Aufzug werden so gesetzt, dass `'aufzugweg'` hält: den Start in einem Feld mit großer freier Fläche wählen, den Aufzug in das am weitesten entfernte Feld mit 3×3 Platz.
- [ ] **Step 4: Tests laufen lassen**
  - Run: `npx vitest run && npx tsc --noEmit`
  - Expected: alles PASS. Die 500-Seed-Tests laufen zusammen in unter 10 s.
- [ ] **Step 5: Commit** `Tiefenkolonie: Höhlengenerator mit Fairness-Regeln`

### Task 2: Schicht-Tabelle, Gegnerwerte, Panzer und Spawner

**Files:**
- Create: `src/logic/layers.ts`
- Modify: `src/logic/spawner.ts`, `src/logic/balance.ts`
- Test: `tests/layers.test.ts`, `tests/spawner.test.ts`

**Interfaces:**
- Consumes: `CaveGenParams` (Task 1).
- Produces:
  - `type LayerId = 1 | 2`
  - `interface LayerDef { cave: CaveGenParams; hpMult: number; dmgMult: number; xpMult: number; maxAlive: number; spawnMult: number; panzerFrom: number; panzerShare: number; swarms: boolean; boss: 'boss' | 'koenigin'; glowPerVein: number }`
  - `LAYERS: Record<LayerId, LayerDef>`. Schicht 1 hat die heutigen Werte (Faktoren 1, `maxAlive` 300, keine Käfer, keine Schwärme, `boss: 'boss'`, `glowPerVein: 0`). Schicht 2 hat die Werte aus Global Constraints und `maxAlive` 600.
  - `EnemyKind = 'schwaermer' | 'spucker' | 'boss' | 'panzerkaefer' | 'splitterflieger' | 'koenigin'`
  - `enemyStats(kind: EnemyKind, layer: LayerId): { hp: number; speed: number; contactDps: number; xp: number }`: Schicht-Faktoren auf `BALANCE[kind]`.
  - `frontArmorFactor(facingRad: number, shotDirRad: number): number` gibt 0,5 zurück, wenn der Winkel zwischen `facingRad` und `shotDirRad + π` höchstens 60° ist, sonst 1.
  - `Spawner(rng, runSec, layer: LayerId)`:
    - `update(dtMs, tSec, aliveCount): EnemyKind[]` mischt Käfer ab `panzerFrom` (Anteil der Laufzeit) mit Anteil `panzerShare` und spawnt den Boss der Schicht.
    - `swarmDue(dtMs: number, tSec: number): number` gibt 0 zurück oder die Schwarmgröße 5–8. Ein Schwarm kommt etwa alle 20 s, gegen Ende alle 12 s, nur wenn `swarms` gesetzt ist.
  - `BALANCE` bekommt die Einträge `panzerkaefer`, `splitterflieger` und `koenigin` mit den Werten aus Global Constraints.

- [ ] **Step 1: Tests schreiben**
  - `frontArmorFactor(0, Math.PI) === 0.5`, `frontArmorFactor(0, 0) === 1`, `frontArmorFactor(0, Math.PI - 1.0) === 0.5` (57°), `frontArmorFactor(0, Math.PI - 1.1) === 1` (63°).
  - `enemyStats('schwaermer', 2).hp === 15` und `.contactDps === 7.5`. Die Werte für Schicht 1 sind gleich `BALANCE.schwaermer`.
  - Spawner Schicht 1, 6 min simuliert: keine Käfer, nie `swarmDue > 0`, genau einmal `'boss'`.
  - Spawner Schicht 2:
    - Vor `panzerFrom` keine Käfer, danach Käfer dabei.
    - Genau einmal `'koenigin'`.
    - `swarmDue` liefert in 6 min mindestens 12 Schwärme, jede Größe liegt in 5..8.
    - Bei gleicher Zeit kommen etwa doppelt so viele Gegner wie in Schicht 1 (Verhältnis 1,7–2,3).
  - `aliveCount = maxAlive` → keine neuen Gegner außer dem Boss.
- [ ] **Step 2: Tests laufen lassen**
  - Run: `npx vitest run tests/layers.test.ts tests/spawner.test.ts`
  - Expected: FAIL
- [ ] **Step 3: Umsetzen.** Die Parameter-Werte in `tests/caveGen.test.ts` auf `LAYERS[n].cave` umstellen.
- [ ] **Step 4: Tests laufen lassen**
  - Run: `npx vitest run && npx tsc --noEmit`
  - Expected: PASS. `RunScene` ruft `new Spawner(this.rng, this.runSec, 1)` auf; das ist bis Task 4 nur die nötige Anpassung.
- [ ] **Step 5: Commit** `Tiefenkolonie: Schicht-Tabelle, Panzerwinkel und Spawner je Schicht`

### Task 3: Leuchterz, Freischalten und Spielstände

**Files:**
- Modify:
  - `src/logic/factory.ts` (`StockItem` + `'leuchterz'`, `START_STOCK.leuchterz = 0`)
  - `src/logic/factorySave.ts` (v3)
  - `src/logic/skills.ts`, `src/logic/progressSave.ts`
  - `src/logic/factoryHost.ts`
- Test: `tests/factorySave.test.ts`, `tests/skills.test.ts`, `tests/factoryHost.test.ts`

**Interfaces:**
- Consumes: `LayerId` (Task 2).
- Produces:
  - `SAVE_VERSION = 3`. `serialize` schreibt `v: 3`. `deserialize` nimmt v1, v2 und v3 an; fehlendes `leuchterz` ergibt 0.
  - `ClassProgress.bossesBeaten: LayerId[]`; `emptyProgress()` setzt `[]`.
  - `isLayerUnlocked(p: ClassProgress, layer: LayerId): boolean`: Schicht 1 ist immer frei, Schicht n braucht `n-1` in `bossesBeaten`.
  - `loadProgress` übernimmt nur gültige Einträge 1 oder 2, ohne Doppelte.
  - `FactoryHost.creditRun(runId, crystal, classXp?, extra?: { glow?: number; bossBeaten?: LayerId })` bucht alles nur einmal je `runId`.

- [ ] **Step 1: Tests schreiben**
  - v2-Spielstand (mit `JSON.stringify` aus einem v2-Objekt gebaut) lädt mit `stock.leuchterz === 0`.
  - v3-Stand: `serialize` → `deserialize` ist gleich.
  - `leuchterz: -1` oder `'x'` werden abgelehnt.
  - `isLayerUnlocked(emptyProgress(), 2) === false`. Nach `bossesBeaten = [1]` ist es `true`.
  - `loadProgress` mit `bossesBeaten: [1, 1, 7, 'x']` ergibt `[1]`. Alter Stand ohne Feld ergibt `[]`.
  - `creditRun(id, 3, undefined, { glow: 4, bossBeaten: 1 })` zweimal aufgerufen ergibt `leuchterz` = 4 und `bossesBeaten` = [1]. Ein neuer Host aus demselben Speicher sieht beides. `reset()` leert beides.
- [ ] **Step 2: Tests laufen lassen**
  - Run: `npx vitest run tests/factorySave.test.ts tests/skills.test.ts tests/factoryHost.test.ts`
  - Expected: FAIL
- [ ] **Step 3: Umsetzen.**
  - Bestehende Test-Literale mit `Stock` brauchen `leuchterz: 0`.
  - Neue Texte:
    - `T.base.items.leuchterz = 'Leuchterz'`
    - `T.base.glowInStorage(n)`: `` `${n} Leuchterz im Lager (wird später für Module gebraucht)` ``. Diese Zeile zeigt die Lager-Info in `BaseScene.describe`, wenn n > 0.
- [ ] **Step 4: Tests laufen lassen**
  - Run: `npx vitest run && npx tsc --noEmit`
  - Expected: PASS
- [ ] **Step 5: Commit** `Tiefenkolonie: Leuchterz im Lager, Spielstand v3, Freischalten von Schichten`

### Task 4: Einsatz mit zufälliger Höhle und Schicht-Wahl

**Files:**
- Modify:
  - `src/scenes/RunScene.ts`
  - `src/scenes/MenuScene.ts`
  - `src/scenes/HudScene.ts`
  - `src/scenes/ResultScene.ts`
  - `src/texts/de.ts`
  - `src/debug.ts`
- Test: `tests/e2e/smoke.mjs`

**Interfaces:**
- Consumes: `generateCave`, `parseSeed` (Task 1); `LAYERS`, `LayerId`, `enemyStats`, `Spawner` (Task 2); `isLayerUnlocked`, `creditRun(..., extra)` (Task 3).
- Produces:
  - `RunScene.init(data: { classId: ClassId; layer?: LayerId })`. Fehlt `layer` oder ist die Schicht gesperrt, gilt Schicht 1.
  - `RunScene.layer: LayerId`, `RunScene.seed: number`.
  - `RunResult` + `layer: LayerId`, `glow: number`, `bossBeaten: boolean`.
  - Seed-Wahl: `parseSeed(location.search)` (nur mit `?test=1`), sonst `Date.now() & 0x7fffffff`.
  - `?schicht=2` mit `?test=1` startet Schicht 2 auch gesperrt (nur Test).
  - Debug:
    - `__tk.unlockLayer(n)`
    - `__tk.caveInfo()` → `{ width, height, seed, layer, check }` mit `check = checkCave(...)`
    - `__tk.state().layer` und `__tk.state().menuLayer` (Registry `lastLayer`, im Menü)
  - Texte:
    - `T.layers = { 1: { name: 'Schicht 1 · Die Höhlen' }, 2: { name: 'Schicht 2 · Die Kristallgrotten' } }`
    - `T.menu.layerPick: 'Schicht wechseln: S'`
    - `T.menu.layerLocked: 'Schicht 2: besiege zuerst die Brutmutter'`
    - `T.result.glow(n)`: `` `+${n} Leuchterz ins Lager` ``
    - Der feste `T.subtitle` entfällt; das Menü zeigt `T.layers[layer].name`.

- [ ] **Step 1: Rauchtest erweitern (Abschnitt 17)**
  - Nach `__tk.base.clear()` zeigt das Menü Schicht 1. `S` wechselt nicht, und `T.menu.layerLocked` ist sichtbar: Das prüft `__tk.state().menuLayer === 1`. `menuLayer` kommt aus der Registry.
  - `__tk.unlockLayer(2)`, Menü neu öffnen, `S` → `menuLayer === 2`, Bildschirmfoto `smoke-menu-schicht.png`.
  - Enter startet den Einsatz. Dann gilt `caveInfo().layer === 2`, `width === 84`, `check === null`.
  - Zwei Einsätze in Schicht 1 hintereinander haben verschiedene Seeds. Ein Einsatz mit `?seed=7` (über `page.goto` mit Parameter) ergibt zweimal dieselbe Höhle (`caveInfo()` gleich).
  - Gespeicherte Wahl gesperrt: `registry lastLayer = 2` setzen, `__tk.base.clear()`, Menü öffnen. Dann `menuLayer === 1`, und der Einsatz läuft in Schicht 1.
  - Bestehende Abschnitte, die feste Koordinaten aus `CAVE_1` nutzen, laufen weiter über `mapInfo()` und `wallSpot()`.
- [ ] **Step 2: Rauchtest laufen lassen**
  - Run: `npm run smoke`
  - Expected: FEHLER in Abschnitt 17.
- [ ] **Step 3: Umsetzen.**
  - Tilemap, Weltgrenzen und Kamera nehmen die Größe aus der erzeugten Karte.
  - Gegnerwerte kommen aus `enemyStats(kind, layer)`.
  - `maxAlive` kommt aus `LAYERS[layer]`; den Wert übergibt der `Spawner`.
  - Erzadern geben `glowPerVein` Leuchterz in `state.glow`. Bei Tod zählt die Hälfte (`lootAfterDeath`).
  - Ergebnis:
    - Zeigt die Leuchterz-Zeile nur bei `glow > 0`.
    - Ruft `creditRun(runId, ore, classXp, { glow, bossBeaten: outcome === 'sieg' ? layer : undefined })` auf.
  - Das HUD zeigt den Schicht-Namen klein unter „Boss in …“.
  - `MenuScene`:
    - Merkt sich die Schicht in der Registry `lastLayer`.
    - Die Zeile zur Schicht steht zwischen Titel und Karten (y ≈ 168, ersetzt den Untertitel).
    - Bei gesperrter Schicht 2 zeigt die Zeile `T.menu.layerLocked` (grau).
- [ ] **Step 4: Prüfen**
  - Run: `npx vitest run && npx tsc --noEmit && npm run smoke`
  - Expected: alles OK, keine FEHLER.
  - Bildschirmfotos `smoke-run.png` (Schicht 1 zufällig) und `smoke-menu-schicht.png` ansehen.
- [ ] **Step 5: Commit** `Tiefenkolonie: zufällige Höhlen im Einsatz, Schicht-Wahl im Menü`

### Task 5: Panzerkäfer und Splitterflieger

**Files:**
- Modify:
  - `src/scenes/RunScene.ts`
  - `src/scenes/BootScene.ts` (Texturen `panzerkaefer`, `splitterflieger`, `warnung`)
  - `src/scenes/style.ts`
  - `src/logic/cave.ts`
  - `src/debug.ts`
- Test: `tests/cave.test.ts`, `tests/e2e/smoke.mjs`

**Interfaces:**
- Consumes: `frontArmorFactor`, `Spawner.swarmDue`, `enemyStats` (Task 2).
- Produces:
  - `nearestFloor(map: CaveMap, px: number, py: number): { x: number; y: number }`: Mittelpunkt des nächsten Bodenfelds in Pixeln, Suche ringförmig.
  - `ENEMY_RADIUS` mit `panzerkaefer: 16` und `splitterflieger: 9`.
  - Flieger:
    - Liegen in der Gruppe `enemies`, aber der Wand-Collider ignoriert sie (`processCallback` gibt für `splitterflieger` `false` zurück).
    - Bewegung: direkt auf den Spieler zu.
  - Schwarm:
    - Bei `swarmDue(...) > 0` eine Richtung würfeln und 1000 ms lang ein blinkendes Warnzeichen `warnung` am Bildschirmrand in dieser Richtung zeigen.
    - Danach die Flieger knapp außerhalb des Kamerabildes in dieser Richtung erzeugen (Position auf die Welt begrenzt, Wand erlaubt).
  - Käfer:
    - Laufrichtung = Winkel seiner Geschwindigkeit.
    - Im Treffer-Callback für `bullets`: Schaden × `frontArmorFactor(facing, atan2(shot.vy, shot.vx))`.
    - Bei 0,5 kurz grauer Funke statt roter Tönung.
  - Erfahrungs-Kristalle von Gegnern fallen auf `nearestFloor(...)`.
  - Debug:
    - `__tk.spawn(kind, n)` erzeugt Gegner in 300 px Abstand.
    - `__tk.state()` liefert zusätzlich `kinds: Record<EnemyKind, number>` `warnings: number` (Zähler der gezeigten Warnungen) und `fliersOverWall: number` (Flieger, deren Mittelpunkt gerade auf einem Wandfeld liegt).
    - `__tk.fps()` gibt `game.loop.actualFps` zurück.
    - `__tk.armorTest()` erzeugt einen Käfer, der nach rechts läuft, schießt eine Kugel von vorne und eine von hinten mit je 10 Schaden und gibt `[schadenVorne, schadenHinten]` zurück.

- [ ] **Step 1: Tests schreiben**
  - Vitest:
    - `nearestFloor` auf einer Testkarte aus `parseCave`. Ein Punkt in der Wand ergibt das nächste Bodenfeld; ein Punkt auf Boden ergibt sein eigenes Feld.
  - Rauchtest-Abschnitt 18 (Schicht 2 mit `?schicht=2&test=1&schnell=1`):
    - `armorTest()` → `[5, 10]`.
    - `spawn('splitterflieger', 6)`; nach 3 s mindestens ein Flieger mit Position auf einem Wandfeld gesehen (`state().fliersOverWall > 0`). Oder der Spieler hat Schaden genommen.
    - Nach bis zu 30 s Wartezeit gilt `warnings ≥ 1`, und danach `kinds.splitterflieger > 0`.
    - Bildschirmfoto `smoke-schicht2.png`.
- [ ] **Step 2: Tests laufen lassen**
  - Run: `npx vitest run tests/cave.test.ts && npm run smoke`
  - Expected: FAIL / FEHLER
- [ ] **Step 3: Umsetzen.**
- [ ] **Step 4: Prüfen**
  - Run: `npx vitest run && npx tsc --noEmit && npm run smoke`
  - Expected: alles OK.
  - Leistung: `__tk.spawn('schwaermer', 600)`, dann 3 s lang `__tk.fps()` (neu: `game.loop.actualFps`). Erwartet ≥ 30 im Testbrowser.
    - Liegt der Wert darunter: `LAYERS[2].maxAlive` auf 450 senken. Das im Ledger als Ruling vermerken.
- [ ] **Step 5: Commit** `Tiefenkolonie: Panzerkäfer und Splitterflieger mit Vorwarnung`

### Task 6: Kristallkönigin

**Files:**
- Create: `src/logic/queen.ts`
- Modify:
  - `src/scenes/RunScene.ts`
  - `src/scenes/BootScene.ts` (Texturen `koenigin`, `saeule`, `riss`)
  - `src/debug.ts`
- Test: `tests/queen.test.ts`, `tests/e2e/smoke.mjs`

**Interfaces:**
- Consumes: `allFloorConnected(map, from)` and `floorDistance` (Task 1), `LAYERS[2].boss` (Task 2).
- Produces:
  - `pickPillarTiles(map: CaveMap, rng: Rng, player: TilePos, avoid: TilePos[], count: number, spawnCheck: TilePos[]): TilePos[]`:
    - Kandidaten liegen im Ring 2–4 Felder um den Spieler, nur auf Boden, nicht in `avoid`, nicht auf dem Spielerfeld.
    - Ein Kandidat wird nur genommen, wenn danach `allFloorConnected(map', player)` noch gilt.
    - Zusätzlich muss jedes Feld in `spawnCheck` erreichbar bleiben.
    - Gibt höchstens `count` Felder zurück, auch 0.
  - `beamHits(map: CaveMap, from: {x,y}, angle: number, target: {x,y}, halfWidth: number, maxLen: number): boolean`:
    - Der Strahl endet an der ersten Wand (in Schritten von 8 px abgetastet).
    - Trifft, wenn der Abstand vom Ziel zur Strahlstrecke ≤ `halfWidth` ist.
  - Im Einsatz:
    - Säulen setzen `map.tiles` auf `'wall'` und die Tilemap-Kachel auf 2 mit Kollision und rechnen das Flowfield neu.
    - Nach 10 s wird alles zurückgesetzt.
    - Steht ein Gegner beim Wachsen auf dem Feld, wird er zu `nearestFloor` geschoben.
  - Strahl: 1 s rote Ziellinie (Graphics), dann 200 ms breiter Strahl; `hurtPlayer(35 × dmgMult)` bei Treffer. Ein Dash schützt wie überall.
  - Sieg über die Königin: `endRun('sieg', BALANCE.koenigin.oreDrop)` plus `BALANCE.koenigin.glowDrop` Leuchterz.
  - Debug:
    - `__tk.state()` liefert zusätzlich `pillars: number` (aktive Säulen) und `beams: number` (abgefeuerte Strahlen).
    - `__tk.killBoss()` setzt das Leben des aktiven Bosses über `damageEnemy` auf 0; Task 7 nutzt es auch für die Brutmutter.

- [ ] **Step 1: Tests schreiben**
  - `pickPillarTiles` über 200 Seeds auf generierten Schicht-2-Höhlen, jeweils mit zufälligem Spielerfeld auf Boden:
    - Alle Felder liegen auf Boden, nie in `avoid` und nie auf dem Spieler.
    - Nach dem Setzen gilt `allFloorConnected(m, player)`, und alle `spawnCheck`-Felder sind erreichbar.
  - Ein Spieler in einem 1-Feld-Gang gibt keine Säule zurück, die den Gang schließt (eigene kleine Karte).
  - `beamHits`:
    - Ziel auf der Linie ergibt `true`.
    - Ziel 30 px seitlich bei `halfWidth` 18 ergibt `false`.
    - Ziel hinter einer Wand ergibt `false`.
  - Rauchtest-Abschnitt 19 (`?schicht=2&test=1&schnell=1`, unverwundbar):
    - Nach Ablauf erscheint die Königin (`kinds.koenigin === 1`).
    - Innerhalb von 12 s gilt `pillars > 0` und `beams > 0`.
    - Nach weiteren 11 s ist `pillars` wieder auf den Stand vor den ersten Säulen gefallen.
    - `__tk.killBoss()`: Das Ergebnis zeigt „Schicht erobert“.
    - Danach Lager-Leuchterz > 0, und `progress.state().bossesBeaten` enthält 2.
    - Bildschirmfoto `smoke-koenigin.png`.
- [ ] **Step 2: Tests laufen lassen**
  - Run: `npx vitest run tests/queen.test.ts`
  - Expected: FAIL
- [ ] **Step 3: Umsetzen.**
- [ ] **Step 4: Prüfen**
  - Run: `npx vitest run && npx tsc --noEmit && npm run smoke`
  - Expected: alles OK.
  - Bildschirmfotos ansehen: Säulen, Riss-Vorwarnung, Ziellinie.
- [ ] **Step 5: Commit** `Tiefenkolonie: Kristallkönigin mit Säulen und Strahl`

### Task 7: Brutmutter-Sieg schaltet frei, README, Schlussprüfung, Beispiel

**Files:**
- Modify: `README.md`, `tests/e2e/smoke.mjs`

- [ ] **Step 1: Rauchtest**
  - Schicht 1 mit `?schnell=1`: `killBoss()` → Ergebnis.
  - Danach `progress.state().bossesBeaten` enthält 1, und das Menü wechselt mit `S` auf Schicht 2.
- [ ] **Step 2: README:** Zufällige Höhlen, Schicht 2, Freischalten, Taste S, Leuchterz, Test-Parameter `?seed=` und `?schicht=`.
- [ ] **Step 3: Prüfen**
  - Run: `npx vitest run && npx tsc --noEmit && npm run smoke`
  - Expected: alles OK.
  - Commit und Push.
- [ ] **Step 4: Schlussprüfung** durch einen frischen Prüfer (opus, `requesting-code-review/code-reviewer.md`).
  - Critical- und Important-Punkte beheben, jeweils mit roter, dann grüner Prüfung.
  - Minor-Punkte ins Ledger.
- [ ] **Step 5: Beispiel aktualisieren**
  - `npm run build:artifact`, lokal prüfen (CDN auf `node_modules/phaser` umleiten).
  - Dann `publish_files` auf Slug `019afea5-7ff8-4b64-825b-9f10099414a9` mit aktueller `base_version`.
