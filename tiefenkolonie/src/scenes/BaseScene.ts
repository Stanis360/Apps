import Phaser from 'phaser';
import { audio } from '../audio';
import { TILE } from '../logic/cave';
import { createBaseMap, isBuildable, oreAt, zoneAt, ZONES, type Zone, type ZoneId } from '../logic/baseMap';
import { BUILD, CORE_KINDS, DX, DY, FORGES, GENERATOR_MW, isProducer, KESSEL_GENERATORS, MINE_TICKS, MINED, PRODUCERS, PROGRESS_SCALE, coreCost, drillTicks, machineSeconds, storageCap, storageSteelCost, storageUpgradeCost, SMELT_TICKS, TICK_MS, UNCAPPED, forgeCost, mineOre, placeBeltLine, recipeJammed, recipeMissing, type Building, type Dir, type Factory, type GearKind, type Item, type Kind, type StockItem } from '../logic/factory';
import { DRILLS, DRILL_ZONE, isDrill, isDrillUnlocked, type DrillKind } from '../logic/drills';
import { GLUTOFEN } from '../logic/glutofen';
import { bootsCost, MONTAGEWERK } from '../logic/montagewerk';
import { robotCost } from '../logic/roboterwerk';
import type { ModuleId } from '../logic/modules';
import { AUSGABE } from '../logic/dispenser';
import { fame, orderGain } from '../logic/orders';
import { isTouch, readPinch, type Vec } from '../logic/touch';
import { T } from '../texts/de';
import { host } from './host';
import { textStyle } from './style';

const PAN_SPEED = 700;
export const ZOOM_MIN = 0.5;
export const ZOOM_MAX = 1.5;
/** Bauleiste in zwei Seiten; die Zifferntasten gelten für die gezeigte. */
export const PAGES: Kind[][] = [
  ['band', 'mine', 'schmelze', 'lager', 'werkbank', 'waffenschmiede', 'ruestungsschmiede', 'hochofen', 'kessel', 'generator'],
  ['teiler', 'kreuzung', 'ausgabe', 'elektronikwerk', 'legierungsofen', 'labor', 'handelsposten'],
];
const KEY_NAMES = ['ONE', 'TWO', 'THREE', 'FOUR', 'FIVE', 'SIX', 'SEVEN', 'EIGHT', 'NINE', 'ZERO'];
/** Höhe der Leisten oben und unten; dort wird nicht gebaut. */
export const HUD_TOP = 56;
export const HUD_BOTTOM = 124;
const CLICK_SLOP = 6;
/** Ein Finger wackelt mehr als eine Maus. */
const TAP_SLOP = 14;

type Tile = { x: number; y: number };
/** Sorten mit Lager-Grenze. */
const CAPPED = (Object.keys(T.base.items) as StockItem[]).filter((i): i is Item => !UNCAPPED.includes(i));

const gearOf = (b: Building): GearKind | null =>
  b.kind === 'waffenschmiede' ? 'waffe' : b.kind === 'ruestungsschmiede' ? 'ruestung' : null;

/** „3 Eisenerz, 1 Kupfererz“ oder „leer“. */
function listItems(items: Item[]): string {
  if (items.length === 0) return T.base.empty;
  const counts = new Map<Item, number>();
  for (const i of items) counts.set(i, (counts.get(i) ?? 0) + 1);
  return [...counts].map(([i, n]) => `${n} ${T.base.items[i]}`).join(', ');
}

/** Die Basis an der Oberfläche: Karte, Gebäude, Teile auf Bändern, Kamera und Fabrik-Takt. */
export class BaseScene extends Phaser.Scene {
  private images = new Map<number, Phaser.GameObjects.Image>();
  private itemPool: Phaser.GameObjects.Image[] = [];
  private dirty = true;
  private lastKey = '';
  /** Leuchtkern-Bilder je Gebäude: Glühen und 1–2 Kristalle. */
  private cores = new Map<number, Phaser.GameObjects.Image[]>();
  /** Glühen und Blitz je Maschine mit Strom. */
  private powered = new Map<number, Phaser.GameObjects.Image[]>();
  /** Glühen um den brennenden Glutofen. */
  private ovenGlow: Phaser.GameObjects.Image | null = null;
  private keys!: Record<'W' | 'A' | 'S' | 'D', Phaser.Input.Keyboard.Key>;
  selected: Kind | null = null;
  rotation: Dir = 0;
  /** Gezeigte Seite der Bauleiste. */
  page = 0;
  /** Gesperrt, solange im HUD eine Abfrage offen ist. */
  inputLocked = false;
  /** Knöpfe des HUD über der Karte (Spielkoordinaten); dort wird nicht gebaut. */
  hudAreas: Phaser.Geom.Rectangle[] = [];
  /** Fortschritt der Bohrer beim letzten Bild, um einen Fund zu zeigen. */
  private drillSeen = new Map<number, number>();
  /** Heller Rahmen um das Gebiet Ost, solange ein Bohrer gewählt ist. */
  private drillArea!: Phaser.GameObjects.Rectangle;
  private ghosts: Phaser.GameObjects.Image[] = [];
  private dragStart: Tile | null = null;
  private rightDown: { x: number; y: number; moved: number } | null = null;
  /** Finger auf der Karte mit ihrer letzten Stelle. */
  private fingers = new Map<Phaser.Input.Pointer, Vec>();
  /** Weitester Weg des ersten Fingers; ab zwei Fingern unendlich, dann zählt Loslassen nicht als Tippen. */
  private fingerMoved = 0;
  private fingerStart: Vec = { x: 0, y: 0 };
  /** Am Handy: Abreißen gewählt. */
  removing = false;
  /** Am Handy: angetipptes Feld, dessen Info gezeigt wird. Nochmal tippen löst aus. */
  private tapped: Tile | null = null;
  /** Sorten, die beim letzten Blick voll waren (für den Hinweis). */
  private fullBefore: Item[] = [];
  /** Bilder der noch gesperrten Gebiete. */
  private zoneViews = new Map<ZoneId, Phaser.GameObjects.GameObject[]>();

  constructor() { super('base'); }

  create() {
    audio.music('basis');
    this.images = new Map();
    this.cores = new Map();
    this.powered = new Map();
    this.ovenGlow = null;
    this.lastKey = '';
    this.itemPool = [];
    this.ghosts = [];
    this.selected = null;
    this.rotation = 0;
    this.page = 0;
    this.inputLocked = false;
    this.hudAreas = [];
    this.drillSeen = new Map();
    this.dragStart = null;
    this.rightDown = null;
    this.fingers = new Map();
    this.removing = false;
    this.tapped = null;
    this.zoneViews = new Map();
    this.fullBefore = CAPPED.filter((i) => this.factory.isFull(i));
    const map = createBaseMap();
    this.hookFactory();
    host().onReset = () => {
      for (const img of this.images.values()) img.destroy();
      for (const v of this.cores.values()) v.forEach((o) => o.destroy());
      this.cores.clear();
      for (const v of this.powered.values()) v.forEach((o) => o.destroy());
      this.powered.clear();
      this.images.clear();
      this.hookFactory();
      this.setSelected(null);
    };

    const data: number[][] = [];
    for (let y = map.y0; y < map.y0 + map.h; y++) {
      const row: number[] = [];
      for (let x = map.x0; x < map.x0 + map.w; x++) {
        const o = oreAt(map, x, y);
        row.push(!isBuildable(map, x, y) ? 1 : o === 'eisen' ? 2 : o === 'kupfer' ? 3 : o === 'kohle' ? 4 : o === 'titan' ? 5 : o === 'quarz' ? 6 : 0);
      }
      data.push(row);
    }
    const tm = this.make.tilemap({ data, tileWidth: TILE, tileHeight: TILE });
    const tileset = tm.addTilesetImage('basetiles', 'basetiles', TILE, TILE, 0, 0)!;
    tm.createLayer(0, tileset, map.x0 * TILE, map.y0 * TILE);

    const cam = this.cameras.main;
    cam.setBounds(map.x0 * TILE, map.y0 * TILE, map.w * TILE, map.h * TILE).setZoom(1).setBackgroundColor(0x1e1030);
    cam.centerOn((map.elevator.x + 1) * TILE, (map.elevator.y + 1) * TILE);

    const ost = ZONES.find((z) => z.id === DRILL_ZONE)!.rect;
    this.drillArea = this.add.rectangle(ost.x * TILE + 2, ost.y * TILE + 2, ost.w * TILE - 4, ost.h * TILE - 4, 0xffe14d, 0.12)
      .setOrigin(0).setStrokeStyle(4, 0xffe14d, 0.9).setDepth(0.5).setVisible(false);

    this.input.mouse?.disableContextMenu();
    this.input.on('pointermove', (p: Phaser.Input.Pointer) => {
      if (p.wasTouch) { this.fingerMove(p); return; }
      if (p.rightButtonDown() || p.middleButtonDown()) {
        cam.scrollX -= (p.x - p.prevPosition.x) / cam.zoom;
        cam.scrollY -= (p.y - p.prevPosition.y) / cam.zoom;
        if (this.rightDown) this.rightDown.moved = Math.max(this.rightDown.moved, Math.hypot(p.x - this.rightDown.x, p.y - this.rightDown.y));
      }
    });
    this.input.on('pointerdown', (p: Phaser.Input.Pointer) => {
      if (p.wasTouch) { this.fingerDown(p); return; }
      if (p.rightButtonDown() || p.middleButtonDown()) {
        this.rightDown = p.rightButtonDown() ? { x: p.x, y: p.y, moved: 0 } : null;
        return;
      }
      if (this.blocked(p.x, p.y)) return;
      if (!this.selected) {
        this.clickBuilding(p.x, p.y);
        return;
      }
      const t = this.anchorTile(p.x, p.y, this.selected);
      if (this.selected === 'band') this.dragStart = t;
      else this.tryPlace(this.selected, t.x, t.y, this.rotation);
    });
    this.input.on('pointerup', (p: Phaser.Input.Pointer) => {
      if (p.wasTouch) { this.fingerUp(p); return; }
      if (p.button === 2) {
        const r = this.rightDown;
        this.rightDown = null;
        if (r && r.moved < CLICK_SLOP && !this.blocked(p.x, p.y)) this.removeAt(p.x, p.y);
        return;
      }
      if (p.button === 0 && this.dragStart) this.endBelt(p);
    });
    this.input.on('wheel', (p: Phaser.Input.Pointer, _o: unknown, _dx: number, dy: number) => {
      this.zoomAt(p.x, p.y, dy > 0 ? 1 / 1.1 : 1.1);
    });
    const kb = this.input.keyboard!;
    this.keys = kb.addKeys('W,A,S,D') as BaseScene['keys'];
    KEY_NAMES.forEach((k, i) => kb.on(`keydown-${k}`, () => { const kind = PAGES[this.page][i]; if (kind) this.toggleSelect(kind); }));
    kb.addCapture('TAB');
    kb.on('keydown-TAB', () => { if (!this.inputLocked) this.flipPage(); });
    kb.on('keydown-R', () => this.rotate());
    kb.on('keydown-ESC', () => this.setSelected(null));
    kb.on('keydown-P', (e: KeyboardEvent) => { if (!this.inputLocked && !e.repeat) this.goStars(); });
    kb.on('keydown-ENTER', (e: KeyboardEvent) => { if (!this.inputLocked && !e.repeat) this.goMission(); });

    this.events.once('shutdown', () => {
      host().onReset = undefined;
      this.factory.onChange = undefined;
      host().save();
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

    // verpasstes Loslassen (z. B. über einem Knopf): Finger vergessen
    for (const p of this.fingers.keys()) if (!p.isDown) this.fingers.delete(p);

    if (this.dirty) {
      this.syncBuildings();
      this.syncZones();
    }
    this.drawItems();
    this.drawPower();
    this.drawDrills();
    if (this.dragStart && !this.input.activePointer.leftButtonDown()) this.dragStart = null; // Loslassen verpasst
    this.updateGhosts();
    this.updateHover();
    const f = this.factory;
    const key = `${Object.values(f.stock).join(',')}|${f.tiers.waffe},${f.tiers.ruestung}|${f.pots.waffe},${f.pots.ruestung}|${f.storageTier}|${f.powerCap},${f.powerNeed}|${f.boots}|${f.robot}|${Object.values(f.modules).join()},${f.slots},${f.fitted.join()}|${f.ordersMade},${f.orders.length}`;
    if (key !== this.lastKey) {
      const tiers = `${f.tiers.waffe},${f.tiers.ruestung}`;
      if (this.lastKey && tiers !== this.lastKey.split('|')[1]) audio.play('schmiede');
      this.lastKey = key;
      this.events.emit('stock', f.stock);
      this.warnFull();
    }
  }

  rotate() {
    this.rotation = ((this.rotation + 1) % 4) as Dir;
  }

  /** Band bis zum Zeiger legen; über einer Leiste losgelassen wird nichts Verstecktes gebaut. */
  private endBelt(p: Phaser.Input.Pointer) {
    const from = this.dragStart!;
    this.dragStart = null;
    if (!this.blocked(p.x, p.y)) this.placeLine(this.lineTo(from, this.anchorTile(p.x, p.y, 'band')));
  }

  // ---- Finger: tippen, ziehen (Karte oder Band), zwei Finger für Zoom ----

  private fingerDown(p: Phaser.Input.Pointer) {
    if (this.blocked(p.x, p.y)) return;
    this.fingers.set(p, { x: p.x, y: p.y });
    if (this.fingers.size > 1) {
      this.fingerMoved = Infinity;
      this.dragStart = null;
      return;
    }
    this.fingerMoved = 0;
    this.fingerStart = { x: p.x, y: p.y };
    if (this.selected === 'band') this.dragStart = this.anchorTile(p.x, p.y, 'band');
  }

  private fingerMove(p: Phaser.Input.Pointer) {
    const last = this.fingers.get(p);
    if (!last) return;
    const now = { x: p.x, y: p.y };
    const cam = this.cameras.main;
    if (this.fingers.size === 2) {
      const other = [...this.fingers].find(([q]) => q !== p)![1];
      const m = readPinch(last, other, now, other);
      cam.scrollX -= m.dx / cam.zoom;
      cam.scrollY -= m.dy / cam.zoom;
      this.zoomAt(m.mid.x, m.mid.y, m.zoom);
      this.tapped = null;
    } else if (this.fingers.size === 1) {
      this.fingerMoved = Math.max(this.fingerMoved, Math.hypot(now.x - this.fingerStart.x, now.y - this.fingerStart.y));
      // kleines Wackeln beim Tippen verschiebt die Karte nicht
      if (this.fingerMoved < TAP_SLOP) return;
      if (!this.selected) {
        cam.scrollX -= (now.x - last.x) / cam.zoom;
        cam.scrollY -= (now.y - last.y) / cam.zoom;
        this.tapped = null;
      }
    }
    this.fingers.set(p, now);
  }

  private fingerUp(p: Phaser.Input.Pointer) {
    if (!this.fingers.delete(p) || this.fingerMoved === Infinity) return;
    if (this.dragStart) {
      this.endBelt(p);
      return;
    }
    if (this.blocked(p.x, p.y)) return;
    if (this.selected) {
      // Gebäude folgen dem Finger und stehen erst beim Loslassen
      const t = this.anchorTile(p.x, p.y, this.selected);
      this.tryPlace(this.selected, t.x, t.y, this.rotation);
    } else if (this.fingerMoved < TAP_SLOP) {
      if (this.removing) this.removeAt(p.x, p.y);
      else this.tap(p.x, p.y);
    }
  }

  /** Erstes Tippen zeigt die Info, das zweite auf dasselbe Ziel löst aus. Der Aufzug fährt sofort. */
  private tap(sx: number, sy: number) {
    const t = this.tileAt(sx, sy);
    const key = (q: Tile) => this.factory.at(q.x, q.y)?.id ?? this.lockedZoneAt(q.x, q.y)?.id ?? null;
    const target = key(t);
    if (target === null) this.tapped = null;
    else if (this.factory.at(t.x, t.y)?.kind === 'aufzug' || (this.tapped && key(this.tapped) === target)) this.clickBuilding(sx, sy);
    else this.tapped = t;
  }

  /** Am Handy: Abreißen an oder aus. */
  setRemoving(on: boolean) {
    this.setSelected(null);
    this.removing = on;
    this.events.emit('select', null);
  }

  /** Die Fabrik gehört dem Taktgeber, nicht der Szene. */
  get factory(): Factory {
    return host().factory;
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

  toggleSelect(kind: Kind) {
    this.setSelected(this.selected === kind ? null : kind);
  }

  /** Andere Seite der Bauleiste zeigen. */
  flipPage() {
    this.page = 1 - this.page;
    this.setSelected(null);
  }

  setSelected(kind: Kind | null) {
    this.selected = kind;
    this.removing = false;
    this.tapped = null;
    this.drillArea.setVisible(kind !== null && isDrill(kind));
    this.dragStart = null;
    this.events.emit('select', kind);
  }

  /** Knopf im HUD: Bohrer wählen und die Kamera zum Gebiet Ost fahren. */
  pickDrill(kind: DrillKind) {
    if (!isDrillUnlocked(host().progress, kind)) return;
    const { x, y, w, h } = ZONES.find((z) => z.id === DRILL_ZONE)!.rect;
    this.cameras.main.pan((x + w / 2) * TILE, (y + h / 2) * TILE, 500, 'Sine.easeInOut');
    if (this.factory.isUnlocked(DRILL_ZONE)) this.toggleSelect(kind);
    else {
      this.setSelected(null);
      this.events.emit('hint', T.base.drill.needZone);
    }
  }

  /** Fund eines Bohrers oder fertiger Bauteil: Symbol und „+1“ steigen auf. */
  private drawDrills() {
    for (const b of this.factory.all()) {
      const item = isDrill(b.kind) ? DRILLS[b.kind].item : b.kind === 'montagewerk' ? 'bauteil' : null;
      if (!item) continue;
      const before = this.drillSeen.get(b.id) ?? 0;
      this.drillSeen.set(b.id, b.progress);
      if (b.progress >= before) continue;
      const x = (b.x + 1) * TILE, y = b.y * TILE;
      const objs = [this.add.image(x - 14, y, `i-${item}`).setScale(1.3), this.add.text(x, y, '+1', textStyle(18)).setOrigin(0, 0.5)];
      for (const o of objs) o.setDepth(6);
      this.tweens.add({ targets: objs, y: y - 36, alpha: 0, duration: 1400, onComplete: () => objs.forEach((o) => o.destroy()) });
    }
  }

  private blocked(sx: number, sy: number) {
    return this.inputLocked || sy < HUD_TOP || sy > this.scale.height - HUD_BOTTOM || this.hudAreas.some((r) => r.contains(sx, sy));
  }

  /** Linkes oberes Feld eines Gebäudes unter dem Zeiger; 2 × 2 sitzt mittig um den Zeiger. */
  private anchorTile(sx: number, sy: number, kind: Kind): Tile {
    const cam = this.cameras.main;
    const wx = cam.scrollX + cam.width / 2 + (sx - cam.width / 2) / cam.zoom;
    const wy = cam.scrollY + cam.height / 2 + (sy - cam.height / 2) / cam.zoom;
    const off = BUILD[kind].size === 2 ? 0.5 : 0;
    return { x: Math.floor(wx / TILE - off), y: Math.floor(wy / TILE - off) };
  }

  /** Gerade Linie in Zugrichtung (längere Achse); setzt dabei die Drehung. */
  private lineTo(a: Tile, b: Tile): { tiles: Tile[]; dir: Dir } {
    const dx = b.x - a.x, dy = b.y - a.y;
    if (dx === 0 && dy === 0) return { tiles: [a], dir: this.rotation };
    const horizontal = Math.abs(dx) >= Math.abs(dy);
    const n = horizontal ? Math.abs(dx) : Math.abs(dy);
    const sx = horizontal ? Math.sign(dx) : 0, sy = horizontal ? 0 : Math.sign(dy);
    const dir: Dir = horizontal ? (dx > 0 ? 0 : 2) : (dy > 0 ? 1 : 3);
    const tiles: Tile[] = [];
    for (let i = 0; i <= n; i++) tiles.push({ x: a.x + sx * i, y: a.y + sy * i });
    return { tiles, dir };
  }

  private placeLine({ tiles, dir }: { tiles: Tile[]; dir: Dir }) {
    this.rotation = dir;
    const r = placeBeltLine(this.factory, tiles, dir);
    if (r.placed > 0) audio.play('bauen');
    if (r.hint) this.events.emit('hint', T.base.reasons[r.hint]);
  }

  /** Hinweis, sobald eine Sorte neu voll wird. */
  private warnFull() {
    const full = CAPPED.filter((i) => this.factory.isFull(i));
    const fresh = full.filter((i) => !this.fullBefore.includes(i));
    this.fullBefore = full;
    if (fresh.length) this.events.emit('hint', T.base.store.full(fresh.map((i) => T.base.items[i]).join(', ')));
  }

  /** Nach der Abfrage: Lager eine Stufe höher. */
  upgradeStorage() {
    const f = this.factory;
    const r = f.upgradeStorage();
    if (r.ok) {
      audio.play('kaufen');
      this.fullBefore = CAPPED.filter((i) => f.isFull(i));
      this.events.emit('hint', T.base.store.done(f.storageTier, f.capacity()));
    } else this.events.emit('hint', this.storageProblem() ?? '');
  }

  /** Warum das Lager gerade nicht verbessert werden kann; null, wenn es geht. */
  private storageProblem(): string | null {
    const f = this.factory;
    const st = f.storageStatus();
    if (st.ok) return null;
    if (st.reason === 'maxStufe') return T.base.store.max;
    return T.base.store.short(Math.max(0, storageUpgradeCost(f.storageTier)! - f.stock.kristallerz), Math.max(0, storageSteelCost(f.storageTier) - f.stock.stahl));
  }

  /** Klick ohne Bauauswahl: Schmieden sagen, was bis zur nächsten Stufe fehlt; gesperrte Gebiete fragen nach dem Kauf. */
  private clickBuilding(sx: number, sy: number) {
    const t = this.tileAt(sx, sy);
    const b = this.factory.at(t.x, t.y);
    const z = b ? null : this.lockedZoneAt(t.x, t.y);
    if (z) {
      const st = this.factory.zoneStatus(z.id);
      if (st.ok) this.events.emit('askZone', z.id);
      else this.events.emit('hint', this.zoneProblem(z));
      return;
    }
    if (b?.kind === 'aufzug') {
      this.goMission();
      return;
    }
    if (b?.kind === 'lager') {
      const p = this.storageProblem();
      if (p) this.events.emit('hint', p);
      else this.events.emit('askStorage');
      return;
    }
    if (b && CORE_KINDS.includes(b.kind as Kind)) {
      const p = this.coreProblem(b);
      if (p) this.events.emit('hint', p);
      else this.events.emit('askCore', b.x, b.y);
      return;
    }
    if (b?.kind === 'glutofen') {
      const p = this.fuelProblem(b);
      if (p) this.events.emit('hint', p);
      else this.events.emit('askFuel', b.x, b.y);
      return;
    }
    if (b?.kind === 'montagewerk') {
      const p = this.bootsProblem();
      if (p) this.events.emit('hint', p);
      else this.events.emit('askBoots');
      return;
    }
    if (b?.kind === 'roboterwerk') {
      const p = this.robotProblem();
      if (p) this.events.emit('hint', p);
      else this.events.emit('askRobot');
      return;
    }
    if (b?.kind === 'labor') {
      this.events.emit('openLab');
      return;
    }
    if (b?.kind === 'ausgabe') {
      this.events.emit('openPick', b.x, b.y);
      return;
    }
    if (b?.kind === 'handelsposten') {
      this.events.emit('openTrade');
      return;
    }
    if (b && isDrill(b.kind)) {
      const d = DRILLS[b.kind];
      this.events.emit('hint', T.base.drill.rate(d.perMin, T.base.items[d.item], d.layer));
      return;
    }
    const g = b ? gearOf(b) : null;
    if (g && this.factory.tierStatus(g).ok) this.events.emit('askTier', g);
    else if (g) this.events.emit('hint', this.forgeStatus(g));
  }

  /** Warum gerade kein Leuchtkern in die Maschine kann; null, wenn es geht. */
  private coreProblem(b: Building): string | null {
    const st = this.factory.coreStatus(b.x, b.y);
    if (st.ok) return null;
    if (st.reason === 'maxStufe') return T.base.core.max;
    const c = coreCost(b.core)!;
    return T.base.core.short(c.n - this.factory.stock[c.item], T.base.items[c.item], c.item === 'glutstein' ? 3 : 2);
  }

  /** Nach der Abfrage: Leuchtkern einsetzen. */
  addCore(x: number, y: number) {
    const b = this.factory.at(x, y);
    if (!b) return;
    const r = this.factory.addCore(x, y);
    if (!r.ok) {
      this.events.emit('hint', this.coreProblem(b) ?? '');
      return;
    }
    audio.play('kaufen');
    this.events.emit('hint', T.base.core.done(T.base.names[b.kind], T.base.core.roman[b.core]));
  }

  /** Warum gerade kein Glutstein in den Glutofen kann; null, wenn es geht. */
  private fuelProblem(b: Building): string | null {
    const st = this.factory.fuelStatus(b.x, b.y);
    if (st.ok) return null;
    return st.reason === 'voll' ? T.base.oven.full(b.fuel) : T.base.oven.short(GLUTOFEN.load - this.factory.stock.glutstein);
  }

  /** Nach der Abfrage: Glutstein einlegen. */
  addFuel(x: number, y: number) {
    const b = this.factory.at(x, y);
    if (b?.kind !== 'glutofen') return;
    if (!this.factory.addFuel(x, y).ok) {
      this.events.emit('hint', this.fuelProblem(b) ?? '');
      return;
    }
    audio.play('kaufen');
    this.events.emit('hint', T.base.oven.done(b.fuel, GLUTOFEN.max));
  }

  /** Warum gerade keine Stiefel gebaut werden können; null, wenn es geht. */
  private bootsProblem(): string | null {
    const f = this.factory, st = f.bootsStatus();
    if (st.ok) return null;
    return st.reason === 'maxStufe' ? T.base.boots.max : T.base.boots.short(f.boots + 1, bootsCost(f.boots)! - f.stock.bauteil);
  }

  /** Nach der Abfrage: nächste Stufe der Stiefel. */
  buyBoots() {
    const ok = this.factory.buyBoots().ok;
    if (ok) audio.play('kaufen');
    this.events.emit('hint', ok ? T.base.boots.done(this.factory.boots) : this.bootsProblem() ?? '');
  }

  /** Warum gerade kein Grubenroboter gebaut werden kann; null, wenn es geht. */
  private robotProblem(): string | null {
    const f = this.factory, c = robotCost(f.robot);
    if (!c) return T.base.robot.max;
    return f.robotStatus().ok ? null : T.base.robot.short(f.robot + 1, Math.max(0, c.bauteil - f.stock.bauteil), Math.max(0, c.bernstein - f.stock.bernstein), T.base.robot.skill[f.robot + 1]);
  }

  /** Nach der Abfrage: nächste Stufe des Grubenroboters. */
  buyRobot() {
    const ok = this.factory.buyRobot().ok, n = this.factory.robot;
    if (ok) audio.play('kaufen');
    this.events.emit('hint', ok ? T.base.robot.done(n, T.base.robot.skill[n]) : this.robotProblem() ?? '');
  }

  /** Nach der Abfrage: Modul bauen oder verbessern. */
  buyModule(id: ModuleId) {
    const f = this.factory;
    if (!f.buyModule(id).ok) return;
    audio.play('kaufen');
    this.events.emit('hint', T.base.lab.done(T.base.lab.level(T.base.lab.names[id], f.modules[id])));
  }

  /** Nach der Abfrage: nächster Steckplatz. */
  buySlot() {
    if (!this.factory.buySlot().ok) return;
    audio.play('kaufen');
    this.events.emit('hint', T.base.lab.done(T.base.lab.slot(this.factory.slots)));
  }

  toggleModule(id: ModuleId) {
    if (this.factory.toggleModule(id)) audio.play('bauen');
    else this.events.emit('hint', T.base.lab.noSlot);
  }

  /** Auftrag am Handelsposten aus dem Lager liefern. */
  deliver(i: number) {
    const f = this.factory, o = f.orders[i];
    if (!o) return;
    const gain = orderGain(o, f.delivered);
    if (!f.deliver(i)) return;
    audio.play('kaufen');
    this.events.emit('hint', T.base.trade.done(gain, T.base.items[o.pay]));
  }

  /** Nach der Abfrage: nächste Stufe schmieden. Der Ton kommt mit der neuen Stufe von selbst. */
  buyTier(g: GearKind) {
    const ok = this.factory.buyTier(g).ok;
    this.events.emit('hint', ok ? T.base.buyTier.done(T.base.gear[g], this.factory.tiers[g]) : this.forgeStatus(g));
  }

  private lockedZoneAt(x: number, y: number): Zone | null {
    const z = zoneAt(this.factory.map, x, y);
    return z && !this.factory.isUnlocked(z.id) ? z : null;
  }

  /** Warum ein Gebiet gerade nicht gekauft werden kann; null, wenn es geht. */
  private zoneProblem(z: Zone): string | null {
    const st = this.factory.zoneStatus(z.id);
    if (st.ok) return null;
    const names = T.base.zone.names;
    if (st.reason === 'erstNachbar') return T.base.zone.needs(names[z.needs[0]], names[z.needs[1]]);
    if (st.reason === 'zuTeuer') return T.base.zone.short(z.cost.n - this.factory.stock[z.cost.item], T.base.items[z.cost.item]);
    return null;
  }

  /** Info zu einem gesperrten Gebiet beim Darüberfahren. */
  describeZone(z: Zone): string {
    const f = this.factory;
    const lines = [
      T.base.zone.title(T.base.zone.names[z.id]),
      T.base.zone.price(z.cost.n, T.base.items[z.cost.item], f.stock[z.cost.item]),
      T.base.zone.content[z.content ?? 'leer'],
      this.zoneProblem(z) ?? T.base.zone.click,
    ];
    return lines.join('\n');
  }

  /** Nach der Abfrage: Gebiet kaufen, kurz aufhellen. */
  buyZone(id: ZoneId) {
    const r = this.factory.buyZone(id);
    const z = ZONES.find((q) => q.id === id)!;
    if (!r.ok) {
      this.events.emit('hint', this.zoneProblem(z) ?? '');
      return;
    }
    audio.play('kaufen');
    const { x, y, w, h } = z.rect;
    const flash = this.add.rectangle(x * TILE, y * TILE, w * TILE, h * TILE, 0xffffff, 0.45).setOrigin(0).setDepth(6);
    this.tweens.add({ targets: flash, alpha: 0, duration: 600, onComplete: () => flash.destroy() });
    this.events.emit('hint', T.base.zone.bought(T.base.zone.names[id]));
  }

  /** Zeigt gesperrte Gebiete abgedunkelt mit Schloss, Name und Preis. */
  private syncZones() {
    for (const z of ZONES) {
      const locked = !this.factory.isUnlocked(z.id);
      const view = this.zoneViews.get(z.id);
      if (locked && !view) this.zoneViews.set(z.id, this.makeZoneView(z));
      if (!locked && view) {
        for (const o of view) o.destroy();
        this.zoneViews.delete(z.id);
      }
    }
  }

  private makeZoneView(z: Zone): Phaser.GameObjects.GameObject[] {
    const { x, y, w, h } = z.rect;
    const px = x * TILE, py = y * TILE, pw = w * TILE, ph = h * TILE;
    const shade = this.add.tileSprite(px, py, pw, ph, 'sperre').setOrigin(0).setDepth(4);
    const g = this.add.graphics().setDepth(4);
    g.lineStyle(4, 0xffe14d, 0.55);
    const dash = (x1: number, y1: number, x2: number, y2: number) => {
      const len = Math.hypot(x2 - x1, y2 - y1), ux = (x2 - x1) / len, uy = (y2 - y1) / len;
      for (let d = 0; d < len; d += 32) {
        const e = Math.min(d + 20, len);
        g.lineBetween(x1 + ux * d, y1 + uy * d, x1 + ux * e, y1 + uy * e);
      }
    };
    dash(px + 2, py + 2, px + pw - 2, py + 2);
    dash(px + 2, py + ph - 2, px + pw - 2, py + ph - 2);
    dash(px + 2, py + 2, px + 2, py + ph - 2);
    dash(px + pw - 2, py + 2, px + pw - 2, py + ph - 2);
    const cx = px + pw / 2, cy = py + ph / 2;
    const lock = this.add.image(cx, cy - 44, 'schloss').setDepth(4);
    const name = this.add.text(cx, cy + 4, T.base.zone.names[z.id], textStyle(26)).setOrigin(0.5).setDepth(4);
    const price = this.add.text(cx, cy + 36, `${z.cost.n} ${T.base.items[z.cost.item]}`, textStyle(20, z.cost.item === 'leuchterz' ? '#7ff0ff' : '#4da6ff')).setOrigin(0.5).setDepth(4);
    const extra = this.add.text(cx, cy + 64, T.base.zone.label[z.content ?? 'leer'], textStyle(17, '#d6c8ff')).setOrigin(0.5).setDepth(4);
    return [shade, g, lock, name, price, extra];
  }

  /** Angezeigte Leuchtkern-Kristalle (für den Rauchtest). */
  coreViews(): number {
    let n = 0;
    for (const objs of this.cores.values()) n += objs.length - 1;
    return n;
  }

  /** Anzahl der angezeigten Sperren (für den Rauchtest). */
  lockedViews(): number {
    return this.zoneViews.size;
  }

  /** Sternenbaum und Neugründung. */
  goStars() {
    host().save();
    this.scene.start('stars');
  }

  /** Aufzug: hinab zur Klassenwahl und in den Einsatz. */
  goMission() {
    host().save();
    this.scene.start('menu');
  }

  /** Was die nächste Stufe kostet und was davon noch fehlt; null ab der Höchststufe. */
  forgePrice(g: GearKind): { cost: string; missing: string } | null {
    const f = this.factory, s = f.stock, I = T.base.items;
    const c = forgeCost(g, f.tiers[g]);
    if (!c) return null;
    const list: [number, number, string][] = [
      [c.crystal, s.kristallerz, I.kristallerz], [c.parts, f.pots[g], I[FORGES[g].item]], [c.bauteile, s.bauteil, I.bauteil], [c.steel, s.stahl, I.stahl], [c.glut, s.glutstein, I.glutstein],
    ];
    return { cost: T.base.price(list.map(([n, , item]) => [n, item])), missing: T.base.price(list.map(([n, have, item]) => [Math.max(0, n - have), item === I.eisenbarren ? T.base.byBelt(item) : item])) };
  }

  /** „Es fehlen 10 Kristallerz und 6 Waffenteile für Stufe 2“ und Ähnliches. */
  forgeStatus(g: GearKind): string {
    const p = this.forgePrice(g), next = this.factory.tiers[g] + 1;
    if (!p) return T.base.maxTier;
    return p.missing ? T.base.missing(p.missing, next) : T.base.buyTier.offer(next);
  }

  private tryPlace(kind: Kind, x: number, y: number, dir: Dir) {
    const r = this.factory.place(kind, x, y, dir);
    if (!r.ok) this.events.emit('hint', T.base.reasons[r.reason]);
    else {
      audio.play('bauen');
      const b = this.factory.at(x, y)!;
      if (kind === 'generator' && !this.factory.neighbors(b).some((o) => o.kind === 'kessel')) this.events.emit('hint', T.base.power.noKessel);
      if (kind === 'glutofen') {
        this.setSelected(null);
        this.events.emit('hint', T.base.oven.built);
      }
      if (kind === 'montagewerk') {
        this.setSelected(null);
        this.events.emit('hint', T.base.assembly.built);
      }
      if (kind === 'roboterwerk') {
        this.setSelected(null);
        this.events.emit('hint', T.base.robot.built);
      }
      if (kind === 'labor') {
        this.setSelected(null);
        this.events.emit('hint', T.base.lab.built);
      }
      if (kind === 'ausgabe') this.events.emit('hint', T.base.pick.built);
      if (kind === 'handelsposten') {
        this.setSelected(null);
        // der erste Handelsposten einer Kolonie bringt gleich Aufträge mit
        if (this.factory.ordersMade === 0) this.factory.refillOrders(host().progress.bossesBeaten);
        this.events.emit('hint', T.base.trade.built);
      }
      if (isDrill(kind)) {
        this.setSelected(null);
        this.events.emit('hint', T.base.drill.built(DRILLS[kind].perMin, T.base.items[DRILLS[kind].item]));
      }
    }
  }

  private removeAt(sx: number, sy: number) {
    const t = this.tileAt(sx, sy);
    const b = this.factory.at(t.x, t.y);
    if (!b) return;
    if (b.kind === 'aufzug') this.events.emit('hint', T.base.noRemove);
    else if (this.factory.remove(t.x, t.y)) audio.play('abreissen');
  }

  private updateGhosts() {
    const p = this.input.activePointer;
    let used = 0;
    // am Handy nur, solange genau ein Finger auf der Karte liegt
    const aiming = !isTouch() || (this.fingers.size === 1 && this.fingerMoved < Infinity);
    if (this.selected && aiming && !this.blocked(p.x, p.y)) {
      const kind = this.selected;
      const here = this.anchorTile(p.x, p.y, kind);
      const { tiles, dir } = this.dragStart ? this.lineTo(this.dragStart, here) : { tiles: [here], dir: this.rotation };
      const size = BUILD[kind].size;
      let budget = this.factory.stock.eisenbarren;
      const price = BUILD[kind].cost.eisenbarren ?? 0;
      for (const t of tiles) {
        const g = this.ghosts[used] ?? (this.ghosts[used] = this.add.image(0, 0, 'b-band').setDepth(5).setAlpha(0.6));
        used++;
        const ok = this.factory.check(kind, t.x, t.y, dir).ok && budget >= price;
        if (ok) budget -= price;
        g.setTexture(`b-${kind}`).setPosition((t.x + size / 2) * TILE, (t.y + size / 2) * TILE)
          .setAngle(kind === 'band' ? dir * 90 : 0).setTint(ok ? 0x9dff9d : 0xff7777).setVisible(true);
      }
    }
    for (let i = used; i < this.ghosts.length; i++) this.ghosts[i].setVisible(false);
  }

  private updateHover() {
    if (isTouch()) {
      const q = this.inputLocked ? null : this.tapped;
      const at = q && this.factory.at(q.x, q.y), zone = q && !at ? this.lockedZoneAt(q.x, q.y) : null;
      const cam = this.cameras.main;
      const pos = (v: number, scroll: number, size: number) => ((v + 0.5) * TILE - scroll - size / 2) * cam.zoom + size / 2;
      this.events.emit('hover', at ? this.describe(at) : zone ? this.describeZone(zone) : null, q ? pos(q.x, cam.scrollX, cam.width) : 0, q ? pos(q.y, cam.scrollY, cam.height) : 0);
      return;
    }
    const p = this.input.activePointer;
    if (this.selected || this.blocked(p.x, p.y)) {
      this.events.emit('hover', null);
      return;
    }
    const t = this.tileAt(p.x, p.y);
    const b = this.factory.at(t.x, t.y);
    const z = b ? null : this.lockedZoneAt(t.x, t.y);
    this.events.emit('hover', b ? this.describe(b) : z ? this.describeZone(z) : null, p.x, p.y);
  }

  /** Text für die Info beim Darüberfahren. */
  describe(b: Building): string {
    const seconds = (ticks: number) => machineSeconds(ticks, b.core, this.factory.machineBoost, this.factory.powerBonus);
    const lines: string[] = [b.core ? T.base.core.title(T.base.names[b.kind], T.base.core.roman[b.core]) : T.base.names[b.kind]];
    const pct = (ticks: number) => T.base.progress(Math.round((b.progress / (ticks * PROGRESS_SCALE)) * 100));
    if (b.kind === 'band') {
      lines.push(b.slot ? T.base.carries(T.base.items[b.slot.item]) : T.base.empty);
      if (b.slot && this.factory.across(b.x + DX[b.dir], b.y + DY[b.dir], b.dir)?.kind === 'lager' && this.factory.isFull(b.slot.item)) lines.push(T.base.store.jam);
    }
    else if (b.kind === 'teiler') lines.push(T.base.splitter, b.slot ? T.base.carries(T.base.items[b.slot.item]) : T.base.empty);
    else if (b.kind === 'kreuzung') lines.push(T.base.crossing);
    else if (b.kind === 'labor') {
      const f = this.factory, L = T.base.lab;
      lines.push(L.what, L.fitted(f.fitted.length, f.slots, f.fitted.map((id) => L.level(L.names[id], f.modules[id])).join(', ')), L.offer);
    } else if (b.kind === 'ausgabe') {
      const P = T.base.pick;
      lines.push(P.what, P.now(b.pick && T.base.items[b.pick]));
      if (b.pick && b.outBuf.length === 0 && this.factory.stock[b.pick] <= AUSGABE.keep) lines.push(P.low(AUSGABE.keep));
      lines.push(P.offer);
    } else if (b.kind === 'handelsposten') {
      const f = this.factory, H = T.base.trade;
      lines.push(H.what, H.open(f.orders.length), H.fame(f.delivered, fame(f.delivered)), H.offer);
    } else if (b.kind === 'mine') {
      lines.push(T.base.mines(T.base.items[MINED[mineOre(this.factory, b)]], seconds(MINE_TICKS)));
      lines.push(T.base.output(listItems(b.outBuf)));
    } else if (b.kind === 'schmelze') {
      lines.push(T.base.recipe(seconds(SMELT_TICKS)), pct(SMELT_TICKS));
      lines.push(T.base.input(listItems(b.inBuf)), T.base.output(listItems(b.outBuf)));
    } else if (isProducer(b.kind)) {
      const { ticks, recipe } = PRODUCERS[b.kind];
      lines.push(T.base.recipes[b.kind](seconds(ticks)), pct(ticks));
      const [first, second] = (Object.keys(recipe) as Item[]).map((i) => T.base.items[i]);
      const missing = recipeMissing(b);
      if (recipeJammed(b)) lines.push(b.kind === 'werkbank' ? T.base.jammed('Eisen', 'Kupfer') : T.base.jammed(first, second));
      else if (missing.length) lines.push(T.base.waitsFor(missing.map((i) => T.base.items[i]).join(' und ')));
      lines.push(T.base.input(listItems(b.inBuf)), T.base.output(listItems(b.outBuf)));
    } else if (gearOf(b)) {
      const g = gearOf(b)!;
      const f = this.factory;
      const cost = forgeCost(g, f.tiers[g]);
      lines.push(T.base.tier(T.base.gear[g], f.tiers[g]), T.base.forgeEffect[g]);
      if (cost?.parts) lines.push(T.base.pot(f.pots[g], cost.parts, T.base.items[FORGES[g].item]));
      if (cost?.bauteile) lines.push(T.base.partNeed(cost.bauteile, f.stock.bauteil));
      if (cost) lines.push(T.base.crystalNeed(cost.crystal, f.stock.kristallerz));
      if (cost?.steel) lines.push(T.base.steelNeed(cost.steel, f.stock.stahl));
      if (cost?.glut) lines.push(T.base.glutNeed(cost.glut, f.stock.glutstein));
      if (f.tierStatus(g).ok) lines.push(T.base.buyTier.offer(f.tiers[g] + 1));
      if (!cost) lines.push(T.base.maxTier);
    } else if (b.kind === 'kessel') {
      lines.push(T.base.power.kessel([...this.factory.steam.values()].filter((k) => k === b).length, KESSEL_GENERATORS));
      if (b.inBuf.length === 0) lines.push(T.base.waitsFor(T.base.items.kohle));
      lines.push(T.base.input(listItems(b.inBuf)));
    } else if (b.kind === 'generator') {
      lines.push(this.steamProblem(b) ?? T.base.power.gives(GENERATOR_MW));
    } else if (b.kind === 'glutofen') {
      const load = this.factory.glutLoad;
      lines.push(b.fuel > 0 ? T.base.oven.gives(GLUTOFEN.mw) : T.base.oven.off, T.base.oven.fuel(b.fuel, GLUTOFEN.max));
      if (b.fuel > 0) lines.push(load > 0 ? T.base.oven.left(Math.ceil(((b.fuel * GLUTOFEN.mw * GLUTOFEN.stoneTicks - b.progress) / load) * TICK_MS / 60000)) : T.base.oven.idle);
      lines.push(this.fuelProblem(b) ?? T.base.oven.offer(GLUTOFEN.load, this.factory.stock.glutstein));
    } else if (b.kind === 'montagewerk') {
      const f = this.factory, mw = f.assembly, missing = f.assemblyMissing(b), A = T.base.assembly;
      const time = (part: number) => (MONTAGEWERK.ticks * TICK_MS) / 1000 / part / f.machineBoost;
      lines.push(mw > 0 ? A.recipe(time(mw / MONTAGEWERK.mw)) : A.idle(time(1), MONTAGEWERK.mw), pct(MONTAGEWERK.ticks));
      lines.push(missing.length ? T.base.waitsFor(missing.map((i) => T.base.items[i]).join(' und ')) : A.power(mw, MONTAGEWERK.mw));
      lines.push(missing.length ? A.steel : T.base.input(listItems(b.inBuf)), A.stock(f.stock.bauteil, f.stock.magneterz), T.base.boots.have(f.boots));
      lines.push(this.bootsProblem() ?? T.base.boots.offer(f.boots + 1, bootsCost(f.boots)!));
    } else if (b.kind === 'roboterwerk') {
      const f = this.factory, R = T.base.robot, c = robotCost(f.robot);
      lines.push(R.what, R.have(f.robot));
      for (let i = 1; i <= f.robot; i++) lines.push(`· ${R.skill[i]}`);
      if (c) lines.push(R.stock(f.stock.bauteil, f.stock.bernstein));
      lines.push(this.robotProblem() ?? R.offer(f.robot + 1, c!.bauteil, c!.bernstein, R.skill[f.robot + 1]));
    } else if (isDrill(b.kind)) {
      const d = DRILLS[b.kind];
      lines.push(T.base.drill.rate(d.perMin, T.base.items[d.item], d.layer));
      lines.push(T.base.drill.next(Math.ceil(((drillTicks(d.perMin) - b.progress) * TICK_MS) / 1000)), d.item === 'glutstein' && this.factory.has('glutofen') ? T.base.drill.fuels : T.base.drill.note);
    } else if (b.kind === 'lager') {
      const f = this.factory, cap = f.capacity(), it = T.base.items, line = (i: Item) => T.base.store.line(it[i], f.stock[i], cap);
      lines[0] = T.base.store.title(f.storageTier);
      lines.push(T.base.store.cap(cap));
      lines.push(`${line('eisenbarren')} · ${line('kupferbarren')}`, `${line('eisenerz')} · ${line('kupfererz')}`, `${line('waffenteil')} · ${line('kohle')} · ${line('stahl')}`);
      for (const pair of [['titanerz', 'quarz'], ['titanbarren', 'glas'], ['schaltkreis', 'titanstahl']] as Item[][]) if (pair.some((i) => f.stock[i] > 0)) lines.push(pair.map(line).join(' · '));
      if (f.stock.leuchterz > 0) lines.push(T.base.glowInStorage(f.stock.leuchterz));
      if (f.stock.glutstein > 0) lines.push(T.base.glutInStorage(f.stock.glutstein));
      if (f.stock.magneterz > 0) lines.push(T.base.magnetInStorage(f.stock.magneterz));
      if (f.stock.bauteil > 0) lines.push(T.base.partsInStorage(f.stock.bauteil));
      if (f.stock.bernstein > 0) lines.push(T.base.amberInStorage(f.stock.bernstein));
      const cost = storageUpgradeCost(f.storageTier);
      lines.push(cost === null ? T.base.store.max : this.storageProblem() ?? T.base.store.upgrade(f.storageTier + 1, cost, storageSteelCost(f.storageTier)));
    }
    else lines.push(T.base.elevator);
    if (CORE_KINDS.includes(b.kind as Kind) && this.factory.powerBonus > 0) lines.push(T.base.power.machine(this.factory.powerBonus));
    const next = CORE_KINDS.includes(b.kind as Kind) ? coreCost(b.core) : null;
    if (next !== null) lines.push(T.base.core.offer(T.base.core.roman[b.core + 1], next.n, T.base.items[next.item], T.base.core.effect[b.core + 1]));
    return lines.join('\n');
  }

  /** Warum ein Dampfgenerator gerade keinen Dampf hat; null, wenn er läuft. */
  private steamProblem(b: Building): string | null {
    if (this.factory.steam.has(b)) return null;
    const boilers = this.factory.neighbors(b).filter((o) => o.kind === 'kessel');
    if (boilers.length === 0) return T.base.power.noKessel;
    return boilers.some((k) => k.inBuf.length > 0) ? T.base.power.busy(KESSEL_GENERATORS) : T.base.power.noCoal;
  }

  saveNow() {
    host().save();
  }

  /** Löscht den Spielstand und baut die Startbasis neu. */
  resetGame() {
    host().reset();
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
      const img = this.add.image((b.x + b.size / 2) * TILE, (b.y + b.size / 2) * TILE, `b-${b.kind}`).setDepth(b.size === 1 ? 1 : 3);
      if (b.kind === 'band') img.setAngle(b.dir * 90);
      this.images.set(b.id, img);
    }
    // Leuchtkerne: türkises Glühen unter der Maschine, je Stufe ein Kristall oben rechts
    for (const b of this.factory.all()) {
      const have = this.cores.get(b.id);
      if ((have ? have.length - 1 : 0) === b.core) continue;
      have?.forEach((o) => o.destroy());
      this.cores.delete(b.id);
      if (!b.core) continue;
      const cx = (b.x + 1) * TILE, cy = (b.y + 1) * TILE;
      const glow = this.add.image(cx, cy, 'kernglow').setDepth(2.5).setAlpha(0.85);
      this.tweens.add({ targets: glow, alpha: 0.5, scale: 1.08, yoyo: true, repeat: -1, duration: 900, ease: 'Sine.easeInOut' });
      const objs: Phaser.GameObjects.Image[] = [glow];
      for (let i = 0; i < b.core; i++) objs.push(this.add.image(cx + 26 - i * 13, cy - 27, i === 2 ? 'glutkern' : 'kern').setDepth(4));
      this.cores.set(b.id, objs);
    }
    for (const [id, objs] of this.cores) {
      if (!alive.has(id)) {
        objs.forEach((o) => o.destroy());
        this.cores.delete(id);
      }
    }
    for (const [id, img] of this.images) {
      if (!alive.has(id)) {
        img.destroy();
        this.images.delete(id);
      }
    }
  }

  /** Maschinen mit Strom leuchten gelb, mit Glutofen orange; ein kaltes Kraftwerk wird grau. */
  private drawPower() {
    const f = this.factory;
    // Das Montagewerk leuchtet nur, wenn es selbst Strom bekommt
    const lit = (b: Building) => (b.kind === 'montagewerk' ? f.assembly > 0 : f.powerBonus > 0 && CORE_KINDS.includes(b.kind as Kind));
    const on = new Set<number>();
    let oven: Building | null = null;
    for (const b of f.all()) {
      if (b.kind === 'kessel' || b.kind === 'generator') {
        const hot = b.kind === 'kessel' ? b.inBuf.length > 0 : f.steam.has(b);
        this.images.get(b.id)?.setTint(hot ? 0xffffff : 0x8a8a9a);
      } else if (b.kind === 'glutofen') {
        this.images.get(b.id)?.setTint(b.fuel > 0 ? 0xffffff : 0x8a8a9a);
        if (b.fuel > 0) oven = b;
      } else if (lit(b)) {
        on.add(b.id);
        if (this.powered.has(b.id)) continue;
        const cx = (b.x + 1) * TILE, cy = (b.y + 1) * TILE;
        this.powered.set(b.id, [this.add.image(cx, cy, 'stromglow').setDepth(2.4).setAlpha(0.6), this.add.image(cx - 25, cy + 24, 'blitz').setDepth(4)]);
      }
    }
    for (const [id, objs] of this.powered) {
      if (on.has(id)) continue;
      objs.forEach((o) => o.destroy());
      this.powered.delete(id);
    }
    const tint = f.glutLoad > 0 ? 0xff8040 : 0xffffff;
    for (const objs of this.powered.values()) objs[0].setTint(tint);
    if (oven) {
      this.ovenGlow ??= this.add.image(0, 0, 'stromglow').setDepth(2.4).setTint(0xff8040).setScale(1.25);
      this.ovenGlow.setPosition((oven.x + 1) * TILE, (oven.y + 1) * TILE).setAlpha(0.75 + 0.2 * Math.sin(this.time.now / 350));
    }
    this.ovenGlow?.setVisible(oven !== null);
  }

  /** Maschinen, die gerade mit Strom leuchten (für den Rauchtest). */
  poweredViews(): number {
    return this.powered.size;
  }

  private drawItems() {
    const frac = host().frac;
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
    const t = Math.min((s.age + frac) / this.factory.beltTicks, 1);
    // hinter einer Kreuzung ist der Weg entsprechend länger
    let tiles = 1;
    while (this.factory.at(b.x - DX[s.from] * tiles, b.y - DY[s.from] * tiles)?.kind === 'kreuzung') tiles++;
    const back = (1 - t) * TILE * tiles;
    return [cx - DX[s.from] * back, cy - DY[s.from] * back];
  }
}
