// Rauchtest Fabrik-Ausbau: Seite 2 der Bauleiste, Teiler, Kreuzung, Titan- und Quarzkette, Labor, Module im Einsatz. Am PC und am Handy.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium, devices } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4196;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-ausbau', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-ausbau', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
let browser;

/** Zwei ganze Ketten: Titan + Stahl → Titanstahl in Nordost, Quarz + Kupfer → Schaltkreise in Südwest. */
const chains = () => {
  const b = window.__tk.base, bad = [];
  const put = (k, x, y, d = 0) => { const r = b.place(k, x, y, d); if (!r.ok) bad.push(`${k} ${x},${y} ${r.reason}`); };
  const row = (x0, x1, y, d = 0) => { for (let x = x0; x <= x1; x++) put('band', x, y, d); };
  for (const [x, y, ofen] of [[73, -11, 'legierungsofen'], [-15, 45, 'elektronikwerk']]) {
    put('mine', x, y); row(x + 2, x + 3, y); put('schmelze', x + 4, y); row(x + 6, x + 6, y); put(ofen, x + 7, y); row(x + 9, x + 9, y); put('lager', x + 10, y);
    b.feed(x + 7, y, ofen === 'legierungsofen' ? 'stahl' : 'kupferbarren', 10); // mehr als 10 je Sorte lädt der Spielstand nicht
  }
  return bad;
};

async function play(touch) {
  const who = touch ? 'Handy' : 'PC';
  const page = await (await browser.newContext(touch ? devices['Pixel 7 landscape'] : { viewport: { width: 1280, height: 720 } })).newPage();
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(String(e)));
  const base = (fn, ...a) => page.evaluate(([f, args]) => window.__tk.base[f](...args), [fn, a]);
  const scene = (n) => page.waitForFunction((x) => window.__tk && window.__tk.state().scene === x, n, { timeout: 15000 });
  const press = async (p) => { if (touch) await page.touchscreen.tap(p.x, p.y); else await page.mouse.click(p.x, p.y); await sleep(250); };
  const button = async (name) => press(await base('button', name));
  const tile = async (x, y) => press(await base('tileToScreen', x, y));
  const shot = (n) => page.screenshot({ path: path.join(root, `tests/e2e/smoke-ausbau-${touch ? 'handy' : 'pc'}-${n}.png`) });
  const card = (kind) => page.evaluate((k) => {
    const c = window.__game.scene.getScene('basehud').cards.find((q) => q.kind === k).c, r = window.__game.canvas.getBoundingClientRect();
    return { x: r.left + (c.x * r.width) / 1280, y: r.top + (c.y * r.height) / 720, visible: c.visible };
  }, kind);

  await page.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
  await scene('base');
  await sleep(300);
  if (touch) { await page.touchscreen.tap(450, 250); await sleep(600); await scene('base'); }
  for (const [i, n] of [['eisenbarren', 900], ['kupferbarren', 500], ['stahl', 200], ['titanbarren', 20], ['leuchterz', 40]]) await base('give', i, n);
  check((await card('band')).visible && !(await card('teiler')).visible, `${who}: Seite 1 zeigt die Grundgebäude`);
  if (touch) await button('page'); else { await page.keyboard.press('Tab'); await sleep(200); }
  check((await base('lab')).page === 1 && (await card('teiler')).visible && !(await card('band')).visible, `${who}: Seite 2 zeigt die neuen Gebäude`);
  await shot('leiste');
  await press(await card('teiler'));
  await tile(26, 16);
  check((await base('kindAt', 26, 16)) === 'teiler', `${who}: Teiler gebaut`);
  await press(await card('teiler')); // abwählen
  await press(await card('kreuzung'));
  await tile(28, 16);
  check((await base('kindAt', 28, 16)) === 'kreuzung', `${who}: Kreuzung gebaut`);
  if (!touch) { await page.keyboard.press('Escape'); await page.keyboard.press('6'); await tile(24, 21); } else { await press(await card('kreuzung')); await press(await card('labor')); await tile(24, 21); }
  check((await base('kindAt', 24, 21)) === 'labor', `${who}: Labor gebaut`);

  await base('unlockZone', 'nordost'); await base('unlockZone', 'suedwest');
  const bad = await page.evaluate(chains);
  check(bad.length === 0, `${who}: Ketten stehen ${bad.join(' | ')}`);
  await base('ticks', 900);
  let s = (await base('state')).stock;
  check(s.titanstahl > 4 && s.schaltkreis > 4, `${who}: Ketten liefern (${s.titanstahl} Titanstahl, ${s.schaltkreis} Schaltkreise)`);
  // Bild der Kette
  const look = (x, y) => page.evaluate(([a, b]) => window.__game.scene.getScene('base').cameras.main.centerOn(a * 32, b * 32), [x, y]);
  await look(79, -6); await sleep(300); await shot('titan');
  await look(-9, 47); await sleep(300); await shot('quarz');
  await look(27, 18); await sleep(300);

  await base('give', 'schaltkreis', 300); await base('give', 'titanstahl', 200);
  if (touch) await tile(24, 21);
  else { const p = await base('tileToScreen', 24, 21); await page.mouse.move(p.x, p.y); await sleep(150); }
  check(((await base('hoverText')) ?? '').startsWith('Labor'), `${who}: Info zum Labor`);
  await shot('info');
  await tile(24, 21);
  await shot('labor-leer');
  await button('lab-startpaket'); await shot('frage'); await button('yes');
  await button('lab-scanner'); await button('yes');
  let l = await base('lab');
  check(l.modules.startpaket === 1 && l.modules.scanner === 1 && l.fitted.join() === 'startpaket', `${who}: zwei Module gebaut, eins steckt`);
  await button('fit-scanner');
  check((await base('lab')).fitted.length === 1, `${who}: ohne freien Platz bleibt es dabei`);
  await button('lab-slot'); await button('yes');
  await button('fit-scanner');
  l = await base('lab');
  check(l.slots === 2 && l.fitted.join() === 'startpaket,scanner', `${who}: zweiter Steckplatz belegt`);
  await button('lab-startpaket'); await button('yes');
  await shot('labor');
  await button('labClose');
  check(await page.evaluate(() => !window.__game.scene.getScene('base').inputLocked), `${who}: Schließen gibt die Karte frei`);
  // Ausgabe: Stahl aus dem Lager aufs Band
  await press(await card('ausgabe'));
  await tile(22, 17);
  check((await base('kindAt', 22, 17)) === 'ausgabe', `${who}: Ausgabe gebaut`);
  await press(await card('ausgabe')); // abwählen
  for (let x = 24; x < 27; x++) await base('place', 'band', x, 17, 0);
  await tile(22, 17); if (touch) await tile(22, 17);
  await shot('ausgabe');
  await button('pick-stahl');
  const stahl = (await base('state')).stock.stahl;
  await base('ticks', 40);
  const s2 = await base('state');
  check(stahl - s2.stock.stahl >= 3 && s2.items >= 3, `${who}: Ausgabe legt Stahl aufs Band (${stahl} → ${s2.stock.stahl})`);
  // Handelsposten: drei Aufträge, einer wird geliefert, einer abgelehnt
  await press(await card('handelsposten'));
  await tile(27, 22);
  check((await base('orders')).orders.length === 3, `${who}: Handelsposten bringt drei Aufträge`);
  const post = async () => { await tile(27, 22); if (touch) await tile(27, 22); };
  await post();
  await shot('auftraege');
  const { orders: [o] } = await base('orders');
  await base('give', o.want, o.n);
  await sleep(200);
  const before = (await base('state')).stock;
  await button('deliver-0');
  const after = (await base('state')).stock;
  check(after[o.want] === before[o.want] - o.n && after[o.pay] === before[o.pay] + o.gain, `${who}: Auftrag geliefert (${o.n} ${o.want} → ${o.gain} ${o.pay})`);
  await button('decline-0'); await button('yes');
  await shot('auftraege-danach');
  check((await base('orders')).orders.length === 1, `${who}: Auftrag abgelehnt`);
  await button('tradeClose');
  await base('save');
  await page.reload(); await scene('base');
  l = await base('lab');
  check(l.modules.startpaket === 2 && l.fitted.length === 2 && (await base('orders')).orders.length === 1, `${who}: Module überstehen Neuladen`);

  // Einsatz: das Startpaket gibt zwei Karten, die Ader mehr Erz
  await page.evaluate(() => window.__game.scene.getScene('base').goMission());
  await scene('menu');
  await page.keyboard.press('1'); await page.keyboard.press('Enter');
  await scene('levelup');
  // die Karten sind kurz gesperrt, und hier läuft die Zeit langsamer
  const ready = () => page.waitForFunction(() => window.__game.scene.getScene('levelup').busy === false, null, { timeout: 15000 });
  await ready(); await shot('startkarte');
  await page.keyboard.press('1'); await sleep(300); await ready();
  check((await page.evaluate(() => window.__tk.state().scene)) === 'levelup', `${who}: zweite Startkarte folgt`);
  await page.keyboard.press('1'); await scene('run');
  const y = await page.evaluate(() => { const r = window.__game.scene.getScene('run'); return [r.state.stats.oreYieldMult, r.pendingLevels, r.state.xp.level]; });
  check(y[0] === 1.2 && y[1] === 0 && y[2] === 1, `${who}: Scanner wirkt, Level bleibt 1 (${y})`);
  // an der Ader stehen, bis sie abgebaut ist: 5 Erz + 20 %
  await page.evaluate(() => { const t = window.__tk; t.setInvincible(true); const v = t.mapInfo().oreVeins[0]; t.teleport(v.x, v.y); });
  await page.waitForFunction(() => window.__tk.state().ore > 0, null, { timeout: 15000 });
  const mined = await page.evaluate(() => { const t = window.__tk, v = t.mapInfo().oreVeins[0], has = (l) => l.some((a) => a.x === v.x && a.y === v.y), pa = t.pillarAvoid(); return [t.state().ore, has(pa.veins), has(pa.avoid)]; });
  check(mined[0] === 6 && !mined[1] && !mined[2], `${who}: Ader abgebaut, mit Scanner 6 Erz (${mined})`);
  await page.close();
}

try {
  for (let i = 0; i < 50; i++) { try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); } }
  browser = await chromium.launch();
  await Promise.all([play(false), play(true)]);
  check(errors.length === 0, `keine Fehler in der Konsole ${errors.join(' | ')}`);
} finally {
  await browser?.close();
  server.kill();
}
process.exit(failed ? 1 : 0);
