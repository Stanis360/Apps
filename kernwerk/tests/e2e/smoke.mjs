// Spielt die ersten Schritte mit echter Maus. Vorher: npm run build:artifact
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import { strict as assert } from 'node:assert';
const { chromium } = createRequire(import.meta.url)('playwright');
const hier = (n) => fileURLToPath(new URL(n, import.meta.url));
const adresse = `file://${hier('../../dist-artifact/index.html')}?tempo=20`;

const browser = await chromium.launch();
const seite = await browser.newPage({ viewport: { width: 1440, height: 810 } });
const fehler = [];
seite.on('pageerror', (e) => fehler.push(e.message));
const lies = (fn, a) => seite.evaluate(fn, a);
const pixel = (id, x, y) => lies(([id, x, y]) => {
  const k = kernwerk.kamera, [a, b] = id === 'lava' ? [44 - x, 28 - y] : [x, y];
  return [(a - k.x) * 48 * k.zoom + innerWidth / 2, (b - k.y) * 48 * k.zoom + innerHeight / 2];
}, [id, x, y]);

await seite.goto(adresse);
await seite.waitForTimeout(400);
await seite.screenshot({ path: hier('auswahl.png') });
for (const id of ['eis', 'lava']) {
  await seite.click(`[data-planet=${id}]`);
  const klick = async (taste, x, y, opt) => { await seite.keyboard.press(taste); await seite.mouse.click(...(await pixel(id, x, y)), opt); await seite.keyboard.press('Escape'); };
  const zieh = async (von, nach) => { await seite.keyboard.press('1'); await seite.mouse.move(...(await pixel(id, ...von))); await seite.mouse.down(); await seite.mouse.move(...(await pixel(id, ...nach)), { steps: 12 }); await seite.mouse.up(); await seite.keyboard.press('Escape'); };
  await klick('2', 12.5, 19.5);
  await klick('3', 18.5, 19.5);
  await zieh([12.5, 19.5], [18.5, 19.5]); // von der Mine in die Schmelze
  await zieh([18.5, 19.5], [23.5, 19.5]); // von der Schmelze in die Kapsel
  assert.equal(await lies(() => kernwerk.fabrik.anzahl('band')), 9, 'neun Bänder gezogen');
  await klick('5', 20.5, 15.5);
  await klick('5', 21.5, 15.5);
  await seite.waitForTimeout(2500);
  assert.ok(await lies(() => kernwerk.fabrik.geliefert.barren) > 3, 'Barren kommen an');
  // Abriss gibt Geld zurück
  const vorher = await lies(() => kernwerk.fabrik.anzahl('wind'));
  await seite.keyboard.press('x');
  await seite.mouse.click(...(await pixel(id, 21.5, 15.5)));
  await seite.keyboard.press('Escape');
  assert.equal(await lies(() => kernwerk.fabrik.anzahl('wind')), vorher - 1);
  // Bau ohne Erz wird abgelehnt
  await seite.keyboard.press('2');
  await seite.mouse.click(...(await pixel(id, 20.5, 16.5)));
  assert.match(await seite.textContent('#hint'), /Erz/);
  await seite.keyboard.press('Escape');
  await seite.mouse.click(...(await pixel(id, 18.5, 19.5)));
  await seite.waitForTimeout(300);
  await seite.screenshot({ path: hier(`${id}.png`) });
  const stand = await lies(() => ({ n: kernwerk.fabrik.gebaeude.length, b: kernwerk.fabrik.geliefert.barren }));
  await seite.reload();
  await seite.waitForTimeout(300);
  assert.match(await seite.textContent(`[data-planet=${id}]`), /Weiterspielen/);
  await seite.click(`[data-planet=${id}]`);
  assert.equal(await lies(() => kernwerk.fabrik.gebaeude.length), stand.n, 'Stand bleibt nach dem Neuladen');
  assert.ok(await lies(() => kernwerk.fabrik.geliefert.barren) >= stand.b);
  await seite.click('#sw');
}
// Siegmeldung und Querschnitt
await seite.click('[data-planet=lava]');
await lies(() => { const f = kernwerk.fabrik; f.lager = { barren: 9999, stoff: 9999 }; f.tiefe = 59; f.baue('bohrer', 20, 14).eingang.rohr = 2; for (let i = 0; i < 24; i++) f.baue('wind', 14 + (i % 12), 16 + 2 * (i / 12 | 0)); });
await seite.waitForSelector('#sieg:not([hidden])', { timeout: 15000 });
await seite.screenshot({ path: hier('sieg.png') });
await seite.click('#weiter');
await seite.click('#port');
await seite.waitForTimeout(300);
await seite.screenshot({ path: hier('kern.png') });
await seite.keyboard.press('Escape');
assert.equal(await seite.isVisible('#bar'), true);
assert.deepEqual(fehler, []);
await browser.close();
console.log('Smoke-Test bestanden');
