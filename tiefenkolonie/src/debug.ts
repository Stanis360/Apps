import type Phaser from 'phaser';
import type { RunScene } from './scenes/RunScene';
import type { BaseScene } from './scenes/BaseScene';
import type { BaseHudScene } from './scenes/BaseHudScene';
import type { Dir, Kind } from './logic/factory';
import { clearSave, safeStorage } from './logic/factorySave';
import { host } from './scenes/host';
import { audio } from './audio';
import { allFloorConnected, isFloor, nearestFloor, TILE } from './logic/cave';
import type { EnemyKind } from './logic/layers';
import type { Item, StockItem } from './logic/factory';
import type { UpgradeId } from './logic/upgrades';
import { checkCave } from './logic/caveGen';
import type { ZoneId } from './logic/baseMap';
import { DRILLS, DRILL_KINDS } from './logic/drills';
import type { BossKind } from './scenes/BaseHudScene';
import { Dash } from './logic/dash';
import { nearest } from './logic/targeting';
import { LAYERS, type LayerId } from './logic/layers';
import type { SkillId } from './logic/skills';
import type { Prestige } from './logic/prestige';
import type { ClassId } from './logic/stats';
import type { DescendScene } from './scenes/DescendScene';
import type { StarTreeScene } from './scenes/StarTreeScene';
import type { SkillTreeScene } from './scenes/SkillTreeScene';

/** Testzugang für den automatischen Rauchtest (nur mit ?test=1). */
function kindCount(r: RunScene): Record<string, number> {
  const out: Record<string, number> = {};
  for (const e of r.activeEnemies()) out[e.kind] = (out[e.kind] ?? 0) + 1;
  return out;
}

export function installTestHook(game: Phaser.Game) {
  const sm = game.scene;
  const run = () => sm.getScene('run') as RunScene;
  const base = () => sm.getScene('base') as BaseScene;
  const hook = {
    state() {
      let scene = 'boot';
      if (sm.isActive('result')) scene = 'result';
      else if (sm.isActive('levelup')) scene = 'levelup';
      else if (sm.isActive('descend')) scene = 'descend';
      else if (sm.isActive('run') || sm.isPaused('run')) scene = 'run';
      else if (sm.isActive('base')) scene = 'base';
      else if (sm.isActive('menu')) scene = 'menu';
      else if (sm.isActive('skills')) scene = 'skills';
      else if (sm.isActive('stars')) scene = 'stars';
      const r = run();
      const inRun = scene === 'run' || scene === 'levelup' || scene === 'descend';
      const snap = inRun ? r.snapshot() : { hp: 0, level: 0, enemies: 0, timeSec: 0, ore: 0, bossHp: 0, shots: 0, veins: 0, turretMax: 0, grenades: 0 };
      return {
        scene, ...snap, turrets: inRun ? r.turretCount() : 0, paused: sm.isPaused('run') && !sm.isActive('levelup') && !sm.isActive('descend'),
        layer: inRun ? r.layer : 0, menuLayer: game.registry.get('lastLayer') ?? 1,
        awake: inRun ? r.awake : false, menuAwake: game.registry.get('lastAwake') ?? false,
        kinds: inRun ? kindCount(r) : {},
        warnings: inRun ? r.warnings : 0,
        swarmFliers: inRun ? r.swarmFliers : 0,
        pillars: inRun ? r.pillars.length : 0,
        pillarsGone: inRun ? r.pillarsGone : 0,
        beams: inRun ? r.beams : 0,
        result: scene === 'result' ? (game.scene.getScene('result') as unknown as { last: unknown }).last : null,
        fliersOverWall: inRun ? r.activeEnemies().filter((e) => e.kind === 'splitterflieger' && !isFloor(r.map, Math.floor(e.x / TILE), Math.floor(e.y / TILE))).length : 0,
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
    records: () => JSON.parse(JSON.stringify(host().records)),
    descendPos: (name: 'up' | 'down') => (sm.getScene('descend') as DescendScene).pos(name),
    prestige: {
      state: () => JSON.parse(JSON.stringify(host().prestige)),
      set: (o: Partial<Prestige>) => { Object.assign(host().prestige, o); host().save(); },
      pos: (name: string) => (sm.getScene('stars') as StarTreeScene).pos(name),
    },
    hurt(n: number) {
      run().hurtPlayer(n);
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
    /** n Gegner in 300 px Abstand um den Spieler; Läufer auf dem nächsten Boden, Flieger auch über Wänden. */
    spawn(kind: EnemyKind, n: number) {
      const r = run();
      for (let i = 0; i < n; i++) {
        const a = (i / n) * Math.PI * 2 + Math.random() * 0.3;
        let x = r.player.x + Math.cos(a) * 300, y = r.player.y + Math.sin(a) * 300;
        if (kind !== 'splitterflieger') ({ x, y } = nearestFloor(r.map, x, y));
        r.spawnEnemyAt(kind, x, y);
      }
    },
    /** Leben aller aktiven Bosse auf 0. */
    killBoss() {
      const r = run();
      if (r.urnest?.mutter) Object.assign(r.urnest.mutter.cycle, { stage: 2, mode: 'kampf' }); // sonst trinkt sie
      for (const b of [...r.bosses]) if (b.active) { b.hidden = false; r.damageEnemy(b, b.hp * 10); } // auch durch Platten
    },
    fps() {
      return game.loop.actualFps;
    },
    /** Käfer läuft nach rechts; Kugel von vorne (fliegt nach links) und von hinten (fliegt nach rechts), je 10 Schaden. */
    armorTest() {
      const r = run();
      const p = nearestFloor(r.map, r.player.x + 200, r.player.y);
      const e = r.spawnEnemyAt('panzerkaefer', p.x, p.y);
      e.facing = 0;
      const front = r.shotHit(e, 10, -500, 0);
      const back = r.shotHit(e, 10, 500, 0);
      e.destroy();
      return [front, back];
    },
    /** Liegen alle Erfahrungs-Kristalle auf Boden? */
    gemsOnFloor() {
      const r = run();
      return r.gemPositions().every((g) => isFloor(r.map, Math.floor(g.x / TILE), Math.floor(g.y / TILE)));
    },
    setRegistry(key: string, value: unknown) {
      game.registry.set(key, value);
    },
    /** Schicht als freigeschaltet eintragen (Boss der Schicht davor besiegt). */
    unlockLayer(n: LayerId) {
      if (n > 1 && !host().progress.bossesBeaten.includes((n - 1) as LayerId)) host().progress.bossesBeaten.push((n - 1) as LayerId);
      host().save();
    },
    /** Säulen-Sperrfelder und lebende Erzadern (Rauchtest). */
    pillarAvoid() {
      const r = run();
      return { avoid: r.pillarAvoid(), veins: r.veinTiles() };
    },
    /** Text der Erz-Anzeige im HUD. */
    hudOreText() {
      return (game.scene.getScene('hud') as unknown as { oreText: { text: string } }).oreText.text;
    },
    /** Töne: was gespielt wurde, welche Musik läuft, Lautstärken. */
    audio() {
      return audio.debug();
    },
    /** Säure genau auf den Spieler legen, Dash starten, Berührung prüfen: bleibt die Säure? */
    acidDashTest() {
      const r = run();
      // eigener Dash, damit die Abklingzeit des echten Dashs egal ist
      const real = r.dash;
      r.dash = new Dash(1, 150);
      r.dash.tryStart(1, 0);
      const hp = r.state.hp;
      r.fireAcid(r.player.x, r.player.y, 0, 0, 5);
      const before = r.acid.countActive(true);
      r.acidContact();
      r.dash = real;
      return { kept: r.acid.countActive(true) === before, hpLost: hp - r.state.hp };
    },
    caveConnected() {
      const r = run();
      return allFloorConnected(r.map, { x: Math.floor(r.player.x / TILE), y: Math.floor(r.player.y / TILE) });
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
      storage() {
        const f = host().factory;
        const hud = sm.getScene('basehud') as BaseHudScene;
        return { tier: f.storageTier, cap: f.capacity(), topText: hud.stockLabel('kupferbarren'), stahl: hud.stockLabel('stahl') };
      },
      zones() {
        return { unlocked: [...host().factory.unlocked], views: base().lockedViews() };
      },
      power() {
        const f = host().factory;
        return { cap: f.powerCap, need: f.powerNeed, bonus: f.powerBonus, label: (sm.getScene('basehud') as BaseHudScene).powerLabel(), views: base().poweredViews() };
      },
      /** Bosse 3 und 4 als besiegt eintragen, damit Glutofen, Montagewerk und Bohrer frei sind. */
      unlockDrills() {
        (host().progress.bossesBeaten as number[]).push(...DRILL_KINDS.map((k) => DRILLS[k].unlockBoss));
        host().factory.onChange?.();
      },
      unlockZone(id: ZoneId) {
        host().factory.unlocked.add(id);
        host().factory.onChange?.();
      },
      /** Glutstein im Ofen auf diesem Feld und seine Leistung. */
      oven(x: number, y: number) {
        const f = host().factory;
        return { fuel: f.at(x, y)?.fuel ?? 0, load: f.glutLoad };
      },
      drillPos(kind: BossKind) {
        return (sm.getScene('basehud') as BaseHudScene).drillPos(kind);
      },
      toolPos(name: string) {
        return (sm.getScene('basehud') as BaseHudScene).toolPos(name);
      },
      coreViews() {
        return base().coreViews();
      },
      /** Module, Steckplätze und gezeigte Seite der Bauleiste. */
      lab() {
        const f = host().factory;
        return { modules: { ...f.modules }, slots: f.slots, fitted: [...f.fitted], page: base().page };
      },
      orders() {
        const f = host().factory;
        return { orders: f.orders.map((o) => ({ ...o })), delivered: f.delivered };
      },
      hoverText() {
        return (sm.getScene('basehud') as BaseHudScene).hoverShown();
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
