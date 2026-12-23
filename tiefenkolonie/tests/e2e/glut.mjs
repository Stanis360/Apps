// Rauchtest Schicht 3: Freischaltung, Lava, Geysire, Glutkäfer, Springer, Glutwurm, Beute, Kern, Last.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4182;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-glut', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-glut', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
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
  const until = (fn, ms = 12000) => page.waitForFunction(fn, null, { timeout: ms }).then(() => true, () => false);
  const menu = () => run(() => { const m = window.__game.scene.getScene('menu'); return [m.layer, m.layerText.text, m.layerHint.text]; });

  // ---- Freischaltung ----
  await page.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
  await scene('base');
  await run(() => window.__tk.unlockLayer(2));
  await page.keyboard.press('Enter');
  await scene('menu');
  for (let i = 0; i < 3; i++) await page.keyboard.press('s'); // mit der Wachen Höhle
  let r = await menu();
  check(r[0] === 1 && r[2].includes('Kristallkönigin'), `Schicht 3 gesperrt, Hinweis nennt die Königin (${r})`);
  await run(() => { window.__tk.unlockLayer(3); window.__game.scene.getScene('menu').scene.restart(); });
  await sleep(400);
  for (let i = 0; i < 3; i++) await page.keyboard.press('s'); // mit der Wachen Höhle
  r = await menu();
  check(r[0] === 3 && r[1].includes('Glutkammern'), `Danach wählbar (${r[1]})`);
  await shot('glut-menu');
  await page.keyboard.press('Enter');
  await scene('run');
  await sleep(700);

  // ---- Höhle ----
  r = await run(() => {
    const R = window.R = window.__game.scene.getScene('run');
    window.G3 = R.glut;
    R.spawner.update = () => [];
    R.openLevelUp = () => { R.pendingLevels = 0; }; // kein Level-up mitten im Test
    R.fireRifle = () => {};
    window.clearAll = () => { for (const e of R.activeEnemies()) e.destroy(); };
    window.put = (kind, x, y, hp = 1e5) => { const e = R.spawnEnemyAt(kind, x, y); e.hp = e.maxHp = hp; return e; };
    window.lost = (e) => e.maxHp - e.hp;
    window.lava = () => { const m = R.map; for (let y = 3; y < m.height - 3; y++) for (let x = 3; x < m.width - 3; x++) if ([0, 1, 2].every((i) => m.tiles[y][x + i] === 'lava')) return { x, y }; };
    return window.__tk.caveInfo();
  });
  check(r.width === 96 && r.height === 64 && r.check === null, `Höhle 96 × 64, alle Regeln erfüllt (${JSON.stringify(r)})`);
  await shot('glut-start');

  // Lava: Spieler kann hinein und verliert 15 Leben je Sekunde, Gegner bleiben am Ufer
  r = await run(() => { const l = lava(); window.L = l; for (const g of G3.geysers) g.left = 99; __tk.teleport(l.x + 1, l.y); window.h0 = R.state.hp; window.t0 = R.state.timeSec; window.a = put('schwaermer', (l.x + 5.5) * 32, (l.y + 0.5) * 32); a.contactDps = 0; return R.map.tiles[l.y][l.x + 1]; });
  await until(() => R.state.timeSec > t0 + 2);
  await shot('glut-lava');
  r = await run(() => [(h0 - R.state.hp) / (R.state.timeSec - t0), R.map.tiles[Math.floor(a.y / 32)][Math.floor(a.x / 32)], Math.hypot(a.x - R.player.x, a.y - R.player.y)]);
  check(Math.abs(r[0] - 15) < 1.5, `Lava kostet 15 Leben pro Sekunde (${r[0].toFixed(1)})`);
  check(r[1] !== 'lava' && r[2] < 130, `Gegner kommt bis ans Ufer, nicht hinein (${r})`);
  r = await run(() => { R.invincible = true; const p = R.player; const hits = [0, 1, 2].map(() => 0); clearAll(); window.a = put('schwaermer', (L.x + 5) * 32, (L.y + 0.5) * 32); a.speed = 0; __tk.teleport(L.x - 1, L.y); R.fireBullet(p.x, p.y, a, 10); return hits.length; });
  await sleep(700);
  check(await run(() => lost(a)) > 0, 'Kugel fliegt über die Lava');
  // Laufen durch Lava mit der Tastatur
  await run(() => { clearAll(); __tk.teleport(L.x - 1, L.y); window.x0 = R.player.x; });
  await page.keyboard.down('d'); await sleep(900); await page.keyboard.up('d');
  r = await run(() => R.player.x - x0);
  check(r > 60, `Lava hält den Spieler nicht auf (${Math.round(r)} px weit)`);

  // ---- Geysir ----
  r = await run(() => {
    clearAll(); const g = window.g = G3.geysers.find((o) => o.x > 700 && o.x < 2300 && o.y > 450 && o.y < 1600) ?? G3.geysers[0];
    R.player.setPosition(g.x + 60, g.y); R.player.body.reset(g.x + 60, g.y);
    window.a = put('spucker', g.x - 40, g.y); window.b = put('schwaermer', g.x, g.y + 150); a.speed = b.speed = 0;
    g.left = 1; R.invincible = false; R.state.hp = R.state.stats.maxHp; window.h0 = R.state.hp; a.contactDps = b.contactDps = 0; return 1;
  });
  await sleep(500);
  await shot('glut-geysir-warnung');
  await until(() => g.left > 2);
  await sleep(60);
  await shot('glut-geysir');
  r = await run(() => [h0 - R.state.hp, lost(a), lost(b)]);
  check(Math.abs(r[0] - 25) < 0.1 && r[1] === 120 && r[2] === 0, `Geysir: 25 am Spieler, 120 am Gegner, außerhalb nichts (${r})`);

  // ---- Glutkäfer ----
  await run(() => { g.left = 99; clearAll(); R.invincible = true; const p = R.player; window.k = put('glutkaefer', p.x + 90, p.y, 10); window.a = put('schwaermer', p.x + 100, p.y + 10); a.speed = 0; R.damageEnemy(k, 50); });
  await sleep(300);
  await shot('glut-pfuetze');
  check(await run(() => G3.puddles.length) === 1, 'Glutkäfer hinterlässt eine Pfütze');
  check(await until(() => G3.puddles.length === 0), 'Pfütze verschwindet nach 4 s');
  r = await run(() => lost(a));
  check(r >= 105 && r <= 120, `Pfütze: rund 120 Schaden an einem Gegner (${r})`);

  // ---- Magmaspringer ----
  await run(() => { clearAll(); const p = R.player; window.s = put('springer', p.x + 150, p.y); s.shotMs = 1e4; R.invincible = false; R.state.hp = h0; s.contactDps = 0; });
  check(await until(() => s.hidden), 'Springer hebt ab');
  await sleep(120);
  await shot('glut-springer');
  r = await run(() => { const h = s.hp; R.damageEnemy(s, 50); return [s.hp === h, R.activeEnemies().includes(s)]; });
  check(r[0] && !r[1], 'In der Luft trifft ihn nichts');
  check(await until(() => !s.hidden), 'Springer landet');
  r = await run(() => [h0 - R.state.hp, s.visible, s.body.enable]);
  check(Math.abs(r[0] - 14 * 2.2) < 0.5 && r[1] && r[2], `Wer stehen bleibt, wird getroffen (${r})`);

  // ---- Glutwurm ----
  await run(() => { clearAll(); G3.puddles = []; for (const o of G3.geysers) o.left = 99; R.invincible = true; const p = R.player; window.w = R.spawnEnemyAt('glutwurm', p.x + 400, p.y); });
  r = await run(() => [w.hidden, w.visible, w.hp, (R.damageEnemy(w, 100), w.hp)]);
  check(r[0] && !r[1] && r[2] === 17500 && r[3] === 17500, `Wurm startet unter der Erde, unverwundbar (${r})`);
  await sleep(700);
  await shot('glut-wurm-graben');
  check(await until(() => G3.worm.cycle.phase === 'warnen'), 'Er warnt, bevor er ausbricht');
  await sleep(400);
  await shot('glut-wurm-warnung');
  check(await until(() => G3.worm.cycle.phase === 'oben'), 'Er bricht aus');
  await sleep(400);
  await shot('glut-wurm-benommen');
  r = await run(() => { const h = w.hp; R.damageEnemy(w, 100); return [G3.dazes, h - w.hp, G3.worm.cycle.dazed]; });
  check(r[0] === 1 && r[1] === 200 && r[2], `Am Geysir: benommen, doppelter Schaden (${r})`);
  check(await until(() => G3.lobs.length > 0), 'Danach spuckt er Lava');
  await sleep(350);
  await shot('glut-wurm-spuckt');
  check(await until(() => G3.puddles.length > 0), 'Die Lava bleibt liegen');
  check(await until(() => w.hidden), 'Er taucht wieder ab');
  await run(() => { const p = R.map.playerStart; window.free = (() => { const m = R.map; for (let y = 4; y < m.height - 4; y++) for (let x = 4; x < m.width - 4; x++) if (m.tiles[y][x] === 'floor' && G3.geysers.every((o) => Math.hypot(o.x - (x + .5) * 32, o.y - (y + .5) * 32) > 230)) return { x, y }; return p; })(); __tk.teleport(free.x, free.y); });
  await until(() => G3.worm.cycle.phase === 'oben');
  r = await run(() => { const h = w.hp; R.damageEnemy(w, 100); return [G3.dazes, h - w.hp]; });
  check(r[0] === 1 && r[1] === 100, `Fern vom Geysir: nicht benommen (${r})`);

  // ---- Last ----
  await run(() => { window.__tk.spawn('schwaermer', 300); window.__tk.spawn('springer', 60); window.__tk.spawn('glutkaefer', 60); for (const e of R.activeEnemies()) if (e !== w) e.hp = 1e6; for (const o of G3.geysers) o.left = 2 + Math.random() * 5; });
  await sleep(6000);
  const fps = await run(() => window.__tk.fps());
  await shot('glut-last');
  check(fps > 15, `420 Gegner und Wurm: ${fps.toFixed(0)} Bilder pro Sekunde (ohne Grafikkarte)`);

  // ---- Sieg und Beute ----
  await run(() => { clearAll(); window.__tk.killBoss(); });
  check(await until(() => window.__game.scene.isActive('descend') || window.__tk.state().scene === 'result'), 'Nach dem Wurm kommt die Frage „hoch oder tiefer“');
  await sleep(900);
  await shot('glut-sieg');
  await page.keyboard.press('1');
  await scene('result');
  await sleep(500);
  await shot('glut-ergebnis');
  r = await run(() => [window.__tk.base.state().stock.glutstein, window.__tk.base.state().stock.leuchterz, window.__tk.progress.state().bossesBeaten]);
  check(r[0] === 15 && r[1] === 0 && r[2].includes(3), `15 Glutstein im Lager, Boss 3 gemerkt (${JSON.stringify(r)})`);

  // ---- Basis: Anzeige und Glutkern ----
  await page.keyboard.press('Enter');
  await scene('base');
  await sleep(500);
  r = await run(() => { const b = window.__tk.base; b.give('leuchterz', 40); b.give('eisenbarren', 100); b.give('glutstein', 20); b.place('schmelze', 26, 14, 0); const S = window.__game.scene.getScene('base'); S.addCore(26, 14); S.addCore(26, 14); S.addCore(26, 14); return [S.factory.at(26, 14)?.core, S.factory.stock.glutstein, S.describe(S.factory.at(26, 14))]; });
  check(r[0] === 3 && r[1] === 20, `Glutkern sitzt in der Schmelze (${r})`);
  await sleep(400);
  await shot('glut-basis');
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
