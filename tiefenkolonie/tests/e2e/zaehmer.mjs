// Rauchtest Käferzähmer: Freischaltung, Eier, Rudel, Ruf, Karten und Skillbaum im Einsatz.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4177;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-zaehmer', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-zaehmer', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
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
  await page.keyboard.press('Enter');
  await scene('menu');
  await page.keyboard.press('1');
  await page.keyboard.press('5');
  check(await selected() === 'soldat', 'Vor der ersten Neugründung ist der Käferzähmer gesperrt');
  await page.keyboard.press('ArrowLeft');
  check(await selected() === 'tank', 'Pfeiltasten überspringen die gesperrte Klasse');
  await sleep(200);
  await shot('zaehmer-gesperrt');
  await run(() => { window.__tk.prestige.set({ stars: 1, founded: 1 }); window.__game.scene.getScene('menu').scene.restart(); });
  await sleep(400);
  await page.keyboard.press('5');
  check(await selected() === 'zaehmer', 'Nach der ersten Neugründung wählbar');
  const fit = await run(() => window.__game.scene.getScene('menu')
    .cards.every(({ c }) => {
    const [, , , name, desc, pts] = c.list;
    return name.x + name.width <= c.width / 2 - 8 && desc.y + desc.height <= pts.y - pts.height;
  }));
  check(fit, 'Texte passen auf alle fünf Karten');
  await sleep(200);
  await shot('zaehmer-menu');

  // ---- Einsatz ----
  const start = async () => {
    await page.keyboard.press('Enter');
    await scene('run');
    await sleep(600);
    await run(() => {
      const R = window.R = window.__game.scene.getScene('run');
      R.invincible = true;
      R.spawner.update = () => [];
      R.fireRifle = () => {};
      R.openLevelUp = () => {}; // kein Level-up mitten im Test
      window.up = (id, n = 1) => window.__tk.upgrade(id, n);
      window.clearAll = () => { for (const e of R.activeEnemies()) e.destroy(); };
      window.put = (kind, dx, dy, hp = 1000) => { const e = R.spawnEnemyAt(kind, R.player.x + dx, R.player.y + dy); e.hp = e.maxHp = hp; return e; };
      window.slay = (n) => { for (let i = 0; i < n; i++) R.damageEnemy(put('schwaermer', 50, 0, 1), 5); };
      clearAll();
    });
  };
  await start();
  let r = await run(() => [R.classId, R.pack.count, R.pack.cap, R.state.hp, R.state.stats.turretMax]);
  check(r.join() === 'zaehmer,2,5,90,0', `Start mit 2 Käfern, 5 Plätzen, 90 Leben (${r})`);
  r = await run(() => { slay(4); const a = R.pack.eggs.length; slay(1); return [a, R.pack.eggs.length, R.pack.count]; });
  check(r.join() === '0,1,2', `Der 5. besiegte Gegner lässt ein Ei liegen (${r})`);
  check(await until(() => R.pack.count === 3 && R.pack.eggs.length === 0), 'Das Ei schlüpft');
  await run(() => { slay(10); });
  check(await until(() => R.pack.count === 5 && R.pack.eggs.length === 0), 'Rudel füllt sich auf 5');
  r = await run(() => { slay(10); return [R.pack.eggs.length, R.pack.count]; });
  check(r.join() === '0,5', `Volles Rudel: kein Ei (${r})`);

  r = await run(() => { window.foe = put('panzerkaefer', 90, 0, 1e6); foe.contactDps = 0; return foe.hp; });
  check(await until(() => foe.hp < 1e6 - 200), 'Käfer laufen von selbst hin und beißen');
  await shot('zaehmer-kampf');

  await page.keyboard.press('t');
  r = await run(() => [R.pack.raging, R.pack.callIn]);
  check(r[0] && r[1] > 9 && r[1] <= 10, `Ruf wirkt, nächster in 10 s (${r})`);
  await sleep(350);
  await shot('zaehmer-ruf');
  r = await run(() => { const b = R.pack.callIn; R.pack.call(); return R.pack.callIn === b; });
  check(r, 'Zweiter Ruf in der Wartezeit tut nichts');
  await run(() => clearAll());
  check(await until(() => R.pack.bugs.every((b) => Math.hypot(b.img.x - R.player.x, b.img.y - R.player.y) < 90)), 'Ohne Gegner sammelt sich das Rudel beim Spieler');

  // Rudel folgt durch die Höhle, auch nach einem weiten Sprung
  await run(() => { const v = R.veins[R.veins.length - 1]; R.teleport(v.tile.x + 1, v.tile.y); });
  check(await until(() => R.pack.bugs.every((b) => Math.hypot(b.img.x - R.player.x, b.img.y - R.player.y) < 120)), 'Rudel kommt durch die Gänge nach');

  // ---- Karten ----
  r = await run(() => { up('saeurebiss', 3); const e = put('panzerkaefer', 60, 0); e.acidTaken = R.state.stats.bugAcid; e.acidUntil = R.state.timeSec + 3; R.damageEnemy(e, 100); const d = 1000 - e.hp; clearAll(); return d; });
  check(Math.abs(r - 130) < 0.01, `Säurebiss 3×: 130 statt 100 Schaden (${r})`);
  r = await run(() => { up('platzer', 2); const b = R.pack.bugs[0]; const e = put('panzerkaefer', 0, 0); e.setPosition(b.img.x + 20, b.img.y); const n = R.pack.count; b.hp = -1; R.pack.die(b); R.pack.bugs.splice(0, 1); const d = 1000 - e.hp; clearAll(); return [d, n - R.pack.count]; });
  check(Math.abs(r[0] - 80) < 0.01, `Platzer 2×: 80 Schaden beim Tod (${r[0]})`);
  r = await run(() => { up('leibwache', 3); for (const b of R.pack.bugs) b.img.setPosition(R.player.x + 20, R.player.y); R.invincible = false; const h = R.state.hp; R.hurtPlayer(10); R.invincible = true; return [h - R.state.hp, R.pack.bugs.length]; });
  check(Math.abs(r[0] - 10 * (1 - 0.06 * r[1])) < 0.01, `Leibwache 3× mit ${r[1]} Käfern: ${r[0].toFixed(2)} statt 10 Schaden`);
  r = await run(() => { R.state.stats.bugGuard = 0; R.state.stats.bloodBond = 0.25; const b = R.pack.bugs[0], bh = b.hp; R.invincible = false; const h = R.state.hp; R.hurtPlayer(8); R.invincible = true; return [h - R.state.hp, (bh - b.hp) * R.pack.bugs.length]; });
  check(Math.abs(r[0] - 6) < 0.01 && Math.abs(r[1] - 2) < 0.01, `Blutsband: 6 Schaden auf dich, 2 aufs Rudel (${r})`);
  await run(() => up('kleineBrutmutter'));
  check(await until(() => R.pack.bugs.some((b) => b.big)), 'Kleine Brutmutter erscheint');
  r = await run(() => { const b = R.pack.bugs.find((x) => x.big); return [b.maxHp, R.pack.cap]; });
  check(r.join() === '600,5', `600 Leben, zählt nicht als Platz (${r})`);
  await sleep(400);
  await shot('zaehmer-brutmutter');
  await run(() => { R.pack.bugs.find((b) => b.big).hp = -1; });
  await sleep(200);
  r = await run(() => [R.pack.bugs.some((b) => b.big), R.pack.broodAt - R.state.timeSec]);
  check(!r[0] && r[1] > 19 && r[1] <= 20, `Nach dem Tod in 20 s zurück (${r[1].toFixed(1)})`);

  // Gegner bleiben an Käfern hängen und verletzen sie
  r = await run(() => { R.state.stats.bugBlast = 0; const b = R.pack.bugs[0]; b.hp = b.maxHp; const e = put('schwaermer', 0, 0, 1e6); e.setPosition(b.img.x + 12, b.img.y); window.b0 = b; return b.hp; });
  check(await until(() => b0.hp < b0.maxHp), 'Gegner verletzen Käfer');

  // ---- Last: 15 Käfer gegen 200 Gegner ----
  await run(() => { clearAll(); up('grossesRudel', 10); up('brutpflege', 20); while (R.pack.count < 15) R.pack.hatch(R.player.x, R.player.y); window.__tk.spawn('schwaermer', 200); for (const e of R.activeEnemies()) { e.hp = 1e5; e.contactDps = 0; } });
  await sleep(5000);
  const fps = await run(() => window.__tk.fps());
  r = await run(() => R.pack.count);
  await shot('zaehmer-last');
  check(fps > 15 && r === 15, `${r} Käfer, 200 Gegner: ${fps.toFixed(0)} Bilder pro Sekunde (ohne Grafikkarte)`);
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
