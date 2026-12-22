import { describe, it, expect } from 'vitest';
import { createBaseMap, oreAt, ZONES } from '../src/logic/baseMap';
import { Factory, PRODUCERS, START_STOCK, storageCap, MAX_STORAGE_TIER, type Dir, type Stock, type StockItem } from '../src/logic/factory';
import { deserialize, serialize } from '../src/logic/factorySave';
import { applyModules, MAX_MODULE, MODULE_IDS, moduleCost, slotCost, startCards } from '../src/logic/modules';
import { FAME_STEP, GOODS, isOrder, makeOrder, orderGain } from '../src/logic/orders';
import { FactoryHost } from '../src/logic/factoryHost';
import { baseStats, CLASSES } from '../src/logic/stats';

const rich = (extra: Partial<Stock> = {}) => new Factory(createBaseMap(), { ...START_STOCK, eisenbarren: 5000, kupferbarren: 5000, stahl: 5000, titanbarren: 100, ...extra });
const line = (f: Factory, x0: number, x1: number, y: number, dir: Dir = 0) => {
  for (let x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) expect(f.place('band', x, y, dir).ok).toBe(true);
};
const run = (f: Factory, n: number) => { for (let i = 0; i < n; i++) f.tick(); };
const reload = (f: Factory) => deserialize(createBaseMap(), JSON.parse(JSON.stringify(serialize(f))));

describe('neue Erze', () => {
  it('Titan liegt in Nordost, Quarz in Südwest, je 36 Felder ganz im Gebiet', () => {
    const m = createBaseMap();
    for (const [id, ore] of [['nordost', 'titan'], ['suedwest', 'quarz']] as const) {
      const z = ZONES.find((q) => q.id === id)!;
      let n = 0;
      for (let y = z.rect.y; y < z.rect.y + z.rect.h; y++) for (let x = z.rect.x; x < z.rect.x + z.rect.w; x++) if (oreAt(m, x, y) === ore) n++;
      expect(n).toBe(36);
      expect(m.ore.filter((o) => o === ore).length).toBe(36);
      expect(z.content).toBe(ore);
    }
  });
  it('Mine und Schmelze machen daraus Titanbarren und Glas', () => {
    const f = rich({ titanbarren: 0 });
    f.unlocked.add('nordost').add('suedwest');
    for (const [x, y] of [[73, -11], [-15, 45]]) {
      expect(f.place('mine', x, y, 0).ok).toBe(true);
      line(f, x + 2, x + 3, y);
      f.place('schmelze', x + 4, y, 0);
      line(f, x + 6, x + 6, y);
      f.place('lager', x + 7, y, 0);
    }
    run(f, 400);
    expect(f.stock.titanbarren).toBeGreaterThan(5);
    expect(f.stock.glas).toBeGreaterThan(5);
  });
});

describe('neue Maschinen', () => {
  it.each(['elektronikwerk', 'legierungsofen'] as const)('%s verarbeitet sein Rezept, nimmt nichts Fremdes und lädt gleich weiter', (kind) => {
    const f = rich();
    const id = f.place(kind, 10, 10, 0).id!;
    line(f, 12, 13, 10);
    f.place('lager', 14, 10, 0);
    line(f, 9, 9, 10);
    const b = f.all().find((q) => q.id === id)!, { recipe, out, ticks } = PRODUCERS[kind];
    f.putOnBelt(9, 10, 'eisenerz');
    run(f, 20);
    expect(f.at(9, 10)!.slot?.item).toBe('eisenerz');
    for (const [item, n] of Object.entries(recipe)) for (let i = 0; i < n * 2; i++) b.inBuf.push(item as never);
    const before = f.stock[out];
    run(f, ticks);
    const g = reload(f)!;
    expect(g).not.toBeNull();
    for (const q of [f, g]) {
      run(q, ticks + 30);
      expect(q.stock[out]).toBe(before + 2);
      expect(q.at(10, 10)!.inBuf).toEqual([]);
    }
  });
  it('nehmen Leuchtkerne auf', () => {
    const f = rich({ leuchterz: 10 });
    f.place('elektronikwerk', 10, 10, 0);
    expect(f.addCore(10, 10).ok).toBe(true);
    expect(reload(f)!.at(10, 10)!.core).toBe(1);
  });
});

describe('Teiler', () => {
  /** Zulauf von links, bis zu drei Abläufe in je ein Lager. */
  const setup = (up: boolean, right: boolean, down: boolean) => {
    const f = rich();
    line(f, 5, 9, 10);
    f.place('teiler', 10, 10, 0);
    if (right) line(f, 11, 13, 10);
    if (up) for (let y = 7; y < 10; y++) f.place('band', 10, y, 3);
    if (down) for (let y = 11; y < 14; y++) f.place('band', 10, y, 1);
    return f;
  };
  const pump = (f: Factory, ticks: number, ends: [number, number][]) => {
    const got = ends.map(() => 0);
    for (let i = 0; i < ticks; i++) {
      f.putOnBelt(5, 10, 'eisenerz', 0);
      f.tick();
      ends.forEach(([x, y], k) => { const b = f.at(x, y)!; if (b.slot && b.slot.age >= f.beltTicks) { b.slot = null; got[k]++; } });
    }
    return got;
  };
  it('verteilt gleichmäßig auf drei Bänder', () => {
    const got = pump(setup(true, true, true), 600, [[10, 7], [13, 10], [10, 13]]);
    expect(Math.max(...got) - Math.min(...got)).toBeLessThanOrEqual(1);
    expect(Math.min(...got)).toBeGreaterThan(30);
  });
  it('ist ein Ausgang voll, läuft alles über die anderen, ohne langsamer zu werden', () => {
    const f = setup(true, true, false);
    const got = pump(f, 600, [[13, 10]]);
    const plain = rich();
    line(plain, 5, 13, 10);
    expect(got[0]).toBeGreaterThanOrEqual(pump(plain, 600, [[13, 10]])[0] - 5);
  });
  it('gibt nichts zurück und füllt angrenzende Maschinen direkt', () => {
    const f = setup(false, false, false);
    f.place('schmelze', 11, 10, 0);
    pump(f, 200, []);
    expect(f.at(11, 10)!.inBuf.length + f.at(11, 10)!.outBuf.length).toBeGreaterThan(5);
  });
  it('zwei Zuläufe kommen abwechselnd dran', () => {
    const f = rich();
    line(f, 8, 9, 10);
    for (let y = 8; y < 10; y++) f.place('band', 10, y, 1);
    f.place('teiler', 10, 10, 0);
    line(f, 11, 11, 10);
    const got = { eisenerz: 0, kupfererz: 0 };
    for (let i = 0; i < 400; i++) {
      f.putOnBelt(8, 10, 'eisenerz', 0);
      f.putOnBelt(10, 8, 'kupfererz', 1);
      f.tick();
      const b = f.at(11, 10)!;
      if (b.slot && b.slot.age >= f.beltTicks) { got[b.slot.item as 'eisenerz']++; b.slot = null; }
    }
    expect(Math.abs(got.eisenerz - got.kupfererz)).toBeLessThanOrEqual(1);
    expect(got.eisenerz).toBeGreaterThan(30);
  });
  it('Teil im Teiler übersteht Speichern und kommt beim Abriss zurück', () => {
    const f = setup(false, false, false);
    pump(f, 60, []);
    expect(f.at(10, 10)!.slot?.item).toBe('eisenerz');
    expect(reload(f)!.at(10, 10)!.slot).toEqual(f.at(10, 10)!.slot);
    f.remove(10, 10);
    expect(f.stock.eisenerz).toBe(1);
  });
});

describe('Kreuzung', () => {
  it('zwei Bänder kreuzen sich, ohne Teile zu mischen', () => {
    const f = rich();
    line(f, 7, 9, 10);
    line(f, 12, 13, 10);
    for (let y = 7; y < 10; y++) for (const x of [10, 11]) f.place('band', x, y, 1);
    for (let y = 11; y < 13; y++) for (const x of [10, 11]) f.place('band', x, y, 1);
    expect(f.place('kreuzung', 10, 10, 0).ok).toBe(true);
    f.place('kreuzung', 11, 10, 0); // zwei hintereinander
    const got: string[][] = [[], []];
    for (let i = 0; i < 300; i++) {
      f.putOnBelt(7, 10, 'eisenerz', 0);
      f.putOnBelt(10, 7, 'kupfererz', 1);
      f.tick();
      ([[13, 10], [10, 12]] as const).forEach(([x, y], k) => { const b = f.at(x, y)!; if (b.slot && b.slot.age >= f.beltTicks) { got[k].push(b.slot.item); b.slot = null; } });
    }
    expect(got[0].length).toBeGreaterThan(40);
    expect(got[1].length).toBeGreaterThan(40);
    expect(new Set(got[0])).toEqual(new Set(['eisenerz']));
    expect(new Set(got[1])).toEqual(new Set(['kupfererz']));
    expect(reload(f)!.at(11, 10)!.kind).toBe('kreuzung');
  });
  it('Lager und Maschinen gehen auch direkt hinter einer Kreuzung', () => {
    const f = rich();
    f.place('schmelze', 5, 10, 0);
    f.place('kreuzung', 7, 10, 0);
    line(f, 8, 8, 10);
    f.place('kreuzung', 9, 10, 0);
    f.place('lager', 10, 10, 0);
    f.at(5, 10)!.inBuf.push('quarz');
    run(f, 40);
    expect(f.stock.glas).toBe(1);
  });
});

describe('Labor und Module', () => {
  const lab = (extra: Partial<Stock> = {}) => { const f = rich({ schaltkreis: 1000, titanstahl: 1000, ...extra }); f.place('labor', 10, 10, 0); return f; };
  it('ohne Labor wird nichts gebaut, es gibt nur eins', () => {
    const f = rich({ schaltkreis: 1000, titanstahl: 1000 });
    expect(f.buyModule('scanner')).toEqual({ ok: false, reason: 'keinWerk' });
    f.place('labor', 10, 10, 0);
    expect(f.check('labor', 15, 10, 0)).toEqual({ ok: false, reason: 'schonDa' });
  });
  it('Bau kostet Schaltkreise und Titanstahl; das erste Modul steckt gleich, das zweite wartet', () => {
    const f = lab();
    expect(f.buyModule('scanner').ok).toBe(true);
    expect([f.stock.schaltkreis, f.stock.titanstahl]).toEqual([980, 990]);
    f.buyModule('platten');
    expect(f.fitted).toEqual(['scanner']);
    expect(f.toggleModule('platten')).toBe(false);
    f.toggleModule('scanner');
    expect(f.toggleModule('platten')).toBe(true);
    expect(f.toggleModule('servobeine')).toBe(false); // nicht gebaut
  });
  it('Höchststufe und Mangel', () => {
    const f = lab({ schaltkreis: 189 });
    f.buyModule('scanner'); f.buyModule('scanner');
    expect(f.buyModule('scanner')).toEqual({ ok: false, reason: 'zuTeuer' });
    f.stock.schaltkreis = 120;
    expect(f.buyModule('scanner').ok).toBe(true);
    expect(f.buyModule('scanner')).toEqual({ ok: false, reason: 'maxStufe' });
  });
  it('Steckplätze kosten Leuchterz und Glutstein', () => {
    const f = lab({ leuchterz: 30, glutstein: 30 });
    expect(f.buySlot().ok && f.buySlot().ok).toBe(true);
    expect([f.slots, f.stock.leuchterz, f.stock.glutstein]).toEqual([3, 0, 0]);
    expect(f.buySlot()).toEqual({ ok: false, reason: 'maxStufe' });
  });
  it('alle Preise passen ins größte Lager', () => {
    const costs = [...Array(MAX_MODULE).keys()].map(moduleCost).concat([1, 2].map(slotCost));
    for (const c of costs) for (const n of Object.values(c!)) expect(n).toBeLessThanOrEqual(storageCap(MAX_STORAGE_TIER));
  });
  it('nur eingesetzte Module wirken, bei jeder Klasse', () => {
    for (const c of CLASSES) {
      const levels = Object.fromEntries(MODULE_IDS.map((id) => [id, 3])) as Factory['modules'];
      expect(applyModules(baseStats(c), levels, [])).toEqual(baseStats(c));
      const s = applyModules(baseStats(c), levels, ['feuerleit', 'platten', 'nanoweste', 'servobeine', 'titanbohrer', 'scanner']), b = baseStats(c);
      expect(s.damageMult).toBeCloseTo(b.damageMult * 1.3);
      expect(s.armor).toBeCloseTo(b.armor + 0.15);
      expect(s.regen).toBe(b.regen + 1.5);
      expect(s.speed).toBe(b.speed + 36);
      expect(s.mineSpeedMult).toBeCloseTo(b.mineSpeedMult * 1.75);
      expect(s.oreYieldMult).toBeCloseTo(b.oreYieldMult * 1.6);
      expect([startCards(levels, []), startCards(levels, ['startpaket'])]).toEqual([0, 3]);
    }
  });
});

describe('Ausgabe', () => {
  const setup = () => {
    const f = rich({ stahl: 60, glas: 33 });
    f.place('ausgabe', 10, 10, 0);
    line(f, 12, 14, 10);
    f.place('legierungsofen', 15, 10, 0);
    return f; // Ofen 15 und Ausgabe 10 Stahl
  };
  it('ist aus, bis man eine Ware wählt, und lässt 30 im Lager', () => {
    const f = setup();
    f.stock.stahl = 40;
    run(f, 60);
    expect([f.stock.stahl, f.beltItems()]).toEqual([40, 0]);
    f.setPick(10, 10, 'stahl');
    run(f, 300);
    expect(f.stock.stahl).toBe(30);
    expect(f.at(15, 10)!.inBuf.length).toBe(10);
  });
  it('ohne wegführendes Band bleibt alles im Lager; Wechsel und Abriss geben zurück', () => {
    const f = rich({ stahl: 100 });
    f.place('ausgabe', 10, 10, 0);
    f.setPick(10, 10, 'stahl');
    run(f, 50);
    expect(f.stock.stahl).toBe(90);
    line(f, 12, 12, 10);
    run(f, 50); // Band voll, ein Teil wartet in der Ausgabe
    expect(f.stock.stahl).toBe(88);
    f.setPick(10, 10, null);
    expect(f.stock.stahl).toBe(89);
    f.remove(12, 10);
    expect(f.stock.stahl).toBe(90);
  });
  it('liefert so schnell, wie ein Band trägt', () => {
    const f = rich({ stahl: 1000 });
    f.place('ausgabe', 10, 10, 0);
    line(f, 12, 13, 10);
    f.setPick(10, 10, 'stahl');
    let n = 0;
    for (let i = 0; i < 400; i++) { f.tick(); const b = f.at(13, 10)!; if (b.slot && b.slot.age >= f.beltTicks) { b.slot = null; n++; } }
    expect(n).toBeGreaterThan(75); // das Leeren von Hand kostet einen Takt: höchstens 80
  });
  it('die Wahl übersteht Speichern, eine unmögliche ergibt null', () => {
    const f = setup();
    f.setPick(10, 10, 'glas');
    run(f, 9);
    const g = reload(f)!;
    expect(g.at(10, 10)!.pick).toBe('glas');
    const save = serialize(f);
    expect(deserialize(createBaseMap(), { ...save, buildings: save.buildings.map((b) => (b.kind === 'ausgabe' ? { ...b, pick: 'waffenteil' } : b)) })).toBeNull();
  });
});

describe('Handelsposten', () => {
  const post = (extra: Partial<Stock> = {}) => { const f = rich(extra); f.place('handelsposten', 10, 10, 0); return f; };
  it('ohne Handelsposten keine Aufträge, sonst drei verschiedene Waren', () => {
    const f = rich();
    f.refillOrders([]);
    expect(f.orders).toEqual([]);
    f.place('handelsposten', 10, 10, 0);
    f.refillOrders([]);
    expect(new Set(f.orders.map((o) => o.want)).size).toBe(3);
  });
  it('bestellt nur, was die Kolonie herstellen und lagern kann, und zahlt nur bekannte Beute', () => {
    for (let no = 0; no < 300; no++) {
      const start = makeOrder(rich(), no, [1], []);
      expect(GOODS.find((g) => g.item === start.want)!.needs).toEqual([]);
      expect(start.pay).toBe('kristallerz');
      expect(start.n).toBeLessThanOrEqual(100);
      const f = rich();
      for (const z of ZONES) f.unlocked.add(z.id);
      const late = makeOrder(f, no, [1, 2, 3], []);
      expect(isOrder(late)).toBe(true);
      expect(['kristallerz', 'leuchterz', 'glutstein']).toContain(late.pay);
      expect(late.n).toBeLessThanOrEqual(100);
    }
  });
  it('liefern tauscht Ware gegen Lohn, fehlt etwas, passiert nichts', () => {
    const f = post({ glas: 30 });
    f.orders = [{ want: 'glas', n: 30, pay: 'leuchterz', gain: 2 }, { want: 'schaltkreis', n: 5, pay: 'kristallerz', gain: 8 }];
    expect(f.deliver(1)).toBe(false);
    expect(f.deliver(0)).toBe(true);
    expect([f.stock.glas, f.stock.leuchterz, f.delivered, f.orders.length]).toEqual([0, 2, 1, 1]);
    run(f, 50);
    expect(f.orders.length).toBe(1); // nichts geht von selbst weg
    f.remove(10, 10);
    f.stock.schaltkreis = 5;
    expect(f.deliver(0)).toBe(false);
  });
  it('je fünf Lieferungen 10 % mehr Lohn, höchstens 50 %', () => {
    const o = { want: 'glas', n: 5, pay: 'kristallerz', gain: 40 } as const;
    expect([0, FAME_STEP - 1, FAME_STEP, 25, 500].map((n) => orderGain(o, n))).toEqual([40, 40, 44, 60, 60]);
  });
  it('nur ein langer Einsatz füllt freie Plätze, Lohn zählt nicht für Sterne', () => {
    const h = new FactoryHost(createBaseMap(), null);
    h.factory.place('handelsposten', 10, 10, 0);
    h.creditRun(1, 0);
    expect(h.factory.orders).toEqual([]);
    h.creditRun(2, 0, undefined, { newOrders: true });
    expect(h.factory.orders.length).toBe(3);
    const kept = h.factory.orders[1];
    h.factory.declineOrder(0);
    h.creditRun(3, 0, undefined, { newOrders: true });
    expect(h.factory.orders.length).toBe(3);
    expect(h.factory.orders[0]).toBe(kept);
    const o = h.factory.orders[0];
    h.factory.stock[o.want] = 500;
    h.factory.deliver(0);
    expect(h.prestige.earned).toBe(0);
  });
  it('Aufträge überstehen Speichern, kaputte ergeben null', () => {
    const f = post();
    f.refillOrders([1, 2]);
    f.delivered = 7;
    const g = reload(f)!;
    expect([g.orders, g.ordersMade, g.delivered]).toEqual([f.orders, 3, 7]);
    const good = serialize(f);
    expect(deserialize(createBaseMap(), { ...good, orders: [{ ...f.orders[0], gain: -1 }] })).toBeNull();
    expect(deserialize(createBaseMap(), { ...good, orders: [{ ...f.orders[0], want: 'kristallerz' }] })).toBeNull();
  });
});

describe('Spielstand Version 13', () => {
  it('Module, Steckplätze und Teile bleiben', () => {
    const f = rich({ schaltkreis: 500, titanstahl: 500, leuchterz: 30, quarz: 7 });
    f.place('labor', 10, 10, 0);
    f.buyModule('nanoweste'); f.buySlot(); f.buyModule('startpaket');
    const g = reload(f)!;
    expect(g.stock).toEqual(f.stock);
    expect([g.modules, g.slots, g.fitted]).toEqual([f.modules, 2, ['nanoweste', 'startpaket']]);
  });
  it('Version 12 lädt ohne Module, auch mit Gebäuden auf den neuen Erzfeldern', () => {
    const f = rich({ titanbarren: 0 });
    f.unlocked.add('nordost');
    f.place('werkbank', 74, -10, 0);
    const save = JSON.parse(JSON.stringify(serialize(f)));
    save.v = 12;
    for (const k of ['modules', 'slots', 'fitted', 'orders', 'ordersMade', 'delivered']) delete save[k];
    for (const k of ['titanerz', 'quarz', 'titanbarren', 'glas', 'schaltkreis', 'titanstahl'] as StockItem[]) delete save.stock[k];
    const g = deserialize(createBaseMap(), save)!;
    expect(g.at(74, -10)?.kind).toBe('werkbank');
    expect([g.stock.titanstahl, g.slots, g.fitted.length]).toEqual([0, 1, 0]);
  });
  it('unmögliche Module ergeben null', () => {
    const good = serialize(rich());
    const map = createBaseMap();
    expect(deserialize(map, { ...good, slots: 4 })).toBeNull();
    expect(deserialize(map, { ...good, fitted: ['scanner'] })).toBeNull();
    expect(deserialize(map, { ...good, modules: { ...good.modules, scanner: 4 } })).toBeNull();
    expect(deserialize(map, { ...good, slots: 1, modules: { ...good.modules, scanner: 1, platten: 1 }, fitted: ['scanner', 'platten'] })).toBeNull();
  });
});
