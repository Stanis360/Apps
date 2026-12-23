import { Fabrik } from '../src/fabrik';
import { feld } from '../src/karte';
import { Trupp } from '../src/roboter';
import { reich } from './hilfe';

describe('Wartungsroboter', () => {
  it('kommen erst mit einigen Maschinen und fahren nie durch Gebäude, Felsen oder den Fluss', () => {
    const f = reich(new Fabrik('eis')), felsen = new Set<number>();
    let n = 7;
    const zufall = () => (n = (n * 16807) % 2147483647) / 2147483647;
    const t = new Trupp(f, felsen, zufall);
    t.takt(0.1);
    expect(t.alle.length).toBe(0);
    for (let y = 6; y < 20; y += 3) for (let x = 12; x < 32; x += 4) if (f.kannBauen('laterne', x, y)) f.baue('laterne', x, y);
    for (let x = 14; x < 30; x++) if (f.kannBauen('band', x, 10)) f.baue('band', x, 10, 1);
    for (let y = 0; y < 28; y += 5) for (let x = 1; x < 44; x += 5) felsen.add(feld(x, y));
    const orte = new Set<number>();
    for (let u = 0; u < 200; u += 0.05) {
      t.takt(u);
      for (const r of t.alle) {
        const a = Math.floor(r.x), b = Math.floor(r.y), g = f.bei(a, b);
        orte.add(feld(a, b));
        expect(!g || g.typ === 'band').toBe(true);
        expect(f.gesperrt(a, b) || felsen.has(feld(a, b))).toBe(false);
      }
    }
    expect(t.alle.length).toBeGreaterThan(1);
    expect(orte.size).toBeGreaterThan(20);
  });
});
