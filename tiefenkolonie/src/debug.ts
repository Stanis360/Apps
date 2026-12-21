import type Phaser from 'phaser';
import type { RunScene } from './scenes/RunScene';

/** Testzugang für den automatischen Rauchtest (nur mit ?test=1). */
export function installTestHook(game: Phaser.Game) {
  const sm = game.scene;
  const run = () => sm.getScene('run') as RunScene;
  const hook = {
    state() {
      let scene = 'boot';
      if (sm.isActive('result')) scene = 'result';
      else if (sm.isActive('levelup')) scene = 'levelup';
      else if (sm.isActive('run') || sm.isPaused('run')) scene = 'run';
      else if (sm.isActive('menu')) scene = 'menu';
      const r = run();
      const inRun = scene === 'run' || scene === 'levelup';
      const snap = inRun ? r.snapshot() : { hp: 0, level: 0, enemies: 0, timeSec: 0, ore: 0, bossHp: 0, shots: 0, veins: 0, turretMax: 0, grenades: 0 };
      return { scene, ...snap, turrets: inRun ? r.turretCount() : 0, paused: sm.isPaused('run') && !sm.isActive('levelup') };
    },
    shotAges() {
      return run().shotAges();
    },
    pendingLevels() {
      return run().pendingLevels;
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
    mapInfo() {
      const m = run().map;
      return { elevator: m.elevator, oreVeins: m.oreVeins, playerStart: m.playerStart };
    },
  };
  (window as unknown as { __tk: typeof hook }).__tk = hook;
  return hook;
}
