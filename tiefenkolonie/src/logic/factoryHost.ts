import type { BaseMap } from './baseMap';
import { Factory, TICK_MS } from './factory';
import { deserialize, loadSave, writeSave } from './factorySave';
import { loadProgress, writeProgress } from './progressSave';
import { emptyProgress, type ClassProgress } from './skills';
import type { ClassId } from './stats';
import type { LayerId, RareItem } from './layers';
import { emptyRecords, loadRecords, recordDepth, writeRecords, type DepthRecords } from './endless';
import { applyFactoryBonus, buyPower, buyStar, canFound, emptyPrestige, grantStartBonus, loadPrestige, pendingStars, writePrestige, type Prestige, type StarId } from './prestige';

const SAVE_EVERY_MS = 10000;
const MAX_TICKS_PER_FRAME = 10;

/** Besitzt die eine Fabrik des Spiels, taktet sie unabhängig von der Szene und speichert sie. */
export class FactoryHost {
  factory: Factory;
  /** Klassen-Erfahrung und gekaufte Fähigkeiten. */
  progress: ClassProgress;
  /** Sterne, Sternenbaum und Gefahrenstufen. */
  prestige: Prestige;
  /** Tiefste Läufe im Endlosmodus. */
  records: DepthRecords;
  onReset?: () => void;
  private acc = 0;
  private saveTimer = 0;
  private credited = new Set<number>();
  private runCounter = 0;

  constructor(private readonly map: BaseMap, private readonly storage: Storage | null) {
    this.factory = deserialize(map, loadSave(storage)) ?? new Factory(map);
    this.progress = loadProgress(storage);
    this.records = loadRecords(storage);
    this.prestige = loadPrestige(storage, this.factory, this.progress.bossesBeaten.includes(2));
    applyFactoryBonus(this.factory, this.prestige);
  }

  /** Bruchteil bis zum nächsten Takt (0 … 1), zum weichen Zeichnen. */
  get frac(): number {
    return this.acc / TICK_MS;
  }

  /** Rechnet die Takte für delta Millisekunden; gibt die Anzahl zurück. */
  update(deltaMs: number): number {
    this.acc += Math.min(deltaMs, 1000);
    let n = 0;
    while (this.acc >= TICK_MS && n < MAX_TICKS_PER_FRAME) {
      this.factory.tick();
      this.acc -= TICK_MS;
      n++;
    }
    this.acc = Math.min(this.acc, TICK_MS - 1e-9);
    this.saveTimer += deltaMs;
    if (this.saveTimer >= SAVE_EVERY_MS) this.save();
    return n;
  }

  save() {
    this.saveTimer = 0;
    writeSave(this.storage, this.factory);
    writeProgress(this.storage, this.progress);
    writePrestige(this.storage, this.prestige);
    writeRecords(this.storage, this.records);
  }

  reset() {
    this.progress = emptyProgress();
    this.prestige = emptyPrestige();
    this.records = emptyRecords();
    this.freshFactory();
  }

  /** Leere Startbasis mit den Start-Boni aus dem Sternenbaum. */
  private freshFactory() {
    this.factory = new Factory(this.map);
    applyFactoryBonus(this.factory, this.prestige);
    for (const id of this.prestige.bought) grantStartBonus(this.factory, id);
    this.acc = 0;
    this.save();
    this.onReset?.();
  }

  /** Gibt die Kolonie auf und gründet neu; liefert die Sterne dafür, 0 = noch nicht möglich. */
  found(): number {
    const p = this.prestige;
    if (!canFound(p)) return 0;
    const stars = pendingStars(p);
    p.stars += stars;
    p.founded++;
    p.earned = 0;
    p.queenBeaten = false;
    this.freshFactory();
    return stars;
  }

  /** Kauft einen Bonus; Start-Boni gelten sofort auch für die laufende Kolonie. */
  buyStar(id: StarId): boolean {
    if (!buyStar(this.prestige, id)) return false;
    applyFactoryBonus(this.factory, this.prestige);
    grantStartBonus(this.factory, id);
    this.factory.onChange?.();
    this.save();
    return true;
  }

  buyPower(): boolean {
    if (!buyPower(this.prestige)) return false;
    this.save();
    return true;
  }

  /** Besiegter Boss: zählt sofort, auch wenn der Einsatz danach schiefgeht. */
  beatBoss(layer: LayerId) {
    if (layer === 2) this.prestige.queenBeaten = true;
    if (!this.progress.bossesBeaten.includes(layer)) this.progress.bossesBeaten.push(layer);
    this.save();
  }

  /** Geschaffte Tiefe eintragen; true = neuer Rekord. */
  recordDepth(classId: ClassId, layer: LayerId, depth: number): boolean {
    const best = recordDepth(this.records, classId, layer, depth);
    if (best) this.save();
    return best;
  }

  nextRunId(): number {
    return ++this.runCounter;
  }

  /** Schreibt Kristallerz und Klassen-Erfahrung eines Einsatzes einmal gut. */
  creditRun(runId: number, crystal: number, classXp?: { classId: ClassId; xp: number }, extra?: { glow?: number; rare?: RareItem | null; bossBeaten?: LayerId; newOrders?: boolean }): boolean {
    if (this.credited.has(runId)) return false;
    this.credited.add(runId);
    const got = Math.max(0, Math.floor(crystal));
    this.factory.stock.kristallerz += got;
    this.prestige.earned += got;
    if (classXp) this.progress.xp[classXp.classId] += Math.max(0, Math.floor(classXp.xp));
    this.factory.stock[extra?.rare ?? 'leuchterz'] += Math.max(0, Math.floor(extra?.glow ?? 0));
    if (extra?.bossBeaten) this.beatBoss(extra.bossBeaten);
    if (extra?.newOrders) this.factory.refillOrders(this.progress.bossesBeaten);
    this.factory.onChange?.();
    this.save();
    return true;
  }
}
