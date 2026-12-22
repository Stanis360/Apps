// Rauchtest Endlosmodus: Frage nach dem Boss, Tieferfahren, zwei Bosse, Rekord, Tod, Flucht.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4179;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
let browser;
try {
  for (let i = 0; i < 50; i++) { try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); } }
  browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(String(e)));
  const tk = (fn, arg) => page.evaluate(`(${fn})(${JSON.stringify(arg) ?? ''})`);
  const state = () => tk(() => window.__tk.state());
  const scene = (n) => page.waitForFunction((x) => window.__tk && window.__tk.state().scene === x, n, { timeout: 15000 });
  const shot = (n) => page.screenshot({ path: path.join(root, `tests/e2e/smoke-${n}.png`) });
  const open = async () => { await page.goto(`http://localhost:${PORT}/?test=1&schnell=1&seed=4242`); await scene('base'); await sleep(300); };

  const run = (fn) => page.evaluate(`(${fn})(window.__game.scene.getScene('run'))`);
  /** Auf eine Szene warten und dabei Level-ups wegklicken. */
  const until = async (n) => {
    for (let i = 0; i < 80; i++) {
      const s = (await state()).scene;
      if (s === n) { await sleep(700); return; }
      if (s === 'levelup') await page.keyboard.press('1');
      await sleep(200);
    }
    throw new Error(`Szene ${n} kam nicht, stattdessen ${(await state()).scene}`);
  };
  const start = async (cls = '1') => {
    await scene('base');
    await sleep(600);
    await page.keyboard.press('Enter');
    await scene('menu');
    await sleep(200);
    await page.keyboard.press(cls);
    await page.keyboard.press('Enter');
    await scene('run');
    await sleep(700);
    await tk(() => window.__tk.setInvincible(true));
  };
  const beatBoss = async (kind = 'boss') => { await tk((k) => { window.__tk.spawn(k, 1); window.__tk.killBoss(); }, kind); };
  const deeper = async (depth) => {
    // die Karten nehmen erst nach einer kurzen Sperre (Spielzeit) Tasten an
    for (let i = 0; i < 20 && (await state()).scene === 'descend'; i++) { await page.keyboard.press('2'); await sleep(250); }
    await page.waitForFunction((d) => window.__tk.state().scene === 'run' && window.__tk.state().depth === d, depth, { timeout: 15000 });
    await sleep(500);
    await tk(() => window.__tk.setInvincible(true));
  };

  // 1) Gesperrt: ohne Königin endet der Einsatz wie bisher
  await open();
  await start();
  await beatBoss();
  await until('result');
  check((await state()).result.outcome === 'sieg', 'Ohne Königin endet der Einsatz nach dem Boss');
  await page.keyboard.press('Enter');

  // 2) Frei: Frage kommt, auch wenn noch ein Level-up offen ist
  await scene('base');
  await tk(() => window.__tk.unlockLayer(3));
  await start();
  await tk(() => { window.__tk.giveOre(50); window.__tk.upgrade('leben', 2); window.__tk.upgrade('drohne'); window.__tk.hurt(0); });
  await run((r) => { r.shield = 40; r.veinsMined = 3; r.state.hp = 77; });
  const before = await state();
  await tk(() => { window.__tk.grantXp(5); });
  await beatBoss();
  await until('descend');
  await shot('endlos-frage');
  let s = await state();
  check(s.ore === before.ore + 25, `Boss-Erz zählt sofort (${s.ore})`);
  await tk(() => window.__tk.hurt(9999));
  check((await state()).hp > 0, 'Nach dem Sieg trifft nichts mehr');
  const oldSeed = (await tk(() => window.__tk.caveInfo())).seed;

  // 3) Tiefer: alles kommt mit, neue Höhle, stärkere Gegner
  const kept = await state();
  await deeper(1);
  s = await state();
  check(s.ore === kept.ore && s.level === kept.level && s.drones === 1 && s.maxHp === kept.maxHp && Math.abs(s.hp - kept.hp) < 1, `Beute, Level, Karten und Leben kommen mit (Leben ${s.hp}/${s.maxHp})`);
  check(s.shield === 40 && s.veinsMined === 3, 'Schild und Adern-Zähler kommen mit');
  const cave = await tk(() => window.__tk.caveInfo());
  check(cave.seed !== oldSeed && s.veins >= 6, `Neue Höhle mit vollen Adern (${s.veins})`);
  const hp = await run((r) => r.spawnEnemyAt('spucker', r.player.x + 200, r.player.y).maxHp);
  check(hp === 45, `Tiefe 1: 1,5-faches Leben (Spucker ${hp})`);
  await shot('endlos-tiefe1');

  // 4) Boss kommt nach der Zeit der Tiefe von selbst
  await run((r) => { r.depthStart = r.state.timeSec - r.runSec + 0.5; });
  for (let i = 0; i < 40 && !(await state()).kinds.boss; i++) { if ((await state()).scene === 'levelup') await page.keyboard.press('1'); await sleep(150); }
  check((await state()).kinds.boss === 1, 'Am Ende der Tiefe kommt der Boss');
  const calm = await run((r) => ({ dps: r.bosses[0].contactDps, rage: r.bosses[0].rage }));
  await run((r) => { r.bosses[0].bornAt = r.state.timeSec - 81; });
  for (let i = 0; i < 20 && (await run((r) => r.bosses[0].rage)) < 2; i++) { if ((await state()).scene === 'levelup') await page.keyboard.press('1'); await sleep(150); }
  const mad = await run((r) => ({ dps: r.bosses[0].contactDps, rage: r.bosses[0].rage }));
  check(calm.rage === 0 && mad.rage === 2 && Math.abs(mad.dps / calm.dps - 1.96) < 0.01, `Boss wird mit der Zeit wütender (Stufe ${mad.rage}, Schaden ×${(mad.dps / calm.dps).toFixed(2)})`);
  await sleep(300);
  await shot('endlos-wut');
  await tk(() => window.__tk.killBoss());
  await until('descend');
  check((await tk(() => window.__tk.records())).soldat[1] === 1, 'Rekord Tiefe 1 ist gespeichert');

  // 5) Bis Tiefe 5: zwei Bosse, erst beide beenden die Tiefe
  for (let d = 2; d <= 5; d++) {
    await deeper(d);
    if (d < 5) { await beatBoss(); await until('descend'); }
  }
  await run((r) => { r.depthStart = r.state.timeSec - r.runSec + 0.5; });
  for (let i = 0; i < 40 && !((await state()).kinds.boss && (await state()).kinds.koenigin); i++) { if ((await state()).scene === 'levelup') await page.keyboard.press('1'); await sleep(150); }
  s = await state();
  check(s.kinds.boss === 1 && s.kinds.koenigin === 1, 'Tiefe 5: Brutmutter und Königin zusammen');
  await sleep(600);
  await shot('endlos-zwei-bosse');
  await run((r) => { const b = r.bosses[0]; r.damageEnemy(b, b.hp); });
  await sleep(500);
  s = await state();
  check(s.scene !== 'descend' && s.scene !== 'result' && s.bossHp > 0, 'Ein Boss allein beendet die Tiefe nicht');
  await tk(() => window.__tk.killBoss());
  await until('descend');
  await shot('endlos-frage5');

  // 6) Beute sichern per Klick
  const secured = (await state()).ore;
  const stock = (await tk(() => window.__tk.base.state())).stock.kristallerz;
  const p = await tk(() => window.__tk.descendPos('up'));
  await page.mouse.click(p.x, p.y);
  await scene('result');
  await sleep(400);
  s = await state();
  check(s.result.outcome === 'sieg' && s.result.depth === 5 && s.result.newRecord && s.result.ore === secured, `Ergebnis: Tiefe 5, neuer Rekord, ${s.result.ore} Erz`);
  check((await tk(() => window.__tk.base.state())).stock.kristallerz === stock + secured, 'Beute genau einmal im Lager');
  await shot('endlos-ergebnis');
  await page.keyboard.press('Enter');

  // 7) Neuer Einsatz beginnt wieder bei null; Tod in Tiefe 1 kostet die Hälfte von allem
  await start();
  s = await state();
  check(s.depth === 0 && s.level === 1 && s.ore === 0 && s.maxHp === 100, 'Neuer Einsatz startet frisch');
  await tk(() => window.__tk.giveOre(75));
  await beatBoss();
  await until('descend');
  await deeper(1);
  await tk(() => { window.__tk.setInvincible(false); window.__tk.hurt(9999); });
  await until('result');
  s = await state();
  check(s.result.outcome === 'tod' && s.result.ore === 50 && s.result.depth === 0 && !s.result.newRecord, `Tod in Tiefe 1: ${s.result.ore} von 100 Erz bleiben`);
  await page.keyboard.press('Enter');

  // 8) Flucht aus Tiefe 1 behält alles
  await start();
  await tk(() => window.__tk.giveOre(75));
  await beatBoss();
  await until('descend');
  await deeper(1);
  await tk(() => { const e = window.__tk.mapInfo().elevator; window.__tk.teleport(e.x, e.y); });
  await until('result');
  s = await state();
  check(s.result.outcome === 'flucht' && s.result.ore === 100, `Flucht aus Tiefe 1 behält alles (${s.result.ore})`);

  await page.keyboard.press('Enter');

  // 8b) Käferzähmer: das Rudel kommt mit
  await scene('base');
  await tk(() => window.__tk.prestige.set({ founded: 1 }));
  await start('5');
  await run((r) => { while (r.pack.count < 4) r.pack.hatch(r.player.x, r.player.y); });
  await beatBoss();
  await until('descend');
  const pack = (await state()).bugs;
  await deeper(1);
  check((await state()).bugs === pack && pack >= 4, `Käferrudel kommt mit (${pack})`);

  // 8c) Brenner: Flammenwerfer läuft in der nächsten Höhle weiter
  await open();
  await tk(() => window.__tk.prestige.set({ founded: 9 }));
  await start('6');
  await beatBoss();
  await until('descend');
  await deeper(1);
  check(await run((r) => r.classId === 'brenner' && !!r.flame && r.depth === 1), 'Brenner behält den Flammenwerfer');

  // 9) Rekord steht nach dem Neuladen im Menü
  await open();
  check((await tk(() => window.__tk.records())).soldat[1] === 5, 'Rekord übersteht das Neuladen');
  await page.keyboard.press('Enter');
  await scene('menu');
  await sleep(400);
  await tk(() => window.__tk.progress.give('soldat', 60));
  await page.keyboard.press('Escape');
  await scene('base');
  await sleep(500);
  await page.keyboard.press('Enter');
  await scene('menu');
  await sleep(400);
  await shot('endlos-menue');
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
