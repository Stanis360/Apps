import type { BaseMap } from './baseMap';
import { Factory, TICK_MS } from './factory';
import { deserialize, loadSave, writeSave } from './factorySave';

const SAVE_EVERY_MS = 10000;
const MAX_TICKS_PER_FRAME = 10;

/** Besitzt die eine Fabrik des Spiels, taktet sie unabhängig von der Szene und speichert sie. */
export class FactoryHost {
  factory: Factory;
  onReset?: () => void;
  private acc = 0;
  private saveTimer = 0;
  private credited = new Set<number>();
  private runCounter = 0;

  constructor(private readonly map: BaseMap, private readonly storage: Storage | null) {
    this.factory = deserialize(map, loadSave(storage)) ?? new Factory(map);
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
  }

  reset() {
    this.factory = new Factory(this.map);
    this.acc = 0;
    this.save();
    this.onReset?.();
  }

  nextRunId(): number {
    return ++this.runCounter;
  }

  /** Schreibt das Kristallerz eines Einsatzes einmal gut. */
  creditRun(runId: number, crystal: number): boolean {
    if (this.credited.has(runId)) return false;
    this.credited.add(runId);
    this.factory.stock.kristallerz += Math.max(0, Math.floor(crystal));
    this.factory.onChange?.();
    this.save();
    return true;
  }
}
