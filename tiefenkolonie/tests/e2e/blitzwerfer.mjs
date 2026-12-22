// Rauchtest Blitzwerfer: Freischaltung, Kettenblitz, Blitzableiter, Karten und Skillbaum im Einsatz.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4180;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-blitz', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-blitz', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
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
  await run(() => window.__tk.prestige.set({ stars: 1, founded: 2 }));
  await page.keyboard.press('Enter');
  await scene('menu');
  await page.keyboard.press('1');
  await page.keyboard.press('7');
  check(await selected() === 'soldat', 'Nach zwei Neugründungen ist der Blitzwerfer gesperrt');
  const fits = () => run(() => window.__game.scene.getScene('menu').cards.every(({ c }) => {
    const [, , , name, desc, pts] = c.list;
    return name.x + name.width <= c.width / 2 - 24 && desc.y + desc.height <= pts.y - pts.height + 2 && pts.width <= c.width - 80;
  }));
  check(await fits(), 'Texte passen auf alle sieben Karten (gesperrt)');
  await sleep(200);
  await shot('blitz-gesperrt');
  await run(() => { window.__tk.prestige.set({ stars: 6, founded: 3 }); window.__game.scene.getScene('menu').scene.restart(); });
  await sleep(400);
  await page.keyboard.press('3');
  await page.keyboard.press('ArrowDown');
  check(await selected() === 'blitzwerfer', 'Nach der dritten Neugründung wählbar, Pfeil runter wechselt die Reihe');
  await page.keyboard.press('ArrowUp');
  check(await selected() === 'geologe', 'Pfeil hoch führt zurück');
  await page.keyboard.press('7');
  check(await fits(), 'Texte passen auf alle sieben Karten (frei)');
  let ok = await run(() => {
    const m = window.__game.scene.getScene('menu');
    return m.cards.every(({ c }, i) => { const pts = c.list[5], rec = m.recordTexts[i]; pts.setText('10 Punkte frei'); rec.setText('Rekord: Tiefe 12'); return rec.x + rec.width <= pts.x - pts.width && c.list[4].y + c.list[4].height <= rec.y - rec.height + 4; });
  });
  check(ok, 'Rekord und Skillpunkte stehen nebeneinander');
  await sleep(200);
  await shot('blitz-menu');

  // ---- Einsatz ----
  await page.keyboard.press('Enter');
  await scene('run');
  await sleep(600);
  await run(() => {
    const R = window.R = window.__game.scene.getScene('run');
    window.L = R.lightning;
    R.invincible = true;
    R.spawner.update = () => [];
    R.openLevelUp = () => {}; // kein Level-up mitten im Test
    window.up = (id, n = 1) => window.__tk.upgrade(id, n);
    window.clearAll = () => { for (const e of R.activeEnemies()) e.destroy(); };
    // steht still, damit die Messung stimmt
    window.put = (kind, dx, dy, hp = 1e5) => { const e = R.spawnEnemyAt(kind, R.player.x + dx, R.player.y + dy); e.hp = e.maxHp = hp; e.speed = 0; return e; };
    window.lost = (e) => Math.round((e.maxHp - e.hp) * 100) / 100;
    window.zap = (n = 1) => { L.wait = 99; return L.fire(n); };
    clearAll();
  });
  let r = await run(() => [R.classId, R.state.hp]);
  check(r.join() === 'blitzwerfer,95', `Start mit 95 Leben (${r})`);

  r = await run(() => { const e = [put('schwaermer', 60, 0), put('schwaermer', 100, 60), put('schwaermer', 60, 130), put('schwaermer', -20, 170), put('schwaermer', -70, 60)]; zap(); return e.map(lost); });
  check(r.join() === '12,13.8,15.6,17.4,0', `Kette trifft vier Gegner, jeder Sprung stärker (${r})`);
  await sleep(50);
  await shot('blitz-kette');
  r = await run(() => { clearAll(); const e = put('schwaermer', 0, 0); e.setPosition(R.player.x + 280, R.player.y); const o = zap(); clearAll(); return [o, R.bullets.countActive(true)]; });
  check(!r[0] && r[1] === 0, 'Zu weit weg: kein Blitz, und er schießt keine Kugeln');
  await run(() => { window.a = put('schwaermer', 70, 0); L.wait = 0; window.t0 = R.state.timeSec; });
  await until(() => lost(a) >= 36);
  r = await run(() => R.state.timeSec - t0);
  check(r > 1.9 && r < 2.25, `Von selbst jede Sekunde ein Blitz (3 Blitze in ${r.toFixed(2)} s)`);

  // Blitzableiter am Boss
  await run(() => { clearAll(); window.q = put('boss', 80, 0); L.wait = 99; });
  r = await run(() => { zap(); return lost(q); });
  check(r === 12, `Boss ohne Ableiter: ein Treffer (${r})`);
  await page.keyboard.press('t');
  r = await run(() => { const h = lost(q); zap(); return [lost(q) - h, L.rodLeft, L.rodIn]; });
  check(Math.abs(r[0] - 58.8) < 0.1 && r[1] > 5.5 && r[2] > 11, `Mit Ableiter: vier Treffer (${r})`);
  await sleep(50);
  await shot('blitz-ableiter');
  r = await run(() => { const x = L.rod; L.placeRod(); return L.rod === x; });
  check(r, 'Zweiter Ableiter in der Wartezeit geht nicht');
  await run(() => { R.state.stats.rodBlast = 80; window.h0 = lost(q); });
  check(await until(() => !L.rod), 'Ableiter verschwindet nach 6 s');
  r = await run(() => { const d = lost(q) - h0; R.state.stats.rodBlast = 0; R.bosses = []; clearAll(); return d; });
  check(Math.abs(r - 80) < 0.1, `Letzter Knall: 80 Schaden (${r})`);

  // ---- Karten ----
  r = await run(() => { up('laehmung', 2); const e = put('schwaermer', 60, 0); zap(); const o = e.stunUntil - R.state.timeSec; R.state.stats.shock = 0; clearAll(); return o; });
  check(Math.abs(r - 0.4) < 0.01, `Lähmung 2×: 0,4 s (${r})`);
  r = await run(() => { up('volleLadung', 3); const e = put('schwaermer', 60, 0); zap(3); const one = lost(e); zap(4); const o = [one, lost(e) - one]; clearAll(); return o; });
  check(r[0] === 12 && r[1] === 24, `Volle Ladung 3×: jeder 4. Blitz doppelt (${r})`);
  await run(() => { R.state.stats.surge = 0; up('elektrozaun', 2); window.a = put('schwaermer', 10, 0); window.b = put('schwaermer', 90, 0); L.wait = 99; });
  check(await until(() => lost(a) > 0), 'Elektrozaun schlägt zu');
  r = await run(() => { const o = [lost(a), lost(b)]; R.state.stats.fence = 0; clearAll(); return o; });
  check(r[0] === 30 && r[1] === 0, `Elektrozaun 2×: 30 Schaden, nur bei Berührung (${r})`);
  await run(() => { up('gewitter'); L.stormSec = 3.9; window.es = Array.from({ length: 8 }, (_, i) => put('schwaermer', Math.cos(i) * 80, Math.sin(i) * 80)); L.wait = 99; });
  await until(() => es.some((e) => lost(e) > 0));
  await sleep(40);
  await shot('blitz-gewitter');
  r = await run(() => { const o = es.filter((e) => lost(e) === 40).length; R.state.stats.storm = false; clearAll(); return o; });
  check(r === 6, `Gewitter trifft 6 Gegner mit 40 Schaden (${r})`);
  r = await run(() => { R.state.stats.acidResist = 0.25; R.invincible = false; const h = R.state.hp; R.fireAcid(R.player.x, R.player.y, 0, 0, 10, null); R.acidContact(); R.invincible = true; return h - R.state.hp; });
  check(Math.abs(r - 7.5) < 0.01, `Gummistiefel: 7,5 statt 10 Schaden durch Säure (${r})`);
  r = await run(() => { R.state.stats.doubleBolt = true; const e = put('schwaermer', 60, 0); L.shots = 3; L.wait = 0; L.update(0.001); const o = lost(e); R.state.stats.doubleBolt = false; clearAll(); return o; });
  check(r === 24, `Doppelblitz: der 4. schlägt zweimal ein (${r})`);

  // ---- Endlosmodus: die Waffe kommt mit in die Tiefe ----
  await run(() => { window.old = L; up('ueberspringen'); R.depthDone = true; R.descend(); });
  ok = await until(() => R.lightning && R.lightning !== old && R.scene.isActive() && R.depth === 1);
  r = await run(() => { window.L = R.lightning; R.invincible = true; R.spawner.update = () => []; R.openLevelUp = () => {}; clearAll(); const e = put('schwaermer', 60, 0); const z = zap(); const o = [z, lost(e), R.state.stats.jumps, L.rodIn]; clearAll(); return o; });
  check(ok && r[0] && r[1] === 12 && r[2] === 1 && r[3] === 0, `Tiefe 1: Blitz und Karten sind dabei, Ableiter bereit (${r})`);

  // ---- Last: 200 Gegner, lange Ketten ----
  await run(() => { up('ueberspringen', 8); up('feuerrate', 5); up('gewitter'); L.wait = 0; L.readyAt = 0; L.placeRod(); window.__tk.spawn('schwaermer', 200); for (const e of R.activeEnemies()) e.hp = 1e6; });
  await sleep(5000);
  const fps = await run(() => window.__tk.fps());
  await shot('blitz-last');
  check(fps > 15, `200 Gegner, 12 Sprünge: ${fps.toFixed(0)} Bilder pro Sekunde (ohne Grafikkarte)`);
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
