import { GEBAEUDE, HUELLWELTEN, PLANETEN, TAG_SEKUNDEN } from '../src/daten';
import type { PlanetId, Typ } from '../src/daten';
import { Fabrik } from '../src/fabrik';
import { baum, berechneWerte } from '../src/forschung';
import { NORD, SUED } from '../src/karte';
import { entpacke, packe } from '../src/speicher';
import { laufe, mast, reich } from './hilfe';

const mit = (id: PlanetId, ...forschung: string[]) => { const f = mast(reich(new Fabrik(id))); for (const k of forschung) f.forschung[k] = 1; f.neueWerte(); return f; };
/** Baut an der ersten Stelle, die geht. */
const irgendwo = (f: Fabrik, typ: Typ) => {
  for (let y = 0; y < 28; y++) for (let x = 0; x < 44; x++) { const g = f.baue(typ, x, y); if (g) return g; }
  throw new Error(`${typ}: ${f.hindernis(typ, 20, 11)}`);
};
const MITTAG = TAG_SEKUNDEN * 0.15, NACHT = TAG_SEKUNDEN * 0.65;

describe('Kraftwerke hinter dem Sternentor', () => {
  it('Bioreaktor und Pilzfarm liefern nachts mehr', () => {
    const f = mit('pilz', 'pilzfarm'), g = irgendwo(f, 'bio');
    irgendwo(f, 'pilzfarm');
    const bei = (zeit: number) => { f.zeit = zeit; g.eingang.eis = 3; f.schritt(0.01); return [f.strom.je.bio, f.strom.je.pilzfarm]; };
    expect(bei(MITTAG)).toEqual([4, 4]);
    expect(bei(NACHT)).toEqual([8, 16]);
  });
  it('Resonatoren stützen sich gegenseitig', () => {
    const f = mit('kristall'); irgendwo(f, 'resonator'); f.schritt(0.01);
    expect(f.strom.je.resonator).toBeCloseTo(4);
    irgendwo(f, 'resonator'); f.schritt(0.01);
    expect(f.strom.je.resonator).toBeCloseTo(8.8);
  });
  it('Gewitter vervielfacht Blitzfänger und Sturmturbine, jede zweite Nacht', () => {
    const f = mit('sturm', 'sturmturbine'); irgendwo(f, 'blitz'); irgendwo(f, 'sturmturbine');
    const bei = (zeit: number) => { f.zeit = zeit; f.schritt(0.01); return [f.strom.je.blitz, f.strom.je.sturmturbine]; };
    expect(bei(MITTAG)).toEqual([3, 12]);
    expect(bei(TAG_SEKUNDEN * 0.5)).toEqual([15, 36]);
    expect(bei(TAG_SEKUNDEN * 1.5)).toEqual([3, 12]);
    f.forschung.sturmrufer = 1; f.neueWerte();
    expect(bei(TAG_SEKUNDEN * 1.5)).toEqual([15, 36]);
  });
  it('Resonanzwelle treibt alle Maschinen an', () => {
    const f = mit('kristall'); irgendwo(f, 'resonator');
    const g = irgendwo(f, 'mine');
    const tempo = (zeit: number) => { f.zeit = zeit; f.schritt(0.01); return f.tempoVon(g); };
    expect(tempo(100) / tempo(20)).toBeCloseTo(1.5);
  });
  it('Plasmawerk, Nullpunkt- und Antimateriereaktor', () => {
    const f = mit('ruinen', 'nullpunkt', 'antimaterie');
    irgendwo(f, 'plasma').eingang.eis = 2; irgendwo(f, 'nullpunkt'); irgendwo(f, 'antimaterie').eingang.kern = 1;
    f.schritt(0.01);
    expect([f.strom.je.plasma, f.strom.je.nullpunkt, f.strom.je.antimaterie]).toEqual([6, 60, 150]);
  });
});

describe('Maschinen hinter dem Sternentor', () => {
  it.each([['pilz', 'brutkammer', 1, 2], ['kristall', 'prismenschmelze', 1, 1], ['sturm', 'lichtbogen', 1, 1], ['ruinen', 'replikator', 3, null]] as const)('%s: %s', (id, typ, barren, stoff) => {
    const f = mit(id, typ, 'nullpunkt', 'heisserboden'), g = irgendwo(f, typ);
    g.eingang.erz = 1; laufe(f, 6);
    expect(g.ausgang).toEqual(Array(barren).fill('barren'));
    if (stoff === null) return;
    g.ausgang = []; g.eingang.roh = 1; laufe(f, 6);
    expect(g.ausgang).toEqual(Array(stoff).fill('stoff'));
  });
  it.each([['pilz', 'moorpumpe'], ['kristall', 'kluftbagger'], ['sturm', 'quecksilberpumpe'], ['ruinen', 'nanopumpe']] as const)('%s: %s steht nur auf dem gesperrten Gelände und fördert Erz', (id, typ) => {
    const f = mit(id, typ);
    expect(f.hindernis(typ, 20, 11)).toMatch(PLANETEN[id].weg);
    const g = irgendwo(f, typ); laufe(f, 3);
    expect(g.ausgang[0]).toBe('erz');
  });
  it('Rohrfabrik ersetzt sechs Montagewerke, Sternenschmiede fünf Teilewerke', () => {
    const f = mit('pilz', 'rohrfabrik', 'schmiede'), a = irgendwo(f, 'rohrfabrik'), b = irgendwo(f, 'montage'), c = irgendwo(f, 'schmiede'), d = irgendwo(f, 'teilewerk');
    for (const g of [a, b]) Object.assign(g.eingang, { stoff: 2, barren: 1 });
    for (const g of [c, d]) g.eingang.barren = 2;
    f.schritt(0.1); f.schritt(0.1);
    expect(a.fortschritt / b.fortschritt).toBeCloseTo(6);
    expect(c.fortschritt / d.fortschritt).toBeCloseTo(5);
  });
  it('Großmast reicht 18 Felder weit und verbindet sich mit kleinen Masten', () => {
    const f = reich(new Fabrik('eis')); f.forschung.grossmast = 1;
    const m = f.setze('grossmast', 22, 11), w = f.setze('wind', 39, 11), k = f.setze('mast', 22, 36);
    expect(f.netzVon(w)).toBe(f.netzVon(m));
    expect(f.netzVon(k)).toBe(f.netzVon(m));
    expect(f.verbunden(k, { x: 22, y: 63 })).toBe(false);
  });
  it('große Gebäude belegen neun Felder und überstehen das Laden', () => {
    const f = mit('kristall', 'schmiede', 'katapult'), g = f.baue('katapult', 20, 10)!, s = f.baue('schmiede', 24, 9) ?? expect.fail(f.hindernis('schmiede', 24, 9)!);
    expect([f.bei(22, 12), f.bei(23, 12)]).toEqual([g, undefined]);
    f.stelleUm(s, 'lichtsegel'); g.eingang.lichtsegel = 3;
    const n = entpacke(packe(f), 'kristall')!;
    expect(packe(n)).toBe(packe(f));
    expect(n.bei(26, 11)!.wahl).toBe('lichtsegel');
  });
});

describe('Sternenast', () => {
  it('öffnet sich erst hinter dem ersten Tor', () => {
    const f = mit('eis'); f.setze('labor', 20, 11);
    expect(f.forschungsHindernis(0, 4)).toMatch(/Sternentor/);
    f.anderer.system = 2;
    expect(f.forschungsHindernis(0, 4)).toBeNull();
  });
  it('jedes erforschbare Gebäude steht in genau einem Baum und ist dort baubar', () => {
    for (const id of HUELLWELTEN) for (const reihe of baum(id)) for (const v of reihe) if (v.text.startsWith('Neues Gebäude')) {
      expect(Object.hasOwn(GEBAEUDE, v.key), v.key).toBe(true);
      expect(new Fabrik(id).gibtEs(v.key as Typ), `${id} ${v.key}`).toBe(true);
    }
  });
  it('die Boni der neuen Kerne wirken', () => {
    const a = berechneWerte('eis', {}, {}), b = berechneWerte('eis', {}, {}, { pilz: 1, kristall: 1, sturm: 1, ruinen: 1 });
    expect([b.montage / a.montage, b.mine.erz / a.mine.erz, b.band / a.band, b.kosten / a.kosten].map((n) => +n.toFixed(2))).toEqual([1.2, 1.2, 1.2, 0.85]);
  });
});

it.each(HUELLWELTEN)('%s hat überall Vorkommen in erreichbarer Nähe', (id) => {
  const k = new Fabrik(id, 2).karte, da = new Set<string>();
  for (let y = NORD; y < SUED; y++) for (let x = 0; x < 300; x++) { const e = k.erz(x, y); if (e) da.add(e); }
  expect([...da].sort()).toEqual(['eigen', 'erz', 'roh']);
});
