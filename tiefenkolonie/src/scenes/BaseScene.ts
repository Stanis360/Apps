import Phaser from 'phaser';
import { TILE } from '../logic/cave';
import { createBaseMap, oreAt } from '../logic/baseMap';
import { BELT_TICKS, DX, DY, Factory, TICK_MS, type Building } from '../logic/factory';
import { clearSave, deserialize, loadSave, safeStorage, writeSave } from '../logic/factorySave';

const SAVE_EVERY_MS = 10000;
const MAX_TICKS_PER_FRAME = 10;
const PAN_SPEED = 700;
export const ZOOM_MIN = 0.5;
export const ZOOM_MAX = 1.5;

/** Die Basis an der Oberfläche: Karte, Gebäude, Teile auf Bändern, Kamera und Fabrik-Takt. */
export class BaseScene extends Phaser.Scene {
  factory!: Factory;
  private storage: Storage | null = null;
  private acc = 0;
  private saveTimer = 0;
  private images = new Map<number, Phaser.GameObjects.Image>();
  private itemPool: Phaser.GameObjects.Image[] = [];
  private dirty = true;
  private keys!: Record<'W' | 'A' | 'S' | 'D', Phaser.Input.Keyboard.Key>;
  private onPageHide = () => this.saveNow();

  constructor() { super('base'); }

  create() {
    this.storage = safeStorage();
    this.acc = 0;
    this.saveTimer = 0;
    this.images = new Map();
    this.itemPool = [];
    const map = createBaseMap();
    this.factory = deserialize(map, loadSave(this.storage)) ?? new Factory(map);
    this.hookFactory();

    const data: number[][] = [];
    for (let y = 0; y < map.h; y++) {
      const row: number[] = [];
      for (let x = 0; x < map.w; x++) {
        const o = oreAt(map, x, y);
        row.push(x === 0 || y === 0 || x === map.w - 1 || y === map.h - 1 ? 1 : o === 'eisen' ? 2 : o === 'kupfer' ? 3 : 0);
      }
      data.push(row);
    }
    const tm = this.make.tilemap({ data, tileWidth: TILE, tileHeight: TILE });
    const tileset = tm.addTilesetImage('basetiles', 'basetiles', TILE, TILE, 0, 0)!;
    tm.createLayer(0, tileset, 0, 0);

    const cam = this.cameras.main;
    cam.setBounds(0, 0, map.w * TILE, map.h * TILE).setZoom(1).setBackgroundColor(0x1e1030);
    cam.centerOn((map.elevator.x + 1) * TILE, (map.elevator.y + 1) * TILE);

    this.input.mouse?.disableContextMenu();
    this.input.on('pointermove', (p: Phaser.Input.Pointer) => {
      if (p.rightButtonDown() || p.middleButtonDown()) {
        cam.scrollX -= (p.x - p.prevPosition.x) / cam.zoom;
        cam.scrollY -= (p.y - p.prevPosition.y) / cam.zoom;
      }
    });
    this.input.on('wheel', (p: Phaser.Input.Pointer, _o: unknown, _dx: number, dy: number) => {
      this.zoomAt(p.x, p.y, dy > 0 ? 1 / 1.1 : 1.1);
    });
    this.keys = this.input.keyboard!.addKeys('W,A,S,D') as BaseScene['keys'];

    window.addEventListener('pagehide', this.onPageHide);
    this.events.once('shutdown', () => {
      window.removeEventListener('pagehide', this.onPageHide);
      this.saveNow();
      this.scene.stop('basehud');
    });
    this.scene.launch('basehud');
  }

  update(_time: number, delta: number) {
    const cam = this.cameras.main;
    const step = (PAN_SPEED * delta) / 1000 / cam.zoom;
    if (this.keys.A.isDown) cam.scrollX -= step;
    if (this.keys.D.isDown) cam.scrollX += step;
    if (this.keys.W.isDown) cam.scrollY -= step;
    if (this.keys.S.isDown) cam.scrollY += step;

    this.acc += Math.min(delta, 1000);
    let n = 0;
    while (this.acc >= TICK_MS && n < MAX_TICKS_PER_FRAME) {
      this.factory.tick();
      this.acc -= TICK_MS;
      n++;
    }
    this.acc = Math.min(this.acc, TICK_MS);

    this.saveTimer += delta;
    if (this.saveTimer >= SAVE_EVERY_MS) this.saveNow();

    if (this.dirty) this.syncBuildings();
    this.drawItems();
    if (n > 0) this.events.emit('stock', this.factory.stock);
  }

  /** Zoomt so, dass der Weltpunkt unter (sx, sy) stehen bleibt. */
  zoomAt(sx: number, sy: number, factor: number) {
    const cam = this.cameras.main;
    const z1 = cam.zoom;
    const z2 = Phaser.Math.Clamp(z1 * factor, ZOOM_MIN, ZOOM_MAX);
    if (z2 === z1) return;
    cam.scrollX += (sx - cam.width / 2) * (1 / z1 - 1 / z2);
    cam.scrollY += (sy - cam.height / 2) * (1 / z1 - 1 / z2);
    cam.setZoom(z2);
  }

  /** Feld unter einem Punkt in Spielkoordinaten (nicht Seitenkoordinaten). */
  tileAt(sx: number, sy: number) {
    const cam = this.cameras.main;
    const wx = cam.scrollX + cam.width / 2 + (sx - cam.width / 2) / cam.zoom;
    const wy = cam.scrollY + cam.height / 2 + (sy - cam.height / 2) / cam.zoom;
    return { x: Math.floor(wx / TILE), y: Math.floor(wy / TILE) };
  }

  /** Mitte eines Feldes in Seitenkoordinaten (für den Rauchtest). */
  tileToScreen(x: number, y: number) {
    const cam = this.cameras.main;
    const gx = ((x + 0.5) * TILE - cam.scrollX - cam.width / 2) * cam.zoom + cam.width / 2;
    const gy = ((y + 0.5) * TILE - cam.scrollY - cam.height / 2) * cam.zoom + cam.height / 2;
    const r = this.game.canvas.getBoundingClientRect();
    return { x: r.left + (gx * r.width) / this.scale.width, y: r.top + (gy * r.height) / this.scale.height };
  }

  saveNow() {
    this.saveTimer = 0;
    writeSave(this.storage, this.factory);
  }

  /** Löscht den Spielstand und baut die Startbasis neu. */
  resetGame() {
    clearSave(this.storage);
    this.factory = new Factory(createBaseMap());
    this.hookFactory();
    this.saveNow();
  }

  clearStorage() {
    clearSave(this.storage);
  }

  private hookFactory() {
    this.dirty = true;
    this.factory.onChange = () => {
      this.dirty = true;
      this.events.emit('stock', this.factory.stock);
    };
    this.events.emit('stock', this.factory.stock);
  }

  private syncBuildings() {
    this.dirty = false;
    const alive = new Set<number>();
    for (const b of this.factory.all()) {
      alive.add(b.id);
      if (this.images.has(b.id)) continue;
      const img = this.add.image((b.x + b.size / 2) * TILE, (b.y + b.size / 2) * TILE, `b-${b.kind}`).setDepth(b.kind === 'band' ? 1 : 3);
      if (b.kind === 'band') img.setAngle(b.dir * 90);
      this.images.set(b.id, img);
    }
    for (const [id, img] of this.images) {
      if (!alive.has(id)) {
        img.destroy();
        this.images.delete(id);
      }
    }
  }

  private drawItems() {
    const frac = this.acc / TICK_MS;
    let i = 0;
    for (const b of this.factory.all()) {
      if (!b.slot) continue;
      const img = this.itemPool[i] ?? (this.itemPool[i] = this.add.image(0, 0, 'i-eisenerz').setDepth(2));
      i++;
      const [x, y] = this.itemPos(b, frac);
      img.setTexture(`i-${b.slot.item}`).setPosition(x, y).setVisible(true);
    }
    for (; i < this.itemPool.length; i++) this.itemPool[i].setVisible(false);
  }

  private itemPos(b: Building, frac: number): [number, number] {
    const cx = (b.x + 0.5) * TILE, cy = (b.y + 0.5) * TILE;
    const s = b.slot!;
    if (s.from === null) return [cx, cy];
    const t = Math.min((s.age + frac) / BELT_TICKS, 1);
    const back = (1 - t) * TILE;
    return [cx - DX[s.from] * back, cy - DY[s.from] * back];
  }
}
