// Rauchtest Strom: Kraftwerk bauen, Anzeige, Leuchten, Strommangel, Laden.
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

  // 1) Bauleiste: Taste 9 und 0, Hinweis ohne Heizkessel, Kraftwerk bauen
  await open();
  await tk(() => { window.__tk.base.give('eisenbarren', 500); window.__tk.base.give('kupferbarren', 300); });
  check((await tk(() => window.__tk.base.power())).label === null, 'Ohne Kraftwerk keine Strom-Anzeige');
  // 2 × 2 Felder sitzen mittig um den Zeiger: Ecke rechts unten im linken oberen Feld treffen
  const build = async (key, x, y) => {
    const a = await tk((v) => window.__tk.base.tileToScreen(v.x, v.y), { x, y });
    await page.keyboard.press(key);
    await page.mouse.move(a.x + 16, a.y + 16);
    await sleep(80);
    await page.mouse.down(); await page.mouse.up();
    await sleep(120);
    await page.keyboard.press('Escape');
  };
  const kind = (x, y) => tk((v) => window.__tk.base.kindAt(v.x, v.y), { x, y });
  await build('0', 24, 17);
  check((await kind(24, 17)) === 'generator', 'Taste 0 baut den Dampfgenerator');
  await shot('strom-hinweis');
  await build('9', 24, 19);
  check((await kind(24, 19)) === 'kessel', 'Taste 9 baut den Heizkessel');
  await build('0', 24, 21);
  for (let i = 0; i < 16; i++) await tk((v) => window.__tk.base.place(['schmelze', 'werkbank', 'hochofen', 'schmelze'][v.i % 4], 34 + 3 * (v.i % 6), 15 + 3 * Math.floor(v.i / 6), 0), { i });
  await sleep(300);
  let p = await tk(() => window.__tk.base.power());
  check(p.cap === 0 && p.views === 0 && p.label !== null, `Ohne Kohle kein Strom (${p.label?.text})`);

  // 2) Kohle und Material: Strom fließt, Maschinen leuchten, Zahl ist rot bei Mangel
  await tk(() => {
    window.__tk.base.feed(24, 19, 'kohle', 10);
    for (let i = 0; i < 16; i++) {
      const x = 34 + 3 * (i % 6), y = 15 + 3 * Math.floor(i / 6), k = window.__tk.base.kindAt(x, y);
      if (k === 'schmelze') window.__tk.base.feed(x, y, 'eisenerz', 10);
      else { window.__tk.base.feed(x, y, 'eisenbarren', 10); window.__tk.base.feed(x, y, k === 'werkbank' ? 'kupferbarren' : 'kohle', 5); }
    }
  });
  await sleep(700);
  p = await tk(() => window.__tk.base.power());
  check(p.cap === 12 && p.need === 16 && p.label.text === 'Strom 12 / 16 MW' && p.label.color === '#ff6b6b', `Strom knapp, Zahl rot (${p.label.text}, ${p.label.color})`);
  check(Math.abs(p.bonus - 0.375) < 1e-9 && p.views === 16, `Bonus anteilig (${p.bonus}), ${p.views} Maschinen leuchten`);
  const over = async (x, y) => { const a = await tk((v) => window.__tk.base.tileToScreen(v.x, v.y), { x, y }); await page.mouse.move(a.x, a.y); await sleep(120); return tk(() => window.__tk.base.hoverText()); };
  check((await over(34, 15)).includes('38 % schneller'), 'Info der Schmelze nennt den Strom');
  check((await over(24, 17)).includes('6 MW'), 'Info des Dampfgenerators nennt 6 MW');
  await shot('strom-knapp');

  // 3) Laden behält das Kraftwerk; ohne Bedarf und Kohle geht es aus
  await tk(() => window.__tk.base.save());
  await page.reload();
  await scene('base');
  check((await kind(24, 19)) === 'kessel' && (await kind(24, 21)) === 'generator', 'Kraftwerk bleibt nach dem Laden');
  await tk(() => window.__tk.base.ticks(900));
  await sleep(300);
  p = await tk(() => window.__tk.base.power());
  check(p.need === 0, `Ohne Arbeit kein Bedarf (${p.label.text})`);
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
