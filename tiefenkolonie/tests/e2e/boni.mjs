// Rauchtest Klassen-Boni: jeder neue Bonus wirkt im Einsatz.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4175;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-boni', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-boni', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
let browser;
try {
  for (let i = 0; i < 50; i++) { try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); } }
  browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(String(e)));
  const scene = (n) => page.waitForFunction((x) => window.__tk && window.__tk.state().scene === x, n, { timeout: 15000 });
  const shot = (n) => page.screenshot({ path: path.join(root, `tests/e2e/smoke-${n}.png`) });
  const state = () => page.evaluate(() => window.__tk.state());
  const start = async (key) => {
    await page.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
    await scene('base');
    await page.keyboard.press('Enter');
    await scene('menu');
    await page.keyboard.press(key);
    await page.keyboard.press('Enter');
    await scene('run');
    await sleep(600);
    // Hilfen im Browser: R = Einsatz, up = Bonus geben, put = Gegner mit viel Leben neben den Spieler setzen
    await page.evaluate(() => {
      const R = window.R = window.__game.scene.getScene('run');
      R.invincible = true;
      R.spawner.update = () => [];
      window.up = (id, n = 1) => window.__tk.upgrade(id, n);
      window.clearAll = () => { for (const e of R.activeEnemies()) e.destroy(); };
      window.put = (kind, dx, dy, hp = 1000) => { const e = R.spawnEnemyAt(kind, R.player.x + dx, R.player.y + dy); e.hp = e.maxHp = hp; return e; };
      window.quiet = () => { R.fireRifle = () => {}; };
    });
  };
  const run = (fn) => page.evaluate(fn);

  // ---- Soldat ----
  await start('1');
  let r = await run(() => { quiet(); up('schwachstelle', 5); const e = put('schwaermer', 60, 0, 1e6); let c = 0; for (let i = 0; i < 1000; i++) if (R.shotHit(e, 1, 1, 0) === 2) c++; clearAll(); return c; });
  check(r > 420 && r < 580, `Schwachstelle 5×: etwa 50 % kritisch (${r} von 1000)`);
  r = await run(() => { up('grosswild'); const a = put('panzerkaefer', 60, 0), b = put('schwaermer', 60, 0); R.damageEnemy(a, 100); R.damageEnemy(b, 100); const out = [1000 - a.hp, 1000 - b.hp]; clearAll(); return out; });
  check(Math.abs(r[0] - 120) < 0.01 && r[1] === 100, `Großwildjäger: Panzerkäfer +20 %, andere normal (${r})`);
  r = await run(() => { up('querschlaeger'); R.state.stats.critChance = 0; const n = R.bullets.countActive(true); const a = put('schwaermer', 30, 0), b = put('schwaermer', 60, 20); const s = { damage: 10, bounces: 1 }; R.bounce(s, a, a.x, a.y); const made = R.bullets.getChildren().filter((x) => x.active).slice(n)[0]; const out = made && [made.damage, made.bounces, made.hit.has(a), made.hit.has(b)]; clearAll(); return out; });
  check(r && r[0] === 6 && r[1] === 0 && r[2] && !r[3], `Querschläger: neue Kugel mit 60 % Schaden (${r})`);
  r = await run(() => { up('blutrausch', 5); R.rushUntil = 0; const e = put('schwaermer', 60, 0, 1); R.damageEnemy(e, 5); return R.rushUntil - R.state.timeSec; });
  check(Math.abs(r - 3) < 0.01, `Blutrausch läuft 3 s nach dem Kill (${r})`);
  r = await run(() => { up('kugelsturm'); const n = R.bullets.countActive(true); R.startDash(); return R.bullets.countActive(true) - n; });
  check(r === 16, `Kugelsturm: ${r} Kugeln beim Dash`);
  await sleep(120);
  await shot('kugelsturm');

  // Karten: Meisterkarte auf Level 8
  await run(() => { clearAll(); while (R.state.xp.level + R.pendingLevels < 7) { R.state.xp.level++; } R.grantXp(4 * (R.state.xp.level - 1) + 5); });
  await scene('levelup');
  await sleep(700);
  r = await run(() => window.__game.scene.getScene('levelup').choices);
  check((await state()).level === 8 && !r.includes('kugelsturm'), `Level 8, Meisterkarte schon genommen: nicht dabei (${r})`);
  await run(() => { delete R.state.owned.kugelsturm; window.__game.scene.getScene('levelup').showChoices(); });
  await sleep(700);
  r = await run(() => window.__game.scene.getScene('levelup').choices);
  check(r.includes('kugelsturm'), `Level 8: Meisterkarte liegt dabei (${r})`);
  await shot('meisterkarte');
  // längste Texte auf der schmalen Karte (Vierte Wahl)
  await run(() => { const L = window.__game.scene.getScene('levelup'); window.__tk.prestige.set({ stars: 9, bought: ['reicheAdern', 'vierteWahl'] }); L.scene.restart(); });
  await sleep(700);
  r = await run(() => window.__game.scene.getScene('levelup').cards.map((c) => Math.max(...c.list.slice(1).map((t) => t.width))));
  check(r.length === 4 && r.every((w) => w <= 284), `Vier Karten, Text passt (${r.map(Math.round)})`);
  await shot('vier-karten');

  // ---- Ingenieur ----
  await start('2');
  r = await run(() => { quiet(); up('frost'); const a = put('schwaermer', 200, 0), b = R.spawnEnemyAt('boss', R.player.x + 100, R.player.y); R.chill(a, R.state.stats.turretSlow); R.chill(b, R.state.stats.turretSlow); const out = [a.slow, b.slow]; R.boss = null; clearAll(); return out; });
  check(r[0] === 0.2 && r[1] === 0.1, `Frostmunition: 20 %, Boss 10 % (${r})`);
  r = await run(() => { up('zwilling'); R.placeTurret(); const t = R.turrets[0]; put('schwaermer', 120, 0); put('schwaermer', 120, 30); const n = R.bullets.countActive(true); t.cooldown = 0; R.updateTurrets(0.001, 1); const s = R.bullets.getChildren().filter((x) => x.active).slice(n); return [s.length, s.every((x) => x.slow === 0.2)]; });
  check(r[0] === 2 && r[1], `Zwillingsläufe: 2 Schüsse, beide bremsen (${r})`);
  await sleep(500);
  await shot('geschuetz');
  r = await run(() => { up('schutzfeld'); R.invincible = false; const h = R.state.hp; R.hurtPlayer(20); const near = h - R.state.hp; const T0 = R.turrets; R.turrets = []; R.hurtPlayer(20); const far = h - near - R.state.hp; R.turrets = T0; R.invincible = true; clearAll(); return [near, far]; });
  check(Math.abs(r[0] - 17) < 0.01 && Math.abs(r[1] - 20) < 0.01, `Schutzfeld: 17 statt 20 Schaden (${r})`);
  r = await run(() => { up('drohnentuning', 2); up('drohne'); put('schwaermer', 80, 0); const n = R.bullets.countActive(true); R.drones[0].cooldown = 0; R.updateDrones(1); const s = R.bullets.getChildren().filter((x) => x.active)[n]; clearAll(); return s.damage / R.state.stats.damageMult; });
  check(Math.abs(r - 9) < 0.01, `Drohnen-Tuning 2×: 9 statt 6 Schaden (${r})`);
  r = await run(() => { up('selbstzerstoerung'); const t = R.turrets[0], hit = (since) => { const e = put('schwaermer', 0, 0); e.setPosition(t.base.x + 20, t.base.y); const n = { base: R.add.image(t.base.x, t.base.y, 'turret'), gun: R.add.image(0, 0, 'turretGun'), since }; R.removeTurret(n, false); const d = 1000 - e.hp; e.destroy(); return d; }; return [hit(R.state.timeSec), hit(R.state.timeSec - 5)]; });
  check(r[0] === 0 && r[1] === 60, `Selbstzerstörung: frisch gestellt 0, nach 3 s 60 (${r})`);

  // ---- Geologe ----
  await start('3');
  r = await run(() => { quiet(); R.updateGrenades = () => {}; clearAll(); up('druckwelle'); up('glutboden'); const e = put('schwaermer', 50, 0); const x0 = e.x; R.explode(R.player.x, R.player.y, 90, 30, true); return [1000 - e.hp, e.x - x0, e.stunUntil - R.state.timeSec, R.embers.length]; });
  check(r[0] === 30 && r[1] > 0 && Math.abs(r[2] - 0.5) < 0.01 && r[3] === 1, `Druckwelle stößt und betäubt, Glut liegt (${r})`);
  await sleep(150);
  await shot('glut');
  r = await run(() => { const hp = R.activeEnemies()[0].hp; const e = R.activeEnemies()[0]; e.setPosition(R.player.x, R.player.y); R.emberMs = 0; R.updateEmbers(0.5); return hp - e.hp; });
  check(Math.abs(r - 5) < 0.01, `Glutboden: 5 Schaden je halbe Sekunde (${r})`);
  await run(() => { clearAll(); up('erzhunger'); up('steinhaut', 2); up('aderbombe'); const v = R.veins[0]; R.teleport(v.tile.x + 1, v.tile.y); });
  await page.waitForFunction(() => window.__tk.state().veinsMined >= 1, null, { timeout: 15000 });
  r = await state();
  check(r.shield === 50, `Steinhaut 2×: Schild ${r.shield}`);
  await sleep(100);
  await shot('aderbombe');
  r = await run(() => { const e = put('schwaermer', 60, 0); R.damageEnemy(e, 100); const d = 1000 - e.hp; clearAll(); R.invincible = false; const h = R.state.hp; R.hurtPlayer(60); R.invincible = true; return [d, R.shield, h - R.state.hp, R.embers.length]; });
  check(Math.abs(r[0] - 103) < 0.01, `Erzhunger: +3 % nach einer Ader (${r[0]})`);
  check(r[1] === 0 && Math.abs(r[2] - 10) < 0.01, `Schild fängt 50 von 60 ab (${r[2]} aufs Leben)`);
  check(r[3] > 0, 'Aderbombe ist explodiert (Glut an der Ader)');

  // ---- Tank ----
  await start('4');
  r = await run(() => { quiet(); up('stampfer'); clearAll(); const a = put('schwaermer', 80, 0), b = put('schwaermer', 300, 0); R.stompMs = 3999; R.updateStomp(0.01); const out = [1000 - a.hp, 1000 - b.hp]; clearAll(); return out; });
  check(r[0] > 20 && r[1] === 0, `Stampfer trifft nur in der Nähe (${r.map((x) => x.toFixed(1))})`);
  r = await run(() => { up('lebensraub', 3); R.state.hp = 100; R.damageEnemy(put('schwaermer', 60, 0, 1), 5); return R.state.hp; });
  check(r === 103, `Lebensraub 3×: +3 Leben (${r})`);
  r = await run(() => { up('saeurespiegel', 4); R.invincible = false; const h = R.state.hp = 100, sp = put('spucker', 200, 0); const n = R.bullets.countActive(true); R.fireAcid(R.player.x, R.player.y, 0, 0, 10, sp); R.acidContact(); R.invincible = true; const out = [h - R.state.hp, R.bullets.countActive(true) - n]; clearAll(); return out; });
  check(r[0] === 0 && r[1] === 1, `Säurespiegel 4×: kein Schaden, Säure fliegt zurück (${r})`);
  await run(() => { up('gedraenge', 5); for (let i = 0; i < 12; i++) put('schwaermer', Math.cos(i) * 60, Math.sin(i) * 60); });
  await sleep(200);
  r = await run(() => { const n = R.near, e = R.activeEnemies()[0], h = e.hp; R.damageEnemy(e, 100); const d = h - e.hp; clearAll(); return [n, d]; });
  check(r[0] >= 10 && Math.abs(r[1] - 200) < 0.01, `Gedränge 5× mit ${r[0]} Gegnern: doppelter Schaden (${r[1]})`);
  r = await run(() => { up('rammbock'); R.near = 0; R.dash.cooldownLeft = 0; R.dash.tryStart(1, 0); R.dashHit.clear(); R.ramSavedMs = 0; for (let i = 0; i < 10; i++) put('schwaermer', 5, 0); const e = R.activeEnemies()[0]; const c = R.dash.cooldownLeft; R.dashKnock(); const out = [1000 - e.hp, c - R.dash.cooldownLeft]; return out; });
  check(r[0] > 60 && r[1] === 3000, `Rammbock: Schaden ${r[0].toFixed(1)}, höchstens 3 s kürzer (${r[1]} ms)`);
  await run(() => { clearAll(); R.stompMs = 4000; for (let i = 0; i < 8; i++) put('schwaermer', Math.cos(i) * 90, Math.sin(i) * 90); });
  await sleep(120);
  await shot('stampfer');

  // Last: alles auf einmal mit 300 Gegnern
  await start('3');
  await run(() => { clearAll(); up('splittergranate', 11); up('glutboden', 3); up('druckwelle', 3); up('granateTempo', 5); up('sprengmeister', 5); window.__tk.spawn('schwaermer', 300); for (const e of R.activeEnemies()) e.hp = 1e5; });
  await sleep(6000);
  const fps = await run(() => window.__tk.fps());
  await shot('last');
  check(fps > 15, `300 Gegner, 12 Granaten, Glut: ${fps.toFixed(0)} Bilder pro Sekunde (ohne Grafikkarte)`);
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
