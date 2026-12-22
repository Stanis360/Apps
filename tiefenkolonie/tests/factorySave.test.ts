import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, type Dir } from '../src/logic/factory';
import { serialize, deserialize, loadSave, writeSave, clearSave, SAVE_KEY, SAVE_VERSION } from '../src/logic/factorySave';

const chain = () => {
  const f = new Factory(createBaseMap());
  f.place('mine', 22, 9, 0);
  for (let x = 24; x <= 28; x++) f.place('band', x, 9, 0 as Dir);
  f.place('schmelze', 29, 9, 0);
  f.place('band', 31, 9, 0);
  f.place('band', 32, 9, 0);
  f.place('lager', 33, 9, 0);
  return f;
};

class MemStorage {
  data = new Map<string, string>();
  failWrite = false;
  getItem(k: string) { return this.data.get(k) ?? null; }
  setItem(k: string, v: string) { if (this.failWrite) throw new Error('voll'); this.data.set(k, v); }
  removeItem(k: string) { this.data.delete(k); }
}
const asStorage = (m: MemStorage) => m as unknown as Storage;

describe('Spielstand', () => {
  it('Speichern und Laden ergibt dieselbe Fabrik, die gleich weiterläuft', () => {
    const f = chain();
    for (let i = 0; i < 300; i++) f.tick();
    const data = JSON.parse(JSON.stringify(serialize(f)));
    expect(data.v).toBe(SAVE_VERSION);
    const g = deserialize(createBaseMap(), data)!;
    expect(g).not.toBeNull();
    expect(g.stock).toEqual(f.stock);
    expect(g.tickCount).toBe(f.tickCount);
    const shape = (x: Factory) => x.all().map((b) => [b.kind, b.x, b.y, b.dir, b.slot?.item ?? null, b.inBuf.length, b.outBuf.length, b.progress]);
    expect(shape(g)).toEqual(shape(f));
    for (let i = 0; i < 300; i++) { f.tick(); g.tick(); }
    expect(g.stock).toEqual(f.stock);
    expect(shape(g)).toEqual(shape(f));
  });

  it('geladene Fabrik lässt sich weiter bebauen und abreißen', () => {
    const g = deserialize(createBaseMap(), serialize(chain()))!;
    expect(g.place('band', 5, 5, 0).ok).toBe(true);
    expect(g.place('band', 24, 9, 0)).toEqual({ ok: false, reason: 'belegt' });
    expect(g.remove(32, 20)).toBe(false);
  });

  it('falsche, alte oder kaputte Daten ergeben null', () => {
    const map = createBaseMap();
    const good = serialize(chain());
    expect(deserialize(map, { ...good, v: 99 })).toBeNull();
    expect(deserialize(map, null)).toBeNull();
    expect(deserialize(map, 'kaputt')).toBeNull();
    expect(deserialize(map, { ...good, stock: { eisenbarren: 'viel' } })).toBeNull();
    expect(deserialize(map, { ...good, buildings: [...good.buildings, { ...good.buildings[2], x: 70 }] })).toBeNull();
    expect(deserialize(map, { ...good, buildings: [...good.buildings, { ...good.buildings[2] }] })).toBeNull(); // überlappt
    expect(deserialize(map, { ...good, buildings: [{ ...good.buildings[2], kind: 'rakete' }] })).toBeNull();
    expect(deserialize(map, { ...good, buildings: good.buildings.filter((b) => b.kind !== 'aufzug') })).toBeNull();
  });

  it('Browser-Speicher: schreiben, lesen, löschen', () => {
    const m = new MemStorage();
    writeSave(asStorage(m), chain());
    expect(m.data.has(SAVE_KEY)).toBe(true);
    const g = deserialize(createBaseMap(), loadSave(asStorage(m)));
    expect(g?.all().length).toBe(chain().all().length);
    clearSave(asStorage(m));
    expect(loadSave(asStorage(m))).toBeNull();
  });

  it('kaputtes JSON im Speicher ergibt null', () => {
    const m = new MemStorage();
    m.data.set(SAVE_KEY, '{kaputt');
    expect(loadSave(asStorage(m))).toBeNull();
  });

  it('ohne Speicher oder wenn Schreiben scheitert: kein Fehler', () => {
    expect(() => writeSave(null, chain())).not.toThrow();
    expect(loadSave(null)).toBeNull();
    expect(() => clearSave(null)).not.toThrow();
    const m = new MemStorage();
    m.failWrite = true;
    expect(() => writeSave(asStorage(m), chain())).not.toThrow();
  });
});

describe('Spielstand Version 2', () => {
  it('Stufen und Töpfe bleiben erhalten', () => {
    const f = chain();
    f.tiers = { waffe: 3, ruestung: 2 };
    f.pots = { waffe: 4, ruestung: 7 };
    f.stock.waffenteil = 9;
    const g = deserialize(createBaseMap(), JSON.parse(JSON.stringify(serialize(f))))!;
    expect(g.tiers).toEqual({ waffe: 3, ruestung: 2 });
    expect(g.pots).toEqual({ waffe: 4, ruestung: 7 });
    expect(g.stock.waffenteil).toBe(9);
  });
  it('alter Spielstand (Version 1) wird übernommen', () => {
    const v2 = serialize(chain());
    const { tiers: _t, pots: _p, ...rest } = v2;
    const { waffenteil: _w, ...stock } = v2.stock;
    const v1 = { ...rest, v: 1, stock };
    const g = deserialize(createBaseMap(), v1)!;
    expect(g).not.toBeNull();
    expect(g.tiers).toEqual({ waffe: 1, ruestung: 1 });
    expect(g.pots).toEqual({ waffe: 0, ruestung: 0 });
    expect(g.stock.waffenteil).toBe(0);
    expect(g.all().length).toBe(chain().all().length);
  });
  it('Leuchterz wird gespeichert, alter v2-Stand lädt mit 0', () => {
    const f = chain();
    f.stock.leuchterz = 6;
    const data = JSON.parse(JSON.stringify(serialize(f)));
    expect(data.v).toBe(12);
    expect(SAVE_VERSION).toBe(12);
    expect(deserialize(createBaseMap(), data)!.stock.leuchterz).toBe(6);
    const { leuchterz: _l, ...stock2 } = data.stock;
    const v2 = { ...data, v: 2, stock: stock2 };
    const g = deserialize(createBaseMap(), v2)!;
    expect(g).not.toBeNull();
    expect(g.stock.leuchterz).toBe(0);
    expect(g.tiers).toEqual(f.tiers);
  });
  it('ungültiges Leuchterz wird abgelehnt', () => {
    const data = JSON.parse(JSON.stringify(serialize(chain())));
    expect(deserialize(createBaseMap(), { ...data, stock: { ...data.stock, leuchterz: -1 } })).toBeNull();
    expect(deserialize(createBaseMap(), { ...data, stock: { ...data.stock, leuchterz: 'x' } })).toBeNull();
    const { leuchterz: _l, ...noGlow } = data.stock;
    expect(deserialize(createBaseMap(), { ...data, stock: noGlow })).toBeNull();
  });
  it('Topf über den Kosten oder überfüllte Puffer werden abgelehnt', () => {
    const map = createBaseMap();
    const good = serialize(chain());
    expect(deserialize(map, { ...good, pots: { waffe: 11, ruestung: 0 } })).toBeNull(); // Stufe 1 braucht 10 Teile
    expect(deserialize(map, { ...good, pots: { waffe: 10, ruestung: 15 } })).not.toBeNull();
    const full = { ...good, buildings: good.buildings.map((b) => (b.kind === 'schmelze' ? { ...b, outBuf: Array(11).fill('eisenbarren') } : b)) };
    expect(deserialize(map, full)).toBeNull();
    const fullIn = { ...good, buildings: good.buildings.map((b) => (b.kind === 'schmelze' ? { ...b, inBuf: Array(11).fill('eisenerz') } : b)) };
    expect(deserialize(map, fullIn)).toBeNull();
  });
  it('Glutstein wird gespeichert; Stände bis Version 8 laden mit 0', () => {
    const map = createBaseMap(), f = chain();
    f.stock.glutstein = 12;
    const save = JSON.parse(JSON.stringify(serialize(f)));
    expect(deserialize(map, save)!.stock.glutstein).toBe(12);
    delete save.stock.glutstein;
    expect(deserialize(map, save)).toBeNull();
    expect(deserialize(map, { ...save, v: 8 })!.stock.glutstein).toBe(0);
  });
  it('ungültige Stufen oder Töpfe ergeben null', () => {
    const map = createBaseMap();
    const good = serialize(chain());
    expect(deserialize(map, { ...good, tiers: { waffe: 0, ruestung: 1 } })).toBeNull();
    expect(deserialize(map, { ...good, tiers: { waffe: 1, ruestung: 10 } })).toBeNull();
    expect(deserialize(map, { ...good, pots: { waffe: -1, ruestung: 0 } })).toBeNull();
    expect(deserialize(map, { ...good, tiers: undefined })).toBeNull();
  });
  it('Schmelze-Eingang mit Barren im Spielstand wird abgelehnt', () => {
    const map = createBaseMap();
    const good = serialize(chain());
    const bad = { ...good, buildings: good.buildings.map((b) => (b.kind === 'schmelze' ? { ...b, inBuf: ['eisenbarren'] } : b)) };
    expect(deserialize(map, bad)).toBeNull();
  });
});
