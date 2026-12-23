// Spielt die ersten Schritte mit echter Maus. Vorher: npm run build:artifact
import { createRequire } from 'node:module';
import { readFile } from 'node:fs/promises';
import { createServer } from 'node:http';
import { fileURLToPath } from 'node:url';
import { strict as assert } from 'node:assert';
const { chromium } = createRequire(import.meta.url)('playwright');
const hier = (n) => fileURLToPath(new URL(n, import.meta.url));
// Über http wie im echten Browser: Bei file:// verliert Chromium den Speicher manchmal beim Neuladen.
const server = createServer(async (frage, antwort) => {
  const name = frage.url === '/spiel.js' ? 'spiel.js' : 'index.html';
  antwort.setHeader('content-type', name.endsWith('js') ? 'text/javascript' : 'text/html; charset=utf-8');
  antwort.end(await readFile(hier(`../../dist-artifact/${name}`)));
});
await new Promise((r) => server.listen(0, '127.0.0.1', r));
const adresse = `http://127.0.0.1:${server.address().port}/?tempo=20`;

// Ohne Grafikkarte rechnet der Prozessor das Bild.
const browser = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
/** Jeder Teil spielt in einem eigenen Fenster mit eigenem Spielstand. */
async function spiele(teil) {
const seite = await (await browser.newContext({ viewport: { width: 1440, height: 810 } })).newPage();
seite.setDefaultTimeout(20000);
const fehler = [];
seite.on('pageerror', (e) => fehler.push(e.message));
// Gezeichnet wird nur für Bildschirmfotos, sonst liefe das Spiel ohne Grafikkarte zu langsam.
await seite.addInitScript(() => {
  localStorage['kernwerk-einstellungen'] ??= JSON.stringify({ guete: 'niedrig' });
  addEventListener('load', () => { const b = kernwerk.buehne, male = b.male.bind(b); b.male = (...a) => { if (window.knipst) { male(...a); window.knipst = false; } }; });
});
const knips = async (name) => { await seite.evaluate(() => { window.knipst = true; }); await seite.waitForFunction(() => !window.knipst || !document.querySelector('#forschung').hidden); await seite.screenshot({ path: hier(name) }); };
const bereit = () => seite.waitForFunction(() => window.kernwerk && document.querySelector('#laedt')?.hidden && (kernwerk.fabrik || !document.querySelector('#pick').hidden));
/** Stellt die Kamera fast senkrecht über einen Punkt. */
const blick = (x, y, d = 25) => seite.evaluate((b) => { kernwerk.ansicht.landung = 0; kernwerk.kamera.springe({ ...b, gier: 0, neig: 1.5 }); }, { x, y, d });
const lies = (fn, a) => seite.evaluate(fn, a);
const pixel = (id, x, y) => lies(([id, x, y]) => {
  return kernwerk.kamera.pixel(...(id === 'lava' ? [44 - x, 28 - y] : [x, y]));
}, [id, x, y]);

await seite.goto(adresse);
await bereit();
if (teil === 'eis') await knips('auswahl.png');
if (teil === 'eis' || teil === 'lava') {
  const id = teil;
  await seite.click(`[data-planet=${id}]`);
  await blick(...(id === 'lava' ? [22, 11] : [22, 17]));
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
  await seite.waitForTimeout(350);
  assert.equal(await lies(() => kernwerk.fabrik.strom.angebot), 0, 'ohne Mast kommt kein Strom an');
  await seite.waitForFunction(() => document.querySelector('#power').textContent.includes('Ohne Strommast'));
  await seite.keyboard.press('2');
  await seite.mouse.move(...(await pixel(id, 17.5, 16.5)));
  await seite.waitForTimeout(350);
  await knips(`mast-${id}.png`);
  await seite.mouse.click(...(await pixel(id, 17.5, 16.5)));
  await seite.keyboard.press('Escape');
  await seite.waitForTimeout(350);
  await seite.waitForFunction(() => kernwerk.fabrik.strom.angebot >= 1); // der Mast verteilt den Strom
  await gruppe(1);
  await seite.waitForFunction(() => kernwerk.fabrik.geliefert.barren > 3); // Barren kommen an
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
  await knips(`${id}.png`);
  const stand = await lies(() => ({ n: kernwerk.fabrik.gebaeude.length, b: kernwerk.fabrik.geliefert.barren }));
  await seite.reload();
  await bereit();
  assert.equal(await lies(() => kernwerk.fabrik.gebaeude.length), stand.n, 'Stand bleibt nach dem Neuladen');
  assert.ok(await lies(() => kernwerk.fabrik.geliefert.barren) >= stand.b);
  // Ganz neu anfangen braucht zwei Klicks
  await seite.click('#sw');
  await seite.click('#neu');
  await seite.click('#neu');
  await seite.waitForSelector('#pick:not([hidden])');
}
if (teil === 'gelaende') {
// Gelände: Berg abtragen und Wasser zubetonieren
await seite.click('[data-planet=eis]');
const ort = (was) => lies((was) => {
  const f = kernwerk.fabrik;
  for (let y = -10; y < 40; y++) for (let x = 0; x < 300; x++) if ([-1, 0, 1].every((i) => [-1, 0, 1].every((j) => !f.umbauHindernis(was, x + i, y + j)))) return [x, y];
}, was);
for (const [nr, was, wert] of [[1, 'graben', 9], [2, 'beton', -9]]) {
  const [x, y] = await ort(was), vorher = await lies(() => kernwerk.fabrik.lager.gestein);
  await blick(x + 0.5, y + 0.5);
  await seite.click('#gruppen button:nth-child(5)');
  await seite.keyboard.press(String(nr));
  await seite.mouse.click(720, 405);
  await seite.keyboard.press('Escape');
  assert.equal(await lies(() => kernwerk.fabrik.lager.gestein) - vorher, wert, was);
  await seite.waitForTimeout(600);
  await knips(`${was}.png`);
}
// Wrack bergen, Übersichtskarte, ganzer Planet, Einstellungen und Fotomodus
await lies(() => { const [x, y] = kernwerk.fabrik.karte.wracks[0]; kernwerk.kamera.springe({ x: x + 1, y: y + 1, d: 20, gier: 0, neig: 1.5 }); });
await seite.mouse.click(720, 405);
assert.equal(await lies(() => kernwerk.fabrik.geborgen.length), 1, 'Wrack geborgen');
await seite.click('#karte', { position: { x: 100, y: 20 } });
assert.ok(Math.abs(await lies(() => kernwerk.kamera.ziel.x % 300) - 150) < 12, 'die Karte fliegt dorthin');
await seite.keyboard.press('n');
await seite.waitForFunction(() => kernwerk.kamera.d > 190);
await knips('planet.png');
await seite.keyboard.press('h');
await seite.keyboard.press('o');
await seite.click('[data-wert=comic]');
assert.equal(await lies(() => kernwerk.buehne.stil), 'comic');
await knips('einstellungen.png');
await seite.click('[data-wert=modell]');
await seite.keyboard.press('Escape');
await seite.keyboard.press('u');
assert.equal(await seite.isVisible('#store'), false);
await seite.keyboard.press('Escape');
assert.equal(await seite.isVisible('#store'), true);
assert.deepEqual(fehler, []);
}
// Startrampe beladen, Sternenkarte öffnen und zu einem Planeten fliegen
const voll = () => lies(() => { const f = kernwerk.fabrik; for (const p in f.lager) f.lager[p] = 9000; f.kernZeit ??= 1; f.tiefe = 60; });
const fliege = async (ziel) => {
  await voll();
  await seite.waitForTimeout(400);
  await lies(() => { const f = kernwerk.fabrik; let g; for (let y = 1; y < 26 && !g; y++) for (let x = 14; x < 30 && !g; x++) g = f.baue('rampe', x, y); window.rampe = g; kernwerk.ansicht.landung = 0; kernwerk.kamera.springe({ x: g.x + 1, y: g.y + 1, d: 25, gier: 0, neig: 1.5 }); });
  await seite.waitForTimeout(350);
  const [x, y] = await lies(() => kernwerk.kamera.pixel(window.rampe.x + 1, window.rampe.y + 1));
  await seite.mouse.click(x, y);
  await seite.click('#iwahl .laden');
  assert.match(await seite.textContent('#iz'), /Startbereit/);
  await seite.keyboard.press('m');
  await seite.click(`[data-ort=${ziel}]`);
  await seite.waitForTimeout(400);
  await knips(`karte-${ziel}.png`);
  await seite.click('#slos');
  await seite.waitForFunction((z) => kernwerk.fabrik.id === z, ziel, { timeout: 10000 });
  await seite.waitForTimeout(200);
  assert.equal(await seite.isVisible('#sterne'), false);
  assert.ok(await lies(() => kernwerk.fabrik.lager.motor) >= 20);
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
if (teil === 'reise') {
await seite.click('[data-planet=eis]');
// Forschung, Leistung und Einstellungen mit der Maus
await lies(() => { const f = kernwerk.fabrik; for (const p in f.lager) f.lager[p] = 9000; f.tiefe = 20; f.forschung.funkstrom = 1; f.neueWerte(); Object.defineProperty(f.anderer, 'funk', { get: () => 500, set() {}, configurable: true }); f.baue('mast', 23, 10); f.baue('labor', 20, 11); f.baue('teilewerk', 24, 11); });
await blick(22, 10);
await seite.keyboard.press('f');
await seite.click('[data-key=tunnel]');
assert.match(await seite.textContent('#bk'), /30 Nickelbarren/);
await seite.click('#los');
await seite.waitForFunction(() => kernwerk.fabrik.forschung.tunnel === 1, null, { timeout: 15000 });
await seite.waitForSelector('[data-key=tunnel].fertig');
await lies(() => { for (const k of ['verteiler', 'baender', 'filter', 'bohrkoepfe', 'rotoren', 'akku', 'solarplus', 'drucktanks', 'puffer', 'grossmine', 'station', 'bauplan', 'ponton', 'pumpe', 'frachter', 'fusion', 'methan', 'grossschmelze']) kernwerk.fabrik.forschung[k] = 1; kernwerk.fabrik.neueWerte(); });
await seite.waitForTimeout(300);
await knips('forschung.png');
await seite.click('[data-w=leistung]');
await seite.click('.s[data-m=mine][data-s="0"]');
await seite.click('#los');
assert.equal(await lies(() => kernwerk.fabrik.leistung.mine), 1);
await seite.waitForTimeout(300);
await knips('leistung.png');
await seite.click('[data-w=ziele]');
await seite.waitForTimeout(300);
assert.ok(await seite.locator('#ziele .ja').count() >= 3, 'Meilensteine sind abgehakt');
await knips('meilensteine.png');
await seite.keyboard.press('Escape');
await seite.mouse.click(...(await pixel('eis', 25, 12)));
await seite.click('#iwahl [data-ware=motor]');
assert.equal(await lies(() => kernwerk.fabrik.bei(24, 11).wahl), 'motor');
// Bauplan: Rahmen ziehen und den Teil daneben noch einmal bauen
await seite.click('#gruppen button:nth-child(4)');
await seite.click('#bar [data-typ=bauplan]');
await seite.mouse.move(...(await pixel('eis', 19.5, 10.5)));
await seite.mouse.down();
await seite.mouse.move(...(await pixel('eis', 26.5, 13.5)), { steps: 5 });
await seite.waitForTimeout(350);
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
});
await blick(22, 11);
await seite.mouse.click(...(await pixel('eis', 29, 10)));
await seite.waitForTimeout(250);
await knips('neubauten.png');
await seite.keyboard.press('Escape');
await fliege('wueste');
await knips('wueste.png');
await eigene(['turm', 'sandpumpe', 'sonnenofen']);
await lies(() => { const f = kernwerk.fabrik; f.zeit = 240 * 1.29; });
await blick(14, 8);
await seite.waitForTimeout(400);
await knips('sandsturm.png');
await fliege('salz');
await knips('salz.png');
await eigene(['osmose', 'solepumpe', 'elektrolyse', 'solarteich']);
await blick(14, 20);
await seite.waitForTimeout(400);
await knips('salz-gebaeude.png');
assert.equal(await lies(() => kernwerk.reise.fabriken.length), 3);
await fliege('lava');
await lies(() => { const f = kernwerk.fabrik; f.lager.barren = f.lager.stoff = 9999; f.tiefe = 59; f.baue('bohrer', 20, 14).eingang.rohr = 2; for (let i = 0; i < 24; i++) f.baue('wind', 14 + (i % 12), 16 + 2 * (i / 12 | 0)); f.versorge(); });
await seite.waitForSelector('#sieg:not([hidden])', { timeout: 15000 });
await knips('sieg.png');
await seite.click('#weiter');
await seite.click('#port');
await seite.waitForTimeout(300);
await knips('kern.png');
await seite.keyboard.press('Escape');
assert.equal(await seite.isVisible('#bar'), true);
assert.deepEqual(fehler, []);
// Sternentor bauen und hindurchfliegen
await lies(() => { for (const f of kernwerk.reise.fabriken) { for (const p in f.lager) f.lager[p] = 9000; Object.defineProperty(f, 'kernStrom', { get: () => 900 }); } });
await seite.keyboard.press('m');
await seite.click('[data-ort=tor]');
await seite.click('#slos');
assert.equal(await lies(() => kernwerk.reise.tor), 1);
await knips('tor.png');
for (let i = 0; i < 11; i++) { await seite.waitForFunction(() => !document.querySelector('#slos').disabled); await seite.click('#slos'); }
await seite.waitForTimeout(300);
await knips('tor-fertig.png');
await seite.click('#slos');
await seite.click('[data-ort=pilz]');
await seite.click('#slos');
await seite.waitForFunction(() => kernwerk.fabrik.ort === 'pilz2', null, { timeout: 10000 });
// Neu laden: alle fünf Planeten sind noch da, und man landet wieder dort, wo man war
await seite.reload();
await bereit();
assert.deepEqual(await lies(() => [kernwerk.fabrik.ort, kernwerk.reise.fabriken.length, kernwerk.reise.system]), ['pilz2', 5, 2]);
await seite.keyboard.press('m');
await seite.click('#systeme button:nth-child(1)');
await seite.click('[data-ort=eis]');
await seite.click('#slos');
assert.equal(await lies(() => kernwerk.fabrik.ort), 'eis');
assert.deepEqual(fehler, []);
// Ein Spielstand aus der Zeit ohne Strommasten bekommt beim Laden welche geschenkt
await lies(() => { const f = kernwerk.fabrik; for (const g of f.gebaeude.filter((g) => g.typ === 'mast')) f.reisseAb(g); });
await seite.reload();
await bereit();
await lies(() => { const d = JSON.parse(localStorage['kernwerk.eis']); delete d.masten; window.alt = JSON.stringify(d); });
await seite.addInitScript((alt) => { if (!sessionStorage.alt) { sessionStorage.alt = 1; localStorage['kernwerk.eis'] = alt; } }, await lies(() => window.alt));
await seite.reload();
await bereit();
assert.equal(await lies(() => kernwerk.fabrik.ohneNetz.length), 0);
assert.ok(await lies(() => kernwerk.fabrik.anzahl('mast')) > 1);
await blick(22, 12, 36);
await seite.click('#gruppen button:nth-child(3)');
await seite.click('#bar [data-typ=mast]');
await seite.waitForTimeout(300);
await knips('masten-geschenkt.png');
assert.deepEqual(fehler, []);
}
if (teil === 'huelle') {
// Vier Kerne und ein fertiges Tor, damit das zweite Sonnensystem offen ist
await seite.click('[data-planet=eis]');
await lies(() => { const r = kernwerk.reise; for (const id of ['lava', 'wueste', 'salz']) r.fabriken.push(new kernwerk.Fabrik(id, 1)); for (const f of r.fabriken) f.kernZeit = 1; r.tor = 12; });
await seite.keyboard.press('m');
await seite.click('[data-ort=tor]');
await seite.click('#slos');
await seite.click('[data-ort=pilz]');
await seite.click('#slos');
await seite.waitForFunction(() => kernwerk.fabrik.ort === 'pilz2', null, { timeout: 10000 });
await eigene(['bio', 'moorpumpe', 'brutkammer', 'pilzfarm', 'grossmast', 'rohrfabrik', 'schmiede', 'empfaenger', 'antimaterie']);
await seite.keyboard.press('f');
assert.equal(await seite.locator('.aeste').first().locator('> *').count(), 5, 'der Ast Sterne ist da');
await seite.waitForTimeout(300);
await knips('forschung-sterne.png');
await seite.keyboard.press('Escape');
for (const [id, typen] of [['kristall', ['resonator', 'kluftbagger', 'prismenschmelze', 'prismenturm']], ['sturm', ['blitz', 'quecksilberpumpe', 'lichtbogen', 'sturmturbine']], ['ruinen', ['plasma', 'nanopumpe', 'replikator', 'nullpunkt']]]) {
  await fliege(id);
  await eigene(typen);
  await blick(20, 14, 30);
  await seite.waitForTimeout(300);
  await knips(`${id}.png`);
}
// Das Sonnenkatapult schießt Bauteile zur Hülle
await voll();
await lies(() => { const r = kernwerk.reise, f = kernwerk.fabrik; for (const g of r.fabriken) g.kernZeit ??= 1; Object.defineProperty(f, 'kernStrom', { get: () => 900 }); f.forschung.katapult = 1; f.neueWerte(); let g; for (let y = 1; y < 26 && !g; y++) for (let x = 6; x < 40 && !g; x++) g = f.baue('katapult', x, y); if (!g) throw new Error('kein Platz'); g.eingang[f.anderer.bedarf ?? 'lichtsegel'] = 20; f.baue('mast', g.x - 1, g.y - 1) ?? f.baue('mast', g.x + 3, g.y); f.baue('kraft', g.x, g.y + 4) ?? f.baue('kraft', g.x, g.y - 3); r.geladen = 0; window.k = g; });
await seite.waitForFunction(() => { const f = kernwerk.fabrik; if (f.anderer.bedarf) window.k.eingang[f.anderer.bedarf] = 20; return kernwerk.reise.geladen > 0; }, null, { timeout: 15000 });
await seite.keyboard.press('m');
await seite.click('[data-ort=tor]');
assert.equal(await seite.textContent('#slos'), 'Die Katapulte schießen von selbst');
await seite.waitForTimeout(300);
await knips('huelle.png');
await lies(() => { kernwerk.reise.tor = 18; });
await seite.waitForFunction(() => document.querySelector('#slos').textContent === 'Zum nächsten Stern fliegen');
await seite.click('#slos');
await seite.click('[data-ort=lava]');
await seite.click('#slos');
await seite.waitForFunction(() => kernwerk.fabrik.ort === 'lava3', null, { timeout: 10000 });
await seite.reload();
await bereit();
assert.deepEqual(await lies(() => [kernwerk.fabrik.ort, kernwerk.reise.fabriken.length, kernwerk.reise.system]), ['lava3', 9, 3]);
assert.deepEqual(fehler, []);
}
if (teil === 'probe') {
// Probeflug vom Startbildschirm aus und wieder zurück zur Auswahl
await seite.click('#probestart');
assert.equal(await lies(() => kernwerk.fabrik.ort), 'pilz2');
await lies(() => { kernwerk.ansicht.landung = 0; });
await seite.waitForTimeout(1500);
await knips('probe.png');
assert.equal(await lies(() => Object.keys(localStorage).filter((k) => k.startsWith('kernwerk.')).length), 0, 'der Probeflug wird nicht gespeichert');
await seite.keyboard.press('m');
await seite.click('[data-ort=sturm]');
await seite.click('#slos');
assert.equal(await lies(() => kernwerk.fabrik.ort), 'sturm2');
await seite.keyboard.press('o');
await seite.waitForTimeout(200);
await knips('probe-einstellungen.png');
await seite.click('#probe');
assert.equal(await seite.isVisible('#pick'), true);
// Aus dem eigenen Spiel heraus: Danach ist es noch genau so da
await seite.click('[data-planet=eis]');
await lies(() => { kernwerk.fabrik.lager.motor = 777; });
await seite.keyboard.press('o');
await seite.click('#probe');
await seite.waitForTimeout(800);
await seite.keyboard.press('o');
await seite.click('#probe');
assert.deepEqual(await lies(() => [kernwerk.fabrik.ort, kernwerk.reise.system, kernwerk.fabrik.lager.motor]), ['eis', 1, 777]);
await seite.keyboard.press('o');
await seite.click('#probe');
await seite.reload();
await bereit();
assert.deepEqual(await lies(() => [kernwerk.fabrik.ort, kernwerk.fabrik.lager.motor]), ['eis', 777]);
assert.deepEqual(fehler, []);
}
if (teil === 'komfort') {
// Rückgängig, Pipette, Tempo, Statistik, Tasten und Ton
await seite.click('[data-planet=eis]');
await lies(() => { const f = kernwerk.fabrik; f.lager.barren = f.lager.stoff = 9000; f.tiefe = 30;
  for (let y = 9; y < 20 && !window.frei; y++) for (let x = 14; x < 28 && !window.frei; x++) if ([0, 1, 2, 3].every((i) => f.kannBauen('laterne', x + i, y))) window.frei = [x, y]; });
const [fx, fy] = await lies(() => window.frei), zaehle = () => lies(() => kernwerk.fabrik.gebaeude.length), anfang = await zaehle();
await blick(fx + 1, fy);
await seite.waitForTimeout(300);
const da = (i) => pixel('eis', fx + i + 0.5, fy + 0.5);
await seite.click('#gruppen button:nth-child(2)');
await seite.click('#bar [data-typ=laterne]');
await seite.mouse.click(...(await da(0)));
assert.equal(await zaehle(), anfang + 1);
await seite.keyboard.press('Escape');
await seite.mouse.click(...(await da(0)), { button: 'middle' });
await seite.mouse.click(...(await da(1)));
assert.equal(await zaehle(), anfang + 2, 'die Pipette nimmt die Laterne auf');
await seite.mouse.click(...(await da(0)), { button: 'right' });
assert.equal(await zaehle(), anfang + 1);
await seite.keyboard.press('Control+z');
assert.equal(await lies(([x, y]) => kernwerk.fabrik.bei(x, y)?.typ, [fx, fy]), 'laterne');
await seite.keyboard.press('Control+z'); await seite.keyboard.press('Control+z');
assert.equal(await zaehle(), anfang);
await seite.keyboard.press('Escape');
// Ein ganzes gezogenes Band verschwindet mit einem Schritt
await seite.click('#bar [data-typ=band]');
await seite.mouse.move(...(await da(0))); await seite.mouse.down(); await seite.mouse.move(...(await da(3)), { steps: 8 }); await seite.mouse.up();
assert.equal(await zaehle(), anfang + 4);
await seite.keyboard.press('Control+z');
assert.equal(await zaehle(), anfang);
await seite.keyboard.press('Escape');
await lies(() => { const f = kernwerk.fabrik, setz = (t) => { for (let r = 3; r < 14; r++) for (let y = 14 - r; y < 14 + r; y++) for (let x = 22 - r; x < 22 + r; x++) { const g = f.baue(t, x, y); if (g) return g; } throw new Error(t); }; setz('umspannwerk'); for (let i = 0; i < 8; i++) setz('wind'); const m = setz('schmelze'); m.eingang.erz = 4; f.baue('taktgeber', m.x + 1, m.y) ?? f.baue('taktgeber', m.x, m.y + 1) ?? f.baue('taktgeber', m.x - 1, m.y); });
await seite.keyboard.press('g');
assert.match(await seite.textContent('#kt'), /Tempo 2×/);
await seite.keyboard.press('t');
assert.match(await lies(() => localStorage['kernwerk-einstellungen']), /"ton":false/);
await seite.waitForTimeout(1500);
await seite.keyboard.press('p');
await seite.waitForSelector('#stwaren tr, #stbild path.angebot', { state: 'attached' });
await knips('statistik.png');
await seite.keyboard.press('Escape');
assert.equal(await seite.isVisible('#statistik'), false);
await seite.keyboard.press('?');
assert.equal(await seite.isVisible('#tasten'), true);
await knips('tasten.png');
await seite.keyboard.press('Escape');
await knips('komfort.png');
assert.deepEqual(fehler, []);
}
assert.deepEqual(fehler, []);
console.log(`${teil}: bestanden`);
}
const teile = process.argv.length > 2 ? process.argv.slice(2) : ['eis', 'lava', 'gelaende', 'reise', 'huelle', 'probe', 'komfort'];
// Zwei zugleich: Mehr überlasten kleine Rechner, dann laufen Wartezeiten ab.
const ergebnis = [], offen = teile.map((_, i) => i);
await Promise.all([0, 1].map(async () => { for (let i; (i = offen.shift()) !== undefined;) [ergebnis[i]] = await Promise.allSettled([spiele(teile[i])]); }));
await browser.close();
server.close();
ergebnis.forEach((e, i) => { if (e.status === 'rejected') console.error(`${teile[i]}:`, e.reason); });
if (ergebnis.some((e) => e.status === 'rejected')) process.exit(1);
console.log('Smoke-Test bestanden');
