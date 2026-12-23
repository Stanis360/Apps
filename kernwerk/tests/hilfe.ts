import { Fabrik } from '../src/fabrik';
import type { Richtung } from '../src/fabrik';
import { dreheFeld } from '../src/karte';
import type { Typ } from '../src/daten';
import { GEBAEUDE } from '../src/daten';

export const laufe = (f: Fabrik, sekunden: number, dt = 1 / 30) => { for (let t = 0; t < sekunden; t += dt) f.schritt(dt); };
export const reich = (f: Fabrik) => { f.lager.barren = 5000; f.lager.stoff = 5000; return f; };

/** Ein einziger Mast in der Ecke, der die ganze Karte versorgt. Für Tests, in denen es nicht um Masten geht. */
export const mast = (f: Fabrik) => { f.mastWeite = 99; f.setze('mast', 0, 0); return f; };

/** Baut in den Koordinaten des Eisplaneten; auf den anderen Planeten liegt der Grundriss gedreht oder gespiegelt. */
export function bauer(f: Fabrik) {
  return {
    setz(typ: Typ, x: number, y: number) {
      const [a, b] = dreheFeld(f.id, x, y, GEBAEUDE[typ].groesse, f.system);
      const g = f.baue(typ, a, b);
      if (!g) throw new Error(`${typ} ${x},${y}: ${f.hindernis(typ, a, b)}`);
      return g;
    },
    /** Zieht ein Band über die Eckpunkte; das letzte Feld ist das Ziel und wird nicht bebaut. */
    band(...ecken: [number, number][]) {
      const weg: [number, number][] = [ecken[0]];
      for (const [zx, zy] of ecken.slice(1)) {
        let [x, y] = weg[weg.length - 1];
        while (x !== zx || y !== zy) { x += Math.sign(zx - x); y += x === zx ? Math.sign(zy - y) : 0; weg.push([x, y]); }
      }
      for (let i = 0; i < weg.length - 1; i++) {
        const [a, b] = dreheFeld(f.id, ...weg[i], 1, f.system), [c, d] = dreheFeld(f.id, ...weg[i + 1], 1, f.system);
        const r = (c > a ? 1 : c < a ? 3 : d > b ? 2 : 0) as Richtung;
        if (!f.baue('band', a, b, r)) throw new Error(`band ${weg[i]}: ${f.hindernis('band', a, b)}`);
      }
      return weg.length - 1;
    },
  };
}
