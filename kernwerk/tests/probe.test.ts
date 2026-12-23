import { expect, test } from 'vitest';
import { HUELLWELTEN } from '../src/daten';
import { probeflug } from '../src/probe';

test('Probeflug: alle neuen Planeten stehen offen, mit Strom und schießendem Katapult', () => {
  const r = probeflug();
  expect(r.system).toBe(2);
  expect(r.aktiv.id).toBe(HUELLWELTEN[0]);
  for (const id of HUELLWELTEN) {
    const f = r.auf(id, 2)!;
    // Kapsel, Großmast, vier eigene Gebäude und die Sternengebäude haben alle Platz gefunden.
    expect(f.gebaeude.filter((g) => !['kapsel', 'mast'].includes(g.typ)).length, id).toBe(11);
    expect(f.ohneNetz.length, id).toBe(0);
  }
  for (let i = 0; i < 60 * 30; i++) r.schritt(1 / 60);
  for (const id of HUELLWELTEN) expect(r.auf(id, 2)!.strom.angebot, id).toBeGreaterThan(20);
  expect(r.tor * 1000 + r.geladen).toBeGreaterThan(6000);
});
