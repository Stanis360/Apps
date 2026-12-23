// Rauchtest Schicht 4: Freischaltung, Magnetfelsen, Rollassel, Kugelfänger, Eisenkoloss, Beute, Montagewerk, Stiefel, Stufe 8, Handy, Last.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium, devices } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4188;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-magnet', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-magnet', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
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

  const game = () => run(() => {
    const R = window.R = window.__game.scene.getScene('run');
    window.M4 = R.magnet;
    R.spawner.update = () => [];
    R.openLevelUp = () => { R.pendingLevels = 0; }; // kein Level-up mitten im Test
    R.fireRifle = () => {};
    window.clearAll = () => { for (const e of R.activeEnemies()) if (!R.bosses.includes(e)) e.destroy(); };
    window.put = (kind, x, y, hp = 1e5) => { const e = R.spawnEnemyAt(kind, x, y); e.hp = e.maxHp = hp; e.contactDps = 0; return e; };
    window.lost = (e) => e.maxHp - e.hp;
    window.quiet = () => { for (const m of M4.magnets) { m.phase = 'ruhe'; m.left = 999; } };
    window.go = (x, y) => { R.player.setPosition(x, y); R.player.body.reset(x, y); };
    /** Freie Fläche: n Felder Boden nach rechts, 3 hoch, fern von Magnetfelsen. */
    window.strip = (n, wallAfter = false) => { const m = R.map; for (let y = 3; y < m.height - 3; y++) for (let x = 3; x < m.width - n - 3; x++) { let ok = true; for (let i = 0; i < n && ok; i++) for (let d = -1; d <= 1; d++) if (m.tiles[y + d][x + i] !== 'floor') ok = false; if (!ok || M4.magnets.some((o) => Math.hypot(o.x / 32 - x - n / 2, o.y / 32 - y) < n / 2 + 5)) continue; if (wallAfter && [-1, 0, 1].some((d) => m.tiles[y + d][x + n] !== 'wall')) continue; return { x: (x + 0.5) * 32, y: (y + 0.5) * 32 }; } return null; };
    return window.__tk.caveInfo();
  });

  // ---- Freischaltung ----
  await page.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
  await scene('base');
  await run(() => { window.__tk.unlockLayer(2); window.__tk.unlockLayer(3); });
  await page.keyboard.press('Enter');
  await scene('menu');
  let r = await menu();
  check(r[2].includes('Glutwurm'), `Schicht 4 gesperrt, Hinweis nennt den Glutwurm (${r})`);
  await run(() => { window.__tk.unlockLayer(4); window.__game.scene.getScene('menu').scene.restart(); });
  await sleep(400);
  for (let i = 0; i < 4; i++) await page.keyboard.press('s'); // mit der Wachen Höhle
  r = await menu();
  check(r[0] === 4 && r[1].includes('Magnethallen'), `Danach wählbar (${r[1]})`);
  await shot('magnet-menu');
  await page.keyboard.press('Enter');
  await scene('run');
  await sleep(700);

  // ---- Höhle ----
  r = await game();
  check(r.width === 104 && r.height === 70 && r.check === null, `Höhle 104 × 70, alle Regeln erfüllt (${JSON.stringify(r)})`);
  await shot('magnet-start');

  // ---- Magnetfelsen ----
  await run(() => {
    quiet(); R.invincible = false;
    window.m = M4.magnets[0]; go(m.x + 110, m.y);
    window.a = put('schwaermer', m.x - 60, m.y); window.b = put('schwaermer', m.x, m.y + 170); a.speed = b.speed = 0;
    R.state.hp = R.state.stats.maxHp; window.h0 = R.state.hp; m.left = 1e-3; // gleich warnen
  });
  await sleep(600);
  await shot('magnet-warnung');
  r = await run(() => [m.phase, Math.round(R.player.x - m.x)]);
  check(r[0] === 'warnen' && r[1] === 110, `Er warnt 1 s, ohne zu ziehen (${r})`);
  await until(() => m.phase === 'ziehen' && m.left < 1.5);
  await shot('magnet-zieht');
  r = await run(() => [Math.round(R.player.x - m.x), Math.round(m.x - a.x), Math.round(b.y - m.y)]);
  check(r[0] < 90 && r[1] < 60 && r[2] === 170, `Er zieht Spieler und Gegner im Kreis, außerhalb keinen (${r})`);
  await run(() => { window.near = Infinity; window.look = setInterval(() => { near = Math.min(near, R.player.x - m.x); }, 10); });
  await until(() => m.phase === 'ruhe');
  await sleep(60);
  await shot('magnet-knall');
  r = await run(() => { clearInterval(look); return [h0 - R.state.hp, lost(a), lost(b), Math.round(near), Math.round(R.player.x - m.x)]; });
  check(Math.abs(r[0] - 25) < 0.1 && r[1] === 150 && r[2] === 0, `Knall: 25 am Spieler, 150 am Gegner, außerhalb nichts (${r})`);
  check(r[3] > 24 && r[4] > r[3] + 20, `Der Spieler bleibt am Felsen stehen und wird weggestoßen (${r[3]} → ${r[4]})`);

  // Weglaufen geht, der Dash reißt sofort los
  await run(() => { clearAll(); m.phase = 'ziehen'; m.left = 60; go(m.x + 80, m.y); window.x0 = R.player.x; });
  await page.keyboard.down('d'); await sleep(700); await page.keyboard.up('d');
  r = await run(() => Math.round(R.player.x - x0));
  check(r > 20, `Weglaufen gegen den Zug geht (${r} px)`);
  await run(() => { R.dash = new R.dash.constructor(6000, 150); go(m.x + 60, m.y); window.x0 = R.player.x; });
  await page.keyboard.down('d'); await page.keyboard.press('Space'); await sleep(260); await page.keyboard.up('d');
  r = await run(() => Math.round(R.player.x - x0));
  check(r > 90, `Der Dash reißt los (${r} px)`);

  // ---- Rollassel ----
  await run(() => { quiet(); clearAll(); const s = window.s = strip(11, true); R.state.hp = R.state.stats.maxHp; window.h0 = R.state.hp; go(s.x + 7 * 32, s.y); window.k = put('rollassel', s.x, s.y); k.shotMs = 1e4; });
  check(await until(() => M4.rolling.size === 1), 'Rollassel zielt');
  await sleep(400);
  await shot('magnet-assel-zielt');
  check(await until(() => M4.rolls === 1), 'Sie rollt los');
  await sleep(150);
  await shot('magnet-assel-rollt');
  check(await until(() => M4.crashes === 1), 'An der Wand bleibt sie auf dem Rücken liegen');
  await sleep(200);
  await shot('magnet-assel-liegt');
  r = await run(() => { const h = k.hp; R.damageEnemy(k, 100); return [h0 - R.state.hp, h - k.hp, k.texture.key]; });
  check(Math.abs(r[0] - 16 * 2.6) < 0.5, `Wer in der Bahn steht, wird einmal getroffen (${r[0].toFixed(1)})`);
  check(r[1] === 200 && r[2] === 'rollasselRuecken', `Auf dem Rücken: doppelter Schaden (${r[1]})`);
  check(await until(() => k.texture.key === 'rollassel'), 'Danach steht sie wieder auf');

  // ---- Kugelfänger ----
  r = await run(() => { clearAll(); R.invincible = true; go(s.x, s.y); window.c = put('kugelfaenger', s.x + 200, s.y - 40); window.a = put('schwaermer', s.x + 330, s.y + 20); a.speed = c.speed = 0; for (let i = 0; i < 5; i++) R.fireBullet(R.player.x, R.player.y, a, 10); return 1; });
  await sleep(250);
  await shot('magnet-faenger');
  await sleep(600);
  r = await run(() => [lost(c), lost(a), M4.bent > 0]);
  check(r[0] === 50 && r[1] === 0 && r[2], `Kugeln biegen zum Kugelfänger ab (${r})`);
  r = await run(() => { R.explode(a.x, a.y, 20, 30, true); return lost(a); });
  check(r === 30, 'Granaten treffen normal');

  // ---- Eisenkoloss ----
  await run(() => { clearAll(); quiet(); go(s.x + 7 * 32, s.y); window.w = R.spawnEnemyAt('eisenkoloss', s.x, s.y); w.speed = 0; });
  await sleep(300);
  r = await run(() => { const h = w.hp; R.damageEnemy(w, 100); return [w.maxHp, h - w.hp]; });
  check(r[0] === 20000 && Math.abs(r[1] - 30) < 0.01, `20 000 Leben, mit Platten kommen 30 % durch (${r})`);
  await shot('magnet-koloss');
  await run(() => { R.invincible = false; R.state.hp = R.state.stats.maxHp = 1000; });
  check(await until(() => M4.plates.length === 3), 'Er wirft 3 Platten');
  await sleep(450);
  await shot('magnet-koloss-wurf');
  check(await until(() => M4.plates.length === 0), 'Die Platten fliegen zurück');
  r = await run(() => 1000 - R.state.hp);
  check(r >= 12 * 2.6 - 0.5, `Platten treffen den Spieler (${r.toFixed(1)})`);
  await run(() => { go(w.x + 95, w.y); R.state.hp = 1000; });
  check(await until(() => M4.koloss.cycle.stomp > 0), 'In der Nähe holt er zum Stampfen aus');
  await sleep(450);
  await shot('magnet-koloss-stampft');
  await run(() => { window.h1 = R.state.hp; });
  await until(() => M4.stomps === 1);
  r = await run(() => h1 - R.state.hp);
  check(r > 26 * 2.6 - 1 && r < 26 * 2.6 + 60, `Stampfen trifft im Kreis (${r.toFixed(1)})`);
  // Trick: an einen ziehenden Magnetfelsen locken
  await run(() => { R.invincible = true; w.setPosition(m.x + 90, m.y + 40); w.body.reset(m.x + 90, m.y + 40); go(m.x + 300, m.y + 60); m.phase = 'ziehen'; m.left = 0.6; });
  check(await until(() => M4.torn === 1, 4000), 'Der Magnetfelsen reißt die Platten ab');
  await sleep(250);
  await shot('magnet-koloss-nackt');
  r = await run(() => { m.left = 99; m.phase = 'ruhe'; const h = w.hp; R.damageEnemy(w, 100); return [h - w.hp, M4.koloss.cycle.dazed > 0, w.texture.key]; });
  check(r[0] === 100 && r[1] && r[2] === 'eisenkolossNackt', `Ohne Platten: benommen, voller Schaden (${r})`);
  check(await until(() => w.texture.key === 'eisenkoloss', 12000), 'Nach 8 s sind die Platten wieder dran');
  // er findet den Weg: aus der Ferne zum Spieler, mit seinem echten Tempo
  await run(() => { w.speed = 400; const p = R.map.playerStart, e = R.map.elevator; window.__tk.teleport(p.x, p.y); const c = R.tileCenter(e); w.setPosition(c.x, c.y); w.body.reset(c.x, c.y); });
  check(await until(() => Math.hypot(w.x - R.player.x, w.y - R.player.y) < 160, 30000), 'Er kommt vom Aufzug bis zum Start durch, ohne hängen zu bleiben');

  // ---- Last ----
  await run(() => { window.__tk.spawn('schwaermer', 320); window.__tk.spawn('rollassel', 60); window.__tk.spawn('kugelfaenger', 40); for (const e of R.activeEnemies()) if (e !== w) e.hp = 1e6; for (const o of M4.magnets) o.left = Math.random() * 5; const f = R.constructor.prototype.fireRifle; R.fireRifle = f; R.state.stats.multishot = 8; });
  await sleep(6000);
  const fps = await run(() => window.__tk.fps());
  await shot('magnet-last');
  check(fps > 15, `420 Gegner und Koloss: ${fps.toFixed(0)} Bilder pro Sekunde (ohne Grafikkarte)`);

  // ---- Sieg und Beute ----
  await run(() => { clearAll(); window.__tk.killBoss(); });
  check(await until(() => window.__game.scene.isActive('descend')), 'Nach dem Koloss kommt die Frage „hoch oder tiefer“');
  await sleep(900);
  await shot('magnet-sieg');
  await page.keyboard.press('1');
  await scene('result');
  await sleep(500);
  await shot('magnet-ergebnis');
  r = await run(() => [window.__tk.base.state().stock.magneterz, window.__tk.base.state().stock.glutstein, window.__tk.progress.state().bossesBeaten]);
  check(r[0] === 15 && r[1] === 0 && r[2].includes(4), `15 Magneterz im Lager, Boss 4 gemerkt (${JSON.stringify(r)})`);

  // ---- Basis: Montagewerk ----
  await page.keyboard.press('Enter');
  await scene('base');
  await sleep(500);
  const base = (fn, ...a) => page.evaluate(([f, q]) => window.__tk.base[f](...q), [fn, a]);
  const at = (x, y) => base('tileToScreen', x, y);
  const click = async (p) => { await page.mouse.move(p.x, p.y); await sleep(80); await page.mouse.down(); await page.mouse.up(); await sleep(250); };
  const S = (fn) => run(`(${fn})(window.__game.scene.getScene('base'))`);
  for (const [k, n] of [['eisenbarren', 400], ['kupferbarren', 200], ['stahl', 90], ['kristallerz', 900], ['glutstein', 60], ['leuchterz', 40]]) await base('give', k, n);
  await sleep(200);
  await shot('magnet-basis-knoepfe');
  await click(await base('drillPos', 'montagewerk'));
  let a = await at(24, 21);
  await click({ x: a.x + 16, y: a.y + 16 });
  check((await base('kindAt', 24, 21)) === 'montagewerk' && (await base('drillPos', 'montagewerk')) === null, 'Montagewerk gebaut, Knopf weg');
  await base('feed', 24, 21, 'stahl', 10);
  await base('ticks', 400);
  r = await base('state');
  check(r.stock.bauteil === 0, 'Ohne Strom steht es');
  await page.mouse.move(a.x, a.y);
  await sleep(200);
  check((await base('hoverText'))?.includes('Steht: braucht Strom'), `Info sagt es: ${await base('hoverText')}`);
  await shot('magnet-werk-ohne-strom');
  await base('place', 'glutofen', 28, 21, 0);
  await S((b) => { b.factory.addFuel(28, 21); b.factory.addFuel(28, 21); });
  await base('ticks', 800);
  await sleep(300);
  r = await base('state');
  check(r.stock.bauteil === 4 && r.stock.magneterz === 1, `Mit Strom 4 Bauteile aus 4 Magneterz in 80 s (${r.stock.bauteil}, ${r.stock.magneterz})`);
  await page.mouse.move(a.x, a.y + 1);
  await sleep(200);
  check((await base('hoverText'))?.includes('Bekommt 10 MW'), `Info nennt den Strom: ${await base('hoverText')}`);
  await shot('magnet-werk-laeuft');
  await click(a);
  check(await S((b) => b.factory.boots) === 0, 'Zu wenig Bauteile: keine Stiefel');
  await base('give', 'bauteil', 200);
  await sleep(100);
  await click(a);
  await shot('magnet-stiefel-frage');
  await click(await base('button', 'yes'));
  check(await S((b) => b.factory.boots) === 1, 'Stiefel Stufe 1 gekauft');

  // Stufe 8 an der Schmiede
  await base('place', 'waffenschmiede', 20, 21, 0);
  await base('setTiers', 7, 7);
  await base('ticks', 5);
  a = await at(20, 21);
  await click(a);
  await shot('magnet-stufe8-frage');
  await click(await base('button', 'yes'));
  r = await base('state');
  check(r.tiers.waffe === 8 && r.tiers.ruestung === 7, `Waffe Stufe 8 für 20 Bauteile (${JSON.stringify(r.tiers)})`);
  await page.mouse.move(a.x, a.y + 1);
  await sleep(200);
  await shot('magnet-stufe8');

  // Laden, dann wirken die Stiefel im Einsatz
  await base('save');
  await page.reload();
  await scene('base');
  check(await S((b) => b.factory.boots) === 1 && (await base('kindAt', 24, 21)) === 'montagewerk', 'Stiefel und Montagewerk bleiben nach dem Laden');
  const store = await run(() => ({ ...localStorage }));
  await run(() => window.__game.scene.getScene('base').scene.start('run', { classId: 'soldat', layer: 4 }));
  await scene('run');
  check(await run(() => window.__game.scene.getScene('run').dash.cooldownMs) === 5000, 'Dash ist nach 5 statt 6 s bereit');

  // ---- Handy: erster Tipp Info, zweiter fragt ----
  const ctx = await browser.newContext({ ...devices['Pixel 7 landscape'] });
  await ctx.addInitScript((d) => { for (const k in d) localStorage.setItem(k, d[k]); }, store);
  const phone = await ctx.newPage();
  phone.on('pageerror', (e) => errors.push(String(e)));
  await phone.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
  await phone.waitForFunction(() => window.__tk && window.__tk.state().scene === 'base');
  await sleep(500);
  const tap = async (fn) => { const q = await phone.evaluate(fn); await phone.touchscreen.tap(q.x, q.y); await sleep(300); };
  const work = () => window.__tk.base.tileToScreen(24, 21);
  await tap(work);
  const said = await phone.evaluate(() => window.__tk.base.hoverText());
  check(said?.includes('Nochmal tippen: Stiefel Stufe 2 für 20 Bauteile'), 'Handy: erster Tipp zeigt die Info');
  await phone.screenshot({ path: path.join(root, 'tests/e2e/smoke-magnet-handy.png') });
  await tap(work);
  await tap(() => window.__tk.base.button('yes'));
  check(await phone.evaluate(() => window.__game.scene.getScene('base').factory.boots) === 2, 'Handy: zweiter Tipp und Ja bauen Stufe 2');
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
