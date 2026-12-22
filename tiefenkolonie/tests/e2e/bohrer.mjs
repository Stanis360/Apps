// Rauchtest Bohrer: Freischaltung, Bauen im Gebiet Ost, Ertrag, Info, Laden.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4181;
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

  // 1) Normales Spiel: kein Knopf, solange Boss 3 nicht besiegt ist
  await open();
  const pos = (k) => tk((v) => window.__tk.base.drillPos(v), k);
  const kind = (x, y) => tk((v) => window.__tk.base.kindAt(v.x, v.y), { x, y });
  const stock = async () => (await tk(() => window.__tk.base.state())).stock;
  const click = async (p) => { await page.mouse.move(p.x, p.y); await sleep(80); await page.mouse.down(); await page.mouse.up(); await sleep(150); };
  check((await pos('bohrer1')) === null && (await pos('bohrer2')) === null, 'Ohne Boss 3 kein Bohrer-Knopf');

  // 2) Frei, aber Gebiet Ost noch gesperrt: Kamera fährt hin, nichts gewählt
  await tk(() => { window.__tk.base.give('eisenbarren', 200); window.__tk.base.give('stahl', 60); window.__tk.base.give('glutstein', 30); window.__tk.base.give('magneterz', 30); window.__tk.base.unlockDrills(); });
  await sleep(150);
  check((await pos('bohrer1')) !== null && (await pos('bohrer2')) !== null, 'Nach Boss 3 und 4 sind beide Knöpfe da');
  await shot('bohrer-knoepfe');
  await click(await pos('bohrer1'));
  await sleep(700);
  await shot('bohrer-gesperrt');
  await tk(() => window.__tk.base.unlockZone('ost'));

  // 3) Bauen: der Knopf selbst baut nichts, danach ist er weg
  await click(await pos('bohrer1'));
  await sleep(700);
  const at = (x, y) => tk((v) => window.__tk.base.tileToScreen(v.x, v.y), { x, y });
  const build = async (x, y) => { const a = await at(x, y); await click({ x: a.x + 16, y: a.y + 16 }); };
  await shot('bohrer-auswahl');
  await build(72, 18);
  check((await kind(72, 18)) === 'bohrer1' && (await pos('bohrer1')) === null, 'Bohrer 1 gebaut, Knopf weg');
  await click(await pos('bohrer2'));
  await sleep(700);
  await build(77, 18);
  check((await kind(77, 18)) === 'bohrer2', 'Bohrer 2 gebaut');

  // 4) Ertrag und Info
  const before = await stock();
  await tk(() => window.__tk.base.ticks(600));
  await sleep(200);
  await shot('bohrer-fund');
  const after = await stock();
  check(after.kristallerz - before.kristallerz === 2 && after.leuchterz - before.leuchterz === 1, 'Eine Minute bringt 2 Kristallerz und 1 Leuchterz');
  check((await tk(() => window.__tk.prestige.state())).earned === 0, 'Zählt nicht für Sterne');
  const a = await at(72, 18);
  await page.mouse.move(a.x, a.y);
  await sleep(150);
  check((await tk(() => window.__tk.base.hoverText()))?.includes('2 Kristallerz pro Minute aus Schicht 1'), 'Info nennt den Ertrag');
  await shot('bohrer-info');

  // 5) Laden
  await tk(() => window.__tk.base.save());
  await page.reload();
  await scene('base');
  check((await kind(72, 18)) === 'bohrer1' && (await kind(77, 18)) === 'bohrer2', 'Bohrer bleiben nach dem Laden');
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
