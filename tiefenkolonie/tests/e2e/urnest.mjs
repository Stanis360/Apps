// Rauchtest Schicht 5: Freischaltung, Brutnester, Schleim, Teiler, Amme, Urmutter, Beute, Roboterwerk, Grubenroboter, Bohrer 3, Handy, Last.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium, devices } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4189;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-urnest', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-urnest', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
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
    window.U5 = R.urnest;
    R.spawner.update = () => [];
    R.openLevelUp = () => { R.pendingLevels = 0; }; // kein Level-up mitten im Test
    window.rifle = R.constructor.prototype.fireRifle;
    R.fireRifle = () => {};
    window.clearAll = () => { for (const e of R.activeEnemies()) if (!R.bosses.includes(e) && e.kind !== 'brutnest') e.destroy(); };
    window.put = (kind, x, y, hp = 1e5) => { const e = R.spawnEnemyAt(kind, x, y); e.hp = e.maxHp = hp; e.contactDps = 0; return e; };
    window.lost = (e) => e.maxHp - e.hp;
    window.count = (k) => R.activeEnemies().filter((e) => e.kind === k).length;
    window.quiet = () => { if (U5) for (const n of U5.nests) n.left = 999; };
    window.go = (x, y) => { R.player.setPosition(x, y); R.player.body.reset(x, y); };
    /** Freie Fläche: n Felder Boden nach rechts, 5 hoch, fern von Nestern. */
    window.strip = (n) => { const m = R.map; for (let y = 3; y < m.height - 3; y++) for (let x = 3; x < m.width - n - 3; x++) { let ok = true; for (let i = 0; i < n && ok; i++) for (let d = -2; d <= 2; d++) if (m.tiles[y + d][x + i] !== 'floor') ok = false; if (!ok || (m.nests ?? []).some((o) => Math.hypot(o.x - x - n / 2, o.y - y) < n / 2 + 7)) continue; return { x: (x + 0.5) * 32, y: (y + 0.5) * 32 }; } return null; };
    return window.__tk.caveInfo();
  });

  // ---- Freischaltung ----
  await page.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
  await scene('base');
  await run(() => { for (const n of [2, 3, 4]) window.__tk.unlockLayer(n); });
  await page.keyboard.press('Enter');
  await scene('menu');
  let r = await menu();
  check(r[2].includes('Eisenkoloss'), `Schicht 5 gesperrt, Hinweis nennt den Eisenkoloss (${r})`);
  await run(() => { window.__tk.unlockLayer(5); window.__game.scene.getScene('menu').scene.restart(); });
  await sleep(400);
  for (let i = 0; i < 5; i++) await page.keyboard.press('s'); // mit der Wachen Höhle
  r = await menu();
  check(r[0] === 5 && r[1].includes('Urnest'), `Danach wählbar (${r[1]})`);
  await shot('urnest-menu');
  await page.keyboard.press('Enter');
  await scene('run');
  await sleep(700);

  // ---- Höhle und Nester ----
  r = await game();
  check(r.width === 112 && r.height === 76 && r.check === null, `Höhle 112 × 76, alle Regeln erfüllt (${JSON.stringify(r)})`);
  await shot('urnest-start');
  r = await run(() => [U5.alive, U5.nests[0].e.maxHp, R.bot === null]);
  check(r[0] === 6 && r[1] === 750 && r[2], `6 Nester mit 750 Leben, noch kein Roboter (${r})`);
  await run(() => { clearAll(); quiet(); R.invincible = true; window.n = U5.nests[0]; go(n.e.x - 150, n.e.y); R.state.timeSec = 160; n.left = 0.05; });
  check(await until(() => count('schwaermer') === 3), 'Ein Nest brütet 3 Schwärmer aus');
  await shot('urnest-nest');
  // Schleim bremst
  const walk = async (dx) => {
    await run((d) => { clearAll(); quiet(); go(n.e.x + d, n.e.y - 20); }, dx);
    await sleep(80);
    return run(() => { const p = R.player; R.keys.d.isDown = true; return new Promise((ok) => { setTimeout(() => { const v = Math.hypot(p.body.velocity.x, p.body.velocity.y); R.keys.d.isDown = false; ok(Math.round(v)); }, 120); }); });
  };
  const slow = await walk(-60), free = await run(() => R.state.stats.speed);
  check(Math.abs(slow - free * 0.65) < 2, `Schleim bremst um 35 % (${slow} statt ${free})`);
  // Waffe zielt aufs nahe Nest
  await run(() => { clearAll(); quiet(); go(n.e.x - 130, n.e.y); window.far = put('schwaermer', n.e.x - 130, n.e.y - 110); far.speed = 0; R.fireRifle = rifle; });
  await sleep(1500);
  r = await run(() => [lost(n.e), lost(far)]);
  check(r[0] > 0 && r[1] === 0, `Nah dran zielt die Waffe aufs Nest (${r})`);
  await shot('urnest-nest-beschuss');
  r = await run(() => { R.fireRifle = () => {}; const g = R.state.glow; R.damageEnemy(n.e, 1e6); return [R.state.glow - g, U5.alive, R.spawner.waves]; });
  check(r[0] === 5 && r[1] === 5 && Math.abs(r[2] - (1 - 0.4 / 6)) < 0.001, `Zerstört: 5 Bernstein, kleinere Wellen (${r})`);
  await sleep(150);
  await shot('urnest-nest-kaputt');
  check(await run(() => !U5.slowed), 'Der Schleim ist weg');

  // ---- Teiler und Amme ----
  await run(() => { clearAll(); quiet(); const s = window.s = strip(11); go(s.x, s.y); window.a = put('teiler', s.x + 200, s.y); a.speed = 0; });
  await sleep(300);
  await shot('urnest-teiler');
  r = await run(() => { R.damageEnemy(a, 1e6); return [count('teiler'), count('teilerling')]; });
  check(r[0] === 0 && r[1] === 3, `Teiler zerfällt in 3 kleine (${r})`);
  await run(() => { clearAll(); window.a = put('amme', s.x + 230, s.y); a.speed = 0; window.b = put('schwaermer', s.x + 200, s.y + 60, 1000); window.c = put('schwaermer', s.x + 60, s.y, 1000); b.speed = c.speed = 0; b.hp = c.hp = 100; a.hp = 5e4; });
  await sleep(2200);
  await shot('urnest-amme');
  r = await run(() => [b.hp, c.hp, a.hp]);
  check(r[0] >= 100 + 36 * 1 && r[0] <= 100 + 36 * 3 && r[1] === 100 && r[2] === 5e4, `Amme heilt im Kreis 36 je Sekunde, nicht außerhalb und nicht sich selbst (${r})`);
  await run(() => { clearAll(); window.a = put('amme', s.x + 100, s.y); a.speed = 75; });
  await sleep(1500);
  r = await run(() => Math.round(Math.hypot(a.x - R.player.x, a.y - R.player.y)));
  check(r > 130, `Amme weicht zurück (${r} px)`);

  // ---- Urmutter ----
  await run(() => { clearAll(); quiet(); go(s.x + 7 * 32, s.y); R.state.stats.maxHp = R.state.hp = 1e5; window.w = R.spawnEnemyAt('urmutter', s.x + 32, s.y); w.speed = 0; w.contactDps = 0; });
  check(await until(() => U5.rings === 1), 'Abschnitt 1: Kugelring');
  await sleep(300);
  await shot('urnest-mutter-1');
  r = await run(() => { R.damageEnemy(w, 1e6); quiet(); return [w.maxHp, Math.round(w.hp), w.hidden, U5.nests.filter((o) => o.ofBoss).length]; });
  check(r[0] === 36000 && r[1] === 24000 && r[2] && r[3] === 1, `Bei zwei Dritteln trinkt sie an einem Nest, auch nach einem riesigen Treffer (${r})`);
  await sleep(900);
  await shot('urnest-mutter-trinkt');
  r = await run(() => { const h = w.hp; R.damageEnemy(w, 1000); return [h, w.hp, R.urnest.aim(420)?.kind]; });
  check(r[0] > 24000 && r[0] === r[1] && r[2] === 'brutnest', `Sie heilt, ist unverwundbar und die Waffe zielt aufs Nest (${r})`);
  r = await run(() => { R.damageEnemy(U5.nests.find((o) => o.ofBoss).e, 1e6); const h = w.hp; R.damageEnemy(w, 100); return [h - w.hp, U5.mutter.cycle.mode, U5.alive]; });
  check(r[0] === 200 && r[1] === 'benommen' && r[2] === 5, `Nest kaputt: benommen, doppelter Schaden (${r})`);
  await sleep(300);
  await shot('urnest-mutter-benommen');
  await run(() => { R.invincible = false; R.state.hp = 1e5; });
  check(await until(() => U5.mutter.cycle.aim > 0), 'Abschnitt 2: sie zielt');
  await sleep(750);
  await shot('urnest-mutter-zielt');
  check(await until(() => U5.beams === 1), 'Strahl');
  await sleep(60);
  await shot('urnest-mutter-strahl');
  r = await run(() => 1e5 - R.state.hp);
  check(Math.abs(r - 66) < 1, `Wer stehen bleibt, wird getroffen (${r.toFixed(1)})`);
  await run(() => { R.damageEnemy(w, 1e6); quiet(); });
  r = await run(() => [Math.round(w.hp), U5.drinks]);
  check(r[0] >= 12000 && r[0] < 12100 && r[1] === 2, `Bei einem Drittel trinkt sie noch einmal (${r})`);
  await run(() => { R.damageEnemy(U5.nests.find((o) => o.ofBoss).e, 1e6); });
  check(await until(() => U5.mutter.cycle.dig === 'unten', 15000), 'Abschnitt 3: sie gräbt');
  await sleep(500);
  await shot('urnest-mutter-graebt');
  r = await run(() => { const h = w.hp; R.damageEnemy(w, 1000); return h - w.hp; });
  check(r === 0, 'Unter der Erde trifft nichts');
  await run(() => { window.h1 = R.state.hp; });
  check(await until(() => U5.mutter.cycle.dig === 'warnen'), 'Sie warnt');
  await sleep(500);
  await shot('urnest-mutter-warnt');
  check(await until(() => U5.bursts === 1), 'Sie bricht aus');
  r = await run(() => [h1 - R.state.hp, w.visible, w.hidden]);
  check(r[0] > 65 && r[1] && !r[2], `Ausbruch trifft im Kreis (${r})`);
  await run(() => { R.invincible = true; });

  // ---- Last ----
  await run(() => { window.__tk.spawn('schwaermer', 330); window.__tk.spawn('teiler', 50); window.__tk.spawn('amme', 40); for (const e of R.activeEnemies()) if (e !== w && e.kind !== 'brutnest') e.hp = e.maxHp = 1e6; R.fireRifle = rifle; R.state.stats.multishot = 8; });
  await sleep(6000);
  const fps = await run(() => window.__tk.fps());
  await shot('urnest-last');
  check(fps > 15, `420 Gegner und Urmutter: ${fps.toFixed(0)} Bilder pro Sekunde (ohne Grafikkarte)`);

  // ---- Sieg und Beute ----
  await run(() => { R.fireRifle = () => {}; clearAll(); window.__tk.killBoss(); });
  check(await until(() => window.__game.scene.isActive('descend')), 'Nach der Urmutter kommt die Frage „hoch oder tiefer“');
  await sleep(900);
  await page.keyboard.press('1');
  await scene('result');
  await sleep(500);
  await shot('urnest-ergebnis');
  r = await run(() => [window.__tk.base.state().stock.bernstein, window.__tk.progress.state().bossesBeaten]);
  check(r[0] === 30 && r[1].includes(5), `25 + 5 Bernstein im Lager, Boss 5 gemerkt (${JSON.stringify(r)})`);

  // ---- Basis: Roboterwerk ----
  await page.keyboard.press('Enter');
  await scene('base');
  await sleep(500);
  const base = (fn, ...a) => page.evaluate(([f, q]) => window.__tk.base[f](...q), [fn, a]);
  const click = async (p) => { await page.mouse.move(p.x, p.y); await sleep(80); await page.mouse.down(); await page.mouse.up(); await sleep(250); };
  const S = (fn) => run(`(${fn})(window.__game.scene.getScene('base'))`);
  for (const [k, n] of [['eisenbarren', 500], ['kupferbarren', 200], ['stahl', 190], ['kristallerz', 1900], ['glutstein', 60], ['leuchterz', 40], ['magneterz', 60], ['bauteil', 95]]) await base('give', k, n);
  await sleep(200);
  await shot('urnest-basis-knoepfe');
  await click(await base('drillPos', 'roboterwerk'));
  const at = await base('tileToScreen', 24, 21);
  await click({ x: at.x + 16, y: at.y + 16 });
  check((await base('kindAt', 24, 21)) === 'roboterwerk' && (await base('drillPos', 'roboterwerk')) === null, 'Roboterwerk gebaut, Knopf weg');
  await page.mouse.move(at.x, at.y);
  await sleep(200);
  check((await base('hoverText'))?.includes('Stufe 1 für 20 Bauteile und 20 Bernstein'), `Info mit Preis: ${await base('hoverText')}`);
  await shot('urnest-werk');
  await click(at);
  await shot('urnest-roboter-frage');
  await click(await base('button', 'yes'));
  r = await S((b) => [b.factory.robot, b.factory.stock.bauteil, b.factory.stock.bernstein]);
  check(r[0] === 1 && r[1] === 75 && r[2] === 0, `Roboter Stufe 1 gekauft (${r})`);
  await click(at);
  check(await S((b) => b.factory.robot) === 1, 'Ohne Bernstein keine Stufe 2');
  await base('give', 'bernstein', 200);

  // Bohrer 3 füllt den Glutofen
  await base('unlockZone', 'ost');
  await base('place', 'glutofen', 28, 21, 0);
  await base('place', 'bohrer3', 70, 10, 0);
  const g0 = (await base('state')).stock.glutstein;
  await base('ticks', 1210);
  r = [(await base('oven', 28, 21)).fuel, (await base('state')).stock.glutstein - g0];
  check(r[0] === 2 && r[1] === 0, `Bohrer 3 legt seinen Glutstein in den Glutofen (${r})`);
  await base('save');
  await page.reload();
  await scene('base');
  check(await S((b) => b.factory.robot) === 1 && (await base('kindAt', 24, 21)) === 'roboterwerk', 'Roboter und Werk bleiben nach dem Laden');
  const store = await run(() => ({ ...localStorage }));

  // ---- Grubenroboter im Einsatz ----
  const mission = async (lvl, layer) => {
    await run(([l, y]) => { const b = window.__game.scene.getScene('base'); b.factory.robot = l; b.scene.start('run', { classId: 'soldat', layer: y }); }, [lvl, layer]);
    await scene('run');
    await sleep(300);
    await game();
  };
  await mission(1, 1);
  await run(() => { clearAll(); R.invincible = true; const v = R.veins[0]; const c = { x: v.img.x, y: v.img.y }; let q = null; for (let i = 0; i < 32 && !q; i++) { const x = c.x + Math.cos(i * 0.2) * 130, y = c.y + Math.sin(i * 0.2) * 130; if (R.map.tiles[Math.floor(y / 32)]?.[Math.floor(x / 32)] === 'floor') q = { x, y }; } go(q.x, q.y); window.ore0 = R.state.ore; window.left0 = R.veins.length; });
  await sleep(1800);
  await shot('urnest-roboter-graebt');
  check(await until(() => R.bot.mined === 1), 'Stufe 1: er baut eine Ader ab, der Spieler steht nicht daneben');
  r = await run(() => [R.state.ore - ore0, R.bot.shots]);
  check(r[0] > 0 && r[1] === 0, `Das Erz zählt für den Spieler, er schießt noch nicht (${r})`);
  await run(() => window.__game.scene.getScene('run').endRun('flucht'));
  await scene('result');
  await sleep(700);
  await page.keyboard.press('Enter');
  await scene('base');
  await mission(3, 1);
  await run(() => { clearAll(); R.invincible = false; window.a = put('schwaermer', R.player.x + 60, R.player.y); a.speed = 0; });
  await sleep(1500);
  r = await run(() => [R.bot.shots, lost(a) / R.bot.shots, R.rifleDamage() / 4]);
  check(r[0] >= 2 && r[1] <= r[2] + 0.01 && r[1] > 0, `Stufe 2: er schießt mit einem Viertel Schaden (${r.map((n) => n.toFixed(2))})`);
  r = await run(() => { clearAll(); const m = R.state.stats.maxHp; R.state.hp = m * 0.35; R.hurtPlayer(m * 2); const x = [R.state.hp, R.rescueLeft]; R.hurtPlayer(50); return [...x, R.state.hp]; });
  check(r[0] === 1 && r[1] === 5 && r[2] === 1, `Stufe 3: rettet und schützt 5 s (${r})`);
  await sleep(300);
  await shot('urnest-roboter-rettet');
  check(await until(() => R.rescueLeft === 0), 'Der Schutz endet');
  r = await run(() => { const m = R.state.stats.maxHp; R.state.hp = m * 0.35; R.hurtPlayer(m * 0.1); return [R.rescueLeft, R.state.hp / m]; });
  check(r[0] === 0 && r[1] < 0.3, 'Nur einmal je Einsatz');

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
  check(said?.includes('Nochmal tippen: Stufe 2 für 30 Bauteile und 40 Bernstein'), 'Handy: erster Tipp zeigt die Info');
  await phone.screenshot({ path: path.join(root, 'tests/e2e/smoke-urnest-handy.png') });
  await tap(work);
  await tap(() => window.__tk.base.button('yes'));
  check(await phone.evaluate(() => window.__game.scene.getScene('base').factory.robot) === 2, 'Handy: zweiter Tipp und Ja bauen Stufe 2');
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
