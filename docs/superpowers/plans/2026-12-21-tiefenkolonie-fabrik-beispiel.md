# Tiefenkolonie – Fabrik, Stufe 1 (Beispiel zum Ausprobieren) – Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Eine begehbare Basis mit freier Kamera, Erzfeldern, Aufzug, Lager, Förderbändern, Bohrmine und Schmelze. Man kann bauen, abreißen, der Fluss läuft bis ins Lager, und alles wird gespeichert. Erreichbar über eine Schaltfläche im Startmenü.

**Architecture:** Die Fabrik-Regeln liegen als reines TypeScript ohne Phaser in `src/logic/` und sind mit Vitest getestet: Karte, Simulation in festen Takten, Speichern. Zwei neue Szenen (`base` zum Zeichnen, Kamera und Bauen; `basehud` für Leisten und Texte) rufen nur die Logik auf. Der bisherige Einsatz bleibt unverändert.

**Tech Stack:** Phaser 4.3, TypeScript 7, Vite 8, Vitest 5, Playwright (Rauchtest).

**Spec:** `docs/superpowers/specs/2026-12-21-tiefenkolonie-fabrik-design.md` (Abschnitt „Stufen“, Punkt 1)

## Global Constraints

- Nur Stufe 1: Förderband, Bohrmine, Schmelze, Lager, Aufzug (fest). **Keine** Werkbank, Schmieden, Verbindung zum Einsatz.
- Jeder sichtbare Text kommt aus `src/texts/de.ts` (neuer Abschnitt `base`).
- Karte 64 × 40 Felder à 32 px (`TILE` aus `src/logic/cave.ts`), Rand 1 Feld Fels.
- Takt 10 pro Sekunde (`TICK_MS = 100`). Band: 1 Teil pro Feld, 1 Feld alle 4 Takte (`BELT_TICKS = 4`).
- Bohrmine 1 Erz alle 20 Takte; Schmelze 20 Takte pro Barren; Ein- und Ausgangsspeicher je Sorte höchstens 10.
- Kosten: Förderband 1, Bohrmine 8, Schmelze 10, Lager 10 Eisenbarren. Startbestand 60 Eisenbarren, 20 Kupferbarren, 0 Kristallerz; ein Lager steht schon neben dem Aufzug.
- Abreißen gibt Kosten **voll** zurück, Inhalt (Band-Teil, Speicher) kommt ins Lager. Der Aufzug ist nicht abreißbar.
- Kamera: rechte oder mittlere Maustaste ziehen oder WASD verschiebt, Mausrad zoomt 50 %–150 %. Rechtsklick **ohne Ziehen** (< 6 px) reißt ab.
- Speichern: alle 10 s, beim Verlassen der Basis und beim Schließen der Seite; mit Versionsnummer. Ohne verfügbaren Speicher läuft das Spiel trotzdem.
- Tab im Hintergrund: Fabrik steht still (kein Nachholen); höchstens 10 Takte pro Bild.
- Ziel: 1.000 Bandfelder und 100 Maschinen flüssig.

## Review Focus

- **Abreißen, während Teile in einer Maschine oder auf dem Band liegen** → nichts geht verloren, alles kommt ins Lager (Test in Task 1 und 3).
- **Band zeigt ins Leere, an den Fels, auf den Aufzug oder gegen ein entgegenlaufendes Band** → Teil bleibt stehen, kein Absturz, nichts verschwindet (Test in Task 2).
- **Band-Kreis** → Teile kreisen, keine Endlosschleife, kein Teil doppelt (Test in Task 2).
- **Kaputter, alter oder fehlender Spielstand, gesperrter Speicher** → frische Basis, kein Absturz (Test in Task 4).
- **Bauen mit zu wenig Barren, auf belegtem Feld, am Rand, Mine ohne Erz; Band-Ziehen über Gebäude oder bis das Geld ausgeht** → abgelehnt mit Hinweis, Bestand unverändert; beim Ziehen werden nur freie, bezahlbare Felder belegt (Test in Task 1, Rauchtest in Task 6).

---

### Task 1: Basiskarte, Gebäude setzen und abreißen

**Files:**
- Create: `tiefenkolonie/src/logic/baseMap.ts`, `tiefenkolonie/src/logic/factory.ts`
- Test: `tiefenkolonie/tests/baseMap.test.ts`, `tiefenkolonie/tests/factoryBuild.test.ts`

**Interfaces:**
- Produces (`baseMap.ts`):
  - `BASE_W = 64`, `BASE_H = 40`
  - `type OreKind = 'eisen' | 'kupfer'`
  - `interface Rect { x: number; y: number; w: number; h: number }`
  - `interface BaseMap { w: number; h: number; ore: (OreKind | null)[] /* y*w+x */; elevator: Rect; startLager: { x: number; y: number } }`
  - `createBaseMap(): BaseMap`, `isBuildable(map, x, y): boolean` (innerhalb, nicht Randfels), `oreAt(map, x, y): OreKind | null`
- Produces (`factory.ts`):
  - `type Dir = 0 | 1 | 2 | 3` (0 rechts, 1 unten, 2 links, 3 oben), `DX = [1, 0, -1, 0]`, `DY = [0, 1, 0, -1]`
  - `type Item = 'eisenerz' | 'kupfererz' | 'eisenbarren' | 'kupferbarren'`, `type StockItem = Item | 'kristallerz'`, `type Stock = Record<StockItem, number>`
  - `type Kind = 'band' | 'mine' | 'schmelze' | 'lager'`
  - `BUILD: Record<Kind, { size: 1 | 2; cost: Partial<Stock> }>`, `START_STOCK: Stock`
  - Konstanten `TICK_MS`, `BELT_TICKS`, `MINE_TICKS = 20`, `SMELT_TICKS = 20`, `BUFFER_MAX = 10`
  - `interface BeltSlot { item: Item; age: number; from: Dir | null }` (`from` = Richtung, aus der es kam, zum Zeichnen)
  - `interface Building { id: number; kind: Kind | 'aufzug'; x: number; y: number; dir: Dir; size: 1 | 2; slot: BeltSlot | null; inBuf: Item[]; outBuf: Item[]; progress: number; rr: number; lastSide: 0 | 1 }`
  - `type PlaceCheck = { ok: true } | { ok: false; reason: 'rand' | 'belegt' | 'keinErz' | 'zuTeuer' }`
  - `class Factory { map; stock: Stock; tickCount: number; constructor(map: BaseMap, stock?: Stock /* Kopie von START_STOCK */, withStart = true /* Aufzug + Start-Lager, kostenlos */); check(kind, x, y, dir): PlaceCheck; place(kind, x, y, dir): PlaceCheck & { id?: number }; remove(x, y): boolean; at(x, y): Building | undefined; all(): Building[]; tick(): void; onChange?: () => void }`
  - Position eines 2 × 2-Gebäudes = linkes oberes Feld. Belegung über ein Raster aus Gebäude-IDs.

- [ ] **Step 1: Tests schreiben**
  - `baseMap`: Größe 64 × 40; Rand nicht bebaubar, (1,1) bebaubar; Eisenfelder exakt `x 22–26, y 9–13` und `x 38–42, y 25–29`, Kupferfeld `x 38–42, y 9–13`; Aufzug `{x:31,y:19,w:2,h:2}`; Start-Lager bei `{x:28,y:19}`.
  - `factoryBuild`:
    - neue Fabrik hat 2 Gebäude (Aufzug, Lager), Bestand = 60/20/0;
    - `place('mine',22,9,0)` ok, Bestand Eisenbarren 52;
    - Mine bei (10,30) → `keinErz`;
    - Schmelze überlappend mit Mine → `belegt`;
    - Band bei (0,5) → `rand`;
    - mit Bestand 0 → `zuTeuer` und Bestand unverändert;
    - `remove` an einem Feld der Mine (23,10) → true, Bestand wieder 60;
    - `remove` am Aufzug → false;
    - `remove` auf leerem Feld → false;
    - `remove` eines Bandes mit Teil → Teil im Bestand.
- [ ] **Step 2:** `cd tiefenkolonie && npx vitest run tests/baseMap.test.ts tests/factoryBuild.test.ts` → FAIL (Module fehlen).
- [ ] **Step 3:** `baseMap.ts` und den Bau-Teil von `factory.ts` umsetzen. `tick()` bleibt vorerst leer. `remove` legt `slot.item`, `inBuf` und `outBuf` in den Bestand. `onChange` wird nach jedem erfolgreichen place/remove aufgerufen.
- [ ] **Step 4:** Tests laufen grün, `npx vitest run` alles grün.
- [ ] **Step 5:** Commit `Fabrik: Basiskarte, Bauen und Abreißen`.

### Task 2: Förderbänder

**Files:**
- Modify: `tiefenkolonie/src/logic/factory.ts`
- Test: `tiefenkolonie/tests/factoryBelts.test.ts`

**Interfaces:**
- Consumes: Task 1.
- Produces: `Factory.putOnBelt(x, y, item): boolean` (für Tests und Maschinen-Ausgabe; nur auf leeres Band); `Factory.beltItems(): number`.

**Regeln:**
- Ein Teil kommt mit `age 0` auf ein Feld, `age` steigt pro Takt. Ab `age >= BELT_TICKS` will es auf das Zielfeld (Feld in Bandrichtung).
- Ziel ist ein Band: Es nimmt nur an, wenn es leer ist und nicht entgegen zeigt (Kopf an Kopf). Ziel ist ein Gebäude: siehe Task 3, in dieser Task zunächst „nimmt nichts an“, außer dem Lager, das alles nimmt.
- Mehrere Bewerber um ein Band: zuerst das Teil von hinten. Sonst abwechselnd die Seiten (`lastSide`).
- Eine voll belegte Linie rückt **im selben Takt** gemeinsam auf: Vor der Prüfung „Ziel leer?“ wird erst das Teil auf dem Ziel bewegt (Auflösung von vorne nach hinten, jedes Teil höchstens einmal pro Takt). Ein Kreis darf keine Endlosschleife erzeugen: Merker „wird gerade bearbeitet“; im Kreis darf ein voller Ring stehen bleiben.

- [ ] **Step 1: Tests schreiben**
  - Ein Teil auf Band (10,5) Richtung rechts, Bänder bis (14,5): nach 4 Takten auf (11,5), nach 16 auf (14,5).
  - Endband zeigt auf Fels/leeres Feld/Aufzug: Teil bleibt nach 100 Takten liegen, `beltItems()` unverändert.
  - Volle Linie aus 5 Teilen auf 6 Bändern, letztes in ein Lager: nach 4 Takten ist das vorderste im Lager und alle anderen sind genau ein Feld weiter; nach 40 Takten alle 5 im Lager.
  - Zusammenführen: hinten und eine Seite gleichzeitig bereit → das hintere geht zuerst. Beide Seiten ständig bereit → sie wechseln sich ab.
  - Kopf an Kopf (zwei Bänder zeigen aufeinander) → beide bleiben stehen.
  - Kreis aus 4 Bändern mit 3 Teilen: nach 1.000 Takten noch 3 Teile, kein Fehler. Voller Kreis mit 4 Teilen: kein Fehler, 4 Teile.
- [ ] **Step 2:** Tests rot.
- [ ] **Step 3:** Bandbewegung in `tick()` umsetzen.
- [ ] **Step 4:** Alle Tests grün.
- [ ] **Step 5:** Commit `Fabrik: Förderbänder`.

### Task 3: Bohrmine, Schmelze, Lager und Ausgabe

**Files:**
- Modify: `tiefenkolonie/src/logic/factory.ts`
- Test: `tiefenkolonie/tests/factoryMachines.test.ts`

**Interfaces:**
- Consumes: Task 1, 2.
- Produces: `mineOre(f: Factory, b: Building): OreKind` (Mehrheit der Erzfelder unter der Mine, Gleichstand → Eisen).

**Regeln:**
- **Bohrmine:** alle `MINE_TICKS` 1 Erz in `outBuf`, solange `outBuf.length < BUFFER_MAX`.
- **Schmelze:** nimmt `eisenerz`/`kupfererz` an, solange von dieser Sorte < 10 im `inBuf` liegen. Sie arbeitet das zuerst angekommene ab: `SMELT_TICKS` → 1 Barren in `outBuf`. Bei vollem `outBuf` hält sie an.
- **Lager:** nimmt alles an und legt es in den Bestand.
- **Ausgabe:** Pro Takt gibt eine Maschine höchstens 1 Teil aus `outBuf` auf ein angrenzendes, **leeres** Band, das von ihr weg zeigt. Das heißt: Das Feld hinter dem Band gehört zur Maschine. Gibt es mehrere solche Bänder, geht es reihum (`rr`).
- Was eine Maschine nicht annimmt, bleibt auf dem Band stehen.

- [ ] **Step 1: Tests schreiben**
  - Mine auf Eisen ohne Ausgabeband: nach 200 Takten `outBuf` = 10 Eisenerz, nicht mehr.
  - Mine auf Kupfer → Kupfererz; `mineOre` bei Gleichstand → `'eisen'`.
  - Kette Mine (22,9) → Bänder (24,9)…(28,9) rechts → Schmelze (29,9) → Bänder (31,9),(32,9) rechts → Lager (33,9): nach 600 Takten Eisenbarren-Bestand > Startbestand minus Baukosten, nach 1.200 Takten noch mehr.
  - Band mit Eisenbarren zeigt in Schmelze → bleibt liegen.
  - Zwei Ausgabebänder an einer Mine → beide bekommen Erz (reihum).
  - Band, das zur Maschine hin zeigt, bekommt keine Ausgabe.
  - Schmelze mit Inhalt abreißen → Inhalt im Bestand.
  - Leistung: Fabrik mit 1.000 Bändern und 100 Schmelzen (Bestand groß genug, Aufbau frei wählbar), 600 Takte < 500 ms.
- [ ] **Step 2:** Tests rot.
- [ ] **Step 3:** Maschinen in `tick()` umsetzen.
- [ ] **Step 4:** Alle Tests grün.
- [ ] **Step 5:** Commit `Fabrik: Bohrmine, Schmelze, Lager`.

### Task 4: Spielstand

**Files:**
- Create: `tiefenkolonie/src/logic/factorySave.ts`
- Test: `tiefenkolonie/tests/factorySave.test.ts`

**Interfaces:**
- Consumes: Task 1–3.
- Produces:
  - `SAVE_VERSION = 1`, `SAVE_KEY = 'tiefenkolonie.spielstand'`
  - `interface SaveV1 { v: 1; tick: number; stock: Stock; buildings: { kind: Kind | 'aufzug'; x; y; dir: Dir; inBuf: Item[]; outBuf: Item[]; progress: number; slot: BeltSlot | null }[] }`
  - `serialize(f: Factory): SaveV1`
  - `deserialize(map: BaseMap, data: unknown): Factory | null`. Gibt `null` zurück bei falscher Version oder falscher Form. Baut mit `new Factory(map, stock, false)` und setzt die Gebäude kostenlos.
  - `safeStorage(): Storage | null` (null, wenn `localStorage` fehlt oder wirft)
  - `loadSave(s: Storage | null): unknown` (null bei kaputtem JSON)
  - `writeSave(s, f): void` und `clearSave(s): void` (schlucken Fehler)

- [ ] **Step 1: Tests schreiben**
  - Kette aus Task 3 nach 300 Takten speichern und laden: gleicher Bestand und gleiche Gebäude. Nach weiteren 300 Takten liefern Original und Kopie denselben Bestand.
  - `deserialize` mit `{v: 99}`, `null`, `'kaputt'` oder einem Gebäude außerhalb der Karte → `null`.
  - `loadSave` mit gespeichertem `'{kaputt'` → `null`.
  - `writeSave(null, f)` wirft nicht.
  - Eine Speicher-Attrappe, deren `setItem` wirft → kein Fehler.
- [ ] **Step 2:** Tests rot.
- [ ] **Step 3:** Umsetzen.
- [ ] **Step 4:** Alle Tests grün.
- [ ] **Step 5:** Commit `Fabrik: Spielstand speichern`.

### Task 5: Basis-Szene: Karte, Kamera, Takt, Menü-Eingang

**Files:**
- Create: `tiefenkolonie/src/scenes/BaseScene.ts`
- Modify:
  - `src/scenes/BootScene.ts`: Texturen für Bodenkacheln (Boden, Fels, Eisenerz, Kupfererz), die vier Gebäude, den Aufzug und die vier Item-Sorten.
  - `src/scenes/MenuScene.ts`: Schaltfläche unter dem Start-Knopf, Taste B.
  - `src/main.ts`: neue Szenen registrieren.
  - `src/texts/de.ts`, `src/debug.ts`, `tests/e2e/smoke.mjs`

**Interfaces:**
- Consumes: Task 1–4.
- Produces:
  - `class BaseScene extends Phaser.Scene` (Schlüssel `'base'`) mit `factory: Factory`, `tileAt(screenX, screenY): {x, y}`, `tileToScreen(x, y): {x, y}` (Bildschirm-Mitte des Feldes), `saveNow(): void`, `resetGame(): void`.
  - Ereignisse auf `this.events`: `'stock'` (Bestand geändert), `'hint'` (Text).
  - In `de.ts`:
    - `T.menu.base = 'Basis (Beispiel)'`, `T.menu.baseHint = 'Taste B'`
    - `T.base.names`: Förderband, Bohrmine, Schmelze, Lager, Aufzug
    - `T.base.items`: Eisenerz, Kupfererz, Eisenbarren, Kupferbarren, Kristallerz
    - `T.base.reasons`:
      - rand: „Außerhalb des Baugeländes“
      - belegt: „Hier ist schon etwas gebaut“
      - keinErz: „Die Bohrmine muss auf einem Erzfeld stehen“
      - zuTeuer: „Nicht genug Barren im Lager“
    - `T.base.noRemove = 'Der Aufzug bleibt stehen'`
    - `T.base.back = 'Menü'`
    - `T.base.reset = 'Spielstand zurücksetzen'`, `T.base.resetAsk = 'Wirklich alles löschen?'`, `T.base.yes = 'Ja, löschen'`, `T.base.no = 'Abbrechen'`
    - `T.base.controls`: „Ziehen (rechte Maus) oder WASD: Kamera · Mausrad: Zoom · R: drehen · Rechtsklick: abreißen · Esc: abbrechen“
  - `__tk`:
    - `state().scene` kennt `'base'`
    - neu `__tk.base = { state(): { stock: Stock; buildings: number; items: number; tick: number }; place(kind, x, y, dir): PlaceCheck; ticks(n): void; tileToScreen(x, y): {x, y}; save(): void; clear(): void /* löscht Spielstand */ }`

- [ ] **Step 1: Rauchtest erweitern (rot)**
  - Neuer Abschnitt: Seite öffnen, `__tk.base.clear()`, neu laden, Taste B.
  - Prüfen: Szene `base`, 2 Gebäude, Eisenbarren 60.
  - Nach 3 s ist `tick` ≥ 20.
  - Bildschirmfoto `smoke-base.png`.
  - Danach `__tk.base.place('mine',22,9,0)`, `save()`, Seite neu laden, Taste B → 3 Gebäude, Eisenbarren 52.
- [ ] **Step 2:** `npm run smoke` → die neuen Prüfungen schlagen fehl.
- [ ] **Step 3: Umsetzen**
  - Boden, Fels und Erzfelder als Tilemap. Gebäude als Bilder, neu aufgebaut bei `onChange`.
  - Teile auf Bändern als wiederverwendete Bilder. Sie gleiten von `from` zur Feldmitte mit `age / BELT_TICKS`.
  - Kamera:
    - Grenzen 2048 × 1280, Start auf dem Aufzug, Zoom 1.
    - WASD verschiebt, rechte oder mittlere Maustaste ziehen verschiebt.
    - Mausrad zoomt 0,5–1,5 zur Mausposition hin.
    - Kontextmenü des Browsers aus.
  - Takt:
    - `acc += Math.min(delta, 1000)`, dann `while (acc >= TICK_MS && n < 10) tick()`.
    - Danach `acc` auf höchstens `TICK_MS` kürzen, damit kein Rückstau entsteht.
  - Speichern:
    - alle 10 s, beim `shutdown` der Szene und bei `pagehide`;
    - Laden mit `deserialize(...) ?? new Factory(createBaseMap())`.
  - Menü-Schaltfläche „Basis (Beispiel)“ und Taste B starten `'base'`. Die Schaltfläche „Menü“ oben rechts in der Basis führt zurück.
- [ ] **Step 4:** `npm run smoke` komplett ohne FEHLER, `npx vitest run` grün, `npx tsc --noEmit` ohne Fehler.
- [ ] **Step 5:** Commit `Fabrik: Basis-Szene mit Kamera und Speichern`.

### Task 6: Bauen, Abreißen, Leisten

**Files:**
- Create: `tiefenkolonie/src/scenes/BaseHudScene.ts` (Schlüssel `'basehud'`, wird von `base` gestartet und mit ihr beendet)
- Modify: `src/scenes/BaseScene.ts`, `src/main.ts`, `src/texts/de.ts`, `tests/e2e/smoke.mjs`

**Interfaces:**
- Consumes: Task 5.
- Produces: `BaseScene.selected: Kind | null`, `BaseScene.rotation: Dir`.

**Verhalten:**
- **Leiste oben:** Eisenbarren, Kupferbarren und Kristallerz mit Symbol, dazu „Menü“ und „Spielstand zurücksetzen“. Zurücksetzen fragt im Spiel nach: Ja löscht den Spielstand und baut die Startbasis neu.
- **Bauleiste unten:** 4 Felder mit Symbol, Name, Kosten und Taste 1–4. Ein Feld ist ausgegraut, wenn das Lager nicht reicht. Klick oder Taste wählt, erneutes Wählen oder Esc hebt die Auswahl auf.
- **Vorschau** am Mauszeiger: grün, wenn `check` ok ist, sonst rot. Bänder zeigen einen Pfeil.
- **Bauen:**
  - Linksklick setzt.
  - Band ziehen: Die Richtung folgt der Zugrichtung, also der waagrechten oder senkrechten Achse mit der größeren Strecke. Belegt werden alle Felder entlang dieser Linie, die `check` erlauben; die anderen werden übersprungen.
  - R dreht die Vorschau.
- **Abreißen:** Rechtsklick ohne Ziehen. Beim Aufzug erscheint ein Hinweis `T.base.noRemove`.
- **Hinweis** bei Ablehnung: der Text aus `T.base.reasons`, kurz in der Mitte unten.
- **Info beim Darüberfahren:**
  - Name;
  - bei Mine: Erzsorte und Speicher;
  - bei Schmelze: Rezept „Erz → Barren“, Fortschritt in %, Eingangs- und Ausgangsspeicher;
  - bei Band: das Teil darauf.
  - Die neuen Texte kommen nach `T.base`.
- Die Steuerungshilfe `T.base.controls` steht klein über der Bauleiste.

- [ ] **Step 1: Rauchtest erweitern (rot)**
  - Mit echter Maus und Tastatur, Koordinaten über `__tk.base.tileToScreen`:
    - Taste 2, Klick auf (22,9) → Mine steht, Eisenbarren 52.
    - Taste 1, Ziehen von (24,9) nach (28,9) → 5 Bänder.
    - Taste 3, Klick auf (29,9).
    - Taste 1, Ziehen (31,9)→(32,9).
    - Taste 4, Klick (33,9) → Eisenbarren 25.
  - `__tk.base.ticks(600)` → Eisenbarren > 25.
  - Bildschirmfoto `smoke-base-kette.png`.
  - Rechtsklick auf (29,9) → Schmelze weg, Eisenbarren um mindestens 10 gestiegen.
  - Taste 2, Klick auf (10,30) (kein Erz) → Gebäudezahl unverändert.
  - Rechtsklick auf den Aufzug → Gebäudezahl unverändert.
  - Zurücksetzen über die Schaltfläche, dann Ja → 2 Gebäude, Eisenbarren 60.
- [ ] **Step 2:** `npm run smoke` → die neuen Prüfungen schlagen fehl.
- [ ] **Step 3:** Umsetzen.
- [ ] **Step 4:** `npm run smoke` komplett ohne FEHLER, `npx vitest run` grün, `npx tsc --noEmit` ohne Fehler. Die beiden Bildschirmfotos selbst ansehen: Ist alles lesbar? Überlappt etwas? Ist der Fluss sichtbar?
- [ ] **Step 5:** Commit `Fabrik: Bauen, Abreißen, Leisten`.

### Task 7: Zum Ausprobieren bereitstellen

**Files:**
- Modify: `tiefenkolonie/README.md` (Abschnitt Basis und Steuerung)

- [ ] **Step 1:** `npm run build:artifact`. Lokal prüfen wie bisher: Phaser-CDN auf die lokale `phaser.min.js` umleiten, Menü → B → Basis lädt, keine Konsolenfehler.
- [ ] **Step 2:** Artefakt `019afea5-7ff8-4b64-825b-9f10099414a9` mit `publish_files` neu veröffentlichen. `base_version` vorher über `get_artifact` holen.
- [ ] **Step 3:** README ergänzen, commit `Fabrik-Beispiel: README`, push.
