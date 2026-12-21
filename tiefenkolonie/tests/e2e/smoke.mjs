// Rauchtest: baut das Spiel, startet die Vorschau und spielt automatisch an.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const require = createRequire(import.meta.url);
const { chromium } = require('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const shots = path.join(root, 'tests/e2e');
const PORT = 4173;

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
function check(cond, msg) {
  console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`);
  if (!cond) failed = true;
}

execSync('npx vite build', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });

let browser;
try {
  for (let i = 0; i < 50; i++) {
    try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); }
  }
  browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(String(e)));
  const state = () => page.evaluate(() => window.__tk.state());
  const open = async () => {
    await page.goto(`http://localhost:${PORT}/?test=1&schnell=1`);
    await page.waitForFunction(() => window.__tk && window.__tk.state().scene === 'menu', null, { timeout: 15000 });
  };
  const startRun = async (classKey = '1') => {
    await page.keyboard.press(classKey);
    await page.keyboard.press('Enter');
    await page.waitForFunction(() => window.__tk.state().scene === 'run', null, { timeout: 5000 });
  };

  // 1) Lauf startet, Zeit läuft, Gegner erscheinen
  await open();
  await startRun('2'); // Ingenieur
  await sleep(6000); // die erste Sekunde braucht der Browser zum Aufwärmen
  let s = await state();
  check(s.scene === 'run', `Szene ist run (${s.scene})`);
  check(s.timeSec >= 3, `Zeit läuft (${s.timeSec.toFixed(1)} s)`);
  check(s.enemies > 0, `Gegner sind da (${s.enemies})`);
  await page.screenshot({ path: path.join(shots, 'smoke-run.png') });

  // 2) Level-ups: mehrere auf einmal, keins geht verloren
  await page.evaluate(() => window.__tk.grantXp(40));
  await page.waitForFunction(() => window.__tk.state().scene === 'levelup', null, { timeout: 3000 });
  check(true, 'Level-up-Auswahl erscheint');
  await page.screenshot({ path: path.join(shots, 'smoke-levelup.png') });
  // Doppelklick-Schutz: zwei schnelle Tastendrücke dürfen nur EIN Level verbrauchen
  const before = await page.evaluate(() => window.__tk.pendingLevels());
  await page.keyboard.press('1');
  await sleep(60);
  await page.keyboard.press('1');
  await sleep(100);
  const after = await page.evaluate(() => window.__tk.pendingLevels());
  check(before - after === 1, `schneller Doppeldruck verbraucht nur ein Level (${before} → ${after})`);
  for (let i = 0; i < 8 && (await state()).scene === 'levelup'; i++) {
    await page.keyboard.press('1');
    await sleep(300);
  }
  s = await state();
  check(s.scene === 'run', `zurück im Lauf (${s.scene})`);
  check(s.level >= 4, `Level nach 40 XP (${s.level})`);

  // 3) Geschütz aufstellen
  await page.keyboard.press('t');
  await sleep(300);
  s = await state();
  check(s.turrets === 1, `ein Geschütz steht (${s.turrets})`);
  await page.keyboard.press('t');
  await sleep(300);
  s = await state();
  check(s.turrets === 1, `zweites Geschütz auf demselben Feld abgelehnt (${s.turrets})`);
  // volles Limit: das älteste Geschütz wird versetzt
  const start = (await page.evaluate(() => window.__tk.mapInfo())).playerStart;
  const maxT = s.turretMax;
  for (let dx = -2; dx >= -2 * maxT; dx -= 2) {
    await page.evaluate((v) => window.__tk.teleport(v.x, v.y), { x: start.x + dx, y: start.y });
    await sleep(100);
    await page.keyboard.press('t');
    await sleep(150);
  }
  s = await state();
  check(s.turrets === maxT, `ein Geschütz über dem Limit ersetzt das älteste (${s.turrets}/${maxT})`);
  await sleep(1500);
  await page.screenshot({ path: path.join(shots, 'smoke-hud.png') });

  // 4) Pause mit Esc – Geschosse in der Luft bleiben erhalten
  for (let i = 0; i < 100 && (await state()).shots === 0; i++) await sleep(50);
  await page.keyboard.press('Escape');
  await sleep(300);
  s = await state();
  check(s.paused === true, 'Esc pausiert');
  const agesBefore = await page.evaluate(() => window.__tk.shotAges());
  await sleep(1500);
  await page.keyboard.press('Escape');
  await sleep(60);
  const agesAfter = await page.evaluate(() => window.__tk.shotAges());
  const kept = Object.keys(agesBefore).filter((id) => id in agesAfter);
  const aged = kept.map((id) => agesAfter[id] - agesBefore[id]);
  check(kept.length > 0 && aged.every((d) => d < 400), `Geschosse altern in der Pause nicht (${kept.length} erhalten, +${aged.map((d) => Math.round(d)).join('/')} ms)`);
  s = await state();
  check(s.paused === false, 'Esc setzt fort');

  // 5) Erz abbauen: still auf einer Erzader stehen
  await page.evaluate(() => window.__tk.setInvincible(true));
  const info = await page.evaluate(() => window.__tk.mapInfo());
  await page.evaluate((v) => window.__tk.teleport(v.x, v.y), info.oreVeins[0]);
  await sleep(2800);
  s = await state();
  check(s.ore >= 5, `Erz abgebaut (${s.ore})`);

  // 6) Boss erscheint nach 60 s (schnell-Modus)
  // echte Level-ups unterwegs einfach mit Taste 1 wählen
  const pickIfLevelUp = async () => { if ((await state()).scene === 'levelup') await page.keyboard.press('1'); };
  for (let i = 0; i < 140 && (await state()).bossHp <= 0; i++) {
    await sleep(500);
    await pickIfLevelUp();
  }
  check((await state()).bossHp > 0, 'Boss ist da');
  check(true, 'Boss erscheint');
  for (let i = 0; i < 5; i++) { await sleep(500); await pickIfLevelUp(); }
  await page.screenshot({ path: path.join(shots, 'smoke-boss.png') });
  for (let i = 0; i < 6; i++) { await pickIfLevelUp(); await sleep(200); }

  // 7) Flucht mit dem Aufzug
  await page.evaluate((v) => window.__tk.teleport(v.x, v.y), info.elevator);
  for (let i = 0; i < 24 && (await state()).scene !== 'result'; i++) { await pickIfLevelUp(); await sleep(250); }
  check((await state()).scene === 'result', 'Aufzug bringt zum Ergebnis');
  await sleep(500);
  await page.screenshot({ path: path.join(shots, 'smoke-result.png') });

  // 8) Neuer Einsatz aus dem Ergebnis heraus
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'menu', null, { timeout: 3000 });
  await startRun();
  await sleep(1500);
  s = await state();
  check(s.scene === 'run' && s.ore === 0 && s.turrets === 0, 'zweiter Lauf startet frisch');
  await page.keyboard.press('t');
  await sleep(200);
  s = await state();
  check(s.turrets === 0, `Soldat kann keine Geschütze bauen (${s.turrets})`);

  // 9) Geologe wirft Granaten
  await open();
  await startRun('3');
  for (let i = 0; i < 20 && (await state()).grenades === 0; i++) { await sleep(500); if ((await state()).scene === 'levelup') await page.keyboard.press('1'); }
  s = await state();
  check(s.grenades > 0, `Geologe wirft Granaten (${s.grenades})`);
  await page.screenshot({ path: path.join(shots, 'smoke-geologe.png') });

  // 10) Basis: erreichbar über Taste B, Takt läuft, Spielstand bleibt nach Neuladen
  const baseState = () => page.evaluate(() => window.__tk.base.state());
  const openBase = async () => {
    await page.goto(`http://localhost:${PORT}/?test=1`);
    await page.waitForFunction(() => window.__tk && window.__tk.state().scene === 'menu', null, { timeout: 15000 });
    await page.keyboard.press('b');
    await page.waitForFunction(() => window.__tk.state().scene === 'base', null, { timeout: 5000 });
  };
  await open();
  await page.evaluate(() => window.__tk.base.clear());
  await openBase();
  let b = await baseState();
  check(b.buildings === 2, `Basis startet mit Aufzug und Lager (${b.buildings})`);
  check(b.stock.eisenbarren === 60, `Startbestand 60 Eisenbarren (${b.stock.eisenbarren})`);
  await sleep(3000); // Aufwärmen des Browsers
  const tick0 = (await baseState()).tick;
  await sleep(3000);
  b = await baseState();
  check(b.tick - tick0 >= 20, `Fabrik-Takt läuft (${b.tick - tick0} Takte in 3 s)`);
  await page.screenshot({ path: path.join(shots, 'smoke-base.png') });
  const placed = await page.evaluate(() => window.__tk.base.place('mine', 22, 9, 0));
  check(placed.ok, 'Bohrmine über den Testzugang gesetzt');
  await page.evaluate(() => window.__tk.base.save());
  await openBase();
  b = await baseState();
  check(b.buildings === 3 && b.stock.eisenbarren === 52, `Spielstand nach Neuladen erhalten (${b.buildings} Gebäude, ${b.stock.eisenbarren} Eisenbarren)`);
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole${errors.length ? ': ' + errors.slice(0, 3).join(' | ') : ''}`);
process.exit(failed ? 1 : 0);
