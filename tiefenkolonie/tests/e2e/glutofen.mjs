// Rauchtest Glutofen: Freischaltung, Bauen, Befüllen, Strom, Info, Laden.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium, devices } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4187;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
let browser;
try {
  for (let i = 0; i < 50; i++) { try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); } }
  browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(String(e)));
  const tk = (fn, arg) => page.evaluate(`(${fn})(${JSON.stringify(arg) ?? ''})`);
  const scene = (n) => page.waitForFunction((x) => window.__tk && window.__tk.state().scene === x, n, { timeout: 15000 });
  const shot = (n) => page.screenshot({ path: path.join(root, `tests/e2e/smoke-${n}.png`) });
  const open = async () => { await page.goto(`http://localhost:${PORT}/?test=1&schnell=1&seed=4242`); await scene('base'); await sleep(300); };

  await open();
  const base = (fn, ...args) => tk(`(a) => window.__tk.base.${fn}(...a)`, args);
  const kind = (x, y) => base('kindAt', x, y);
  const click = async (p) => { await page.mouse.move(p.x, p.y); await sleep(80); await page.mouse.down(); await page.mouse.up(); await sleep(200); };
  const at = (x, y) => base('tileToScreen', x, y);

  // 1) Freischaltung und Bauen
  check((await base('drillPos', 'glutofen')) === null, 'Ohne Boss 3 kein Knopf');
  for (const [k, n] of [['eisenbarren', 300], ['kupferbarren', 100], ['stahl', 60], ['glutstein', 60]]) await base('give', k, n);
  await base('unlockDrills');
  await sleep(150);
  await shot('glutofen-knopf');
  await click(await base('drillPos', 'glutofen'));
  const a = await at(24, 21);
  await click({ x: a.x + 16, y: a.y + 16 });
  check((await kind(24, 21)) === 'glutofen' && (await base('drillPos', 'glutofen')) === null, 'Glutofen gebaut, Knopf weg');
  await shot('glutofen-kalt');

  // 2) Maschinen laufen, Ofen befüllen
  for (let i = 0; i < 12; i++) { await base('place', 'schmelze', 34 + 3 * (i % 4), 15 + 3 * Math.floor(i / 4), 0); await base('feed', 34 + 3 * (i % 4), 15 + 3 * Math.floor(i / 4), 'eisenerz', 10); }
  await click(await at(24, 21));
  await shot('glutofen-frage');
  await click(await tk(() => window.__tk.base.button('yes')));
  check((await base('oven', 24, 21)).fuel === 5, '5 Glutstein eingelegt');
  await sleep(400);
  const p = await base('power');
  check(p.bonus === 1 && p.cap === 24 && p.need === 24 && p.views === 12, `12 Maschinen doppelt so schnell (${p.label?.text}, Bonus ${p.bonus})`);
  await page.mouse.move(a.x, a.y);
  await sleep(200);
  const info = await base('hoverText');
  check(info?.includes('Glutstein im Ofen: 5 / 20') && info.includes('10 Minuten'), `Info nennt Vorrat und Dauer: ${info}`);
  await shot('glutofen-an');

  // 3) Laden
  await base('save');
  await page.reload();
  await scene('base');
  check((await kind(24, 21)) === 'glutofen' && (await base('oven', 24, 21)).fuel === 5, 'Ofen und Glutstein bleiben nach dem Laden');

  // 4) Am Handy: erster Tipp zeigt die Info, der zweite fragt nach Glutstein
  await base('save');
  const store = await page.evaluate(() => ({ ...localStorage }));
  const ctx = await browser.newContext({ ...devices['Pixel 7 landscape'] });
  await ctx.addInitScript((d) => { for (const k in d) localStorage.setItem(k, d[k]); }, store);
  const phone = await ctx.newPage();
  phone.on('pageerror', (e) => errors.push(String(e)));
  await phone.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
  await phone.waitForFunction(() => window.__tk && window.__tk.state().scene === 'base');
  await sleep(400);
  const tap = async (fn, a) => { const q = await phone.evaluate(fn, a); await phone.touchscreen.tap(q.x, q.y); await sleep(300); };
  const oven = () => window.__tk.base.tileToScreen(24, 21);
  await tap(oven);
  const said = await phone.evaluate(() => window.__tk.base.hoverText());
  check(said?.includes('Nochmal tippen: 5 Glutstein'), 'Handy: erster Tipp zeigt die Info');
  await phone.screenshot({ path: path.join(root, 'tests/e2e/smoke-glutofen-handy.png') });
  await tap(oven);
  await tap(() => window.__tk.base.button('yes'));
  check((await phone.evaluate(() => window.__tk.base.oven(24, 21))).fuel === 10, 'Handy: zweiter Tipp und Ja legen 5 Glutstein ein');
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
