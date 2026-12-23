import { METEOR_SEKUNDEN, PLANET_IDS, TAG_SEKUNDEN } from '../src/daten';
import { BETON, Fabrik } from '../src/fabrik';
import { BREITE, NORD, SUED, dX, feld, ladeKarte, um } from '../src/karte';
import { entpacke, packe } from '../src/speicher';
import { laufe, mast, reich } from './hilfe';

/** Erstes Feld außerhalb des Startgebiets, auf das die Bedingung mitsamt seinen acht Nachbarn zutrifft. */
function suche(f: Fabrik, gut: (x: number, y: number) => boolean): [number, number] {
  for (let y = NORD + 2; y < SUED - 2; y++) for (let x = 0; x < BREITE; x++) {
    let alle = true;
    for (let i = -1; i <= 1; i++) for (let j = -1; j <= 1; j++) alle &&= gut(x + i, y + j);
    if (alle) return [x, y];
  }
  throw new Error('nichts gefunden');
}

describe('Runder Planet', () => {
  it('x läuft rundherum, Bänder gehen über die Naht', () => {
    expect(um(-1)).toBe(299);
    expect(dX(299, 1)).toBe(-2);
    const f = reich(new Fabrik('eis'));
    f.umbau.fill(BETON);
    for (const x of [298, 299, 300, 301]) f.baue('band', x, 10, 1) ?? expect.fail(f.hindernis('band', x, 10)!);
    f.bei(298, 10)!.waren.push({ ware: 'barren', pos: 0, von: 3 });
    laufe(f, 1.7);
    expect(f.bei(1, 10)!.waren.length).toBe(1);
  });
  it('Masten verbinden sich über die Naht', () => {
    const f = reich(new Fabrik('eis'));
    f.umbau.fill(BETON);
    const a = f.baue('mast', 296, 10)!, w = f.baue('wind', 2, 10)!;
    expect(f.netzVon(w)).toBe(f.netzVon(a));
  });
  it('auf der Rückseite ist Nacht, wenn an der Kapsel Mittag ist', () => {
    const f = mast(reich(new Fabrik('eis')));
    f.zeit = TAG_SEKUNDEN * 0.15;
    expect(f.lichtBei(22)).toBe(1);
    expect(f.lichtBei(172)).toBe(0);
    expect(f.lichtBei(22)).toBe(f.licht);
  });
  it.each(PLANET_IDS)('%s hat Berge, Seen, ferne Vorkommen und Wracks, aber ein freies Startgebiet', (id) => {
    const k = ladeKarte(id);
    let berge = 0, reiche = 0, seen = 0;
    for (let y = NORD; y < SUED; y++) for (let x = 0; x < BREITE; x++) {
      if (k.berg(x, y)) { berge++; expect(x < 44 && y >= 0 && y < 28).toBe(false); expect(k.erz(x, y)).toBeUndefined(); }
      if (k.reich(x, y)) reiche++;
      if (k.abstand(x, y) < 1.15) seen++;
    }
    expect(berge).toBeGreaterThan(1200);
    expect(seen).toBeGreaterThan(1500);
    expect(reiche).toBeGreaterThan(200);
    expect(k.wracks.length).toBe(id === 'ruinen' ? 20 : 10);
  });
});

describe('Gelände umbauen', () => {
  it('ein Berg versperrt den Platz, bis er abgetragen ist, und bringt Gestein', () => {
    const f = reich(new Fabrik('eis')), [x, y] = suche(f, (a, b) => f.berg(a, b)), vorher = f.lager.gestein;
    expect(f.hindernis('wind', x, y)).toMatch(/Berg/);
    expect(f.baueUm('graben', x, y).felder.length).toBe(9);
    expect(f.lager.gestein).toBe(vorher + 9);
    expect(f.kannBauen('wind', x, y)).toBe(true);
    expect(f.baueUm('graben', x, y).grund).toMatch(/kein Berg/);
  });
  it('Beton schließt Wasser, kostet Gestein und lässt sich zurücknehmen', () => {
    const f = reich(new Fabrik('eis')), [x, y] = suche(f, (a, b) => f.gesperrt(a, b)), vorher = f.lager.gestein;
    expect(f.hindernis('wind', x, y)).toMatch(/Wasser/);
    expect(f.baueUm('beton', x, y).felder.length).toBe(9);
    expect(f.lager.gestein).toBe(vorher - 9);
    f.tiefe = 60;
    expect(f.gesperrt(x, y)).toBe(false);
    const w = f.baue('wind', x, y)!;
    expect(f.brichBetonAuf(x, y)).toBe(false);
    f.reisseAb(w);
    expect(f.brichBetonAuf(x, y)).toBe(true);
    expect(f.gesperrt(x, y)).toBe(true);
    expect(f.lager.gestein).toBe(vorher - 8);
  });
  it('ohne Gestein gibt es keinen Beton', () => {
    const f = new Fabrik('lava'), [x, y] = suche(f, (a, b) => f.gesperrt(a, b));
    f.lager.gestein = 4;
    expect(f.baueUm('beton', x, y).felder.length).toBe(4);
    expect(f.lager.gestein).toBe(0);
    expect(f.baueUm('beton', x, y).grund).toMatch(/Gestein/);
  });
  it('bleibt im Spielstand', () => {
    const f = reich(new Fabrik('salz')), [x, y] = suche(f, (a, b) => f.berg(a, b)), [u, v] = suche(f, (a, b) => f.gesperrt(a, b));
    f.baueUm('graben', x, y); f.baueUm('beton', u, v); f.birgWrack(3); f.baue('wind', u, v);
    const g = entpacke(packe(f), 'salz')!;
    expect(packe(g)).toBe(packe(f));
    expect([g.berg(x, y), g.beton(u, v), g.geborgen, g.umbau[feld(x, y)]]).toEqual([false, true, [3], 1]);
  });
});

describe('Kleinere Vorkommen', () => {
  it('Minen aus alten Spielständen fördern weiter, wo heute kein Erz mehr liegt', () => {
    const f = new Fabrik('eis');
    f.baue('mine', 15, 19);
    // Früher reichte dieses Feld bis Spalte 17.
    const alt = JSON.parse(packe(f));
    alt.gebaeude[0].x = 17;
    const g = entpacke(JSON.stringify(alt), 'eis')!;
    expect([g.karte.erz(17, 19), g.sorte('mine', 17, 19)]).toEqual([undefined, 'erz']);
    expect(entpacke(packe(g), 'eis')!.bei(17, 19)!.typ).toBe('mine');
    // Ein neues Gebäude dort braucht wieder echtes Erz.
    expect(new Fabrik('eis').sorte('mine', 17, 19)).toBeUndefined();
  });
  it('jedes Schild steht über seinem Vorkommen', () => {
    for (const id of PLANET_IDS) for (const v of new Fabrik(id).karte.vorkommen) expect(new Fabrik(id).karte.erz(Math.floor(v.x), Math.floor(v.y)), `${id} ${v.x} ${v.y}`).toBe(v.art);
  });
});

describe('Funde', () => {
  it('ein Wrack bringt einmal Material und gibt danach den Platz frei', () => {
    const f = reich(new Fabrik('eis')), [x, y] = f.karte.wracks[0], vorher = f.lager.barren;
    expect(f.hindernis('wind', x + 1, y + 1)).toMatch(/Wrack/);
    expect(f.birgWrack(f.wrackBei(x + 1, y + 1))).toMatchObject({ barren: 60 });
    expect(f.birgWrack(0)).toBeNull();
    expect(f.lager.barren).toBe(vorher + 60);
    expect(f.kannBauen('wind', x + 1, y + 1)).toBe(true);
  });
  it('Meteoriten fallen regelmäßig, höchstens drei bleiben liegen', () => {
    const f = new Fabrik('wueste');
    for (let i = 1; i < 8; i++) { f.zeit = METEOR_SEKUNDEN * i - 0.05; f.schritt(0.1); }
    expect(f.meteore.length).toBe(3);
    const m = f.meteore[0], vorher = f.lager.gestein;
    expect(f.hindernis('wind', m.x, m.y)).toMatch(/Meteorit|fehlen/);
    f.sammleMeteor(m);
    expect([f.meteore.length, f.lager.gestein]).toEqual([2, vorher + 25]);
  });
  it('ein reiches Vorkommen fördert doppelt', () => {
    const f = mast(reich(new Fabrik('eis')));
    const [x, y] = suche(f, (a, b) => f.karte.reich(a, b) && f.karte.erz(a, b) === 'erz');
    const g = f.baue('mine', x, y)!, h = f.baue('mine', 12, 19)!;
    // Beide laufen ohne Strom gleich langsam, der Unterschied kommt nur vom Vorkommen.
    f.schritt(0.1);
    expect(g.fortschritt).toBeGreaterThan(0);
    expect(g.fortschritt).toBeCloseTo(h.fortschritt * 2);
  });
});
