import { PLANETEN, PLANET_IDS, GEBAEUDE, ROHRE } from '../src/daten';
import type { PlanetId, Typ } from '../src/daten';
import { Fabrik } from '../src/fabrik';
import { STERNAST, FESTE, baum, festeErforscht, forschungsKosten } from '../src/forschung';
import { pruefeMeilensteine } from '../src/meilensteine';
import { naechstesZiel } from '../src/ziele';
import { bauer } from './hilfe';

type Bau = [Typ, number, number] | ['weg', ...[number, number][]];

/** Fester Bauplan, wie ihn ein ruhiger Spieler bauen würde: Er baut immer das nächste Stück, sobald er es bezahlen kann. */
const plan = (id: PlanetId): Bau[] => [
  ['mine', 12, 19], ['weg', [13, 19], [18, 19]], ['schmelze', 18, 19], ['weg', [19, 19], [23, 19]],
  ['mine', 13, 18], ['mast', 17, 16], ['wind', 19, 15], ['wind', 20, 15], ['mine', 15, 18], ['mine', 14, 20], ['mine', 16, 20], ['wind', 21, 15], ['wind', 22, 15],
  // Folie oder Faser in die Kapsel
  ['mast', 29, 18], ['weg', [34, 20], [30, 20]], ['mine', 35, 20], ['schmelze', 30, 20], ['weg', [29, 20], [24, 20]], ['mine', 33, 21], ['mine', 34, 21],
  // Rohrfabrik
  ['mast', 14, 7], ['mast', 8, 9], ['mine', 3, 6], ['weg', [4, 6], [9, 6]], ['schmelze', 9, 6], ['weg', [10, 6], [17, 6], [17, 8]], ['mine', 4, 5],
  ['mine', 3, 13], ['weg', [4, 13], [9, 13]], ['schmelze', 9, 13], ['weg', [10, 13], [17, 13], [17, 9]], ['mine', 4, 12], ['mine', 5, 12], ['mine', 5, 14],
  ['montage', 17, 8], ['weg', [19, 8], [24, 8]],
  ['wind', 11, 3], ['wind', 12, 3], ['wind', 13, 3], ['wind', 14, 3], ['mast', 26, 12], ['bohrer', 24, 8],
  ...(PLANETEN[id].eigenIst === 'ware'
    ? ([['mine', 31, 15], ['weg', [30, 15], [27, 15]], [PLANETEN[id].eigen, 25, 15], ['mine', 29, 14]] as Bau[])
    : ([[PLANETEN[id].eigen, 25, 15], [PLANETEN[id].eigen, 29, 13]] as Bau[])),
  ['kraft', 27, 8], ['kraft', 27, 10], ['kraft', 30, 8],
];

/** Wie ein Spieler, der nach dem Bauplan nur noch forscht: immer die billigste mögliche Forschung, Proben nach Bedarf. */
function forsche(f: Fabrik) {
  if (f.forscht || !f.anzahl('labor')) return;
  const frei = baum(f.id).slice(0, 11).flatMap((reihe, r) => reihe.slice(0, STERNAST).map((v, a) => ({ v, r, a }))).filter(({ v, r, a }) => !f.forschung[v.key] && !f.forschungsHindernis(r, a)?.startsWith('Braucht'));
  if (frei.length && !f.erforsche(frei[0].r, frei[0].a)) {
    const k = forschungsKosten(f.id, f.forschung, frei[0].r, frei[0].a), d = f.gebaeude.find((g) => g.typ === 'bohrer');
    for (const p of ['probe1', 'probe2'] as const) if (d && (k[p] ?? 0) > f.lager[p]) f.stelleUm(d, p);
  }
}

it.each(PLANET_IDS)('%s lässt sich bis zum Kern durchspielen', (id) => {
  const f = new Fabrik(id);
  const b = bauer(f);
  const offen = plan(id);
  const ziele: string[] = [];
  const preis = (s: Bau) => (s[0] === 'weg' ? 25 : GEBAEUDE[s[0]].barren);
  let warte = 0;
  const dt = 1 / 20;
  while (f.tiefe < ROHRE && f.zeit < 3 * 3600) {
    f.schritt(dt);
    // Ein Mensch braucht für jedes Stück ein paar Sekunden.
    warte -= dt;
    if (offen.length && warte <= 0 && f.lager.barren >= preis(offen[0]) && f.lager.stoff >= (offen[0][0] === 'weg' ? 0 : GEBAEUDE[offen[0][0] as Typ].stoff)) {
      const s = offen.shift()!;
      if (s[0] === 'weg') b.band(...(s.slice(1) as [number, number][]));
      else b.setz(s[0] as Typ, s[1] as number, s[2] as number);
      warte = 8;
    }
    const z = naechstesZiel(f);
    if (z !== ziele[ziele.length - 1]) ziele.push(z);
  }
  console.log(PLANETEN[id].name, 'Kern nach', (f.zeit / 60).toFixed(1), 'min; offen', offen.length, '\n' + ziele.slice(0, 12).join('\n'));
  expect(f.tiefe).toBe(ROHRE);
  expect(f.zeit / 60).toBeGreaterThan(25);
  expect(f.zeit / 60).toBeLessThan(75);
  expect(naechstesZiel(f)).toMatch(/Kern liefert/);
  // Danach reicht dieselbe kleine Fabrik samt einem Labor, um alle festen Forschungen abzuschließen.
  for (let t = 0; f.anzahl('labor') < 1 && t < 600; t += dt) { f.schritt(dt); if (f.kannBauen('labor', 20, 1)) f.baue('labor', 20, 1); }
  f.setze('mast', 19, 4);
  expect(f.ohneNetz).toEqual([]);
  const kern = f.zeit;
  while (festeErforscht(id, f.forschung) < FESTE && f.zeit < kern + 6 * 3600) { f.schritt(dt); forsche(f); pruefeMeilensteine(f); }
  console.log(PLANETEN[id].name, 'alle Forschungen nach weiteren', ((f.zeit - kern) / 60).toFixed(0), 'min');
  expect(festeErforscht(id, f.forschung)).toBe(FESTE);
}, 60000);
