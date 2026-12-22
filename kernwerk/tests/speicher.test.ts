import { Fabrik } from '../src/fabrik';
import { entpacke, packe } from '../src/speicher';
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
