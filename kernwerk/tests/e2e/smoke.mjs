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
  const gruppe = (n) => seite.click(`#gruppen button:nth-child(${n})`);
  await gruppe(3);
  await klick('1', 20.5, 15.5);
  await klick('1', 21.5, 15.5);
  await seite.waitForTimeout(100);
  assert.equal(await lies(() => kernwerk.fabrik.strom.angebot), 0, 'ohne Mast kommt kein Strom an');
  assert.match(await seite.textContent('#power'), /Ohne Strommast/);
  await seite.keyboard.press('2');
  await seite.mouse.move(...(await pixel(id, 17.5, 16.5)));
  await seite.waitForTimeout(100);
  await seite.screenshot({ path: hier(`mast-${id}.png`) });
  await seite.mouse.click(...(await pixel(id, 17.5, 16.5)));
  await seite.keyboard.press('Escape');
  await seite.waitForTimeout(100);
  assert.ok(await lies(() => kernwerk.fabrik.strom.angebot) >= 1, 'der Mast verteilt den Strom');
  await gruppe(1);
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
  assert.equal(await lies(() => kernwerk.fabrik.gebaeude.length), stand.n, 'Stand bleibt nach dem Neuladen');
  assert.ok(await lies(() => kernwerk.fabrik.geliefert.barren) >= stand.b);
  // Ganz neu anfangen braucht zwei Klicks
  await seite.click('#sw');
  await seite.click('#neu');
  await seite.click('#neu');
  await seite.waitForSelector('#pick:not([hidden])');
}
// Forschung, Leistung und Einstellungen mit der Maus
await seite.click('[data-planet=eis]');
await lies(() => { const f = kernwerk.fabrik; for (const p in f.lager) f.lager[p] = 9000; f.tiefe = 20; f.forschung.funkstrom = 1; f.neueWerte(); Object.defineProperty(f.anderer, 'funk', { get: () => 500, set() {}, configurable: true }); f.baue('mast', 23, 10); f.baue('labor', 20, 11); f.baue('teilewerk', 24, 11); });
await lies(() => { kernwerk.kamera.x = 22; kernwerk.kamera.y = 10; });
await seite.keyboard.press('f');
await seite.click('[data-key=tunnel]');
assert.match(await seite.textContent('#bk'), /30 Nickelbarren/);
await seite.click('#los');
await seite.waitForFunction(() => kernwerk.fabrik.forschung.tunnel === 1, null, { timeout: 15000 });
await seite.waitForSelector('[data-key=tunnel].fertig');
await lies(() => { for (const k of ['verteiler', 'baender', 'filter', 'bohrkoepfe', 'rotoren', 'akku', 'solarplus', 'drucktanks', 'puffer', 'grossmine', 'station', 'bauplan', 'ponton', 'pumpe', 'frachter', 'fusion', 'methan', 'grossschmelze']) kernwerk.fabrik.forschung[k] = 1; kernwerk.fabrik.neueWerte(); });
await seite.waitForTimeout(300);
await seite.screenshot({ path: hier('forschung.png') });
await seite.click('[data-w=leistung]');
await seite.click('.s[data-m=mine][data-s="0"]');
await seite.click('#los');
assert.equal(await lies(() => kernwerk.fabrik.leistung.mine), 1);
await seite.waitForTimeout(300);
await seite.screenshot({ path: hier('leistung.png') });
await seite.click('[data-w=ziele]');
await seite.waitForTimeout(300);
assert.ok(await seite.locator('#ziele .ja').count() >= 3, 'Meilensteine sind abgehakt');
await seite.screenshot({ path: hier('meilensteine.png') });
await seite.keyboard.press('Escape');
await seite.mouse.click(...(await pixel('eis', 25, 12)));
await seite.click('#iwahl [data-ware=motor]');
assert.equal(await lies(() => kernwerk.fabrik.bei(24, 11).wahl), 'motor');
// Bauplan: Rahmen ziehen und den Teil daneben noch einmal bauen
await seite.keyboard.press('q');
await seite.click('#bar [data-typ=bauplan]');
await seite.mouse.move(...(await pixel('eis', 19.5, 10.5)));
await seite.mouse.down();
await seite.mouse.move(...(await pixel('eis', 26.5, 13.5)), { steps: 5 });
await seite.waitForTimeout(100);
await seite.mouse.up();
await seite.mouse.click(...(await pixel('eis', 19.5, 7.5)));
assert.equal(await lies(() => kernwerk.fabrik.bei(24, 8)?.wahl), 'motor', 'Bauplan übernimmt die Einstellung');
await seite.keyboard.press('Escape');
await lies(() => {
  const f = kernwerk.fabrik; f.kernZeit = 1; const a = (t, x, y, r) => { const g = f.baue(t, x, y, r); if (!g) throw new Error(t + ' ' + f.hindernis(t, x, y)); return g; };
  a('band', 12, 11, 1); a('tunnel', 13, 11, 1); a('tunnel', 17, 11, 1); a('band', 18, 11, 1); a('filter', 12, 13, 1); a('verteiler', 14, 13); a('puffer', 16, 13); a('akku', 18, 13);
  const s = a('station', 12, 7), z = a('station', 28, 9); f.stelleUm(z, 'motor', 'aus'); s.ausgang = Array(30).fill('motor');
  a('frachter', 30, 11).eingang = { barren: 30 }; a('fusion', 28, 6).eingang.eis = 8; a('methan', 31, 6).eingang.roh = 5; a('grossschmelze', 15, 7).eingang.erz = 12; a('grossmine', 5, 5); a('bohrer', 33, 9); f.versorge();
  f.forschung.tiefsee = 1; f.neueWerte(); f.zeit = 240 * 0.15; f.bei(12, 11).waren.push({ ware: 'zahnrad', pos: 0.3, von: 3 }, { ware: 'spule', pos: 0, von: 3 });
  kernwerk.kamera.x = 22; kernwerk.kamera.y = 11;
});
await seite.mouse.click(...(await pixel('eis', 29, 10)));
await seite.waitForTimeout(250);
await seite.screenshot({ path: hier('neubauten.png') });
// Startrampe beladen, Sternenkarte öffnen und zu jedem Planeten fliegen
await seite.keyboard.press('Escape');
const voll = () => lies(() => { const f = kernwerk.fabrik; for (const p in f.lager) f.lager[p] = 9000; f.kernZeit ??= 1; f.tiefe = 60; });
const fliege = async (ziel) => {
  await voll();
  await seite.waitForTimeout(150);
  await lies(() => { const f = kernwerk.fabrik; let g; for (let y = 1; y < 26 && !g; y++) for (let x = 14; x < 30 && !g; x++) g = f.baue('rampe', x, y); kernwerk.kamera.x = g.x; kernwerk.kamera.y = g.y; window.rampe = g; });
  await seite.waitForTimeout(100);
  const [x, y] = await lies(() => { const k = kernwerk.kamera, g = window.rampe; return [(g.x + 1 - k.x) * 48 * k.zoom + innerWidth / 2, (g.y + 1 - k.y) * 48 * k.zoom + innerHeight / 2]; });
  await seite.mouse.click(x, y);
  await seite.click('#iwahl .laden');
  assert.match(await seite.textContent('#iz'), /Startbereit/);
  await seite.keyboard.press('m');
  await seite.click(`[data-ort=${ziel}]`);
  await seite.waitForTimeout(150);
  await seite.screenshot({ path: hier(`karte-${ziel}.png`) });
  await seite.click('#slos');
  await seite.waitForFunction((z) => kernwerk.fabrik.id === z, ziel, { timeout: 10000 });
  await seite.waitForTimeout(200);
  assert.equal(await seite.isVisible('#sterne'), false);
  assert.equal(await lies(() => kernwerk.fabrik.lager.motor), 20);
};
/** Stellt die eigenen Gebäude des Planeten auf das erste passende Feld. */
const eigene = async (typen) => {
  await voll();
  const fehlt = await lies((typen) => {
    const f = kernwerk.fabrik;
    for (const t of [...typen, 'ponton']) f.forschung[t] = 1;
    f.neueWerte();
    return typen.filter((t) => { for (let y = 1; y < 26; y++) for (let x = 1; x < 42; x++) { const g = f.baue(t, x, y); if (g) { g.eingang = { erz: 4, eis: 4 }; return false; } } return true; });
  }, typen);
  assert.deepEqual(fehlt, []);
};
await fliege('wueste');
await seite.screenshot({ path: hier('wueste.png') });
await eigene(['turm', 'sandpumpe', 'sonnenofen']);
await lies(() => { const f = kernwerk.fabrik; f.zeit = 240 * 1.29; kernwerk.kamera.x = 14; kernwerk.kamera.y = 8; });
await seite.waitForTimeout(400);
await seite.screenshot({ path: hier('sandsturm.png') });
await fliege('salz');
await seite.screenshot({ path: hier('salz.png') });
await eigene(['osmose', 'solepumpe', 'elektrolyse', 'solarteich']);
await lies(() => { kernwerk.kamera.x = 14; kernwerk.kamera.y = 20; });
await seite.waitForTimeout(400);
await seite.screenshot({ path: hier('salz-gebaeude.png') });
assert.equal(await lies(() => kernwerk.reise.fabriken.length), 3);
await fliege('lava');
await lies(() => { const f = kernwerk.fabrik; f.lager.barren = f.lager.stoff = 9999; f.tiefe = 59; f.baue('bohrer', 20, 14).eingang.rohr = 2; for (let i = 0; i < 24; i++) f.baue('wind', 14 + (i % 12), 16 + 2 * (i / 12 | 0)); f.versorge(); });
await seite.waitForSelector('#sieg:not([hidden])', { timeout: 15000 });
await seite.screenshot({ path: hier('sieg.png') });
await seite.click('#weiter');
await seite.click('#port');
await seite.waitForTimeout(300);
await seite.screenshot({ path: hier('kern.png') });
await seite.keyboard.press('Escape');
assert.equal(await seite.isVisible('#bar'), true);
assert.deepEqual(fehler, []);
// Sternentor bauen und hindurchfliegen
await lies(() => { for (const f of kernwerk.reise.fabriken) { for (const p in f.lager) f.lager[p] = 9000; Object.defineProperty(f, 'kernStrom', { get: () => 900 }); } });
await seite.keyboard.press('m');
await seite.click('[data-ort=tor]');
await seite.click('#slos');
assert.equal(await lies(() => kernwerk.reise.tor), 1);
await seite.screenshot({ path: hier('tor.png') });
for (let i = 0; i < 11; i++) { await seite.waitForFunction(() => !document.querySelector('#slos').disabled); await seite.click('#slos'); }
await seite.waitForTimeout(300);
await seite.screenshot({ path: hier('tor-fertig.png') });
await seite.click('#slos');
await seite.click('[data-ort=salz]');
await seite.click('#slos');
await seite.waitForFunction(() => kernwerk.fabrik.ort === 'salz2', null, { timeout: 10000 });
// Neu laden: alle fünf Planeten sind noch da, und man landet wieder dort, wo man war
await seite.reload();
await seite.waitForTimeout(400);
assert.deepEqual(await lies(() => [kernwerk.fabrik.ort, kernwerk.reise.fabriken.length, kernwerk.reise.system]), ['salz2', 5, 2]);
await seite.keyboard.press('m');
await seite.click('#systeme button:nth-child(1)');
await seite.click('[data-ort=eis]');
await seite.click('#slos');
assert.equal(await lies(() => kernwerk.fabrik.ort), 'eis');
assert.deepEqual(fehler, []);
// Ein Spielstand aus der Zeit ohne Strommasten bekommt beim Laden welche geschenkt
await lies(() => { const f = kernwerk.fabrik; for (const g of f.gebaeude.filter((g) => g.typ === 'mast')) f.reisseAb(g); });
await seite.reload();
await lies(() => { const d = JSON.parse(localStorage['kernwerk.eis']); delete d.masten; window.alt = JSON.stringify(d); });
await seite.addInitScript((alt) => { if (!sessionStorage.alt) { sessionStorage.alt = 1; localStorage['kernwerk.eis'] = alt; } }, await lies(() => window.alt));
await seite.reload();
await seite.waitForTimeout(400);
assert.equal(await lies(() => kernwerk.fabrik.ohneNetz.length), 0);
assert.ok(await lies(() => kernwerk.fabrik.anzahl('mast')) > 1);
await lies(() => { kernwerk.kamera.zoom = 0.7; kernwerk.kamera.x = 22; kernwerk.kamera.y = 12; kernwerk.kamera.begrenze(); });
await seite.click('#gruppen button:nth-child(3)');
await seite.click('#bar [data-typ=mast]');
await seite.waitForTimeout(300);
await seite.screenshot({ path: hier('masten-geschenkt.png') });
assert.deepEqual(fehler, []);
await browser.close();
console.log('Smoke-Test bestanden');
