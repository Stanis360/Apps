import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, START_STOCK, BUILD, placeBeltLine } from '../src/logic/factory';

const fresh = () => new Factory(createBaseMap());

describe('Fabrik: Bauen und Abreißen', () => {
  it('startet mit Aufzug, Lager und Startbestand', () => {
    const f = fresh();
    expect(f.all().map((b) => b.kind).sort()).toEqual(['aufzug', 'lager']);
    expect(f.stock).toEqual({ eisenbarren: 60, kupferbarren: 20, kristallerz: 0, eisenerz: 0, kupfererz: 0, waffenteil: 0, leuchterz: 0, glutstein: 0, magneterz: 0, bauteil: 0, bernstein: 0, titanerz: 0, quarz: 0, titanbarren: 0, glas: 0, schaltkreis: 0, titanstahl: 0, kohle: 0, stahl: 0 });
    expect(START_STOCK.eisenbarren).toBe(60);
    expect(f.at(31, 19)?.kind).toBe('aufzug');
    expect(f.at(32, 20)?.kind).toBe('aufzug');
    expect(f.at(29, 20)?.kind).toBe('lager');
  });
  it('Kosten laut Konzept', () => {
    expect(BUILD.band).toEqual({ size: 1, cost: { eisenbarren: 1 } });
    expect(BUILD.mine).toEqual({ size: 2, cost: { eisenbarren: 8 } });
    expect(BUILD.schmelze).toEqual({ size: 2, cost: { eisenbarren: 10 } });
    expect(BUILD.lager).toEqual({ size: 2, cost: { eisenbarren: 10 } });
  });
  it('Bohrmine auf Erz kostet 8 Eisenbarren', () => {
    const f = fresh();
    const r = f.place('mine', 22, 9, 0);
    expect(r.ok).toBe(true);
    expect(f.stock.eisenbarren).toBe(52);
    expect(f.at(23, 10)?.kind).toBe('mine');
  });
  it('Mine ohne Erz wird abgelehnt', () => {
    const f = fresh();
    expect(f.place('mine', 10, 30, 0)).toEqual({ ok: false, reason: 'keinErz' });
    expect(f.stock.eisenbarren).toBe(60);
  });
  it('Mine, die nur teilweise auf Erz steht, ist erlaubt', () => {
    const f = fresh();
    expect(f.place('mine', 21, 8, 0).ok).toBe(true);
  });
  it('überlappend wird abgelehnt', () => {
    const f = fresh();
    f.place('mine', 22, 9, 0);
    expect(f.place('schmelze', 23, 10, 0)).toEqual({ ok: false, reason: 'belegt' });
    expect(f.place('band', 31, 19, 0)).toEqual({ ok: false, reason: 'belegt' });
    expect(f.stock.eisenbarren).toBe(52);
  });
  it('am Kartenrand wird abgelehnt', () => {
    const f = fresh();
    expect(f.place('band', -24, 5, 0)).toEqual({ ok: false, reason: 'rand' });
    expect(f.place('schmelze', 86, 5, 0)).toEqual({ ok: false, reason: 'rand' });
  });
  it('zu teuer wird abgelehnt, Bestand bleibt', () => {
    const f = new Factory(createBaseMap(), { eisenbarren: 0, kupferbarren: 0, kristallerz: 0, eisenerz: 0, kupfererz: 0, waffenteil: 0, leuchterz: 0, glutstein: 0, magneterz: 0, bauteil: 0, bernstein: 0, titanerz: 0, quarz: 0, titanbarren: 0, glas: 0, schaltkreis: 0, titanstahl: 0, kohle: 0, stahl: 0 });
    expect(f.place('band', 5, 5, 0)).toEqual({ ok: false, reason: 'zuTeuer' });
    expect(f.stock.eisenbarren).toBe(0);
  });
  it('check ändert nichts', () => {
    const f = fresh();
    expect(f.check('band', 5, 5, 0)).toEqual({ ok: true });
    expect(f.at(5, 5)).toBeUndefined();
    expect(f.stock.eisenbarren).toBe(60);
  });
  it('Abreißen gibt Kosten voll zurück', () => {
    const f = fresh();
    f.place('mine', 22, 9, 0);
    expect(f.remove(23, 10)).toBe(true);
    expect(f.stock.eisenbarren).toBe(60);
    expect(f.at(22, 9)).toBeUndefined();
    expect(f.place('mine', 22, 9, 0).ok).toBe(true);
  });
  it('Aufzug und leere Felder lassen sich nicht abreißen', () => {
    const f = fresh();
    expect(f.remove(32, 20)).toBe(false);
    expect(f.remove(5, 5)).toBe(false);
    expect(f.at(31, 19)?.kind).toBe('aufzug');
  });
  it('Abreißen eines Bandes legt das Teil ins Lager', () => {
    const f = fresh();
    f.place('band', 5, 5, 0);
    f.at(5, 5)!.slot = { item: 'eisenerz', age: 0, from: null };
    f.remove(5, 5);
    expect(f.stock.eisenerz).toBe(1);
    expect(f.stock.eisenbarren).toBe(60);
  });
  it('meldet Änderungen', () => {
    const f = fresh();
    let n = 0;
    f.onChange = () => n++;
    f.place('band', 5, 5, 0);
    f.place('band', -24, 5, 0);
    f.remove(5, 5);
    expect(n).toBe(2);
  });
  it('Startbestand wird kopiert, nicht geteilt', () => {
    const f = fresh();
    f.place('band', 5, 5, 0);
    expect(START_STOCK.eisenbarren).toBe(60);
  });
});

describe('Band-Linie legen', () => {
  const tiles = (x0: number, x1: number, y: number) => Array.from({ length: x1 - x0 + 1 }, (_, i) => ({ x: x0 + i, y }));
  it('legt nur bezahlbare Felder und meldet, dass das Geld ausging', () => {
    const f = new Factory(createBaseMap(), { eisenbarren: 8, kupferbarren: 0, kristallerz: 0, eisenerz: 0, kupfererz: 0, waffenteil: 0, leuchterz: 0, glutstein: 0, magneterz: 0, bauteil: 0, bernstein: 0, titanerz: 0, quarz: 0, titanbarren: 0, glas: 0, schaltkreis: 0, titanstahl: 0, kohle: 0, stahl: 0 });
    const r = placeBeltLine(f, tiles(5, 24, 5), 0);
    expect(r.placed).toBe(8);
    expect(r.hint).toBe('zuTeuer');
    expect(f.stock.eisenbarren).toBe(0);
  });
  it('über bestehende Gebäude ziehen: kein Hinweis, wenn etwas gelegt wurde', () => {
    const f = new Factory(createBaseMap());
    f.place('band', 7, 5, 0);
    const r = placeBeltLine(f, tiles(5, 9, 5), 0);
    expect(r.placed).toBe(4);
    expect(r.hint).toBeNull();
  });
  it('nur belegte Felder: Hinweis belegt', () => {
    const f = new Factory(createBaseMap());
    f.place('band', 7, 5, 0);
    expect(placeBeltLine(f, tiles(7, 7, 5), 0)).toEqual({ placed: 0, hint: 'belegt' });
  });
  it('bis in ein gesperrtes Gebiet gezogen: Hinweis gesperrt', () => {
    const f = new Factory(createBaseMap());
    const r = placeBeltLine(f, tiles(61, 66, 5), 0);
    expect(r.placed).toBe(3);
    expect(r.hint).toBe('gesperrt');
  });
});
