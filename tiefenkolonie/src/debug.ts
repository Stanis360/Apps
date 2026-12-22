import type Phaser from 'phaser';
import type { RunScene } from './scenes/RunScene';
import type { BaseScene } from './scenes/BaseScene';
import type { BaseHudScene } from './scenes/BaseHudScene';
import type { Dir, Kind } from './logic/factory';
import { clearSave, safeStorage } from './logic/factorySave';
import { host } from './scenes/host';
import { isFloor, TILE } from './logic/cave';
import type { Item, StockItem } from './logic/factory';
import type { UpgradeId } from './logic/upgrades';
import { checkCave } from './logic/caveGen';
import { nearest } from './logic/targeting';
import { LAYERS, type LayerId } from './logic/layers';
import type { SkillId } from './logic/skills';
import type { ClassId } from './logic/stats';
import type { SkillTreeScene } from './scenes/SkillTreeScene';

/** Testzugang für den automatischen Rauchtest (nur mit ?test=1). */
export function installTestHook(game: Phaser.Game) {
  const sm = game.scene;
  const run = () => sm.getScene('run') as RunScene;
  const base = () => sm.getScene('base') as BaseScene;
  const hook = {
    state() {
      let scene = 'boot';
      if (sm.isActive('result')) scene = 'result';
      else if (sm.isActive('levelup')) scene = 'levelup';
      else if (sm.isActive('run') || sm.isPaused('run')) scene = 'run';
      else if (sm.isActive('base')) scene = 'base';
      else if (sm.isActive('menu')) scene = 'menu';
      else if (sm.isActive('skills')) scene = 'skills';
      const r = run();
      const inRun = scene === 'run' || scene === 'levelup';
      const snap = inRun ? r.snapshot() : { hp: 0, level: 0, enemies: 0, timeSec: 0, ore: 0, bossHp: 0, shots: 0, veins: 0, turretMax: 0, grenades: 0 };
      return {
        scene, ...snap, turrets: inRun ? r.turretCount() : 0, paused: sm.isPaused('run') && !sm.isActive('levelup'),
        layer: inRun ? r.layer : 0, menuLayer: game.registry.get('lastLayer') ?? 1,
      };
    },
    shotAges() {
      return run().shotAges();
    },
    pendingLevels() {
      return run().pendingLevels;
    },
    progress: {
      state: () => JSON.parse(JSON.stringify(host().progress)),
      give: (c: ClassId, xp: number) => { host().progress.xp[c] += xp; host().save(); },
      cardPos: (id: SkillId) => (sm.getScene('skills') as SkillTreeScene).cardPos(id),
    },
    /** Spieler neben den nächsten Gegner setzen, damit Nahkampf-Prüfungen nicht vom Höhlenweg abhängen. */
    goToEnemy() {
      const r = run();
      const e = nearest({ x: r.player.x, y: r.player.y }, r.activeEnemies(), 1e6);
      if (!e) return false;
      const t = { x: Math.floor(e.x / TILE), y: Math.floor(e.y / TILE) };
      if (!isFloor(r.map, t.x, t.y)) return false;
      r.teleport(t.x, t.y);
      return true;
    },
    setRegistry(key: string, value: unknown) {
      game.registry.set(key, value);
    },
    /** Schicht als freigeschaltet eintragen (Boss der Schicht davor besiegt). */
    unlockLayer(n: LayerId) {
      if (n > 1 && !host().progress.bossesBeaten.includes((n - 1) as LayerId)) host().progress.bossesBeaten.push((n - 1) as LayerId);
      host().save();
    },
    caveInfo() {
      const r = run();
      return { width: r.map.width, height: r.map.height, seed: r.seed, layer: r.layer, check: checkCave(r.map, LAYERS[r.layer].cave) };
    },
    /** Upgrade n-mal geben, wie beim Levelaufstieg. */
    upgrade(id: UpgradeId, n = 1) {
      for (let i = 0; i < n; i++) run().applyChoice(id);
    },
    /** Bodenfeld, rechts davon Wand (für den Dash-Test). */
    wallSpot() {
      const m = run().map;
      for (let y = 1; y < m.height - 1; y++) for (let x = 1; x < m.width - 2; x++) {
        if (isFloor(m, x, y) && !isFloor(m, x + 1, y) && !isFloor(m, x + 2, y) && isFloor(m, x - 1, y)) return { x, y };
      }
      return null;
    },
    floorAt(px: number, py: number) {
      return isFloor(run().map, Math.floor(px / TILE), Math.floor(py / TILE));
    },
    giveOre(n: number) {
      run().state.ore += n;
    },
    grantXp(n: number) {
      run().grantXp(n);
    },
    setInvincible(on: boolean) {
      run().invincible = on;
    },
    teleport(x: number, y: number) {
      run().teleport(x, y);
    },
    base: {
      state() {
        const f = host().factory;
        const all = f.all();
        return { stock: { ...f.stock }, buildings: all.length, items: f.beltItems(), tick: f.tickCount, belts: all.filter((b) => b.kind === 'band').length, tiers: { ...f.tiers }, pots: { ...f.pots } };
      },
      place(kind: Kind, x: number, y: number, dir: Dir) {
        return host().factory.place(kind, x, y, dir);
      },
      ticks(n: number) {
        for (let i = 0; i < n; i++) host().factory.tick();
      },
      tileToScreen(x: number, y: number) {
        return base().tileToScreen(x, y);
      },
      save() {
        host().save();
      },
      clear() {
        clearSave(safeStorage());
        host().reset();
      },
      give(item: StockItem, n: number) {
        host().factory.stock[item] += n;
        host().factory.onChange?.();
      },
      feed(x: number, y: number, item: Item, n: number) {
        const b = host().factory.at(x, y);
        if (b) for (let i = 0; i < n; i++) b.inBuf.push(item);
      },
      setTiers(waffe: number, ruestung: number) {
        host().factory.tiers = { waffe, ruestung };
      },
      button(name: string) {
        return (sm.getScene('basehud') as BaseHudScene).buttonPos(name);
      },
      kindAt(x: number, y: number) {
        return host().factory.at(x, y)?.kind ?? null;
      },
    },
    mapInfo() {
      const m = run().map;
      return { elevator: m.elevator, oreVeins: m.oreVeins, playerStart: m.playerStart };
    },
  };
  (window as unknown as { __tk: typeof hook; __game: Phaser.Game }).__tk = hook;
  (window as unknown as { __game: Phaser.Game }).__game = game;
  return hook;
}
