import { Fabrik } from '../src/fabrik';
import { entpacke, packe } from '../src/speicher';
import type { Typ } from '../src/daten';
import { bauer, laufe, reich } from './hilfe';

function beispiel() {
  const f = reich(new Fabrik('eis'));
  const b = bauer(f);
  b.setz('mine', 12, 19); b.band([13, 19], [18, 19]); b.setz('schmelze', 18, 19); b.band([19, 19], [23, 19]);
  f.tiefe = 7;
  laufe(f, 40);
  return f;
}

it('Laden ergibt denselben Stand und läuft gleich weiter', () => {
  const a = beispiel(), b = entpacke(packe(a), 'eis')!;
  expect(packe(b)).toBe(packe(a));
  laufe(a, 60); laufe(b, 60);
  expect(b.lager).toEqual(a.lager);
});

it('kaputte oder fremde Daten ergeben null', () => {
  const gut = packe(beispiel());
  const mit = (aendere: (d: any) => void) => { const d = JSON.parse(gut); aendere(d); return JSON.stringify(d); };
  for (const t of [
    null, '', '{', 'null', '[]', gut.slice(0, 200),
    mit((d) => { d.version = 99; }), mit((d) => { d.lager.barren = null; }), mit((d) => { d.tiefe = 999; }),
    mit((d) => { d.gebaeude[0].typ = 'toString'; }), mit((d) => { d.gebaeude[0].x = 500; }), mit((d) => { d.gebaeude.push(d.gebaeude[0]); }),
    mit((d) => { d.gebaeude[0].x = 20; d.gebaeude[0].y = 3; }),
  ]) expect(entpacke(t, 'eis')).toBeNull();
  expect(entpacke(gut, 'lava')).toBeNull();
});

it('Fabriken aus der Zeit ohne Strommasten bekommen beim Laden ein gemeinsames Netz geschenkt', () => {
  const f = reich(new Fabrik('eis'));
  f.forschung.akku = 1; f.neueWerte();
  for (const [t, x, y] of [['wind', 1, 1], ['wind', 42, 26], ['montage', 20, 12], ['akku', 30, 3], ['labor', 2, 24], ['mine', 12, 19]] as [Typ, number, number][]) f.baue(t, x, y) ?? expect.fail(`${t} ${f.hindernis(t, x, y)}`);
  f.gebaeude.find((g) => g.typ === 'akku')!.ladung = 50;
  const alt = JSON.parse(packe(f));
  delete alt.masten;
  for (const g of alt.gebaeude) delete g.ladung;
  const g = entpacke(JSON.stringify(alt), 'eis')!, m = g.gebaeude.filter((k) => k.typ === 'mast');
  expect(g.ohneNetz).toEqual([]);
  expect(new Set(m.map((k) => g.netzVon(k))).size).toBe(1);
  expect(m.length).toBeLessThan(10);
  expect([g.lager.barren, g.ladung]).toEqual([f.lager.barren, 50]);
  g.schritt(0.1);
  expect(g.strom.angebot).toBe(1);
  // Beim nächsten Laden kommen keine weiteren dazu, auch wenn ein Mast fehlt.
  g.reisseAb(m[0]);
  expect(entpacke(packe(g), 'eis')!.anzahl('mast')).toBe(m.length - 1);
});
