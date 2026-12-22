# Tiefenkolonie – Fabrik, Stufe 2 (Werkbank, Schmieden, Basis ↔ Einsatz) – Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Die Fabrik erzeugt Waffenteile, die Schmieden heben Waffen- und Rüstungs-Stufe mit Kristallerz. Das Spiel startet in der Basis, der Aufzug führt in den Einsatz, die Beute kommt als Kristallerz zurück. Die Fabrik läuft auch während des Einsatzes weiter.

**Architecture:**
- Neue Regeln kommen in `src/logic/factory.ts`. Ein neuer `FactoryHost` (`src/logic/factoryHost.ts`) besitzt die eine Fabrik, rechnet die Takte und speichert. Getaktet wird er von `main.ts` über das Phaser-Ereignis `step`, also unabhängig davon, welche Szene gerade läuft.
- Die Szenen holen sich die Fabrik über `host()` (`src/scenes/host.ts`).
- Der Spielstand bekommt Version 2. Spielstände der Version 1 werden übernommen.

**Tech Stack:** Phaser 4.3, TypeScript 7, Vite 8, Vitest 5, Playwright.

**Spec:** `docs/superpowers/specs/2026-12-21-tiefenkolonie-fabrik-design.md` (Stufe 2)

## Global Constraints

- **Werkbank:**
  - 2 × 2, kostet 10 Eisenbarren und 5 Kupferbarren.
  - Rezept: 2 Eisenbarren + 1 Kupferbarren → 1 Waffenteil in 30 Takten.
  - Eingang je Zutat höchstens 10.
- **Waffenschmiede und Rüstungsschmiede:** 2 × 2, kosten je 20 Eisenbarren und 10 Kupferbarren.
- **Stufen** 1 bis 5. Kosten von Stufe n auf n+1:
  - Waffe: `round(10 × 1,6^(n−1))` Waffenteile.
  - Rüstung: `round(15 × 1,6^(n−1))` Eisenbarren.
  - Kristallerz für beide: `round(10 × 1,6^(n−1))`.
  - Ergebnis: Waffe 10/16/26/41, Rüstung 15/24/38/61, Kristallerz 10/16/26/41.
- **Topf:**
  - Je Art gibt es einen gemeinsamen Topf. Er nimmt nur bis zu den Kosten der nächsten Stufe an, bei Stufe 5 nichts mehr.
  - Ist der Topf voll und liegt genug Kristallerz im Lager, wird beides abgebucht, und die Stufe steigt.
  - Wird die letzte Schmiede einer Art abgerissen, kommt der Topf ins Lager.
- **Wirkung:**
  - Waffe: +20 % Schaden der **Hauptwaffe** je Stufe über 1.
  - Rüstung: +20 maximales Leben je Stufe über 1.
- **Ablauf:**
  - Das Spiel startet in der Basis.
  - Klick auf den Aufzug (oder Enter) führt zur Klassenwahl.
  - Die Klassenwahl hat „Zurück zur Basis“ (Esc).
  - Nach dem Ergebnis geht es zurück in die Basis. Die Beute (bei Tod halbiert, wie bisher) kommt als Kristallerz ins Lager.
- **Takte:** Die Fabrik läuft in allen Szenen, auch in Pause und Stufenaufstieg. Ein Tab im Hintergrund steht still. Höchstens 10 Takte pro Bild.
- **Speichern:** alle 10 s, beim Start eines Einsatzes, nach dem Ergebnis und bei `pagehide`.
- **Bedienung:**
  - Bauleiste mit 7 Gebäuden, Tasten 1–7.
  - Oben: Eisenbarren, Kupferbarren, Kristallerz, Waffen-Stufe und Rüstungs-Stufe.
  - Linksklick ohne Auswahl auf eine Schmiede zeigt, was bis zur nächsten Stufe fehlt.
- Alle Texte in `src/texts/de.ts`.

## Review Focus

- **Schmiede abreißen, während der Topf gefüllt ist, und eine zweite steht noch** → Topf bleibt; erst die letzte gibt ihn ins Lager (Test in Task 1).
- **Stufe 5 erreicht** → Schmiede nimmt nichts mehr an, Band staut, kein Absturz (Test in Task 1).
- **Alter Spielstand (Version 1)** → wird übernommen, Stufen 1, Töpfe leer (Test in Task 2).
- **Kristallerz-Gutschrift doppelt** (Ergebnis-Szene neu betreten) → genau einmal gutgeschrieben (Test in Task 3 und Rauchtest in Task 5).
- **Fabrik läuft weiter, während der Einsatz läuft oder pausiert ist** → Takte steigen (Rauchtest in Task 5).

---

### Task 1: Werkbank, Schmieden, Stufen (Logik)

**Files:**
- Modify: `tiefenkolonie/src/logic/factory.ts`
- Test: `tiefenkolonie/tests/factoryForge.test.ts`; `tests/factoryBuild.test.ts` an den neuen Bestand anpassen.

**Interfaces:**
- Produces:
  - Typen erweitert: `Item` + `'waffenteil'`; `Kind` + `'werkbank' | 'waffenschmiede' | 'ruestungsschmiede'`.
  - `START_STOCK.waffenteil = 0`; `WORKBENCH_TICKS = 30`.
  - `type GearKind = 'waffe' | 'ruestung'`, `MAX_TIER = 5`.
  - `forgeCost(g: GearKind, tier: number): { parts: number; crystal: number } | null` (null ab Stufe 5).
  - `gearBonus(tiers: Record<GearKind, number>): { damageMult: number; hpBonus: number }`.
  - `Factory.tiers: Record<GearKind, number>` (Start 1), `Factory.pots: Record<GearKind, number>` (Start 0).

- [ ] Tests:
  - Kosten-Tabelle; `forgeCost('waffe', 5) === null`; `gearBonus({waffe: 3, ruestung: 2})` → `{ damageMult: 1.4, hpBonus: 20 }`.
  - Werkbank: mit 2 Fe + 1 Cu nach 30 Takten 1 Waffenteil; nimmt keinen Erz an; höchstens 10 je Zutat.
  - Waffenschmiede nimmt Waffenteile bis zu 10 an. Mit 10 Kristallerz im Lager steigt sie auf Stufe 2; Topf 0, Kristallerz 0. Ohne Kristallerz bleibt der Topf bei 10, das Band staut.
  - Rüstungsschmiede nimmt Eisenbarren, aber keine Waffenteile.
  - Zwei Schmieden teilen den Topf. Abriss der ersten lässt den Topf stehen, Abriss der zweiten legt ihn ins Lager.
  - Bei Stufe 5 wird nichts angenommen.
  - Ganze Kette Werkbank → Band → Waffenschmiede mit Kristallerz im Lager → Stufe steigt.
- [ ] Rot sehen → umsetzen → grün → commit.

### Task 2: Spielstand Version 2

**Files:**
- Modify: `tiefenkolonie/src/logic/factorySave.ts`
- Test: `tiefenkolonie/tests/factorySave.test.ts`

**Interfaces:**
- `SAVE_VERSION = 2`.
- `SaveV2 = SaveV1` mit `v: 2`, `tiers`, `pots`; der Bestand enthält `waffenteil`.
- `deserialize` nimmt v1 und v2 an.

- [ ] Tests:
  - Speichern und Laden erhält Stufen und Töpfe.
  - Ein v1-Spielstand (ohne waffenteil, tiers, pots) lädt mit Stufen 1, Töpfen 0, waffenteil 0.
  - Stufe 0 oder 6 und negativer Topf → null.
- [ ] Rot → umsetzen → grün → commit.

### Task 3: FactoryHost

**Files:**
- Create: `tiefenkolonie/src/logic/factoryHost.ts`
- Test: `tiefenkolonie/tests/factoryHost.test.ts`

**Interfaces:**
- `class FactoryHost`:
  - `constructor(map: BaseMap, storage: Storage | null)`: lädt den Spielstand oder baut eine frische Fabrik.
  - `factory: Factory`, `frac: number` (Bruchteil bis zum nächsten Takt, zum Zeichnen).
  - `update(deltaMs: number): number`: gerechnete Takte, mit Speichern alle 10 s.
  - `save(): void`, `reset(): void`, `onReset?: () => void`.
  - `creditRun(runId: number, crystal: number): boolean`: schreibt einmal je `runId` gut, speichert, sonst false.

- [ ] Tests:
  - `update(1000)` → 10 Takte.
  - `update(5000)` → 10 Takte (gedeckelt, kein Rückstau).
  - Nach 10 s Spielzeit steht der Spielstand im Speicher.
  - `reset()` → frische Fabrik, `onReset` gerufen.
  - `creditRun(7, 30)` zweimal → nur 30 Kristallerz.
  - Lädt beim Bau einen vorhandenen Spielstand.
- [ ] Rot → umsetzen → grün → commit.

### Task 4: Basis mit neuen Gebäuden und FactoryHost

**Files:**
- Create: `tiefenkolonie/src/scenes/host.ts` (`host(): FactoryHost`, einmalig erzeugt).
- Modify:
  - `src/main.ts`: `game.events.on('step', (_t, d) => host().update(d))` und `pagehide` → `host().save()`.
  - `src/scenes/BaseScene.ts`: kein eigener Takt mehr; Fabrik aus `host()`; `resetGame` → `host().reset()`.
  - `src/scenes/BaseHudScene.ts`: 7 Karten, Ausrüstung oben.
  - `src/scenes/BootScene.ts`: Texturen für Werkbank, Schmieden und das Waffenteil.
  - `src/texts/de.ts`, `src/debug.ts`, `tests/e2e/smoke.mjs`

- [ ] **Rauchtest (rot):**
  - Taste 5 und Klick setzt eine Werkbank.
  - Taste 6 und Klick setzt eine Waffenschmiede.
  - Kristallerz über `__tk.base.give('kristallerz', 10)` und Waffenteile über ein Band in die Schmiede → nach Takten steht oben „Waffe Stufe 2“. Prüfung über `__tk.base.state().tiers.waffe === 2`.
- [ ] Umsetzen. Linksklick ohne Auswahl auf eine Schmiede zeigt einen Hinweis „Noch … bis Stufe …“. Bildschirmfotos ansehen.
- [ ] Rauchtest, Unit-Tests und tsc grün → commit.

### Task 5: Ablauf Basis ↔ Einsatz

**Files:**
- Modify:
  - `src/scenes/BootScene.ts`: startet `base`.
  - `src/scenes/BaseScene.ts`: Aufzug-Klick oder Enter → `menu`, speichert.
  - `src/scenes/MenuScene.ts`: Knopf „Zurück zur Basis“ und Esc statt „Basis (Beispiel)“.
  - `src/scenes/RunScene.ts`: Ausrüstung anwenden; `runId` mitgeben.
  - `src/scenes/ResultScene.ts`: Gutschrift über `creditRun`, Knopf „Zur Basis“, Zeile „+n Kristallerz ins Lager“.
  - `src/texts/de.ts`, `tests/e2e/smoke.mjs` (`open()` geht jetzt über die Basis).

- [ ] **Rauchtest (rot):**
  - Spiel startet in `base`. Enter → `menu`. Esc → `base`.
  - Mit Waffen-Stufe 3 und Rüstungs-Stufe 2 (über `__tk.base.setTiers`) startet der Lauf mit 120 Leben.
  - Den Schadensfaktor liefert `__tk.state().gearDamage === 1.4`.
  - Während des Laufs steigen die Fabrik-Takte.
  - Nach der Flucht mit Erz (z. B. über `__tk.giveOre(5)`) zeigt das Ergebnis die Gutschrift. Zurück in der Basis ist das Kristallerz um genau den Wert gestiegen, auch nach erneutem Betreten.
- [ ] Umsetzen, grün, commit.

### Task 6: README und Version zum Ausprobieren

- [ ] README um Werkbank, Schmieden und Ablauf ergänzen.
- [ ] Nach der Schlussprüfung `build:artifact`, lokal prüfen und das Artefakt aktualisieren.
