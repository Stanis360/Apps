import { HUELLWELTEN, TORWELTEN } from './daten';
import type { PlanetId, Typ } from './daten';
import { Fabrik, POSTEN } from './fabrik';
import { ENDLOS, baum } from './forschung';
import { BREITE } from './karte';
import { MEILENSTEINE } from './meilensteine';
import { Reise } from './reise';

/** Was auf jedem neuen Planeten schon steht. Der erste Empfänger liefert den Strom dafür. */
const VORHANDEN: Partial<Record<PlanetId, Typ[]>> = {
  pilz: ['bio', 'brutkammer', 'pilzfarm', 'moorpumpe'], kristall: ['resonator', 'prismenschmelze', 'prismenturm', 'kluftbagger'],
  sturm: ['blitz', 'lichtbogen', 'sturmturbine', 'quecksilberpumpe'], ruinen: ['plasma', 'replikator', 'nullpunkt', 'nanopumpe'],
};
const STERNE: Typ[] = ['empfaenger', 'katapult', 'schmiede', 'rohrfabrik', 'antimaterie', 'empfaenger'];

/** Freies Feld für ein Gebäude, so nah wie möglich an der Kapsel und mit etwas Luft zu den Nachbarn. */
function platz(f: Fabrik, typ: Typ): [number, number] | null {
  const [kx, ky] = f.karte.kapsel, eng = f.gebaeude.filter((g) => g.typ !== 'grossmast');
  for (let r = 4; r < 40; r++) for (let y = ky - Math.min(r, 14); y <= ky + Math.min(r, 14); y++) for (let x = kx - r; x <= kx + r; x++) {
    if (Math.max(Math.abs(x - kx), Math.abs(y - ky)) !== r) continue;
    const X = (x + BREITE) % BREITE;
    if (f.kannBauen(typ, X, y) && !eng.some((g) => Math.abs(g.x - X) < 4 && Math.abs(g.y - y) < 4)) return [X, y];
  }
  return null;
}

/** Eine eigene Reise zum Ausprobieren: gleich hinter dem Sternentor, alles erforscht, volle Lager, ein Drittel der Hülle steht. */
export function probeflug(): Reise {
  const voll = (id: PlanetId, system: number) => {
    const f = new Fabrik(id, system);
    for (const p of POSTEN) f.lager[p] = 5000;
    baum(id).slice(0, ENDLOS).forEach((reihe) => reihe.forEach((v) => { f.forschung[v.key] = 1; }));
    for (const m of MEILENSTEINE) f.meilen[m.key] = true;
    f.kernZeit = 1;
    f.neueWerte();
    return f;
  };
  const neue = HUELLWELTEN.map((id) => voll(id, 2));
  const r = new Reise(neue[0], [...TORWELTEN.map((id) => voll(id, 1)), ...neue.slice(1)]);
  r.system = 2;
  r.tor = 6;
  r.gleicheAb();
  for (const f of neue) {
    for (const t of ['grossmast' as const, ...VORHANDEN[f.id]!, ...STERNE]) { const p = platz(f, t); if (p) f.baue(t, p[0], p[1]); }
    f.versorge();
  }
  return r;
}
