// Rauchtest Handy: echte Finger (auch mehrere) auf Stick, Knöpfen, Menüs und in der Basis; danach Maus und Tastatur.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium, devices } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4186;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-touch', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-touch', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
let browser;
try {
  for (let i = 0; i < 50; i++) { try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); } }
  browser = await chromium.launch();
  const ctx = await browser.newContext({ ...devices['Pixel 7 landscape'] });
  const page = await ctx.newPage();
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(String(e)));
  const cdp = await ctx.newCDPSession(page);
  // alle liegenden Finger; jeder Aufruf meldet den ganzen Stand
  const down = new Map();
  const send = (type, pts = [...down]) => cdp.send('Input.dispatchTouchEvent', { type, touchPoints: pts.map(([id, p]) => ({ id, x: p.x, y: p.y })) });
  const press = async (id, x, y) => { down.set(id, { x, y }); await send('touchStart'); };
  const move = async (id, x, y) => { down.set(id, { x, y }); await send('touchMove'); };
  // touchEnd nennt die Finger, die abheben
  const lift = async (id) => { const p = down.get(id); down.delete(id); await send('touchEnd', [[id, p]]); };
  const tap = async (p, id = 9) => { await press(id, p.x, p.y); await sleep(40); await lift(id); await sleep(90); };
  const drag = async (a, b) => { await press(9, a.x, a.y); for (let i = 1; i <= 8; i++) { await move(9, a.x + ((b.x - a.x) * i) / 8, a.y + ((b.y - a.y) * i) / 8); await sleep(16); } await lift(9); await sleep(90); };

  const run = (fn, a) => page.evaluate(fn, a);
  const scene = (n) => page.waitForFunction((x) => window.__tk && window.__tk.state().scene === x, n, { timeout: 15000 });
  const until = (fn, a) => page.waitForFunction(fn, a, { timeout: 6000 }).then(() => true, () => false);
  const shot = (n) => page.screenshot({ path: path.join(root, `tests/e2e/smoke-touch-${n}.png`) });
  /** Spielkoordinaten → Seite */
  const at = (x, y) => run(([gx, gy]) => { const r = window.__game.canvas.getBoundingClientRect(); return { x: r.left + (gx * r.width) / 1280, y: r.top + (gy * r.height) / 720 }; }, [x, y]);
  const box = (sel) => run((s) => { const r = document.querySelector(s).getBoundingClientRect(); return { x: r.left + r.width / 2, y: r.top + r.height / 2, w: r.width, h: r.height, right: r.right, bottom: r.bottom }; }, sel);

  await page.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
  await scene('base');
  await sleep(500);

  // ---- Basis ----
  await run(() => { window.__tk.prestige.set({ stars: 6, founded: 3 }); for (const i of ['eisenbarren', 'kupferbarren']) window.__tk.base.give(i, 60); });
  const tile = (x, y) => run(([a, b]) => window.__tk.base.tileToScreen(a, b), [x, y]);
  const tool = (n) => run((k) => window.__tk.base.toolPos(k), n);
  const cam = () => run(() => { const c = window.__game.scene.getScene('base').cameras.main; return { x: c.scrollX, y: c.scrollY, z: c.zoom }; });
  const card = (i) => run((k) => { const c = window.__game.scene.getScene('basehud').cards[k].c; const r = window.__game.canvas.getBoundingClientRect(); return { x: r.left + (c.x * r.width) / 1280, y: r.top + (c.y * r.height) / 720 }; }, i);
  await shot('basis');
  let c0 = await cam();
  await drag(await at(700, 400), await at(500, 300));
  let c1 = await cam();
  check(c1.x > c0.x + 150 && c1.y > c0.y + 70, `Ein Finger schiebt die Karte (${Math.round(c1.x - c0.x)}, ${Math.round(c1.y - c0.y)})`);
  check(await run(() => window.__tk.state().scene) === 'base', 'Schieben löst nichts aus');
  await drag(await at(500, 300), await at(700, 400));

  const free = await run(() => { // freie waagrechte Strecke, gut sichtbar
    const b = window.__game.scene.getScene('base'), f = b.factory;
    for (let y = 0; y < 40; y++) for (let x = 0; x < 64; x++) {
      const p = [0, 1, 2, 3, 4].map((i) => b.tileToScreen(x + i, y)), r = window.__game.canvas.getBoundingClientRect();
      const inside = p.every((q) => q.x > r.left + 190 && q.x < r.right - 60 && q.y > r.top + 60 && q.y < r.bottom - 130);
      if (inside && [0, 1, 2, 3, 4].every((i) => [0, 1].every((j) => f.check('lager', x + i, y + j, 0).ok))) return { x, y };
    }
    return null;
  });
  await tap(await card(0));
  check(!!(await tool('rotate')) && !!(await tool('done')) && !(await tool('remove')), 'Band gewählt: Drehen und Fertig sind da');
  await drag(await tile(free.x, free.y), await tile(free.x + 3, free.y));
  let r = await run(() => window.__tk.base.state().belts);
  check(r === 4, `Band mit dem Finger gezogen (${r} Felder)`);
  await shot('band');
  const rot = () => run(() => window.__game.scene.getScene('base').rotation);
  await tap(await tool('rotate'));
  check(await rot() === 1 && await run(() => window.__tk.base.state().belts) === 4, 'Drehen dreht und baut nichts dahinter');

  // zwei Finger: Zoom, ohne etwas zu bauen
  c0 = await cam();
  const m = await at(640, 330);
  await press(1, m.x - 40, m.y);
  await press(2, m.x + 40, m.y);
  for (let i = 1; i <= 6; i++) { await move(1, m.x - 40 - i * 5, m.y); await move(2, m.x + 40 + i * 5, m.y); await sleep(16); }
  await lift(1);
  await lift(2);
  await sleep(60);
  c1 = await cam();
  check(c1.z > c0.z * 1.25 && await run(() => window.__tk.base.state().belts) === 4, `Zwei Finger zoomen, auch beim Bauen (${c0.z.toFixed(2)} → ${c1.z.toFixed(2)})`);
  await run((z) => { const q = window.__game.scene.getScene('base').cameras.main; q.setZoom(z.z); q.setScroll(z.x, z.y); }, c0);
  await sleep(50);

  await tap(await card(3)); // Lager
  check(!(await tool('rotate')), 'Lager gewählt: kein Drehen');
  const n0 = await run(() => window.__tk.base.state().buildings);
  await tap(await tile(free.x + 4, free.y + 1));
  check(await run(() => window.__tk.base.state().buildings) === n0 + 1, 'Lager mit einem Tipp gebaut');
  await tap(await tool('done'));
  check(!!(await tool('remove')) && await run(() => window.__game.scene.getScene('base').selected === null), 'Fertig hebt die Auswahl auf');

  await tap(await tile(free.x + 4, free.y + 1));
  const info = await run(() => window.__tk.base.hoverText());
  check(/Lager/.test(info ?? '') && !/Klick/.test(info), 'Erster Tipp zeigt die Info');
  await shot('info');
  await run(() => window.__tk.base.give('kristallerz', 50));
  await tap(await tile(free.x + 4, free.y + 1));
  const asked = () => run(() => window.__game.scene.getScene('base').inputLocked);
  check(await asked(), 'Zweiter Tipp fragt nach der Lager-Stufe');
  await tap(await run(() => window.__tk.base.button('no')));
  check(!(await asked()), 'Abbrechen schließt die Frage');
  await tap(await tool('remove'));
  await tap(await tile(free.x, free.y));
  check(await run(() => window.__tk.base.state().belts) === 3, 'Abreißen: Tipp entfernt ein Band');
  await shot('abreissen');
  await tap(await tool('done'));
  const lift0 = await run(() => { const b = window.__game.scene.getScene('base'); const e = b.factory.all().find((q) => q.kind === 'aufzug'); return b.tileToScreen(e.x, e.y); });
  await tap(lift0);
  await scene('menu');
  check(true, 'Aufzug führt mit einem Tipp ins Menü');

  // ---- Menü ----
  await run(() => { for (const l of [2, 3]) window.__tk.unlockLayer(l); window.__game.scene.getScene('menu').scene.restart(); });
  await sleep(400);
  await shot('menu');
  r = await run(() => window.__game.scene.getScene('menu').cards.map(({ c }) => { const [, , , name, desc, pts] = c.list; return Math.round(pts.y - pts.height - desc.y - desc.height); }));
  check(r.every((v) => v >= -4), `Texte passen auf alle Karten (Luft: ${r})`);
  const chosen = () => run(() => window.__game.scene.getScene('menu').selected);
  const pick = async (i) => tap(await run((k) => { const c = window.__game.scene.getScene('menu').cards[k].c; const q = window.__game.canvas.getBoundingClientRect(); return { x: q.left + (c.x * q.width) / 1280, y: q.top + (c.y * q.height) / 720 }; }, i));
  const names = ['soldat', 'ingenieur', 'geologe', 'tank', 'zaehmer', 'brenner', 'blitzwerfer'];
  const got = [];
  for (let i = 0; i < 7; i++) { await pick(i); got.push(await chosen()); }
  check(got.join() === names.join(), 'Alle sieben Klassen antippbar');
  await tap(await at(640, 120));
  check(await run(() => window.__game.scene.getScene('menu').awake), 'Wache Höhle antippen');
  await tap(await at(640, 120));
  check(await run(() => window.__game.scene.getScene('menu').layer) === 2, 'Schicht wechseln');
  await tap(await at(760, 178));
  check(await run(() => window.__tk.prestige.state().danger) === 1, 'Gefahr rechts antippen: höher');
  await tap(await at(520, 178));
  check(await run(() => window.__tk.prestige.state().danger) === 0, 'Gefahr links antippen: niedriger');
  await tap(await at(60, 180));
  check(await run(() => window.__tk.audio().muted), 'Ton aus per Tipp');
  await tap(await at(60, 180));
  check(!(await run(() => window.__tk.audio().muted)) && await run(() => window.__tk.audio().running) === 'running', 'Ton wieder an und hörbar');
  await tap(await at(80, 34));
  await scene('skills');
  await run(() => window.__tk.progress.give('blitzwerfer', 10));
  await tap(await run(() => window.__tk.progress.cardPos('gummistiefel')));
  check((await run(() => window.__tk.progress.state().bought.blitzwerfer)).includes('gummistiefel'), 'Skill mit einem Tipp gekauft');
  await shot('skillbaum');
  await tap(await at(810, 686));
  await scene('menu');
  await tap(await at(1180, 34));
  await scene('base');
  await sleep(200);
  await tap(await run(() => window.__tk.base.button('stars')));
  await scene('stars');
  await sleep(150);
  await tap(await run(() => window.__tk.prestige.pos('startkapital')));
  check((await run(() => window.__tk.prestige.state().bought)).includes('startkapital'), 'Stern mit einem Tipp gekauft');
  await shot('sterne');
  await tap(await run(() => window.__tk.prestige.pos('back')));
  await scene('base');
  await sleep(200);

  // ---- Einsatz: jede Klasse ----
  const begin = async (i) => {
    if (await run(() => window.__tk.state().scene) === 'base') { await tap(await run(() => window.__tk.base.button('back'))); await scene('menu'); await sleep(200); }
    await pick(i);
    await tap(await at(640, 596));
    await scene('run');
    await run(() => {
      const R = window.R = window.__game.scene.getScene('run');
      R.invincible = true;
      R.spawner.update = () => [];
      for (const e of R.activeEnemies()) e.destroy();
    });
    await until(() => document.querySelector('#touch').classList.contains('an'));
  };
  const labels = [];
  for (let i = 0; i < 7; i++) {
    await begin(i);
    labels.push(await run(() => { const b = document.querySelector('#touch .faehigkeit'); return b.hidden ? '-' : b.textContent; }));
    if (labels[i] !== '-') {
      if (names[i] === 'brenner') await run(() => { R.flame.heat.value = 0.6; });
      await sleep(80);
      const b = await box('#touch .faehigkeit');
      await tap(b);
      const ok = await run((n) => (n === 'ingenieur' ? R.turretCount() === 1 : n === 'zaehmer' ? R.pack.callIn > 0 : n === 'brenner' ? R.flame.heat.value < 0.1 : !!R.lightning.rod), names[i]);
      check(ok, `${names[i]}: Knopf „${labels[i]}“ wirkt`);
    }
    if (i < 6) { await run(() => R.endRun('flucht')); await scene('result'); await sleep(100); await tap(await at(640, 530)); await scene('base'); await sleep(200); }
  }
  check(labels.join() === '-,Turm,-,-,Ruf,Hitze,Ableiter', `Knöpfe je Klasse (${labels})`);
  await shot('einsatz');

  // Stick und Dash gleichzeitig
  const stick = await box('#touch .ring'), dash = await box('#touch .dash'), abil = await box('#touch .faehigkeit');
  check(Math.min(stick.w, dash.w, abil.w, (await box('#touch .pause')).w) >= 48, 'Alle Knöpfe mindestens 48 Pixel groß');
  const spot = await run(() => { // viel Platz ringsum
    const m = R.map;
    for (let y = 5; y < m.height - 5; y++) for (let x = 5; x < m.width - 5; x++) {
      let ok = true;
      for (let j = -4; j <= 4 && ok; j++) for (let i = -4; i <= 4 && ok; i++) ok = m.tiles[y + j][x + i] === 'floor';
      if (ok) return { x, y };
    }
    return null;
  });
  const home = () => run((s) => window.__tk.teleport(s.x, s.y), spot);
  const pos = () => run(() => ({ x: R.player.x, y: R.player.y, vx: R.player.body.velocity.x, vy: R.player.body.velocity.y }));
  if (!spot) throw new Error('kein freier Platz für den Lauftest');
  await home();
  let a = await pos();
  await press(1, stick.x + 30, stick.y - 30);
  await sleep(250);
  let b = await pos();
  check(b.x > a.x + 10 && b.y < a.y - 10 && Math.abs(b.vx + b.vy) < 1, 'Stick läuft schräg');
  const speed = await run(() => R.state.stats.speed);
  check(Math.abs(Math.hypot(b.vx, b.vy) - speed) < 1, 'Volles Lauftempo');
  await home();
  await move(1, stick.x + 40, stick.y + 10);
  await sleep(60);
  await press(2, dash.x, dash.y);
  await sleep(40);
  r = await run(() => ({ on: R.dash.active, x: R.dash.dir.x, y: R.dash.dir.y }));
  check(r.on && r.x > 0.9 && r.y > 0.1, `Dash beim Laufen in Stick-Richtung (${r.x.toFixed(2)}, ${r.y.toFixed(2)})`);
  await lift(2);
  await sleep(250);
  b = await pos();
  check(b.vx > 0, 'Nach dem Dash läuft der Stick weiter');
  await shot('laufen');

  // Level-up mit Daumen auf dem Stick: Auswahl mit dem anderen Finger, danach läuft er weiter
  await run(() => { R.lightning.wait = 0; window.__tk.grantXp(40); });
  await scene('levelup');
  await sleep(700);
  check(await run(() => !document.querySelector('#touch').classList.contains('an')), 'Beim Level-up sind die Knöpfe weg');
  await shot('levelup');
  let picks = 0;
  while (await run(() => window.__tk.state().scene) === 'levelup' && picks < 20) { await tap(await at(640, 400), 2); picks++; await sleep(500); }
  await sleep(100);
  b = await pos();
  check(picks > 0 && b.vx > 0, `Karten antippen geht mit Daumen auf dem Stick (${picks} Karten)`);
  await lift(1);
  await sleep(60);
  b = await pos();
  check(b.vx === 0 && b.vy === 0, 'Loslassen hält an');

  // Stick neben dem Ring aufsetzen
  await home();
  await press(1, stick.x + 110, stick.y - 60);
  await sleep(60);
  check((await pos()).vx === 0, 'Neben dem Ring aufsetzen: der Stick kommt zum Daumen');
  await move(1, stick.x + 80, stick.y - 60);
  await sleep(80);
  check((await pos()).vx < 0, 'und lenkt von dort');
  await lift(1);

  // Pause
  await tap(await box('#touch .pause'));
  check(await run(() => window.__tk.state().paused), 'Pause-Knopf hält an');
  await shot('pause');
  await tap(await at(640, 300));
  check(await until(() => !window.__tk.state().paused), 'Tippen spielt weiter');

  // Endlosmodus
  await run(() => { R.depthDone = true; });
  await scene('descend');
  await sleep(700);
  await shot('tiefer');
  const dp = await run(() => window.__tk.descendPos('down'));
  await tap(await at(dp.x, dp.y));
  check(await until(() => R.depth === 1 && R.scene.isActive()), 'Tiefer fahren per Tipp');
  await sleep(300);
  await run(() => { R.invincible = true; R.spawner.update = () => []; });
  await home();
  await press(1, stick.x, stick.y + 40);
  await sleep(120);
  check((await pos()).vy > 0, 'In Tiefe 1 läuft der Stick weiter');
  await lift(1);

  // Hochkant und schmales Seitenverhältnis: nichts liegt außerhalb oder übereinander
  for (const [w, h] of [[412, 860], [640, 360], [1024, 600]]) {
    await page.setViewportSize({ width: w, height: h });
    await sleep(250);
    const bs = [];
    for (const s of ['.ring', '.dash', '.faehigkeit', '.pause']) bs.push(await box(`#touch ${s}`));
    const inside = bs.every((q) => q.x - q.w / 2 >= 0 && q.y - q.h / 2 >= 0 && q.right <= w && q.bottom <= h);
    const apart = bs.every((p, i) => bs.every((q, j) => j <= i || Math.hypot(p.x - q.x, p.y - q.y) >= (p.w + q.w) / 2 - 1));
    check(inside && apart, `${w} × ${h}: Stick und Knöpfe passen`);
    await shot(`${w}x${h}`);
  }

  // ---- Tastatur und Maus bleiben ----
  await home();
  await page.keyboard.down('d');
  await sleep(150);
  b = await pos();
  check(b.vx > 0 && await run(() => !document.querySelector('#touch').classList.contains('an')), 'Tastatur läuft, die Touch-Knöpfe verschwinden');
  await page.keyboard.up('d');
  await run(() => R.endRun('flucht'));
  await scene('result');
  await sleep(600);
  await page.keyboard.press('Enter');
  await scene('base');
  await sleep(300);
  check(!(await tool('remove')) && await run(() => window.__game.scene.getScene('basehud').cards[0].c.list[2].visible), 'Basis mit Tastatur: ohne Handy-Knöpfe, mit Ziffern');
} catch (e) {
  console.log('FEHLER', e.stack);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
