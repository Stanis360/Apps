// Rauchtest Brenner: Freischaltung, Flamme, Hitze, Hitzestoß, Karten und Skillbaum im Einsatz.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4178;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-brenner', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-brenner', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
let browser;
try {
  for (let i = 0; i < 50; i++) { try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); } }
  browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(String(e)));
  const scene = (n) => page.waitForFunction((x) => window.__tk && window.__tk.state().scene === x, n, { timeout: 15000 });
  const shot = (n) => page.screenshot({ path: path.join(root, `tests/e2e/smoke-${n}.png`) });
  const run = (fn, a) => page.evaluate(fn, a);
  const until = (fn) => page.waitForFunction(fn, null, { timeout: 8000 }).then(() => true, () => false);
  const selected = () => run(() => window.__game.scene.getScene('menu').selected);

  // ---- Freischaltung ----
  await page.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
  await scene('base');
  await run(() => window.__tk.prestige.set({ stars: 1, founded: 1 }));
  await page.keyboard.press('Enter');
  await scene('menu');
  await page.keyboard.press('1');
  await page.keyboard.press('6');
  check(await selected() === 'soldat', 'Nach nur einer Neugründung ist der Brenner gesperrt');
  await sleep(200);
  await shot('brenner-gesperrt');
  const fits = () => run(() => window.__game.scene.getScene('menu').cards.every(({ c }) => {
    const [, , , name, desc, pts] = c.list;
    return name.x + name.width <= c.width / 2 - 4 && desc.y + desc.height <= pts.y - pts.height + 2 && pts.width <= c.width - 16;
  }));
  check(await fits(), 'Texte passen auf alle sechs Karten (gesperrt)');
  await run(() => { window.__tk.prestige.set({ stars: 3, founded: 2 }); window.__game.scene.getScene('menu').scene.restart(); });
  await sleep(400);
  await page.keyboard.press('6');
  check(await selected() === 'brenner', 'Nach der zweiten Neugründung wählbar');
  check(await fits(), 'Texte passen auf alle sechs Karten (frei)');
  await sleep(200);
  await shot('brenner-menu');

  // ---- Einsatz ----
  await page.keyboard.press('Enter');
  await scene('run');
  await sleep(600);
  await run(() => {
    const R = window.R = window.__game.scene.getScene('run');
    window.F = R.flame;
    R.invincible = true;
    R.spawner.update = () => [];
    R.openLevelUp = () => {}; // kein Level-up mitten im Test
    window.up = (id, n = 1) => window.__tk.upgrade(id, n);
    window.clearAll = () => { for (const e of R.activeEnemies()) e.destroy(); };
    // steht still, damit die Messung stimmt
    window.put = (kind, dx, dy, hp = 1e5) => { const e = R.spawnEnemyAt(kind, R.player.x + dx, R.player.y + dy); e.hp = e.maxHp = hp; e.speed = 0; return e; };
    window.lost = (e) => e.maxHp - e.hp;
    clearAll();
  });
  let r = await run(() => [R.classId, R.state.hp, R.bullets.countActive(true)]);
  check(r.join() === 'brenner,110,0', `Start mit 110 Leben (${r})`);

  await run(() => { window.a = put('schwaermer', 70, 0); window.b = put('schwaermer', 100, 15); window.c = put('schwaermer', -110, 0); window.t0 = R.state.timeSec; });
  await until(() => lost(a) > 30);
  await shot('brenner-flamme');
  r = await run(() => [lost(a), lost(b), lost(c), (lost(a)) / (R.state.timeSec - t0), R.bullets.countActive(true)]);
  check(r[0] > 30 && r[1] > 20 && r[2] === 0, `Flamme trifft alle vorn, niemanden hinten (${r.slice(0, 3).map(Math.round)})`);
  check(r[4] === 0, 'Er schießt keine Kugeln');
  r = await run(() => { window.far = put('schwaermer', 0, 0); clearAll(); window.far = put('spucker', 200, 0); F.heat.value = 0.5; return 1; });
  await sleep(700);
  r = await run(() => [lost(far), F.firing, F.heat.value]);
  check(r[0] === 0 && !r[1] && r[2] < 0.4, `Außer Reichweite: kein Feuer, er kühlt ab (${r[2].toFixed(2)})`);

  // Brand läuft weiter, wenn die Flamme weg ist
  await run(() => { clearAll(); window.a = put('spucker', 200, 0); a.burnUntil = R.state.timeSec + 3; });
  await until(() => a.burnUntil < R.state.timeSec);
  r = await run(() => lost(a));
  check(r >= 15 && r <= 18.1, `Brand: 6 Schaden pro Sekunde, 3 s lang (${r})`);

  // Überhitzen
  await run(() => { clearAll(); window.a = put('schwaermer', 70, 0); F.heat.value = 0.95; });
  check(await until(() => F.heat.jammed), 'Dauerfeuer überhitzt den Werfer');
  await sleep(150);
  await shot('brenner-ueberhitzt');
  r = await run(() => { const h = lost(a); F.vent(); return [F.firing, lost(a) === h]; });
  check(!r[0] && r[1], 'Überhitzt: keine Flamme, kein Hitzestoß');
  check(await until(() => !F.heat.jammed && F.firing), 'Danach brennt er wieder');

  // Hitzestoß
  await run(() => { clearAll(); window.a = put('spucker', -140, 0); window.b = put('spucker', 230, 0); F.heat.value = 0.8; });
  await page.keyboard.press('t');
  r = await run(() => [lost(a), lost(b), F.heat.value, F.isBurning(a)]);
  check(r[0] > 40 && r[0] < 55 && r[1] === 0 && r[2] < 0.1 && r[3], `Hitzestoß bei 80 %: rund 48 Schaden rundherum, danach kalt (${r})`);
  await sleep(80);
  await shot('brenner-stoss');
  r = await run(() => { F.heat.value = 0.2; const h = lost(a); F.vent(); return [lost(a) === h, F.heat.value]; });
  check(r[0] && r[1] === 0.2, 'Zu kalt: Hitzestoß geht nicht');

  // ---- Karten und Skillbaum ----
  r = await run(() => { clearAll(); up('funkenflug', 2); const x = put('schwaermer', 0, 200, 1); const y = put('schwaermer', 60, 200), z = put('schwaermer', 160, 200); F.ignite(x); R.damageEnemy(x, 5); const o = [F.isBurning(y), F.isBurning(z)]; clearAll(); return o; });
  check(r[0] && !r[1], `Funkenflug 2×: Feuer springt 90 weit (${r})`);
  r = await run(() => { up('hitzeschild', 3); R.invincible = false; F.firing = true; let h = R.state.hp; R.hurtPlayer(10); const on = h - R.state.hp; F.firing = false; h = R.state.hp; R.hurtPlayer(10); R.invincible = true; return [on, h - R.state.hp]; });
  check(Math.abs(r[0] - 7.6) < 0.01 && Math.abs(r[1] - 10) < 0.01, `Hitzeschild 3×: 7,6 statt 10 Schaden (${r})`);
  r = await run(() => { R.state.stats.burnSlow = 0.15; const e = put('schwaermer', 100, 0), q = R.spawnEnemyAt('boss', R.player.x + 100, R.player.y); const cold = F.pace(e); F.ignite(e); F.ignite(q); const o = [cold, F.pace(e), F.pace(q)]; R.bosses = []; clearAll(); return o; });
  check(r[0] === 1 && Math.abs(r[1] - 0.85) < 1e-9 && Math.abs(r[2] - 0.925) < 1e-9, `Verbrannte Erde: 15 %, Boss halb so viel (${r})`);
  r = await run(() => { R.state.stats.ventPush = true; const e = put('schwaermer', 60, 0); const x = e.x; F.heat.value = 1; F.vent(); const o = [e.x - x, e.stunUntil - R.state.timeSec]; clearAll(); return o; });
  check(r[0] > 0 && Math.abs(r[1] - 1) < 0.01, `Rückstoß schiebt weg und betäubt 1 s (${r})`);
  await run(() => { R.state.stats.ventPush = false; up('feuerwalze'); window.a = put('spucker', -148, 0); F.heat.value = 1; F.vent(); a.burnUntil = 0; window.h0 = lost(a); window.t0 = R.state.timeSec; F.heat.value = 0; });
  await until(() => R.state.timeSec > t0 + 1.02);
  await shot('brenner-walze');
  r = await run(() => [F.fires.length, lost(a) - h0]);
  check(r[0] === 1 && r[1] >= 29 && r[1] <= 46, `Feuerwalze: Boden brennt mit 30 pro Sekunde (${r})`);
  check(await until(() => F.fires.length === 0), 'Feuerwalze erlischt nach 4 s');

  // ---- Last: 200 brennende Gegner ----
  await run(() => { clearAll(); up('langeDuese', 3); up('brandsatz', 5); window.__tk.spawn('schwaermer', 200); for (const e of R.activeEnemies()) { e.hp = 1e6; e.burnUntil = 1e9; } });
  await sleep(5000);
  const fps = await run(() => window.__tk.fps());
  await shot('brenner-last');
  check(fps > 15, `200 brennende Gegner: ${fps.toFixed(0)} Bilder pro Sekunde (ohne Grafikkarte)`);
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
