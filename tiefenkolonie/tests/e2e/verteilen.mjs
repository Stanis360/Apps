// Rauchtest „Kristallerz verteilen“ am Handy: Beute bleibt nach dem Einsatz liegen, bis der Spieler sie ausgibt.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium, devices } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4193;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-verteilen', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-verteilen', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
let browser;
try {
  for (let i = 0; i < 50; i++) { try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); } }
  browser = await chromium.launch();
  const page = await (await browser.newContext({ ...devices['Pixel 7 landscape'] })).newPage();
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(String(e)));
  const base = (fn, ...a) => page.evaluate(([f, args]) => window.__tk.base[f](...args), [fn, a]);
  const scene = (n) => page.waitForFunction((x) => window.__tk && window.__tk.state().scene === x, n, { timeout: 15000 });
  const tap = async (name) => { const p = await base('button', name); await page.touchscreen.tap(p.x, p.y); await sleep(250); };
  const shot = (n) => page.screenshot({ path: path.join(root, `tests/e2e/smoke-verteilen-${n}.png`) });
  const open = () => page.evaluate(() => window.__game.scene.getScene('basehud').spend.visible);

  await page.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
  await scene('base');
  await base('give', 'eisenbarren', 60); await base('give', 'kupferbarren', 40);
  await base('place', 'waffenschmiede', 20, 14, 0);
  await base('place', 'ruestungsschmiede', 24, 14, 0);
  await base('give', 'waffenteil', 40);
  await base('save');

  // Einsatz mit 80 Erz, zurück über den Aufzug
  await page.evaluate(() => window.__game.scene.getScene('base').goMission());
  await scene('menu');
  await page.keyboard.press('1'); await page.keyboard.press('Enter');
  await scene('run');
  await page.evaluate(() => { const t = window.__tk; t.setInvincible(true); t.giveOre(80); const e = t.mapInfo().elevator; t.teleport(e.x, e.y); });
  await scene('result');
  await sleep(500);
  await page.keyboard.press('Enter');
  await scene('base');
  await base('ticks', 200);
  await sleep(300);
  let s = await base('state');
  check(s.stock.kristallerz === 80 && s.tiers.waffe === 1 && s.pots.waffe === 10, `Beute liegt nach der Rückkehr noch da (${s.stock.kristallerz}, Waffe ${s.tiers.waffe})`);
  // die Tasten oben haben auf Tastatur umgeschaltet: ein Tipp ins Leere holt die Handy-Ansicht zurück
  await page.touchscreen.tap(450, 250); await sleep(600); await scene('base');
  await shot('basis');
  await tap('spend');
  check(await open(), 'Knopf öffnet die Auswahl');
  await shot('auswahl');

  await tap('spend-waffe'); await shot('frage'); await tap('no');
  s = await base('state');
  check(s.stock.kristallerz === 80 && await open(), 'Abbrechen kostet nichts, die Auswahl bleibt offen');
  await tap('spend-waffe'); await tap('yes');
  s = await base('state');
  check(s.tiers.waffe === 2 && s.stock.kristallerz === 70, `Waffe Stufe 2 für 10 Kristallerz (${s.stock.kristallerz} übrig)`);
  await tap('spend-lager'); await tap('yes');
  s = await base('state');
  check((await base('storage')).tier === 2 && s.stock.kristallerz === 50, `Lager Stufe 2 für 20 Kristallerz (${s.stock.kristallerz} übrig)`);
  await base('give', 'kristallerz', 10);
  await sleep(100);
  await tap('spend-sued'); await tap('yes');
  s = await base('state');
  check((await base('zones')).unlocked.join() === 'sued' && s.stock.kristallerz === 0, 'Gebiet Süd für 60 Kristallerz');
  await shot('leer');
  await tap('spendClose');
  check(!(await open()) && await page.evaluate(() => !window.__game.scene.getScene('base').inputLocked), 'Schließen gibt die Karte wieder frei');

  // volle Leiste mit Strom und allen Knöpfen: der Knopf überdeckt nichts
  await page.evaluate(() => { const b = window.__tk.base; b.unlockDrills(); b.unlockZone('west'); for (const i of ['stahl', 'glutstein', 'magneterz', 'bauteil', 'bernstein', 'eisenbarren', 'kristallerz', 'leuchterz']) b.give(i, 150); b.place('glutofen', 24, 21, 0); });
  await sleep(300);
  const clear = await page.evaluate(() => {
    const h = window.__game.scene.getScene('basehud'), b = h.spendButton.getBounds();
    const hit = (t) => { const q = t.getBounds(); return t.visible && q.right > b.x && q.x < b.right && q.bottom > b.y && q.y < b.bottom; };
    return h.powerText.visible && !hit(h.powerText) && !hit(h.gearText);
  });
  check(clear, 'Knopf überdeckt weder Strom noch Ausrüstung');
  await shot('voll');
  check(errors.length === 0, `keine Fehler in der Konsole ${errors.join(' | ')}`);
} finally {
  await browser?.close();
  server.kill();
}
process.exit(failed ? 1 : 0);
