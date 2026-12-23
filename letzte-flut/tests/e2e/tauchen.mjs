// Zweiter Durchlauf im Browser, läuft gleichzeitig mit smoke.mjs: der Tauchgang.
import { createRequire } from 'node:module';
import { preview } from 'vite';
const { chromium } = createRequire(import.meta.url)('playwright');

const server = await preview({ preview: { port: 4198, strictPort: true } });
const errors = [];
let checks = 0;
const check = (ok, what) => { checks++; if (!ok) throw new Error(`Fehlgeschlagen: ${what}`); console.log(`ok  ${what}`); };
const browser = await chromium.launch();
try {
  const page = await browser.newPage({ viewport: { width: 1440, height: 810 } });
  page.on('pageerror', (e) => errors.push(e.message));
  const S = (fn, arg) => page.evaluate(fn, arg);
  const shot = (name) => page.screenshot({ path: new URL(`./${name}.png`, import.meta.url).pathname });
  /** Eine offene Souvenirwahl erledigen. */
  const pick = async () => { await page.waitForTimeout(550); while (await page.isVisible('#wahl')) { await page.keyboard.press('1'); await page.waitForTimeout(550); } };

  // Tauchgang an der Boje: hinunter, wieder auftauchen, weiterspielen.
  await page.goto('http://localhost:4198/?test=1&seed=42');
  await page.click('text=Spiel starten');
  await page.waitForTimeout(300);
  await S(() => { const g = window.spiel.game, d = window.spiel.world.island.def; g.offer = undefined; g.spawned = 99; g.bossCame = true; g.offered = true; g.time = d.daySeconds + d.nightSeconds + 12; });
  await page.waitForFunction(() => !!window.spiel.game.buoy);
  await pick();
  await S(() => { const g = window.spiel.game; g.crabs = []; g.player.x = g.buoy.x + 0.8; g.player.y = g.buoy.y; });
  await page.waitForSelector('text=Abtauchen');
  await page.keyboard.press('e');
  check((await S(() => window.spiel.mode)) === 'dive' && await page.isVisible('text=Tauchgang'), 'E an der Boje beginnt den Tauchgang');
  await page.keyboard.down('s'); await page.waitForFunction(() => window.spiel.dive.wasDeep, null, { timeout: 15000 }); await page.keyboard.up('s');
  await S(() => { const d = window.spiel.dive, t = d.things.find((q) => q.kind === 'crate'); d.x = t.x; d.y = t.y; });
  await page.waitForFunction(() => window.spiel.dive.crates === 1, null, { timeout: 8000 });
  await shot('23-tauchgang');
  await S(() => { const d = window.spiel.dive; d.x = d.wide / 2; d.y = 3; });
  await page.keyboard.down('w'); await page.waitForFunction(() => window.spiel.mode === 'play', null, { timeout: 15000 }); await page.keyboard.up('w');
  await page.waitForSelector('text=/Aufgetaucht/');
  check(await S(() => window.spiel.game.dives === 1), 'Auftauchen bringt die Beute an Land');
  await page.keyboard.press('Escape');
  await page.click('text=/Reiseführer/');
  check((await page.locator('.fuehrer section').count()) === 18 && await page.isVisible('.fuehrer .fertig >> text=Tauchgang'), 'Der Reiseführer hakt den Tauchgang ab');
  await shot('24-reisefuehrer');
  await page.keyboard.press('Escape');
  await S(() => { window.spiel.sail('jungle', 2); const v = window.spiel.voyage; v.way = v.kraken.from - 7; });
  await page.waitForSelector('text=/Klaus, der Krake/');
  await page.waitForFunction(() => window.spiel.voyage.things.some((t) => t.kind === 'arm' && t.at !== undefined && window.spiel.voyage.time > t.at), null, { timeout: 15000 });
  await shot('25-klaus');
  await S(() => { const v = window.spiel.voyage; v.hits = v.kraken.hits; v.hull = 3; v.way = v.kraken.to; });
  await page.waitForSelector('text=/Trinkgeld/');
  check(await S(() => window.spiel.voyage.kraken.gone !== undefined), 'Klaus taucht auf und verabschiedet sich');
  await page.keyboard.press('Escape');
  await page.waitForFunction(() => window.spiel.mode === 'play', null, { timeout: 8000 });
  await S(() => {
    const g = window.spiel.game, w = window.spiel.world, d = w.island.def, H = w.island.heights, n = d.waves.length - 2;
    let q = null;
    for (let y = 8; y < 70; y++) for (let x = 8; x < 70; x++) { const s = Math.abs(H[y * 81 + x] - d.seaLevels[n + 1] - 1.2); if (!q || s < q.s) q = { x, y, s }; }
    g.player.x = q.x + 0.5; g.player.y = q.y + 0.5; g.spawned = 99; g.time = n * (d.daySeconds + d.nightSeconds) + d.daySeconds + d.nightSeconds * 0.31;
  });
  await page.waitForSelector('#auftritt:not([hidden]) >> text=Kapellmeister Quaak');
  const stopped = await S(() => window.spiel.game.time);
  await page.waitForTimeout(1200);
  check((await S(() => window.spiel.game.time)) === stopped, 'Beim Auftritt des Bosses steht das Spiel still');
  await shot('26-auftritt');
  await page.keyboard.press('x');
  check(!(await page.isVisible('#auftritt')) && (await S(() => window.spiel.mode)) === 'play', 'Eine Taste überspringt den Auftritt');
  check(errors.length === 0, `Keine Fehler im Browser ${errors.join('; ')}`);
  console.log(`${checks} Prüfungen bestanden`);
} finally {
  await browser.close();
  await server.close();
}
