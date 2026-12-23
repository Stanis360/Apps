import { TAXI } from '../logic/taxi';
import { drawBall } from './ball';
import { Worn } from './worn';
import { drawTaxi } from './taxi';
import { BOMB, BOSS, BOUNCE, BUILDS, DAMAGE, FROG, JELLY, MAP, NUT, OBJECTS, PLAYER, PUFFER, PUPPET, type BuildId, type Item, PEST, SPLASH, STRONG, TURRET } from '../logic/balance';
import { GULL } from '../logic/gull';
import { TREASURE } from '../logic/treasure';
import { drawRod, drawShoal } from './fishing';
import { frisbeeAt, GADGET } from '../logic/gadgets';
import { season } from '../logic/season';
import { lantern, lightChain } from './lights';
import { drawAura, drawGear } from './pests';
import { bubble, diveCamera, drawBuoy, paintDive } from './dive';
import type { Dive, DiveEvent } from '../logic/dive';
import { drawBoard, drawFlotsam, drawShark, drawWake } from './surf';
import { surfing } from '../logic/surf';
import { TASK } from '../logic/tasks';
import { nearFire, boatOf, centerOf, fed, fullHp, isHoned, placeProblem } from '../logic/actions';
import { clockAt, seaLevel } from '../logic/clock';
import { bouncing, dashing, leaping, depthAt, hop, maxHp } from '../logic/sim';
import { heightAt, startOf } from '../logic/island';
import { sinks, type IslandDef } from '../logic/islands';
import type { Building, Crab, CreatureKind, Game, GameEvent, World } from '../logic/state';
import { BALL_TEXT, FISH_TEXT, ITEM, PEST_TEXT, STREAK_TEXT } from '../texts/de';
import { DEFAULT_LOOK, type Look } from '../logic/achievements';
import { drawBoss, drawCrab, drawFlame, FLAME, drawFrog, type CrabKind, drawPlayer, star, drawGull, drawJelly, drawPuffer } from './figures';
import { makeDecor, type Decor } from './decor';
import { cameraSprite, sightSprite } from './sights';
import { perkSprite, bottleSprite, treasureSprite, flagSprite, pearlSprite, dolphinSprite, bounceSprite, GLOW_LIGHT, shroomLight, barrelSprite, buildingSprite, chuteSprite, crabMark, linerSprite, parcelSprite, traderSprite, decorSprite, draw, drawCast, drawSwaying, itemSprite, objectSprite, treeKind, wreckSprite } from './sprites';
import { Ground } from './ground';
import { fineHeights, paintTerrain, type FineHeights } from './terrain';
import { Water } from './water';
import { pants } from '../logic/visits';
import { boatX, thingY, type Voyage, type VoyageEvent } from '../logic/voyage';
import { LANE, paintVoyage, seaChart } from './voyage';
import { cloudShadows, drawBolt, drawSky, driftingLeaves, rainRings, sunRays } from './sky';
import { dancing, eveningNow, type EveningKind } from '../logic/evening';
import { WEATHER, weatherNow, weatherStrength } from '../logic/weather';

interface Bit { x: number; y: number; z: number; vx: number; vy: number; vz: number; life: number; max: number; color: string; size: number }
interface Label { x: number; y: number; text: string; life: number; color: string; size?: number }
export interface Ghost { kind: BuildId; tx: number; ty: number }

const CHIPS = { wood: ['#c69355', '#8a5a34'], stone: ['#b7b8b1', '#7d8286'], plant: ['#8fa044', '#5b9f59'], crab: ['#ff8a66', '#ffd9c2'] };

/** Was am Tag durch die Luft segelt. */
const LEAVES: Partial<Record<IslandDef['look'], string[]>> = { beach: ['#f7b7c9', '#fff1d6', '#a9cf6a'], jungle: ['#7fb04a', '#c9a13e', '#f08fb0', '#4f8f45'], glow: ['#b58cf0', '#7fe0d8', '#e9b8f5'] };
/** Krabben-Disco: Schläge je Sekunde wie in der Musik, dazu die Farben. */
const BEAT = 118 / 60;
const DISCO = ['#ff7ad0', '#7ae6ff', '#ffe066', '#a6ff8a'];
const DISCO_LIGHT = ['255,70,180', '70,200,255', '255,200,60', '120,255,110', '180,100,255'];

/** Jedes zweite verstärkte Bauwerk trägt eine Laterne. */
const lanternOn = (b: { kind: BuildId; strong?: boolean; tx: number; ty: number }) => !!b.strong && b.kind !== 'trap' && b.kind !== 'fire' && (b.kind === 'turret' || (b.tx + b.ty) % 2 === 0);

export class Renderer {
  private c: CanvasRenderingContext2D;
  private dark = document.createElement('canvas');
  private water = new Water();
  private fine!: FineHeights;
  private ground = Ground.create(new URLSearchParams(location.search).get('boden') === 'shader');
  /** Nur ohne WebGL. */
  private painted: HTMLCanvasElement | null = null;
  private decor: Decor[][] = [];
  private shade = document.createElement('canvas');
  private vignette: CanvasGradient | null = null;
  private bits: Bit[] = [];
  private labels: Label[] = [];
  private scorch: { x: number; y: number; life: number }[] = [];
  /** Besiegte Angreifer kippen auf den Rücken und verblassen. */
  private fallen: { kind: CreatureKind; x: number; y: number; life: number; dir: number }[] = [];
  private bolts: { x: number; y: number; life: number; seed: number }[] = [];
  private flash = 0;
  /** Spur des Surfbretts, neueste zuerst, und seine letzte Richtung. */
  private wake: { x: number; y: number; angle: number; at: number }[] = [];
  private heading = 0;
  /** Druckwellen und Rollstaub: wachsen und verblassen. */
  private rings: { x: number; y: number; r: number; life: number; max: number; color: string; soft?: boolean }[] = [];
  /** Bogen des letzten Schlags. */
  private slash: { at: number; angle: number; reach: number; wide: boolean; lunge?: boolean } | null = null;
  private ghosts: { x: number; y: number; facing: number; life: number }[] = [];
  /** So lange steht das Bild nach einem starken Treffer still. main.ts zieht es ab. */
  freeze = 0;
  /** Restliche Sekunden Zeitlupe nach knappem Ausweichen. */
  slowmo = 0;
  private shake = 0;
  private hurtFlash = 0;
  private wobble = new Map<string, number>();
  private smokeAt = 0;
  get shader() { return !!this.ground; }
  cam = { x: MAP / 2, y: MAP / 2 };
  unit = 48;
  look: Look = DEFAULT_LOOK;
  /** Winkende Urlauber in der Schlussszene. */
  guests: { x: number; y: number; stripes: string }[] = [];
  calm = matchMedia('(prefers-reduced-motion: reduce)').matches;

  constructor(private canvas: HTMLCanvasElement) {
    this.c = canvas.getContext('2d', { alpha: false })!;
  }

  load(world: World, game: Game) {
    this.fine = fineHeights(world.island);
    this.ground?.load(world.island, this.fine);
    this.painted = this.ground ? null : paintTerrain(world.island, this.fine);
    this.decor = makeDecor(world.island);
    this.glows = world.island.def.look === 'glow';
    this.sprung.clear();
    this.steps = [];
    this.bits = [];
    this.labels = [];
    this.scorch = [];
    this.still = this.healAt = 0;
    this.worn = new Worn(world.island.def.look, (x, y) => heightAt(world.island.heights, x, y));
    this.bolts = [];
    this.fallen = [];
    this.flash = 0;
    this.wake = [];
    this.rings = [];
    this.ghosts = [];
    this.slash = null;
    this.guests = [];
    this.crater = this.findCrater(world);
    this.liner = this.findLiner(world, game);
    this.depart = null;
    this.cam = { x: game.player.x, y: game.player.y };
  }

  /** Liegeplatz des gesunkenen Kreuzfahrtschiffs, nur auf der Strandinsel der Geschichte. */
  private liner: { x: number; y: number; h: number } | null = null;
  private findLiner(w: World, g: Game) {
    if (g.islandIndex !== 0 || g.trip || g.mission) return null;
    const { x, y } = startOf(w.island), deep = (a: number, b: number) => a > 2 && b > 2 && a < MAP - 2 && b < MAP - 2 && this.heightOf(a, b) < -0.4;
    // Am liebsten rechts unten vom Start, dort verdeckt sie auch das Menü nicht.
    const tries = [[0.5, 0.7, 0.9, 0.3], [1.2, 1.57, 1.95, 2.3, 2.6, 0, 3.1, -0.5, -2.6]].flatMap((angles, i) => Array.from({ length: 36 }, (_, n) => 5 + n * 0.5).filter((r) => i || r < 13).flatMap((r) => angles.map((a) => [r, a])));
    for (const [r, a] of tries) {
      const px = x + Math.cos(a) * r, py = y + Math.sin(a) * r;
      if ([-4.2, -2, 0, 2, 4.2].every((d) => deep(px + d, py) && deep(px + d, py - 1.4) && deep(px + d, py + 0.8))) return { x: px, y: py, h: this.heightOf(px, py) };
    }
    return null;
  }
  /** Fußspuren im Sand, verblassen nach ein paar Sekunden. */
  private steps: { x: number; y: number; a: number; life: number }[] = [];
  private lastStep = { x: 0, y: 0, side: 1 };
  private drawSteps(g: Game, sea: number, dt: number, sand: number, X: (x: number) => number, Y: (y: number) => number) {
    const p = g.player, h = this.heightOf(p.x, p.y), last = this.lastStep, gone = Math.hypot(p.x - last.x, p.y - last.y);
    if (gone > 0.42) {
      const a = Math.atan2(p.y - last.y, p.x - last.x), side = -last.side;
      if (gone < 1.2 && h > sea + 0.05 && h < sand && !bouncing(g)) this.steps.push({ x: p.x + Math.cos(a + 1.57) * 0.11 * side, y: p.y + 0.18 + Math.sin(a + 1.57) * 0.09 * side, a, life: 7 });
      this.lastStep = { x: p.x, y: p.y, side };
    }
    const c = this.c, u = this.unit;
    this.steps = this.steps.filter((s) => (s.life -= dt) > 0 && this.heightOf(s.x, s.y) > sea);
    for (const s of this.steps) { c.fillStyle = `rgba(70,46,30,${Math.min(0.3, s.life * 0.08)})`; c.beginPath(); c.ellipse(X(s.x), Y(s.y), u * 0.1, u * 0.055, s.a, 0, 7); c.fill(); }
  }

  private leap = -1;
  /** Alle paar Sekunden springt irgendwo im tiefen Wasser ein Delfin. */
  private drawDolphin(lit: boolean, sea: number, view: { x0: number; y0: number; x1: number; y1: number }, X: (x: number) => number, Y: (y: number) => number) {
    if (this.calm) return;
    const c = this.c, u = this.unit, now = performance.now() / 1000, turn = Math.floor(now / 6), t = (now - turn * 6) / 1.3;
    if (t > 1.25) return;
    const roll = (n: number) => { const v = Math.sin(turn * 12.9898 + n * 78.233) * 43758.5453; return v - Math.floor(v); };
    const dir = roll(3) > 0.5 ? 1 : -1;
    // Ein paar Stellen probieren, bis eine im tiefen Wasser liegt.
    for (let i = 0; i < 6; i++) {
      const x0 = view.x0 + 3 + roll(i) * (view.x1 - view.x0 - 6), y = view.y0 + 2 + roll(i + 9) * (view.y1 - view.y0 - 3);
      if ([-1.6, 0, 1.6].some((d) => this.heightOf(x0 + d, y) > sea - 2) || (this.liner && Math.hypot(this.liner.x - x0, this.liner.y - y) < 6.5)) continue;
      const span = 1.7, at = Math.min(1, t), x = x0 + dir * (at * 2 - 1) * span, up = Math.sin(at * Math.PI) * 1.35;
      for (const [end, from] of [[x0 - dir * span, 0], [x0 + dir * span, 0.9]] as const) {
        const w = (t - from) / 0.4;
        if (w > 0 && w < 1) { c.strokeStyle = `rgba(234,252,244,${0.8 * (1 - w)})`; c.lineWidth = u * 0.06; for (const k of [0.4, 0.75]) { c.beginPath(); c.ellipse(X(end), Y(y), u * (k + w * 0.6), u * (k + w * 0.6) * 0.4, 0, 0, 7); c.stroke(); } }
      }
      if (this.leap !== turn) { this.leap = turn; this.burst(x0 - dir * span, y, ['#ffffff', '#cfeef2'], 9, 1.2); }
      if (t >= 1) return;
      const s = dolphinSprite(lit), k = (u / 32) * 1.1, slope = -Math.cos(at * Math.PI) * 0.85;
      c.fillStyle = 'rgba(8,40,60,.25)'; c.beginPath(); c.ellipse(X(x), Y(y), u * 0.7, u * 0.18, 0, 0, 7); c.fill();
      c.save(); c.beginPath(); c.rect(X(x) - u * 2, Y(y) - u * 4, u * 4, u * 4); c.clip();
      c.translate(X(x), Y(y - up + 0.25)); c.scale(dir, 1); c.rotate(slope); c.drawImage(s.image, -s.ax * k, -s.ay * k, s.w * k, s.h * k); c.restore();
      return;
    }
  }

  private drawLiner(X: (x: number) => number, Y: (y: number) => number, sea: number) {
    const q = this.liner, c = this.c, u = this.unit;
    if (!q) return;
    // Mit jeder Flut sinkt sie ein Stück tiefer.
    const t = this.calm ? 0 : performance.now() / 1000, s = linerSprite(), k = u / 32, sunk = Math.min(5.4, Math.max(0, sea - 1) * 0.72) * u + Math.sin(t * 0.7) * u * 0.05, x = X(q.x), y = Y(q.y);
    c.fillStyle = 'rgba(8,40,60,.3)'; c.beginPath(); c.ellipse(x, y + u * 0.1, u * 4.7, u * 0.95, 0, 0, 7); c.fill();
    c.save(); c.beginPath(); c.rect(x - s.w * k, y - s.h * k * 1.2, s.w * k * 2, s.h * k * 1.2); c.clip();
    c.translate(x, y + sunk); c.rotate(Math.sin(t * 0.5) * 0.008); c.drawImage(s.image, -s.ax * k, -s.ay * k, s.w * k, s.h * k); c.restore();
    c.lineWidth = u * 0.07;
    for (let i = 0; i < 3; i++) { const w = (t * 0.25 + i / 3) % 1; c.strokeStyle = `rgba(234,252,244,${0.6 * (1 - w)})`; c.beginPath(); c.ellipse(x - u * 0.2, y, u * (3.9 + w * 1.3), u * (0.35 + w * 0.6), 0, 0.05, Math.PI - 0.05); c.stroke(); }
  }

  /** Abfahrt: Das Boot rutscht zum Wasser und segelt davon. t in Sekunden. */
  depart: { t: number; angle: number } | null = null;
  private sailed() {
    const d = this.depart!, far = Math.min(1.1 * d.t * d.t, 3.6 + (d.t - 1.8) * 4.6);
    return { x: Math.cos(d.angle) * far, y: Math.sin(d.angle) * far };
  }

  private crater: { x: number; y: number; r: number } | null = null;
  private findCrater(w: World) {
    const lava = w.island.def.lava;
    if (lava === undefined) return null;
    let n = 0, x = 0, y = 0;
    this.fine.forEach((h, i) => { if (h > lava) { n++; x += i % (MAP * 8); y += Math.floor(i / (MAP * 8)); } });
    return n ? { x: x / n / 8, y: y / n / 8, r: Math.sqrt(n / Math.PI) / 8 } : null;
  }

  resize() {
    const ratio = Math.min(2, devicePixelRatio || 1) * this.quality;
    this.canvas.width = Math.round(innerWidth * ratio);
    this.canvas.height = Math.round(innerHeight * ratio);
    this.vignette = null;
    this.unit = Math.max(34, Math.min(62, Math.max(innerHeight / 16, innerWidth / 30))) * ratio;
  }

  /** Bildauflösung. Ruckelt es länger, wird sie in Stufen kleiner, damit das Spiel flüssig bleibt. */
  private quality = 1;
  private slow = 0;
  private steady = new URLSearchParams(location.search).has('test');
  private watchSpeed(dt: number) {
    if (this.steady || document.hidden || this.quality <= 0.55) return;
    // dt über 26 ms heißt unter 38 Bilder je Sekunde.
    this.slow = Math.max(0, this.slow + (dt > 0.026 ? dt : -dt * 1.5));
    if (this.slow < 3) return;
    this.slow = 0;
    this.quality *= 0.8;
    this.resize();
  }

  /** Wann welcher Springpilz zuletzt jemanden geworfen hat. */
  private sprung = new Map<number, number>();
  /** Hinter dem Startmenü: Die Figur winkt, die Sonne steht tief. */
  title = false;
  /** Auf der Pilzinsel leuchten die Bäume. */
  private glows = false;
  /** Kurzes helles Licht bei Knallnüssen und Stromschlägen. */
  private blasts: { x: number; y: number; until: number; color: string }[] = [];
  private lights = new Map<string, HTMLCanvasElement>();
  /** Weicher Lichtfleck, einmal gemalt und dann nur noch kopiert. */
  private light(color: string): HTMLCanvasElement {
    let l = this.lights.get(color);
    if (!l) {
      l = document.createElement('canvas'); l.width = l.height = 64;
      const q = l.getContext('2d')!, g = q.createRadialGradient(32, 32, 0, 32, 32, 32);
      g.addColorStop(0, `rgba(${color},1)`); g.addColorStop(0.4, `rgba(${color},.45)`); g.addColorStop(1, `rgba(${color},0)`);
      q.fillStyle = g; q.fillRect(0, 0, 64, 64);
      this.lights.set(color, l);
    }
    return l;
  }

  toWorld(clientX: number, clientY: number) {
    const k = this.canvas.width / innerWidth;
    return { x: (clientX * k - this.canvas.width / 2) / this.unit + this.cam.x, y: (clientY * k - this.canvas.height / 2) / this.unit + this.cam.y };
  }

  private burst(x: number, y: number, colors: string[], n: number, power = 1) {
    for (let i = 0; i < n; i++) {
      const a = Math.random() * 6.283, v = (0.6 + Math.random() * 1.8) * power, life = 0.35 + Math.random() * 0.4;
      this.bits.push({ x, y, z: 0.4, vx: Math.cos(a) * v, vy: Math.sin(a) * v * 0.6, vz: 1.5 + Math.random() * 2.4, life, max: life, color: colors[i % colors.length], size: 0.05 + Math.random() * 0.07 });
    }
  }

  react(events: GameEvent[], g: Game) {
    for (const e of events) {
      if (e.type === 'swing') {
        const best = g.tools.includes('glass') || g.tools.includes('spear');
        this.slash = { at: performance.now(), angle: g.player.facing, reach: best ? DAMAGE.spearReach : 1.5, wide: e.finisher && !e.lunge, lunge: e.lunge };
        if (e.lunge) { this.freeze = Math.max(this.freeze, 0.05); this.shake = Math.max(this.shake, 0.12); }
        if (e.finisher) { this.freeze = 0.06; this.shake = Math.max(this.shake, 0.14); this.rings.push({ x: g.player.x, y: g.player.y, r: 2.6, life: 0.28, max: 0.28, color: '255,236,170' }); }
      } else if (e.type === 'dash') this.burst(g.player.x, g.player.y + 0.2, ['rgba(240,226,190,.8)', 'rgba(214,198,160,.8)'], 9, 0.9);
      else if (e.type === 'dodge') {
        this.slowmo = 0.32;
        this.labels.push({ x: g.player.x, y: g.player.y - 1.3, text: 'Knapp!', life: 0.9, color: '#8ff0ff', size: 1.3 });
        this.rings.push({ x: g.player.x, y: g.player.y, r: 1.9, life: 0.4, max: 0.4, color: '143,240,255' });
      } else if (e.type === 'riposte') {
        this.freeze = Math.max(this.freeze, 0.08); this.shake = Math.max(this.shake, 0.2);
        this.rings.push({ x: e.x, y: e.y, r: 1.6, life: 0.3, max: 0.3, color: '143,240,255' });
        this.burst(e.x, e.y - 0.2, ['#8ff0ff', '#ffffff'], 18, 2.4);
      } else if (e.type === 'boss') this.shake = 0.6;
      else if (e.type === 'task' && (e.what === 'step' || e.what === 'done')) this.burst(g.player.x, g.player.y - 0.2, ['#ffd66e', '#fff3c9', '#ff9db8'], e.what === 'done' ? 46 : 12, e.what === 'done' ? 2.8 : 1.6);
      else if (e.type === 'bang') {
        this.shake = 0.35; this.freeze = Math.max(this.freeze, 0.04);
        this.rings.push({ x: e.x, y: e.y, r: NUT.radius, life: 0.34, max: 0.34, color: '255,226,150' }, { x: e.x, y: e.y, r: NUT.radius * 0.55, life: 0.22, max: 0.22, color: '255,255,255' });
        this.burst(e.x, e.y, ['#fff3c9', '#ffb02e', '#ff7a3c'], 34, 3.2);
        this.burst(e.x, e.y, ['#8a5429', '#5a3318', '#f3ead2'], 16, 2.4);
        this.scorch.push({ x: e.x, y: e.y, life: 5 });
        this.blasts.push({ x: e.x, y: e.y, until: performance.now() + 380, color: '255,190,90' });
      } else if (e.type === 'treasure') {
        if (e.what === 'dig') this.burst(e.x, e.y, ['#a98557', '#7b5c3b', '#ecd9b0'], 14, 1.6);
        else if (e.what === 'found') { this.shake = 0.3; this.burst(e.x, e.y, ['#a98557', '#7b5c3b', '#ffd66e'], 36, 2.6); this.rings.push({ x: e.x, y: e.y, r: 2.6, life: 0.4, max: 0.4, color: '255,214,110' }); }
        else if (e.what === 'open') this.burst(e.x, e.y - 0.3, ['#ffd66e', '#fff3c9', '#ffb02e'], 50, 3);
      } else if (e.type === 'flotsam') {
        this.burst(e.x, e.y, ['#ffffff', '#bff0ea', '#7fd3cf'], 24, 2.2); this.rings.push({ x: e.x, y: e.y, r: 1.3, life: 0.5, max: 0.5, color: '234,252,244' });
      } else if (e.type === 'shark') {
        if (e.what === 'bite') { this.shake = 0.35; this.burst(e.x, e.y, ['#ffffff', '#9fe3e0', '#ff8a66'], 26, 2.4); }
      } else if (e.type === 'puff') {
        if (e.what === 'back') { this.rings.push({ x: e.x, y: e.y, r: 1, life: 0.2, max: 0.2, color: '255,255,255' }); this.freeze = Math.max(this.freeze, 0.05); }
        else if (e.what === 'burst') {
          this.shake = 0.35;
          this.rings.push({ x: e.x, y: e.y, r: PUFFER.blast, life: 0.34, max: 0.34, color: '255,210,110' }, { x: e.x, y: e.y, r: PUFFER.blast * 0.5, life: 0.22, max: 0.22, color: '255,255,255' });
          this.burst(e.x, e.y - 0.3, ['#f2b632', '#ffe58a', '#c98a1c'], 34, 3); this.burst(e.x, e.y - 0.3, ['#ffffff', '#fff3d6'], 14, 2.2);
          this.labels.push({ x: e.x, y: e.y - 1.2, text: 'PLOPP!', life: 0.9, color: '#ffe58a', size: 1.5 });
          this.blasts.push({ x: e.x, y: e.y, until: performance.now() + 380, color: '255,205,110' });
        }
      } else if (e.type === 'photo') {
        this.blasts.push({ x: e.x, y: e.y, until: performance.now() + 380, color: '255,255,255' });
        this.flash = 1.6;
      } else if (e.type === 'burn') {
        this.burst(e.x, e.y - 0.4, ['#ffe58a', '#ff9a3c', '#e4573d'], 12, 1.4);
      } else if (e.type === 'honed') {
        const p = g.player;
        this.rings.push({ x: p.x, y: p.y, r: 1.6, life: 0.6, max: 0.6, color: '255,214,110' });
        this.burst(p.x, p.y - 0.6, ['#fff3c9', '#ffd66e', '#ff9a3c'], 26, 1.8);
      } else if (e.type === 'rage') {
        this.shake = 0.6; this.freeze = Math.max(this.freeze, 0.12);
        for (const r of [1.6, 3, 4.6]) this.rings.push({ x: e.x, y: e.y, r, life: 0.55, max: 0.55, color: '255,90,60' });
        this.labels.push({ x: e.x, y: e.y - 2.6, text: 'GRRR!', life: 1.4, color: '#ff8a66', size: 1.9 });
        this.burst(e.x, e.y - 1.2, ['#ffffff', '#ffd9c2', '#ff8a66'], 40, 2.6);
      } else if (e.type === 'streak') {
        this.labels.push({ x: g.player.x, y: g.player.y - 2.4, text: STREAK_TEXT[e.step], life: 1.3, color: ['#ffd66e', '#ffb547', '#ff9a5c', '#ff7a94', '#d99aff', '#8ff0ff'][e.step], size: 1.35 + e.step * 0.12 });
        this.rings.push({ x: g.player.x, y: g.player.y, r: 1.4 + e.step * 0.4, life: 0.4, max: 0.4, color: '255,214,110' });
      } else if (e.type === 'pest') {
        const gone = e.what === 'gone';
        this.labels.push({ x: e.x, y: e.y - 2.2, text: gone ? 'Endlich Ruhe!' : PEST_TEXT[e.pest].name, life: 1.6, color: gone ? '#b8f29a' : '#ffd66e', size: 1.4 });
        this.rings.push({ x: e.x, y: e.y, r: 2, life: 0.5, max: 0.5, color: gone ? '184,242,154' : '255,214,110' });
        if (gone) { this.freeze = Math.max(this.freeze, 0.07); this.burst(e.x, e.y - 0.5, ['#ffd66e', '#ff7a94', '#6fd0dc', '#ffffff'], 44, 2.8); }
      } else if (e.type === 'dazzle') {
        this.blasts.push({ x: g.player.x, y: g.player.y, until: performance.now() + 380, color: '235,245,255' });
        this.rings.push({ x: g.player.x, y: g.player.y, r: GADGET.flash.radius, life: 0.35, max: 0.35, color: '255,255,255' });
        this.labels.push({ x: g.player.x, y: g.player.y - 2.7, text: 'Bitte lächeln!', life: 1, color: '#eaf6ff', size: 1.2 });
      } else if (e.type === 'insured') {
        this.shake = 0.6; this.freeze = Math.max(this.freeze, 0.15);
        for (const r of [2, 3.4, 4.8]) this.rings.push({ x: g.player.x, y: g.player.y, r, life: 0.6, max: 0.6, color: '140,240,200' });
        this.labels.push({ x: g.player.x, y: g.player.y - 2.2, text: 'Versichert!', life: 1.6, color: '#9df0c8', size: 1.8 });
      } else if (e.type === 'service') {
        for (const b of g.buildings) this.burst(b.tx + 0.5, b.ty + 0.4, ['#ffe58a', '#ffffff'], 6, 1.2);
      } else if (e.type === 'leap') {
        this.burst(g.player.x, g.player.y + 0.2, ['rgba(240,226,190,.9)', '#ffd66e'], 18, 1.4);
      } else if (e.type === 'splash') {
        this.shake = 0.65; this.freeze = Math.max(this.freeze, 0.09);
        for (const [r, life] of [[SPLASH.radius, 0.45], [SPLASH.radius * 0.7, 0.34], [SPLASH.radius * 0.35, 0.24]]) this.rings.push({ x: e.x, y: e.y, r, life, max: life, color: e.wet ? '190,245,255' : '255,226,150' });
        this.burst(e.x, e.y, e.wet ? ['#ffffff', '#bff0ea', '#6fd0dc'] : ['#f3e2b8', '#cdb98a', '#a68f6a', '#ffffff'], 70, 3.8);
        this.labels.push({ x: e.x, y: e.y - 1.9, text: 'ARSCHBOMBE!', life: 1.2, color: '#ffd66e', size: 1.7 });
        this.blasts.push({ x: e.x, y: e.y, until: performance.now() + 380, color: '255,220,140' });
        if (!e.wet) this.scorch.push({ x: e.x, y: e.y, life: 3 });
      } else if (e.type === 'pop') {
        this.shake = Math.max(this.shake, 0.3); this.freeze = Math.max(this.freeze, 0.05);
        this.rings.push({ x: e.x, y: e.y, r: PUPPET.radius, life: 0.36, max: 0.36, color: '255,240,190' }, { x: e.x, y: e.y, r: PUPPET.radius * 0.6, life: 0.24, max: 0.24, color: '255,255,255' });
        this.burst(e.x, e.y - 0.3, ['#ffd24a', '#ffb98e', '#2fa7a4', '#fff3d6'], 40, 2.9);
        this.labels.push({ x: e.x, y: e.y - 1, text: 'PENG!', life: 1, color: '#ffd66e', size: 1.5 });
      } else if (e.type === 'fish') {
        const text = e.quick ? FISH_TEXT.quick : e.what === 'cast' ? '' : FISH_TEXT[e.what], good = e.what === 'fish' || e.what === 'big' || e.what === 'junk';
        if (text) this.labels.push({ x: good ? g.player.x : e.x, y: good ? g.player.y - 1.7 : e.y - 0.5, text, life: 1, color: good ? '#8ff0ff' : e.what === 'bite' ? '#ffd66e' : '#ffab93', size: e.what === 'big' || e.quick ? 1.35 : 1.1 });
        this.burst(e.x, e.y, ['#eafcf4', '#9fd8d2'], e.what === 'cast' ? 6 : e.what === 'big' ? 30 : 14, e.what === 'big' ? 2.2 : 1.3);
        this.rings.push({ x: e.x, y: e.y, r: good ? 1.2 : 0.7, life: 0.5, max: 0.5, color: '236,252,246' });
      } else if (e.type === 'bounce') {
        const cap = g.objects.find((o) => o.kind === 'bounce' && Math.floor(e.x) === o.tx && Math.floor(e.y) === o.ty);
        if (cap) this.sprung.set(cap.id, performance.now());
        this.rings.push({ x: e.x, y: e.y, r: 1.3, life: 0.35, max: 0.35, color: '255,190,130' });
        this.burst(e.x, e.y, ['#fff3d6', '#ff9d5c', '#ffd9b0'], 14, 1.8);
      } else if (e.type === 'zap') {
        this.rings.push({ x: e.x, y: e.y, r: JELLY.zapRadius, life: 0.32, max: 0.32, color: '140,240,255' }, { x: e.x, y: e.y, r: JELLY.zapRadius * 0.6, life: 0.25, max: 0.25, color: '255,255,255' });
        this.burst(e.x, e.y - 0.4, ['#ffffff', '#8fe6fb', '#36aede'], 24, 2.6);
      } else if (e.type === 'slam' && e.ring) {
        this.shake = 0.45;
        for (const r of [BOSS.ringIn, (BOSS.ringIn + BOSS.ringOut) / 2, BOSS.ringOut]) this.rings.push({ x: e.x, y: e.y, r, life: 0.5, max: 0.5, color: '225,150,255' });
        for (let i = 0; i < 18; i++) { const a = (i / 18) * 6.283, r = BOSS.ringIn + ((i * 7) % 10) / 10 * (BOSS.ringOut - BOSS.ringIn); this.burst(e.x + Math.cos(a) * r, e.y + Math.sin(a) * r * 0.9, ['#ffffff', '#dd9bff', '#a653d8'], 5, 1.6); }
      } else if (e.type === 'slam') { this.shake = 0.5; this.rings.push({ x: e.x, y: e.y, r: BOSS.slamRadius + 0.5, life: 0.5, max: 0.5, color: '255,150,90' }); this.burst(e.x, e.y, ['#ecd9b0', '#cdb98a', '#8a6a45'], 34, 3); }
      else if (e.type === 'bossDead') { this.shake = 0.7; this.freeze = 0.22; for (const r of [2, 4, 6]) this.rings.push({ x: e.x, y: e.y, r, life: 0.5 + r * 0.1, max: 0.5 + r * 0.1, color: '255,214,110' }); this.burst(e.x, e.y - 0.5, ['#ffd66e', '#fff3c9', '#ff9a3c', '#e4573d'], 70, 3.4); }
      else if (e.type === 'hit') {
        if (e.amount) this.labels.push({ x: e.x + (Math.random() - 0.5) * 0.5, y: e.y - 0.9, text: String(e.amount), life: 0.7, color: e.amount >= 30 ? '#ffd66e' : '#ffffff', size: e.amount >= 30 ? 1.25 : 0.85 });
        this.burst(e.x, e.y, CHIPS[e.what], e.what === 'plant' ? 4 : 6);
        this.wobble.set(`${Math.floor(e.x)},${Math.floor(e.y)}`, 0.25);
      } else if (e.type === 'goldCaught') { this.burst(e.x, e.y, ['#ffd66e', '#fff3c9', '#ffb02e'], 40, 2.4); this.shake = 0.15; }
      else if (e.type === 'goldGone' || e.type === 'parcelDown') this.burst(e.x, e.y + 0.2, ['#ecd9b0', '#cdb98a', '#a68f6a'], 22, 1.6);
      else if (e.type === 'crack') {
        this.burst(e.x, e.y - 0.3, ['#ecd2a0', '#b98352', '#fff6dc'], 22, 2);
        this.labels.push({ x: e.x, y: e.y - 1.3, text: 'Knack!', life: 0.9, color: '#ffe58a', size: 1.2 });
      } else if (e.type === 'gain') {
        let n = 0;
        for (const [i, count] of Object.entries(e.items) as [Item, number][]) if (count > 0) this.labels.push({ x: e.x, y: e.y - 0.7 - n++ * 0.4, text: `+${count} ${ITEM[i]}`, life: 1.3, color: '#fff8e4' });
      } else if (e.type === 'felled') this.burst(e.x, e.y - 0.6, ['#4f9a50', '#7dbb58', '#c69355'], 18, 1.7);
      else if (e.type === 'broken') { this.burst(e.x, e.y, ['#c69355', '#8a5a34', '#b7b8b1'], 16, 1.4); this.shake = 0.25; }
      else if (e.type === 'stronger') {
        this.burst(e.x, e.y, ['#ffd66e', '#fff3c9', '#c2c4bd'], 20, 1.8);
        this.rings.push({ x: e.x, y: e.y, r: 1.1, life: 0.4, max: 0.4, color: '255,214,110' });
        this.labels.push({ x: e.x, y: e.y - 0.9, text: 'Verstärkt!', life: 1, color: '#ffd66e' });
      } else if (e.type === 'built') this.burst(e.x, e.y + 0.3, ['#ecd9b0', '#cdb98a'], 10);
      else if (e.type === 'crabDead') {
        if (e.kind !== 'boss') this.fallen.push({ kind: e.kind, x: e.x, y: e.y, life: 0.9, dir: Math.sign(e.x - g.player.x) || 1 });
        this.burst(e.x, e.y, e.kind === 'frog' ? ['#a9c934', '#6a3a86', '#e6e59a'] : e.kind === 'brute' ? ['#4b4050', '#ff8a3c', '#2b232f'] : e.kind === 'jelly' ? ['#8fe6fb', '#36aede', '#ecffff'] : e.kind === 'runner' ? ['#2fa7c4', '#93e6f2', '#ffffff'] : e.kind === 'hermit' ? ['#f0935a', '#ecd2a0', '#b98352'] : ['#e4573d', '#ff8a66', '#ffd9c2'], 14, 1.4);
      }
      else if (e.type === 'rumble') this.shake = Math.max(this.shake, 0.3);
      else if (e.type === 'impact' && e.bolt) {
        this.bolts.push({ x: e.x, y: e.y, life: 0.34, seed: e.x * 7 + e.y });
        this.burst(e.x, e.y, ['#ffffff', '#bcd4ff', '#ffe58a'], 20, 2.2);
        this.scorch.push({ x: e.x, y: e.y, life: 3 });
        if (Math.hypot(e.x - this.cam.x, e.y - this.cam.y) < 9) { this.flash = 1; this.shake = Math.max(this.shake, 0.3); }
      } else if (e.type === 'impact') {
        this.burst(e.x, e.y, e.wet ? ['#eafcf4', '#9fd8d2'] : ['#ff8a3c', '#ffc75a', '#3b3036', '#5a4a4c'], 22, 2.1);
        if (!e.wet) this.scorch.push({ x: e.x, y: e.y, life: 6 });
        if (Math.hypot(e.x - this.cam.x, e.y - this.cam.y) < 7) this.shake = 0.35;
      } else if (e.type === 'splat') this.burst(e.x, e.y, ['#d66ad0', '#8d3f9c'], 9, 0.9);
      else if (e.type === 'ball') {
        if (e.what === 'kick') this.burst(e.x, e.y - 0.2, ['#fff6e2', '#e8d6a8'], 8, 1.5);
        else if (e.what === 'hit') {
          this.burst(e.x, e.y - 0.4, ['#ff6b4a', '#ffc63d', '#35b5c9', '#ffffff'], 12, 2.2);
          if (e.hits > 1) this.labels.push({ x: e.x, y: e.y - 1.2, text: BALL_TEXT.hits(e.hits), life: 0.9, color: '#8ff0ff', size: Math.min(1.5, 0.95 + e.hits * 0.08) });
        }
      } else if (e.type === 'taxi') {
        if (e.what === 'ram') { this.shake = Math.max(this.shake, 0.16); this.burst(e.x, e.y - 0.3, ['#ffd66e', '#ffffff', '#ffc531'], 14, 2.4); if (performance.now() - this.honked > 600) { this.honked = performance.now(); this.labels.push({ x: e.x, y: e.y - 1.2, text: ['Tuuut!', 'Platz da!', 'Vorsicht!', 'Hup hup!'][Math.floor(Math.random() * 4)], life: 0.9, color: '#ffe58a', size: 1.05 }); } }
        else if (e.what !== 'here') this.burst(e.x, e.y, ['#e8d6a8', '#ffc531', '#ffffff'], 26, 2);
      } else if (e.type === 'hurt') { this.hurtFlash = 0.35; this.shake = 0.2; }
      else if (e.type === 'boatDamaged') this.shake = 0.5;
    }
  }

  /** Überfahrt: eigenes Meer, eigene Figuren, aber dieselben Funken, Zahlen und Lichter. */
  loadSea(look: IslandDef['look']) {
    const { island, fine } = seaChart(look);
    this.fine = fine;
    this.ground?.load(island, fine, true);
    this.painted = this.ground ? null : paintTerrain(island, fine);
    this.bits = []; this.labels = []; this.rings = []; this.shake = 0; this.freeze = 0; this.slowmo = 0; this.hurtFlash = 0; this.depart = null;
  }
  reactSail(events: VoyageEvent[]) {
    for (const e of events) {
      if (e.type === 'loot') {
        this.burst(e.x, LANE + e.y, ['#ffd66e', '#fff3c9', '#d9ac74'], e.big ? 34 : 14, e.big ? 2.6 : 1.7);
        Object.entries(e.items).forEach(([i, n], k) => this.labels.push({ x: e.x, y: LANE + e.y - 1.1 - k * 0.42, text: `+${n} ${ITEM[i as Item]}`, life: 1.2, color: '#fff8e4' }));
      } else if (e.type === 'bump') {
        this.shake = 0.45; this.hurtFlash = 0.35; this.freeze = 0.07;
        this.burst(e.x, LANE + e.y, ['#c69355', '#8a5a34', '#ffffff'], 26, 2.4);
        this.labels.push({ x: e.x, y: LANE + e.y - 1.4, text: e.lost ? `Rums! −3 ${ITEM[e.lost]}` : 'Rums!', life: 1.3, color: '#ffab93', size: 1.3 });
      } else if (e.type === 'land' || e.type === 'splash') {
        this.burst(e.x, LANE + e.y + 0.3, ['#ffffff', '#cfeef2', '#9fd8d2'], 20, 2);
        this.rings.push({ x: e.x, y: LANE + e.y + 0.4, r: 1.9, life: 0.5, max: 0.5, color: '234,252,244' });
        if (e.type === 'splash') this.shake = Math.max(this.shake, 0.2);
      } else if (e.type === 'mend') {
        this.burst(e.x, LANE + e.y, ['#8ff0a4', '#ffffff', '#ff7a2e'], 24, 2.2);
        this.labels.push({ x: e.x, y: LANE + e.y - 1.2, text: 'Rumpf geflickt!', life: 1.3, color: '#b8f5c0', size: 1.2 });
      } else if (e.type === 'slam') {
        this.shake = Math.max(this.shake, 0.32);
        for (let i = 0; i < 3; i++) this.burst(e.x, LANE + e.y + (i ? (i - 1.5) * 0.8 : 0), ['#ffffff', '#cfeef2', '#9fd8d2'], 12, 2.4);
      } else if (e.type === 'kraken') { if (e.what === 'rise') this.shake = 0.5; }
      else if (e.type === 'arrive' && !e.ok) this.shake = 0.6;
    }
  }
  /** Blasen, die der Taucher ausatmet. */
  private breath: { x: number; y: number; r: number; life: number }[] = [];
  startDive() { this.bits = []; this.labels = []; this.rings = []; this.breath = []; this.shake = 0; this.freeze = 0; this.slowmo = 0; this.hurtFlash = 0; }
  reactDive(events: DiveEvent[]) {
    for (const e of events) {
      if (e.type === 'loot') {
        this.burst(e.x, e.y, ['#ffd66e', '#fff3c9', '#d9ac74'], e.big ? 40 : 16, e.big ? 2.8 : 1.7);
        this.rings.push({ x: e.x, y: e.y, r: e.big ? 2.4 : 1.3, life: 0.45, max: 0.45, color: '255,232,150' });
        if (e.big) { this.shake = 0.35; this.freeze = 0.08; }
        Object.entries(e.items).forEach(([i, n], k) => this.labels.push({ x: e.x, y: e.y - 1 - k * 0.42, text: `+${n} ${ITEM[i as Item]}`, life: 1.3, color: '#fff8e4', size: e.big ? 1.3 : 1.1 }));
      } else if (e.type === 'air') {
        this.labels.push({ x: e.x, y: e.y - 1.6, text: 'Aaah, Luft!', life: 1.1, color: '#bff6ff', size: 1.25 });
        for (let i = 0; i < 16; i++) this.breath.push({ x: e.x + (Math.random() - 0.5), y: e.y - Math.random(), r: 0.06 + Math.random() * 0.14, life: 1.6 });
      } else if (e.type === 'bump') { this.shake = 0.4; this.hurtFlash = 0.35; this.freeze = 0.07; for (let i = 0; i < 12; i++) this.breath.push({ x: e.x + (Math.random() - 0.5) * 0.6, y: e.y, r: 0.05 + Math.random() * 0.1, life: 1.3 }); this.labels.push({ x: e.x, y: e.y - 1.1, text: 'Blubb!', life: 1, color: '#ffab93', size: 1.3 }); }
      else if (e.type === 'burst') for (let i = 0; i < 7; i++) this.breath.push({ x: e.x + (Math.random() - 0.5) * 0.5, y: e.y + (Math.random() - 0.5) * 0.4, r: 0.04 + Math.random() * 0.07, life: 0.9 });
      else if (e.type === 'arrive' && !e.ok) this.shake = 0.5;
    }
  }
  renderDive(d: Dive, dt: number) {
    const c = this.c, W = this.canvas.width, H = this.canvas.height, u = this.unit * 1.16, real = performance.now() / 1000, now = this.calm ? 0 : real;
    this.shake = Math.max(0, this.shake - dt);
    this.hurtFlash = Math.max(0, this.hurtFlash - dt);
    const jolt = this.calm ? 0 : this.shake * u * 0.3, cam = diveCamera(d, W / u, H / u);
    const ox = W / 2 - cam.x * u + (Math.random() - 0.5) * jolt, oy = H / 2 - cam.y * u + (Math.random() - 0.5) * jolt, X = (x: number) => ox + x * u, Y = (y: number) => oy + y * u;
    paintDive({ c, W, H, u, X, Y, now, calm: this.calm, look: this.look }, d);
    if (d.phase === 'diving' && d.y > 1 && Math.sin(real * 2.2) > 0.75 && Math.random() < dt * 22) this.breath.push({ x: d.x + d.facing * 0.55, y: d.y - 0.3, r: 0.04 + Math.random() * 0.08, life: 2 });
    this.breath = this.breath.filter((b) => (b.life -= dt) > 0 && b.y > 0.3);
    for (const b of this.breath) { b.y -= dt * (1 + b.r * 9); b.x += Math.sin(b.y * 4 + b.r * 90) * dt * 0.3; bubble(c, X(b.x), Y(b.y), b.r * u, Math.min(1, b.life)); }
    this.rings = this.rings.filter((r) => (r.life -= dt) > 0);
    for (const r of this.rings) { const t = 1 - r.life / r.max; c.strokeStyle = `rgba(${r.color},${(1 - t) * 0.85})`; c.lineWidth = u * 0.16 * (1 - t) + 1; c.beginPath(); c.arc(X(r.x), Y(r.y), r.r * (0.35 + 0.65 * Math.sqrt(t)) * u, 0, 7); c.stroke(); }
    this.drawBits(dt, X, Y);
    this.drawLabels(dt, X, Y);
    if (!this.vignette) this.makeVignette(W, H);
    c.fillStyle = this.vignette!; c.fillRect(0, 0, W, H);
    if (this.hurtFlash > 0) { c.fillStyle = `rgba(228,60,50,${this.hurtFlash * 0.45})`; c.fillRect(0, 0, W, H); }
    const fade = Math.max(0, 1 - d.time / 0.6, d.endAt === undefined ? 0 : 1 - (d.endAt - d.time) / 0.8);
    if (fade > 0) { c.fillStyle = `rgba(10,48,60,${Math.min(1, fade)})`; c.fillRect(0, 0, W, H); }
  }
  renderVoyage(v: Voyage, dt: number) {
    this.watchSpeed(dt);
    const c = this.c, W = this.canvas.width, H = this.canvas.height, u = this.unit, now = this.calm ? 0 : performance.now() / 1000;
    this.shake = Math.max(0, this.shake - dt);
    this.hurtFlash = Math.max(0, this.hurtFlash - dt);
    const jolt = this.calm ? 0 : this.shake * u * 0.35;
    // Das Boot fährt links von der Mitte, damit man weit vorausschaut.
    this.cam = { x: v.way + 4.2, y: LANE - 0.3 + v.y * 0.1 };
    const ox = W / 2 - this.cam.x * u + (Math.random() - 0.5) * jolt, oy = H / 2 - this.cam.y * u + (Math.random() - 0.5) * jolt;
    const X = (x: number) => ox + x * u, Y = (y: number) => oy + y * u, view = { x0: -ox / u, y0: -oy / u, x1: (W - ox) / u, y1: (H - oy) / u }, sea = 1;
    if (this.ground?.tooSlow) { this.ground = null; this.painted = paintTerrain(seaChart(v.look).island, this.fine); }
    if (this.ground) this.ground.draw(c, view, { sea, nextSea: -99, time: performance.now() / 1000, sun: [0.4, 0.7], calm: this.calm, dt });
    else if (this.painted) {
      for (let k = Math.floor(view.x0 / MAP); k * MAP < view.x1; k++) c.drawImage(this.painted, X(k * MAP), Y(0), MAP * u + 1, MAP * u);
      this.water.draw(c, this.fine, sea, -99, now, view, X, Y, u, v.look, Infinity, true);
    }
    this.rings = this.rings.filter((r) => (r.life -= dt) > 0);
    paintVoyage({ c, u, X, Y, view, now, calm: this.calm, look: this.look }, v);
    for (const r of this.rings) { const t = 1 - r.life / r.max, rad = r.r * (0.35 + 0.65 * Math.sqrt(t)) * u; c.strokeStyle = `rgba(${r.color},${(1 - t) * 0.85})`; c.lineWidth = u * 0.16 * (1 - t) + 1; c.beginPath(); c.ellipse(X(r.x), Y(r.y), rad, rad * 0.45, 0, 0, 7); c.stroke(); }
    this.drawBits(dt, X, Y);
    this.sailLight(v, W, H, X, Y, u);
    // Fahrtwind.
    if (!this.calm) for (let i = 0; i < 16; i++) {
      const x = W - ((performance.now() * (0.9 + (i % 5) * 0.16) + i * 577) % (W * 1.3)), y = ((i * 0.618) % 1) * H;
      c.fillStyle = 'rgba(255,255,255,.13)'; c.fillRect(x, y, u * (1.2 + (i % 3) * 0.7), u * 0.03);
    }
    this.drawLabels(dt, X, Y);
    if (!this.vignette) this.makeVignette(W, H);
    c.fillStyle = this.vignette!; c.fillRect(0, 0, W, H);
    if (this.hurtFlash > 0) { c.fillStyle = `rgba(228,60,50,${this.hurtFlash * 0.45})`; c.fillRect(0, 0, W, H); }
    // Auf- und Abblenden.
    const fade = Math.max(0, 1 - v.time / 0.6, v.endAt === undefined ? 0 : 1 - (v.endAt - v.time) / 0.8);
    if (fade > 0) { c.fillStyle = `rgba(10,48,60,${Math.min(1, fade)})`; c.fillRect(0, 0, W, H); }
  }
  /** Zum Vulkan geht es in den Abend, zur Pilzinsel durch die Nacht. */
  private sailLight(v: Voyage, W: number, H: number, X: (x: number) => number, Y: (y: number) => number, u: number) {
    const c = this.c;
    if (v.look === 'volcano') {
      const g = c.createLinearGradient(0, 0, W, 0), k = 0.4 + 0.6 * Math.min(1, v.way / v.length);
      g.addColorStop(0, `rgba(255,196,150,${0.35 * k})`); g.addColorStop(1, `rgba(255,120,80,${0.62 * k})`);
      c.globalCompositeOperation = 'multiply'; c.fillStyle = g; c.fillRect(0, 0, W, H); c.globalCompositeOperation = 'source-over';
      this.drawAsh(this.calm ? 0 : performance.now() / 1000, W, H, X(0), Y(0));
    }
    if (v.look !== 'glow') return;
    c.globalCompositeOperation = 'multiply'; c.fillStyle = 'rgb(104,132,212)'; c.fillRect(0, 0, W, H);
    c.globalCompositeOperation = 'lighter';
    const spot = (x: number, y: number, r: number, color: string, power: number) => { c.globalAlpha = power; c.drawImage(this.light(color), X(x) - r * u, Y(y) - r * u, r * 2 * u, r * 2 * u); };
    spot(boatX(v), LANE + v.y - 0.4, 3.4, '255,214,130', 0.34);
    for (const t of v.things) if (!t.gone && t.x > v.way - 8 && t.x < v.way + 22) {
      const y = LANE + thingY(t, v.time);
      if (t.kind === 'jelly') spot(t.x, y - 0.5, 2.3, t.id % 2 ? '110,235,255' : '200,130,255', 0.6);
      else if (t.kind === 'crate' || t.kind === 'chest') spot(t.x, y, 1.3, '255,214,130', 0.3);
      else if (t.kind === 'rock') spot(t.x, y, 1.6, '90,180,255', 0.2);
    }
    c.globalAlpha = 1; c.globalCompositeOperation = 'source-over';
  }

  private makeVignette(W: number, H: number) {
    this.vignette = this.c.createRadialGradient(W / 2, H / 2, Math.min(W, H) * 0.45, W / 2, H / 2, Math.hypot(W, H) * 0.56);
    this.vignette.addColorStop(0, 'rgba(8,16,40,0)');
    this.vignette.addColorStop(1, 'rgba(8,16,40,.42)');
  }

  /** Auftritt eines Bosses: Die Kamera schaut zu ihm, stage zählt die Sekunden. */
  focus: { x: number; y: number } | null = null;
  private honked = -9;
  private ballTurn = 0.4;
  private still = 0;
  private healAt = 0;
  private worn: Worn | null = null;
  stage = 0;
  render(g: Game, w: World, dt: number, ghost: Ghost | null) {
    this.watchSpeed(dt);
    const c = this.c, W = this.canvas.width, H = this.canvas.height, u = this.unit, p = g.player, time = g.time;
    const follow = 1 - Math.exp(-dt * (this.focus ? 4.5 : 7));
    const leaving = this.depart && boatOf(g), gone = leaving ? this.sailed() : { x: 0, y: 0 }, at = leaving ? centerOf(leaving) : this.focus ?? p;
    this.cam.x += (at.x + gone.x * 0.72 - this.cam.x) * follow;
    // Etwas nach unten schauen: Dort verdecken Vorräte und Bauleiste das Bild, und von dort kommen die meisten Angreifer.
    this.cam.y += (at.y + gone.y * 0.72 + (at === p ? 0.6 : -0.4) - this.cam.y) * follow;
    this.shake = Math.max(0, this.shake - dt);
    this.hurtFlash = Math.max(0, this.hurtFlash - dt);
    const jolt = this.calm ? 0 : this.shake * u * 0.35;
    const ox = Math.round(W / 2 - this.cam.x * u + (Math.random() - 0.5) * jolt), oy = Math.round(H / 2 - this.cam.y * u + (Math.random() - 0.5) * jolt);
    const X = (x: number) => ox + x * u, Y = (y: number) => oy + y * u;
    const view = { x0: -ox / u, y0: -oy / u, x1: (W - ox) / u, y1: (H - oy) / u };
    const def = w.island.def, clock = clockAt(def, time), sea = seaLevel(def, time);

    c.fillStyle = '#567a70';
    c.fillRect(0, 0, W, H);
    const nextSea = clock.day < def.waves.length - 1 || !sinks(def) ? def.seaLevels[clock.day + 1] : -99;
    // Die Sonne wandert: morgens Licht von links, abends von rechts.
    const noon = clock.night ? 0.5 : clock.progress;
    if (this.ground?.tooSlow) { this.ground = null; this.painted = paintTerrain(w.island, this.fine); }
    if (this.ground) this.ground.draw(c, view, { sea, nextSea, time: performance.now() / 1000, sun: [0.75 - noon * 1.1, 0.7], calm: this.calm, dt });
    else if (this.painted) {
      c.drawImage(this.painted, X(0), Y(0), MAP * u, MAP * u);
      this.water.draw(c, this.fine, sea, nextSea, this.calm ? 0 : time, view, X, Y, u, def.look, def.lava ?? Infinity);
    }

    // Kleinkram am Boden. Was die Flut erreicht hat, ist weg.
    const vents: Decor[] = [];
    for (let row = Math.max(0, Math.floor(view.y0)); row < Math.min(MAP, view.y1 + 1); row++) for (const d of this.decor[row]) {
      if (d.h <= sea + 0.12 || d.x <= view.x0 - 1 || d.x >= view.x1 + 1) continue;
      draw(c, decorSprite(d.kind, d.v), X(d.x), Y(d.y), u * d.size, d.flip);
      if (d.kind === 'steam') vents.push(d);
    }

    const evening = eveningNow(g), party = evening === 'disco' && dancing(time);
    const sky = weatherNow(g), force = weatherStrength(g), now = this.calm ? 0 : performance.now() / 1000, wet = sky === 'rain' || sky === 'storm';
    if (sky === 'clear' && !clock.night && def.look !== 'volcano') cloudShadows(c, now, view, X, Y, u, Math.min(1, force * 2));
    if (wet && !this.calm) rainRings(c, now, view, X, Y, u, force * (sky === 'storm' ? 1.4 : 1));

    if (p.moving && !g.ride && this.worn) this.worn.tread(p.x, p.y, dt, sea);
    this.worn?.draw(c, g.buildings, view, X, Y, u, sea);
    this.scorch = this.scorch.filter((s) => (s.life -= dt) > 0);
    for (const s of this.scorch) {
      const k = Math.min(1, s.life / 3);
      c.fillStyle = `rgba(30,18,24,${0.6 * k})`; c.beginPath(); c.ellipse(X(s.x), Y(s.y), u * 0.8, u * 0.5, 0, 0, 7); c.fill();
      c.fillStyle = `rgba(255,120,50,${Math.max(0, s.life - 3) * 0.25})`; c.beginPath(); c.ellipse(X(s.x), Y(s.y), u * 0.4, u * 0.24, 0, 0, 7); c.fill();
    }
    for (const b of g.bombs) if (b.bolt) {
      const t = Math.max(0, Math.min(1, 1 - (b.at - time) / WEATHER.boltWarn)), rx = u * WEATHER.boltRadius;
      c.fillStyle = `rgba(150,190,255,${0.16 + t * 0.26})`; c.beginPath(); c.ellipse(X(b.x), Y(b.y), rx, rx * 0.8, 0, 0, 7); c.fill();
      c.strokeStyle = '#cfe0ff'; c.lineWidth = u * 0.055; c.stroke();
      c.lineWidth = u * 0.09; c.beginPath(); c.ellipse(X(b.x), Y(b.y), rx * (1 - t), rx * 0.8 * (1 - t), 0, 0, 7); c.stroke();
    }
    for (const b of g.bombs) if (!b.bolt) {
      // Warnkreis: Der Rand zeigt den Umkreis, die Füllung die verbleibende Zeit.
      const t = Math.max(0, Math.min(1, 1 - (b.at - time) / BOMB.warnSeconds)), rx = u * BOMB.radius;
      c.fillStyle = 'rgba(255,90,40,.22)'; c.beginPath(); c.ellipse(X(b.x), Y(b.y), rx, rx * 0.8, 0, 0, 7); c.fill();
      c.strokeStyle = '#ffd66e'; c.lineWidth = u * 0.055; c.stroke();
      c.fillStyle = 'rgba(40,14,20,.6)'; c.beginPath(); c.ellipse(X(b.x), Y(b.y), rx * t, rx * 0.8 * t, 0, 0, 7); c.fill();
    }

    this.rings = this.rings.filter((r) => (r.life -= dt) > 0);
    for (const r of this.rings) {
      const t = 1 - r.life / r.max, rad = r.r * (0.35 + 0.65 * Math.sqrt(t)) * u;
      c.strokeStyle = `rgba(${r.color},${(1 - t) * (r.soft ? 0.3 : 0.85)})`; c.lineWidth = u * (r.soft ? 0.09 : 0.22) * (1 - t) + 1;
      c.beginPath(); c.ellipse(X(r.x), Y(r.y), rad, rad * 0.78, 0, 0, 7); c.stroke();
    }
    for (const k of g.crabs) if (k.kind === 'boss' && k.castEnd !== undefined && (k.look ?? def.look) === 'beach') {
      // Roter Kreis: Hier schlägt der Boss gleich ein.
      const t = Math.max(0, Math.min(1, 1 - (k.castEnd - time) / BOSS.castSeconds)), rx = u * BOSS.slamRadius;
      c.fillStyle = 'rgba(255,70,50,.2)'; c.beginPath(); c.ellipse(X(k.x), Y(k.y), rx, rx * 0.86, 0, 0, 7); c.fill();
      c.strokeStyle = '#ff6b4a'; c.lineWidth = u * 0.07; c.stroke();
      c.fillStyle = 'rgba(255,70,50,.3)'; c.beginPath(); c.ellipse(X(k.x), Y(k.y), rx * t, rx * 0.86 * t, 0, 0, 7); c.fill();
    }

    for (const k of g.crabs) if (k.castEnd !== undefined && (k.kind === 'jelly' || (k.kind === 'boss' && (k.look ?? def.look) === 'glow'))) {
      // Aufladung: Der helle Bereich trifft gleich. Beim Boss bleibt die Mitte frei.
      const boss = k.kind === 'boss', t = Math.max(0, Math.min(1, 1 - (k.castEnd - time) / (boss ? BOSS.castSeconds : JELLY.charge))), out = u * (boss ? BOSS.ringOut : JELLY.zapRadius), from = boss ? u * BOSS.ringIn : 0, tint = boss ? '225,130,255' : '120,235,255';
      const disc = (r: number, alpha: number) => { c.fillStyle = `rgba(${tint},${alpha})`; c.beginPath(); c.ellipse(X(k.x), Y(k.y), r, r * (boss ? 1 : 0.9), 0, 0, 7); if (from) c.ellipse(X(k.x), Y(k.y), from, from, 0, 0, 7); c.fill('evenodd'); };
      disc(out, 0.2); disc(from + (out - from) * t, 0.26);
      c.strokeStyle = `rgb(${tint})`; c.lineWidth = u * 0.06;
      for (const r of boss ? [from, out] : [out]) { c.beginPath(); c.ellipse(X(k.x), Y(k.y), r, r * (boss ? 1 : 0.9), 0, 0, 7); c.stroke(); }
    }

    this.drawSteps(g, sea, dt, def.look === 'beach' ? 2 : 1.8, X, Y);
    if (def.look !== 'volcano') this.drawDolphin(def.look === 'glow', sea, view, X, Y);
    this.drawLiner(X, Y, sea);
    const seen = (x: number, y: number, m = 3) => x > view.x0 - m && x < view.x1 + m && y > view.y0 - m && y < view.y1 + m;
    const list: [number, () => void][] = [], casts: ((q: CanvasRenderingContext2D, k: number) => void)[] = [];
    // Schatten fallen morgens nach rechts, abends nach links und sind mittags kurz.
    const lean = clock.night ? 0.5 : 0.95 - noon * 1.9, long = 0.3 + Math.abs(lean) * 0.12;
    // Nachts wirft das nächste Lagerfeuer die Schatten: vom Feuer weg, flackernd und nach außen schwächer.
    const flames = clock.night ? g.buildings.filter((b) => b.kind === 'fire' && !b.out).map((b) => ({ x: b.tx + 0.5, y: b.ty + 0.55, far: b.strong ? 8.5 : 6.5 })) : [], nightCast = clock.night && evening !== 'moon';
    const shadeAt = (x: number, y: number): { lean: number; long: number; alpha: number; lit: boolean } => {
      let best: { dx: number; dy: number; d: number; far: number } | null = null;
      for (const f of flames) { const dx = x - f.x, dy = y - f.y, d = Math.hypot(dx, dy); if (d > 0.7 && d < f.far && (!best || d < best.d)) best = { dx, dy, d, far: f.far }; }
      if (!best) return { lean, long, alpha: nightCast ? 0.23 : 1, lit: false };
      const l = (0.75 + best.d * 0.11) * (this.calm ? 1 : 1 + Math.sin(time * 9 + x) * 0.035), up = (-best.dy / best.d) * l * 0.72;
      return { lean: (best.dx / best.d) * l, long: Math.abs(up) < 0.16 ? (up < 0 ? -0.16 : 0.16) : up, alpha: Math.min(1, (1 - best.d / best.far) * 1.7), lit: true };
    };
    const castSprite = (s: Parameters<typeof drawCast>[1], x: number, y: number, size: number, flip: boolean) => {
      const q0 = shadeAt(x, y);
      casts.push((q, k) => { q.globalAlpha = q0.alpha; drawCast(q, s, X(x) * k, Y(y) * k, u * size * k, flip, q0.lean, q0.long); });
    };
    /** Figuren haben tagsüber nur einen Fleck unter sich. Am Feuer bekommen sie einen langen Schatten. */
    const castFigure = (x: number, y: number, size: number) => {
      const q0 = flames.length ? shadeAt(x, y) : null;
      if (q0?.lit) casts.push((q, k) => {
        const ex = q0.lean * size * u * k, ey = -q0.long * size * u * k, px = X(x) * k, py = Y(y) * k;
        q.globalAlpha = q0.alpha; q.beginPath(); q.ellipse(px + ex * 0.5, py + ey * 0.5, Math.hypot(ex, ey) * 0.62, u * 0.25 * size * k, Math.atan2(ey, ex), 0, 7); q.fill();
      });
    };
    const wind = (x: number, y: number) => this.calm ? 0 : (Math.sin(performance.now() / 900 + x * 0.35 + y * 0.2) + Math.sin(performance.now() / 370 + x) * 0.3) * 0.045 + 0.02;
    /** In der Disco wippen und hüpfen alle im Takt. */
    const groove = (k: Crab, paint: (x: number, y: number) => void) => {
      const x = X(k.x), y = Y(k.y + 0.1);
      if (!party || k.kind === 'boss' || k.guard || this.calm) { paint(x, y); return; }
      const beat = time * BEAT * Math.PI;
      c.save(); c.translate(x, y - Math.abs(Math.sin(beat)) * u * 0.28); c.rotate(Math.sin(beat + (k.id % 2) * Math.PI) * 0.28); paint(0, 0); c.restore();
    };
    for (const [k, v] of this.wobble) { if (v - dt <= 0) this.wobble.delete(k); else this.wobble.set(k, v - dt); }

    // Aus den Spalten auf der Vulkaninsel steigt in Schüben Dampf.
    if (!this.calm) for (const d of vents) list.push([d.y, () => {
      const t0 = performance.now() / 1000 + d.x * 3.1, gust = Math.max(0.15, Math.sin(t0 * 0.7));
      for (let i = 0; i < 5; i++) {
        const t = (t0 * 0.42 + i / 5) % 1, r = u * (0.12 + t * 0.42) * d.size;
        c.fillStyle = `rgba(226,214,212,${0.3 * gust * Math.sin(t * Math.PI)})`;
        c.beginPath(); c.arc(X(d.x + Math.sin(t0 + i * 2) * 0.12 + t * 0.45), Y(d.y - t * 2.1), r, 0, 7); c.fill();
      }
    }]);
    for (const o of g.objects) {
      const x = o.tx + 0.5, y = o.ty + 0.5;
      if (!seen(x, y)) continue;
      const jx = Math.sin((this.wobble.get(`${o.tx},${o.ty}`) ?? 0) * 70) * 0.05;
      if (o.kind === 'bounce') {
        // Liegt flach: Man läuft darüber, deshalb wird er zuerst gemalt.
        const q = 1 - (performance.now() - (this.sprung.get(o.id) ?? -1e9)) / 420, squash = q > 0 ? Math.round(Math.abs(Math.sin(q * 9)) * q * 2) : 0;
        list.push([y - 0.6, () => draw(c, bounceSprite(squash), X(x), Y(y + 0.1), u * 1.15)]);
        continue;
      }
      const s = o.sight ? sightSprite(o.sight) : o.holds === 'parcel' ? parcelSprite() : o.holds === 'treasure' ? treasureSprite() : objectSprite(o.kind, o.look, o.hits / OBJECTS[o.kind].hits, o.readyAt <= time, def.look, o.holds === 'luggage', o.kind === 'tree' || (o.kind === 'palm' && (def.look === 'volcano' || def.look === 'glow')) ? treeKind(def.look, o.tx, o.ty, this.heightOf(x, y), o.look) : 'oak');
      if (o.sight && !o.shot) list.push([y + 0.6, () => draw(c, cameraSprite(), X(x), Y(y - 2.75 + (this.calm ? 0 : Math.sin(time * 2.4 + o.id) * 0.1)), u * 0.85)]);
      const chain = season.festive && o.kind === 'palm' && (def.look === 'beach' || def.look === 'jungle') ? lightChain(Math.min(2, Math.floor(o.look * 3)), this.calm ? 1 : Math.floor(performance.now() / 420 + o.id) % 3) : undefined;
      const giant = o.kind === 'giant' || o.kind === 'sight';
      // Bäume werden durchsichtig, wenn jemand dahinter steht.
      const behind = (q: { x: number; y: number }) => Math.abs(q.x - x) < (giant ? 1.5 : 0.95) + ('kind' in q && q.kind === 'boss' ? 1.1 : 0) && q.y < y && q.y > y - (o.kind === 'sight' ? 2.2 : giant ? 3.6 : s.h > 80 ? 2.3 : 1.7);
      const big = (giant || o.kind === 'palm' || o.kind === 'tree') && (behind(p) || g.crabs.some(behind));
      const size = o.kind === 'palm' || o.kind === 'tree' ? 1.16 + ((o.look * 53) % 1) * 0.22 : 1.05, flip = o.look * 10 % 1 > 0.5, stiff = o.kind === 'rock' || o.kind === 'obsidian' || o.kind === 'chest' || o.kind === 'sight';
      castSprite(s, x, y + 0.2, size, flip);
      list.push([y, () => {
        c.globalAlpha = big ? 0.55 : 1;
        if (stiff) draw(c, s, X(x + jx), Y(y + 0.2), u * size, flip);
        else drawSwaying(c, s, X(x + jx), Y(y + 0.2), u * size, flip, wind(x, y) * (giant ? 1.4 : s.h > 60 ? 1.2 : 0.6) * u / 32, chain);
        c.globalAlpha = 1;
      }]);
    }
    if (leaving) {
      // Im Sand staubt es, im Wasser bleibt eine Schaumspur.
      const x = at.x + gone.x, y = at.y + gone.y, deep = sea - this.heightOf(x, y);
      if (this.depart!.t > 0.15 && Math.random() < dt * 9) {
        if (deep > 0.1) this.rings.push({ x: x - Math.cos(this.depart!.angle) * 1.2, y: y + 0.45, r: 1.7, life: 1.3, max: 1.3, color: '234,252,244', soft: true });
        else this.burst(x - Math.cos(this.depart!.angle), y + 0.5, ['#ecd9b0', '#cdb98a'], 5, 1.4);
      }
    }
    const fence = new Map(g.buildings.filter((b) => b.kind === 'wall' || b.kind === 'palisade').map((b) => [b.ty * MAP + b.tx, b]));
    const joinOf = (b: Building) => { const same = (dx: number, dy: number) => { const q = fence.get((b.ty + dy) * MAP + b.tx + dx); return !!q && q.kind === b.kind && !!q.strong === !!b.strong; }; return { left: same(-1, 0), right: same(1, 0), up: same(0, -1), down: same(0, 1), look: (b.tx * 7 + b.ty * 5 + ((b.tx * b.ty) % 3)) % 3 }; };
    for (const b of g.buildings) {
      const off = b === leaving ? gone : { x: 0, y: 0 }, mid = centerOf(b), x = mid.x + off.x, y = mid.y + off.y, turned = b === leaving && Math.cos(this.depart!.angle) < 0;
      if (!seen(x, y)) continue;
      const jx = Math.sin((this.wobble.get(`${b.tx},${b.ty}`) ?? 0) * 70) * 0.04, whole = b.hp / fullHp(b);
      const depth = b.kind === 'boat' ? sea - this.heightOf(x, y) : 0;
      const float = b === leaving ? (depth > 0.3 ? Math.sin(performance.now() / 260) * 0.07 - 0.05 : -Math.abs(Math.sin(performance.now() / 90)) * 0.12) : depth > 0.3 ? Math.sin(time * 1.6) * 0.06 - 0.1 : 0;
      const image = buildingSprite(b.kind, whole, b.kind === 'boat' ? b.stage : b.out ? 1 : 0, this.look.sail, b.strong, fence.has(b.ty * MAP + b.tx) ? joinOf(b) : undefined);
      castSprite(image, x, y + BUILDS[b.kind].h * 0.35 + float, 1, false);
      const hides = b.kind === 'tower' && [p, ...g.crabs].some((q) => Math.abs(q.x - x) < 1.3 && q.y < y - 0.4 && q.y > y - 4.4);
      list.push([b.kind === 'trap' ? b.ty - 1 : b.ty + off.y + BUILDS[b.kind].h - 0.3 + (b === leaving ? 1.5 : 0), () => {
        c.globalAlpha = hides ? 0.6 : 1;
        // Im Wasser sieht man die Rollen unter dem Rumpf nicht.
        const afloat = b.kind === 'boat' && depth > 0.3;
        if (afloat) { c.save(); c.beginPath(); c.rect(X(x) - u * 3, Y(y) - u * 4, u * 6, u * 4.62); c.clip(); }
        if (b.kind === 'puppet' && !this.calm) {
          // Wackelt im Wind und schwankt stärker, wenn an ihm geknabbert wird.
          c.save(); c.translate(X(x), Y(y + 0.4)); c.rotate(Math.sin(time * 2.3 + b.id) * 0.07 + jx * 2.5); c.translate(-X(x), -Y(y + 0.4));
          draw(c, buildingSprite('puppet', whole), X(x), Y(y), u); c.restore();
        } else draw(c, image, X(x + jx), Y(y + float), u, turned);
        if (afloat) { c.restore(); c.strokeStyle = 'rgba(234,252,244,.55)'; c.lineWidth = u * 0.06; c.beginPath(); c.ellipse(X(x), Y(y + 0.55), u * 1.15, u * 0.2, 0, 0, Math.PI); c.stroke(); }
        c.globalAlpha = 1;
        if (lanternOn(b)) lantern(c, X(x + 0.02), Y(y - (b.kind === 'turret' ? -0.32 : 0.12)), u, clock.night);
        if (b.kind === 'fire' && !b.out) drawFlame(c, X(x), Y(y + 0.05), u * (b.strong ? 1.35 : 1), time, this.look.fire);
        if (b.kind === 'turret') {
          // Das Rohr folgt dem Ziel und zuckt beim Schuss zurück.
          const shot = Math.max(0, 1 - (time - ((b.readyAt ?? -9) - TURRET.seconds * (b.strong ? STRONG.turret : 1))) / 0.18), a = b.aim ?? -0.5, s = barrelSprite(), k = u / 32;
          c.save(); c.translate(X(x) - Math.cos(a) * shot * u * 0.16, Y(y - 0.24) - Math.sin(a) * shot * u * 0.12); c.rotate(a); if (Math.cos(a) < 0) c.scale(1, -1);
          c.drawImage(s.image, -s.ax * k, -s.ay * k, s.w * k, s.h * k); c.restore();
        }
        if (b.leak) { c.fillStyle = '#10242c'; c.beginPath(); c.ellipse(X(x - 0.5), Y(y + 0.35), u * 0.16, u * 0.12, 0.4, 0, 7); c.fill(); }
        if (whole < 1 && b.kind !== 'trap') this.bar(X(x), Y(b.ty - (b.kind === 'tower' ? 3.4 : b.kind === 'boat' ? 0.3 : 0.45)), u * (b.kind === 'boat' || b.kind === 'tower' ? 2.2 : 0.8), whole);
      }]);
    }
    for (const d of g.drops) {
      if (!seen(d.x, d.y)) continue;
      // Trägt Kevin sie, hängt die Beute in der Luft.
      const hop = g.gull?.load === d.id ? -0.75 : Math.sin(time * 3 + d.id) * 0.05;
      list.push([d.y, () => {
        if (d.item === 'wreck') {
          const ring = (time * 0.7 + d.id * 0.3) % 1;
          c.strokeStyle = `rgba(255,240,170,${0.9 - ring * 0.9})`; c.lineWidth = u * 0.05;
          c.beginPath(); c.ellipse(X(d.x), Y(d.y + 0.1), u * (0.3 + ring * 0.6), u * (0.18 + ring * 0.36), 0, 0, 7); c.stroke();
          draw(c, wreckSprite(), X(d.x), Y(d.y + hop), u);
        } else draw(c, itemSprite(d.item), X(d.x), Y(d.y + hop), u * 0.72);
      }]);
    }
    if (g.buoy && seen(g.buoy.x, g.buoy.y)) {
      const q = g.buoy, k = this.calm ? 0.5 : (time * 0.7) % 1;
      c.strokeStyle = `rgba(255,214,110,${0.95 - k * 0.95})`; c.lineWidth = u * 0.07; c.beginPath(); c.ellipse(X(q.x), Y(q.y + 0.1), u * (0.45 + k * 0.8), u * (0.26 + k * 0.5), 0, 0, 7); c.stroke();
      list.push([q.y, () => drawBuoy(c, X(q.x), Y(q.y + 0.1 + (this.calm ? 0 : Math.sin(time * 2) * 0.05)), u, this.calm ? 0 : time)]);
    }
    for (const o of g.flotsam ?? []) if (seen(o.x, o.y)) list.push([o.y, () => drawFlotsam(c, o, X(o.x), Y(o.y), u, this.calm ? 0.4 : time)]);
    if (g.shark && seen(g.shark.x, g.shark.y)) { const s = g.shark; list.push([s.y, () => drawShark(c, s, X(s.x), Y(s.y), u, time, !s.leaving && time > s.restUntil)]); }
    g.shoals?.forEach((s, i) => { if (s.left > 0 && seen(s.x, s.y)) list.push([s.y - 1, () => drawShoal(c, s, X, Y, u, this.calm ? 0.9 : time, g.line?.shoal === i)]); });
    if (g.gull && seen(g.gull.x, g.gull.y)) {
      // Zahm fliegt er, wild steht er da und schaut sich um. Weggeflogen wird erst mit der Flut.
      const q = g.gull, t = performance.now() / 1000, dive = q.tame && q.peckAt - time > GULL.peckEvery - 0.25;
      const fly = q.tame ? (dive ? 0.35 : 1.15) + (this.calm ? 0 : Math.sin(t * 2.2) * 0.09) : 0;
      list.push([q.y + (q.tame ? 1.2 : 0), () => drawGull(c, X(q.x), Y(q.y), u, { left: q.tame ? q.left : q.x > p.x, tame: q.tame, santa: season.festive, fly, flap: t * 9, look: Math.sin(t * 1.3) > 0.3 ? 1 : 0 })]);
    }
    if (g.ball && seen(g.ball.x, g.ball.y)) {
      const b = g.ball, v = Math.hypot(b.vx, b.vy), wet = sea - heightAt(w.island.heights, b.x, b.y) > 0.25;
      this.ballTurn += (b.vx + b.vy * 0.4) * dt * 2.4;
      // Schnell geschossen hüpft er, auf dem Wasser wippt er.
      const hop = this.calm ? 0 : wet ? Math.sin(time * 3) * 0.03 : v > 3 ? Math.abs(Math.sin((time - (b.from ?? 0)) * 9)) * Math.min(0.55, v * 0.05) : 0;
      list.push([b.y, () => drawBall(c, X(b.x), Y(b.y + 0.2), u, this.ballTurn, hop)]);
    }
    if (g.taxi && seen(g.taxi.x, g.taxi.y)) { const q = g.taxi; list.push([q.y, () => drawTaxi(c, X(q.x), Y(q.y + 0.2), u, { facing: Math.atan2(p.y - q.y, p.x - q.x), moving: false, time: performance.now() / 1000 })]); }
    if (g.trader && seen(g.trader.x, g.trader.y)) {
      const q = g.trader, bob = this.calm ? 0 : Math.sin(performance.now() / 700) * 0.02;
      castSprite(traderSprite(!!q.sold), q.x, q.y + 0.2, 1.25, false);
      list.push([q.y, () => draw(c, traderSprite(!!q.sold), X(q.x), Y(q.y + 0.2 + bob), u * 1.25)]);
    }
    if (g.parcel) {
      // Schwebt am Fallschirm herunter, der Schatten zeigt den Landeplatz.
      const q = g.parcel, left = Math.max(0, q.at - time), high = left * 2.6, sway = Math.sin(left * 2.2) * 0.5 * Math.min(1, left), x = q.tx + 0.5, y = q.ty + 0.5;
      list.push([y + 0.1, () => {
        c.fillStyle = `rgba(14,26,40,${0.34 - left * 0.05})`; c.beginPath(); c.ellipse(X(x), Y(y + 0.2), u * (0.4 + left * 0.14), u * (0.2 + left * 0.07), 0, 0, 7); c.fill();
        c.strokeStyle = 'rgba(255,214,110,.8)'; c.lineWidth = u * 0.05; c.setLineDash([u * 0.18, u * 0.14]); c.beginPath(); c.ellipse(X(x), Y(y + 0.2), u * 0.85, u * 0.5, 0, 0, 7); c.stroke(); c.setLineDash([]);
        draw(c, chuteSprite(), X(x + sway), Y(y - high - 0.35), u * 1.35);
        draw(c, parcelSprite(), X(x + sway), Y(y + 0.2 - high), u * 1.1);
      }]);
    }
    if (!bouncing(g)) castFigure(p.x, p.y + 0.2, 0.95);
    for (const k of g.crabs) {
      if (!seen(k.x, k.y)) continue;
      castFigure(k.x, k.y + 0.1, k.kind === 'boss' ? 1.9 : k.kind === 'brute' ? 1.2 : k.kind === 'runner' ? 0.55 : 0.8);
      if (k.kind === 'gold') {
        const tired = pants(g, k);
        list.push([k.y, () => {
          drawCrab(c, X(k.x), Y(k.y + 0.1), u, { angle: k.angle, time: tired ? 0 : time * 1.4, hurt: time - k.hurtAt < 0.12, biting: 0, depth: depthAt(g, w, k.x, k.y), health: k.hp / maxHp(k), id: k.id, kind: 'gold' });
          for (let i = 0; i < 5; i++) {
            const t = (performance.now() / 900 + i * 0.37) % 1, a = i * 2.4 + Math.floor(performance.now() / 900 + i * 0.37), s = u * 0.11 * Math.sin(t * Math.PI), sx = X(k.x + Math.cos(a) * 0.5), sy = Y(k.y - 0.25 + Math.sin(a) * 0.35);
            c.fillStyle = '#fffbe0'; c.beginPath(); c.moveTo(sx, sy - s); c.lineTo(sx + s * 0.25, sy - s * 0.25); c.lineTo(sx + s, sy); c.lineTo(sx + s * 0.25, sy + s * 0.25); c.lineTo(sx, sy + s); c.lineTo(sx - s * 0.25, sy + s * 0.25); c.lineTo(sx - s, sy); c.lineTo(sx - s * 0.25, sy - s * 0.25); c.fill();
          }
          if (tired) for (const s of [-1, 1]) { const t = (time * 2 + (s > 0 ? 0.5 : 0)) % 1; c.fillStyle = `rgba(160,220,255,${1 - t})`; c.beginPath(); c.arc(X(k.x + s * (0.3 + t * 0.25)), Y(k.y - 0.5 - t * 0.2), u * 0.055, 0, 7); c.fill(); }
        }]);
        continue;
      }
      if (k.kind === 'boss') {
        if (k.rage && !this.calm) {
          // Rote Glut am Boden und Dampf aus den Ohren.
          const heat = c.createRadialGradient(X(k.x), Y(k.y), 0, X(k.x), Y(k.y), u * 2.3), beat = 0.3 + Math.sin(time * 7) * 0.1;
          heat.addColorStop(0, `rgba(255,70,40,${beat})`); heat.addColorStop(1, 'rgba(255,70,40,0)');
          c.fillStyle = heat; c.fillRect(X(k.x) - u * 2.3, Y(k.y) - u * 2.3, u * 4.6, u * 4.6);
          list.push([k.y + 0.02, () => { for (const s of [-1, 1]) for (let i = 0; i < 3; i++) { const t = (time * 1.4 + i / 3) % 1; c.fillStyle = `rgba(255,255,255,${0.75 * (1 - t)})`; c.beginPath(); c.arc(X(k.x + s * (0.75 + t * 0.9)), Y(k.y - 1.35 - t * 0.7), u * (0.1 + t * 0.2), 0, 7); c.fill(); } }]);
        }
        const show = this.focus === k ? this.stage : 0, roar = Math.max(0, Math.sin(Math.min(1, Math.max(0, (show - 0.9) / 1.3)) * Math.PI));
        if (show && !this.calm) this.shake = Math.max(this.shake, roar > 0.4 ? 0.16 : 0);
        list.push([k.y, () => drawBoss(c, X(k.x), Y(k.y + 0.1 - (show ? Math.abs(Math.sin(show * 6)) * 0.12 * (1 - roar) : 0)), u * (1 + (show ? 0.45 * Math.min(1, show * 2.5) : 0) + roar * 0.15), {
          look: k.look ?? def.look, angle: show ? Math.PI / 2 : k.angle, time: time + show, hurt: time - k.hurtAt < 0.09, biting: Math.max(0, (k.biteAt - time - 0.55) / 0.45), depth: show ? Math.min(0.12, depthAt(g, w, k.x, k.y)) : depthAt(g, w, k.x, k.y), id: k.id,
          cast: show ? roar * 0.95 : k.castEnd === undefined ? 0 : Math.max(0.01, Math.min(1, 1 - (k.castEnd - time) / BOSS.castSeconds)),
        })]);
        continue;
      }
      if (k.kind === 'jelly') {
        const charge = k.castEnd === undefined ? 0 : Math.max(0.01, Math.min(1, 1 - (k.castEnd - time) / JELLY.charge));
        list.push([k.y + 0.4, () => groove(k, (x, y) => drawJelly(c, x, y, u, { time, hurt: time - k.hurtAt < 0.12, charge, id: k.id, health: k.hp / maxHp(k), angle: k.angle }))]);
        continue;
      }
      if (k.kind === 'puffer') {
        const swell = k.fuse === undefined || k.flung ? 0 : Math.max(0.01, Math.min(1, 1 - (k.fuse - time) / (k.hitBack ? PUFFER.knocked : PUFFER.fuse)));
        if (swell > 0) {
          // So weit reicht der Knall.
          c.strokeStyle = `rgba(255,110,60,${0.35 + swell * 0.5})`; c.lineWidth = u * 0.07; c.beginPath(); c.ellipse(X(k.x), Y(k.y + 0.1), u * PUFFER.blast, u * PUFFER.blast * 0.92, 0, 0, 7); c.stroke();
          c.fillStyle = 'rgba(255,90,50,.16)'; c.beginPath(); c.ellipse(X(k.x), Y(k.y + 0.1), u * PUFFER.blast * swell, u * PUFFER.blast * 0.92 * swell, 0, 0, 7); c.fill();
        }
        const fly = k.flung ? Math.max(0, (k.flung.until - time) / PUFFER.throwSeconds) : 0;
        list.push([k.y, () => groove(k, (x, y) => drawPuffer(c, x, y - Math.sin(fly * Math.PI) * u * 0.8, u, { angle: k.angle, time, id: k.id, hurt: time - k.hurtAt < 0.1, swell, spin: k.flung ? (1 - fly) * 12 : 0, depth: depthAt(g, w, k.x, k.y), calm: this.calm }))]);
        continue;
      }
      if (k.kind === 'frog') {
        const warn = k.biteAt - time, sits = warn > 0 && Math.hypot(p.x - k.x, p.y - k.y) < FROG.rangePlayer;
        list.push([k.y, () => groove(k, (x, y) => drawFrog(c, x, y, u * (k.vip ? 1.15 : 1), {
          shades: k.vip,
          angle: k.angle, hurt: time - k.hurtAt < 0.12, puff: warn > 0 && warn < FROG.warnSeconds ? 1 - warn / FROG.warnSeconds : 0,
          air: sits ? 0 : hop(time, k.id) * 2.4, depth: depthAt(g, w, k.x, k.y), health: k.hp / maxHp(k),
        }))]);
        continue;
      }
      if (k.pest && !k.leaving) list.push([-98, () => drawAura(c, k.pest!, X(k.x), Y(k.y + 0.1), u, time, this.calm)]);
      list.push([k.y, () => groove(k, (x, y) => { drawCrab(c, x, y, u * (k.vip ? 1.15 : 1), {
        shades: k.vip,
        angle: k.angle, time, hurt: time - k.hurtAt < 0.12, biting: Math.max(0, (k.biteAt - time - 0.55) / 0.45),
        depth: depthAt(g, w, k.x, k.y), health: k.hp / maxHp(k), id: k.id, kind: k.pest ?? (k.kind as CrabKind), cracked: k.cracked,
      }); if (k.pest) drawGear(c, k.pest, x, y, u, this.calm ? 0 : time + k.id); })]);
      if (k.pest === 'lotion' && !this.calm && k.hp < maxHp(k) && time - k.hurtAt > PEST.lotionRest && Math.random() < dt * 5) this.labels.push({ x: k.x + (Math.random() - 0.5), y: k.y - 1.2, text: '+', life: 0.8, color: '#9dff9a', size: 1.3 });
    }
    // Noten steigen über den Tänzern auf.
    if (party && !this.calm) for (const k of g.crabs) if (Math.random() < dt * 0.9 && seen(k.x, k.y)) this.labels.push({ x: k.x + (Math.random() - 0.5) * 0.7, y: k.y - 0.8, text: Math.random() < 0.5 ? '♪' : '♫', life: 1, color: DISCO[k.id % DISCO.length], size: 1.3 });
    this.fallen = this.fallen.filter((q) => (q.life -= dt) > 0);
    for (const q of this.fallen) if (seen(q.x, q.y)) {
      const t = 1 - q.life / 0.9, fly = Math.min(1, t * 2.4), x = q.x + q.dir * fly * 0.6, up = Math.sin(fly * Math.PI) * 0.6;
      list.push([q.y, () => {
        c.save(); c.globalAlpha = Math.min(1, q.life * 3);
        c.translate(X(x), Y(q.y - up - 0.15)); c.rotate(q.dir * fly * Math.PI);
        if (q.kind === 'frog') drawFrog(c, 0, u * 0.15, u, { angle: Math.PI / 2, hurt: fly < 0.4, puff: 0, air: 0, depth: 0, health: 1 });
        else if (q.kind === 'jelly') drawJelly(c, 0, u * 0.4, u, { time, hurt: fly < 0.4, charge: 0, id: 0, health: 1, angle: Math.PI / 2 });
        else drawCrab(c, 0, u * 0.15, u, { angle: Math.PI / 2, time: time * 2, hurt: fly < 0.4, biting: 0, depth: 0, health: 1, id: 0, kind: q.kind as CrabKind, cracked: true });
        c.restore();
      }]);
    }
    if (g.task && !g.task.done) g.task.spots.forEach((q, i) => {
      const t = g.task!, race = t.kind === 'race';
      if ((race && i < t.have) || !seen(q.x, q.y)) return;
      const next = !race || i === t.have, beat = this.calm ? 0.5 : (time * 0.8 + i * 0.3) % 1;
      if (next) { c.strokeStyle = `rgba(255,240,170,${0.9 - beat * 0.9})`; c.lineWidth = u * 0.06; c.beginPath(); c.ellipse(X(q.x), Y(q.y + 0.1), u * (0.35 + beat * 0.6), u * (0.2 + beat * 0.36), 0, 0, 7); c.stroke(); }
      if (t.kind === 'shells') list.push([q.y, () => draw(c, pearlSprite(), X(q.x), Y(q.y + 0.1), u * 0.95)]);
      else list.push([q.y, () => draw(c, flagSprite(next, this.calm ? 0 : Math.floor(performance.now() / 160 + i) % 4), X(q.x), Y(q.y + 0.1), u * 1.1)]);
      // Beim Strandlauf zeigt ein Bogen, wie viel Zeit noch bleibt.
      if (race && next && t.until !== undefined) list.push([q.y + 2, () => { c.strokeStyle = '#ffd66e'; c.lineWidth = u * 0.1; c.beginPath(); c.arc(X(q.x), Y(q.y - 1.9), u * 0.3, -Math.PI / 2, -Math.PI / 2 + Math.max(0, (t.until! - time) / TASK.leg) * Math.PI * 2); c.stroke(); }]);
    });
    if (g.bottle && seen(g.bottle.x, g.bottle.y)) {
      const q = g.bottle, k = this.calm ? 0.5 : (time * 0.7) % 1;
      c.strokeStyle = `rgba(190,255,220,${0.95 - k * 0.95})`; c.lineWidth = u * 0.06; c.beginPath(); c.ellipse(X(q.x), Y(q.y + 0.1), u * (0.35 + k * 0.65), u * (0.2 + k * 0.4), 0, 0, 7); c.stroke();
      list.push([q.y, () => draw(c, bottleSprite(), X(q.x), Y(q.y + 0.1), u)]);
    }
    if (g.treasure && seen(g.treasure.x, g.treasure.y)) {
      // Rotes Kreuz im Boden. Jeder Schlag macht das Loch größer.
      const q = g.treasure, part = q.dug / TREASURE.digs, x = X(q.x), y = Y(q.y), beat = this.calm ? 0 : Math.sin(time * 4) * 0.04;
      if (part > 0) {
        c.fillStyle = '#8a6a45'; c.beginPath(); c.ellipse(x, y + u * 0.05, u * (0.5 + part * 0.35), u * (0.3 + part * 0.2), 0, 0, 7); c.fill();
        c.fillStyle = '#4a3324'; c.beginPath(); c.ellipse(x, y + u * 0.03, u * (0.3 + part * 0.38), u * (0.17 + part * 0.22), 0, 0, 7); c.fill();
        for (let i = 0; i < q.dug * 3; i++) { const a = i * 2.4; c.fillStyle = i % 2 ? '#a98557' : '#7b5c3b'; c.beginPath(); c.arc(x + Math.cos(a) * u * (0.62 + part * 0.35), y + Math.sin(a) * u * (0.36 + part * 0.2), u * 0.08, 0, 7); c.fill(); }
      }
      const s = u * (0.4 + beat);
      c.lineCap = 'round';
      for (const [w2, col] of [[0.26, '#2c0d05'], [0.16, '#ff5a3c']] as const) { c.strokeStyle = col; c.lineWidth = u * w2 * (1 - part * 0.5); c.beginPath(); c.moveTo(x - s, y - s * 0.6); c.lineTo(x + s, y + s * 0.6); c.moveTo(x + s, y - s * 0.6); c.lineTo(x - s, y + s * 0.6); c.stroke(); }
    }
    for (const n of g.nuts ?? []) {
      const t = Math.max(0, Math.min(1, 1 - (n.at - time) / NUT.flight)), x = n.fx + (n.x - n.fx) * t, y = n.fy + (n.y - n.fy) * t, up = Math.sin(t * Math.PI) * 2.2 + 0.5 * (1 - t);
      c.strokeStyle = `rgba(255,190,110,${0.35 + t * 0.4})`; c.lineWidth = u * 0.05; c.setLineDash([u * 0.22, u * 0.16]);
      c.beginPath(); c.ellipse(X(n.x), Y(n.y), u * NUT.radius, u * NUT.radius * 0.88, 0, 0, 7); c.stroke(); c.setLineDash([]);
      list.push([y + 1, () => {
        c.fillStyle = 'rgba(18,40,48,.3)'; c.beginPath(); c.ellipse(X(x), Y(y), u * 0.2, u * 0.1, 0, 0, 7); c.fill();
        c.save(); c.translate(X(x), Y(y - up)); c.rotate(t * 9); draw(c, itemSprite('nut'), 0, 0, u * 0.8); c.restore();
        if (Math.random() < 0.7) this.bits.push({ x, y, z: up + 0.2, vx: 0, vy: 0, vz: 0.4, size: 0.05, life: 0.35, max: 0.35, color: '#ffc75a' });
      }]);
    }
    for (const s of g.shots) if (seen(s.x, s.y)) list.push([s.y, () => {
      const own = s.from !== 'frog', nut = s.from === 'turret', x = X(s.x), y = Y(s.y - 0.4);
      c.fillStyle = 'rgba(18,40,48,.3)'; c.beginPath(); c.ellipse(x, Y(s.y + 0.1), u * 0.12, u * 0.06, 0, 0, 7); c.fill();
      c.fillStyle = nut ? '#6b4020' : own ? '#7d8286' : '#8d3f9c'; c.beginPath(); c.arc(x, y, u * (own ? 0.11 : 0.17), 0, 7); c.fill();
      c.fillStyle = nut ? '#b98050' : own ? '#c2c4bd' : '#e58ae0'; c.beginPath(); c.arc(x - u * 0.03, y - u * 0.04, u * (own ? 0.06 : 0.09), 0, 7); c.fill();
    }]);
    // Wer brennt, trägt Flammen auf dem Rücken.
    for (const q of g.crabs) if ((q.burn ?? -1) > time && seen(q.x, q.y)) {
      const big = q.kind === 'boss' ? 1.5 : q.kind === 'brute' ? 0.85 : 0.6, left = Math.min(1, (q.burn! - time) * 2);
      list.push([q.y + 0.45, () => { for (const [dx, dy, s] of [[-0.24, 0.02, 0.8], [0.26, 0, 0.75], [0, -0.12, 1]]) drawFlame(c, X(q.x + dx * big * 1.6), Y(q.y - 0.3 * (1 + big) + dy), u * big * s * left, time + q.id + dx * 9, this.look.fire); }]);
    }
    if (g.perks.includes('frisbee') && g.phase === 'playing' && !leaving) {
      const q = frisbeeAt(g);
      for (let i = 4; i >= 0; i--) { const a = g.time * GADGET.frisbee.turn - i * 0.13, r = GADGET.frisbee.radius, x = p.x + Math.cos(a) * r, y = p.y - 0.2 + Math.sin(a) * r * 0.9; if (i) list.push([y, () => { c.fillStyle = `rgba(255,214,110,${0.3 - i * 0.06})`; c.beginPath(); c.ellipse(X(x), Y(y - 0.35), u * 0.3, u * 0.16, 0, 0, 7); c.fill(); }]); }
      list.push([q.y, () => { c.fillStyle = 'rgba(14,26,40,.25)'; c.beginPath(); c.ellipse(X(q.x), Y(q.y + 0.12), u * 0.26, u * 0.1, 0, 0, 7); c.fill(); c.save(); c.translate(X(q.x), Y(q.y - 0.35)); c.rotate(this.calm ? 0 : Math.sin(time * 9) * 0.2); draw(c, perkSprite('frisbee'), 0, 0, u * 0.85); c.restore(); }]);
    }
    // Geblendete haben Sterne vor den Augen.
    for (const q of g.crabs) if ((q.dazed ?? -1) > time && seen(q.x, q.y)) list.push([q.y + 0.4, () => { for (let i = 0; i < 3; i++) { const a = time * 5 + i * 2.09; star(c, X(q.x + Math.cos(a) * 0.45), Y(q.y - 0.95 + Math.sin(a) * 0.14), u * 0.12); } }]);
    // Der Grillteller wirkt: goldene Funken steigen auf.
    if (fed(g) && !this.calm && Math.random() < dt * 9) this.burst(p.x + (Math.random() - 0.5) * 0.6, p.y - 0.3, ['#ffe58a', '#ffb02e'], 1, 0.5);
    if ((p.sharp ?? -1) > time) list.push([p.y - 0.01, () => { const a = Math.min(1, (p.sharp! - time) * 1.5) * (0.6 + Math.sin(performance.now() / 70) * 0.2), r = u * 1.15; c.globalCompositeOperation = 'lighter'; c.globalAlpha = this.calm ? 0.5 : a; c.drawImage(this.light('90,220,255'), X(p.x) - r, Y(p.y - 0.4) - r, r * 2, r * 2); c.globalAlpha = 1; c.globalCompositeOperation = 'source-over'; }]);
    const since = time - p.swingAt, target = g.crabs.some((k) => Math.hypot(k.x - p.x, k.y - p.y) < 3);
    const best = g.tools.includes('glass') ? 'glass' : g.tools.includes('spear') ? 'spear' : null;
    const tool = time - g.slungAt < 0.35 ? 'sling' : best && (target || !g.tools.includes('axe')) ? best : g.tools.includes('pick') && this.facesRock(g) ? 'pick' : g.tools.includes('axe') ? 'axe' : g.tools.includes('pick') ? 'pick' : null;
    const roll = dashing(g), hopAt = (time - (p.bounceAt ?? -9)) / BOUNCE.seconds, leapAt = leaping(g) ? (time - p.leapAt!) / SPLASH.seconds : -1,
      // Die Arschbombe steigt langsam und fällt schnell.
      air = leapAt >= 0 ? Math.max(0.02, Math.sin(Math.pow(leapAt, 1.35) * Math.PI)) * 3.2 : hopAt < 1 ? Math.sin(Math.max(0.02, hopAt) * Math.PI) * 1.5 : 0;
    if (leapAt >= 0) { const r = SPLASH.radius * u, beat = 0.35 + leapAt * 0.5; c.fillStyle = `rgba(255,190,80,${0.1 + leapAt * 0.12})`; c.strokeStyle = `rgba(255,214,110,${beat})`; c.lineWidth = u * 0.08; c.beginPath(); c.ellipse(X(p.x), Y(p.y + 0.1), r, r * 0.92, 0, 0, 7); c.fill(); c.stroke(); }
    if (air > 0) casts.push((q, k) => { q.beginPath(); q.ellipse(X(p.x) * k, Y(p.y + 0.2) * k, u * 0.3 * k, u * 0.13 * k, 0, 0, 7); q.fill(); });
    if (roll && !this.calm) this.ghosts.push({ x: p.x, y: p.y, facing: p.dashTo, life: 0.2 });
    const trailLife = 1.5;
    this.wake = this.wake.filter((q) => performance.now() / 1000 - q.at < trailLife);
    if (this.wake.length > 1) list.push([-99, () => drawWake(c, this.wake, performance.now() / 1000, trailLife, X, Y, u)]);
    this.ghosts = this.ghosts.filter((q) => (q.life -= dt) > 0);
    for (const q of this.ghosts) list.push([q.y - 0.01, () => { c.fillStyle = `rgba(255,243,214,${q.life * 1.1})`; c.beginPath(); c.ellipse(X(q.x), Y(q.y - 0.25), u * 0.26, u * 0.36, 0, 0, 7); c.fill(); }]);
    // Wer in Ruhe am Feuer steht, setzt sich hin. Jede Bewegung und jeder Angreifer in der Nähe beendet die Pause.
    if (p.moving || g.line || g.ride || since < 1 || time < this.still || time - p.hurtAt < 2 || roll || air > 0 || g.crabs.some((k) => !k.leaving && Math.hypot(k.x - p.x, k.y - p.y) < 6)) this.still = time;
    const camp = time - this.still > 1.6 && depthAt(g, w, p.x, p.y) < 0.05 ? g.buildings.find((b) => b.kind === 'fire' && !b.out && Math.hypot(b.tx + 0.5 - p.x, b.ty + 0.5 - p.y) < 2.4) : undefined;
    if (leaving) {
      // An Bord: Der Rumpf verdeckt die Beine, eine Hand winkt der Insel.
      const x = at.x + gone.x + (Math.cos(this.depart!.angle) < 0 ? 1.12 : -1.12), y = at.y + gone.y + 0.1 + Math.sin(performance.now() / 260) * 0.07;
      list.push([at.y + gone.y + 2, () => drawPlayer(c, X(x), Y(y), u, { facing: Math.PI / 2, walk: time + performance.now() / 1000, moving: false, swing: -1, tool: null, hurt: false, depth: 0, wave: true, hat: this.look.hat, wear: this.look.wear })]);
    } else if (surfing(g, w)) {
      // Auf dem Brett: Kielwasser, Gischt und eine kleine Hocke in der Kurve. Beim Sprung hebt alles ab.
      const v = p.glide ?? { x: Math.cos(p.dashTo) * 8, y: Math.sin(p.dashTo) * 8 }, speed = Math.hypot(v.x, v.y), now = performance.now() / 1000;
      if (speed > 0.6) this.heading = Math.atan2(v.y, v.x);
      const turn = this.heading, last = this.wake[0], leap = roll ? Math.sin(((time - p.dashAt) / PLAYER.dashSeconds) * Math.PI) * 0.9 : Math.sin(time * 3) * 0.04;
      if (!roll && speed > 1 && (!last || Math.hypot(last.x - p.x, last.y - p.y) > 0.22)) this.wake.unshift({ x: p.x - Math.cos(turn) * 0.45, y: p.y + 0.15 - Math.sin(turn) * 0.3, angle: turn, at: now });
      if (!this.calm && !roll && speed > 3 && Math.random() < dt * speed * 4) this.burst(p.x - Math.cos(turn) * 0.6, p.y + 0.15 - Math.sin(turn) * 0.4, ['#ffffff', '#d6f6f2', '#9fe3e0'], 2, 1);
      list.push([p.y, () => {
        drawBoard(c, X(p.x), Y(p.y + 0.18 - leap), u, turn, speed, isHoned(g, 'board'), time);
        c.save(); c.translate(X(p.x), Y(p.y + 0.12 - leap)); c.rotate(Math.max(-0.22, Math.min(0.22, v.x * 0.028)));
        drawPlayer(c, 0, 0, u, { facing: Math.sin(turn) < -0.5 ? turn : Math.cos(turn) < 0 ? Math.PI * 0.82 : Math.PI * 0.18, walk: time, moving: false, swing: since < PLAYER.swingSeconds ? since / PLAYER.swingSeconds : -1, hat: this.look.hat, wear: this.look.wear, tool: since < PLAYER.swingSeconds ? tool : null, weak: p.health < 25, hurt: time - p.hurtAt < 0.12, depth: 0 });
        c.restore();
      }]);
    } else if (g.ride && !roll && air <= 0) {
      // Auf dem Krabbentaxi: Der Panzer trägt ihn, Staub fliegt hinterher.
      const now = performance.now() / 1000, left = Math.min(1, Math.max(0, (g.ride.until - time) / TAXI.seconds)), hop = p.moving ? Math.abs(Math.sin(now * 11.4)) * 0.07 : 0;
      if (p.moving && !this.calm && Math.random() < dt * 26) this.burst(p.x - Math.cos(p.facing) * 0.6, p.y + 0.25, depthAt(g, w, p.x, p.y) > 0.05 ? ['#ffffff', '#cfeef2'] : ['#e8d6a8', '#cdb98a'], 2, 1);
      list.push([p.y, () => {
        drawTaxi(c, X(p.x), Y(p.y + 0.25), u, { facing: p.facing, moving: p.moving, time: now, left });
        drawPlayer(c, X(p.x), Y(p.y - 0.55 - hop), u, { facing: p.facing, walk: time, moving: false, swing: since < PLAYER.swingSeconds ? since / PLAYER.swingSeconds : -1, hat: this.look.hat, wear: this.look.wear, tool, fine: !!tool && isHoned(g, tool), fire: this.look.fire, weak: p.health < 25, hurt: time - p.hurtAt < 0.12, depth: 0.42 }, true);
      }]);
    } else if (g.phase === 'lost' && depthAt(g, w, p.x, p.y) < 0.6) {
      // Lang hingestreckt, Sternchen kreisen über dem Hut.
      const now = performance.now() / 1000;
      list.push([p.y, () => {
        c.fillStyle = 'rgba(14,26,40,.22)'; c.beginPath(); c.ellipse(X(p.x - 0.02), Y(p.y + 0.16), u * 0.7, u * 0.24, 0, 0, 7); c.fill();
        c.save(); c.translate(X(p.x + 0.35), Y(p.y + 0.12)); c.rotate(-Math.PI / 2);
        drawPlayer(c, 0, 0, u, { facing: Math.PI / 2, walk: now * 0.5, moving: false, swing: -1, tool: null, hurt: false, depth: 0.36, hat: this.look.hat, wear: this.look.wear, weak: true }, true);
        c.restore();
        for (let i = 0; i < 4; i++) { const a = (this.calm ? 0 : now * 2.4) + i * Math.PI / 2; star(c, X(p.x - 0.4 + Math.cos(a) * 0.5), Y(p.y - 0.7 + Math.sin(a) * 0.18), u * (0.12 + Math.sin(a) * 0.03)); }
      }]);
    } else if (camp && !this.title) {
      if (time > this.healAt) { this.healAt = time + 2; if (p.health < 99 && nearFire(g) && time - p.hurtAt > 4) this.labels.push({ x: p.x, y: p.y - 1.3, text: `+${PLAYER.fireHeal * 2}`, life: 1, color: '#a8f0a0', size: 0.95 }); }
      list.push([p.y, () => drawPlayer(c, X(p.x), Y(p.y + 0.2), u, { facing: Math.atan2(camp.ty + 0.5 - p.y, camp.tx + 0.5 - p.x), walk: time, moving: false, swing: -1, tool: null, rest: true, hurt: false, depth: 0, hat: this.look.hat, wear: this.look.wear, weak: p.health < 25 })]);
    } else list.push([p.y + (air > 0 ? 1.5 : 0), () => drawPlayer(c, X(p.x), Y(p.y + 0.2 - air), u, {
      ...(leapAt >= 0 ? { roll: Math.min(1, leapAt * 2.2) % 1, tuck: true } : air > 0 && { roll: Math.min(1, hopAt) }),
      ...(roll && { roll: (time - p.dashAt) / PLAYER.dashSeconds }),
      facing: this.title ? Math.PI / 2 : g.line ? Math.atan2(g.line.y - p.y, g.line.x - p.x) : p.facing, walk: this.title ? performance.now() / 1000 : time, moving: p.moving, ...(this.title && Math.floor(performance.now() / 1700) % 3 !== 2 && { wave: true }), swing: since < PLAYER.swingSeconds ? since / PLAYER.swingSeconds : -1,
      hat: this.title && season.festive ? 'santa' : this.look.hat, wear: this.look.wear, tool: g.line ? null : tool, fine: !!tool && isHoned(g, tool), fire: this.look.fire, weak: p.health < 25, hurt: time - p.hurtAt < 0.12, depth: depthAt(g, w, p.x, p.y),
    })]);
    if (g.line) { const line = g.line; list.push([p.y + 0.3, () => drawRod(c, line, X(p.x), Y(p.y + 0.2), X, Y, u, time)]); }
    this.guests.forEach((q, i) => list.push([q.y, () => drawPlayer(c, X(q.x), Y(q.y + 0.2), u, {
      facing: Math.PI / 2, walk: time + i * 1.7, moving: false, swing: -1, tool: null, hurt: false, wave: true, stripes: q.stripes, depth: sea - this.heightOf(q.x, q.y),
    })]));
    this.drawShadows(casts, clock.night ? (evening === 'moon' ? 0.34 : 0.62) : 0.3);
    list.sort((a, b) => a[0] - b[0]);
    for (const [, paint] of list) paint();

    this.drawSlash(p, X, Y);
    for (const b of g.bombs) if (!b.bolt) {
      const left = b.at - time;
      if (left > 0.75) continue;
      const x = X(b.x + left * 3), y = Y(b.y - left * 14);
      const tail = c.createLinearGradient(x, y, x + left * u, y - u * 2.2);
      tail.addColorStop(0, 'rgba(255,170,70,.9)'); tail.addColorStop(1, 'rgba(255,90,40,0)');
      c.strokeStyle = tail; c.lineWidth = u * 0.42; c.lineCap = 'round';
      c.beginPath(); c.moveTo(x, y); c.lineTo(x + u * 0.45, y - u * 2.2); c.stroke();
      c.fillStyle = '#3b2530'; c.beginPath(); c.arc(x, y, u * 0.34, 0, 7); c.fill();
      c.fillStyle = '#ff8a3c'; c.beginPath(); c.arc(x + u * 0.07, y + u * 0.08, u * 0.17, 0, 7); c.fill();
    }
    if (def.look === 'volcano' && !this.calm) this.drawAsh(performance.now() / 1000, W, H, ox, oy);
    if (!wet) this.drawLife(def.look, clock.night, sea, view, X, Y);
    if (!clock.night && !wet && !this.calm) {
      const day = Math.min(1, clock.progress * 8, (1 - clock.progress) * 8);
      if (def.look === 'jungle') sunRays(c, now, view, X, Y, u, day, noon * 2 - 1);
      if (LEAVES[def.look]) driftingLeaves(c, now, view, X, Y, u, LEAVES[def.look]!, def.look === 'jungle' ? 26 : 14, 0.9);
    }
    if (ghost) this.drawGhost(g, w, ghost, X, Y);
    this.drawBits(dt, X, Y);
    this.drawNight(g, w, clock.night, clock.progress, X, Y, sky === 'fog' || sky === 'ash' ? force : 0, evening, party);
    drawSky(c, sky, force, clock.night, now, W, H, ox, oy, view, X, Y, u);
    this.bolts = this.bolts.filter((q) => (q.life -= dt) > 0);
    for (const q of this.bolts) drawBolt(c, X(q.x), Y(q.y), u, Math.min(1, q.life / 0.2), q.seed);
    this.flash = Math.max(0, this.flash - dt * 4);
    if (this.flash > 0 && !this.calm) { c.fillStyle = `rgba(214,226,255,${this.flash * 0.3})`; c.fillRect(0, 0, W, H); }
    if (!wet) this.drawFireflies(def.look, clock.night ? Math.min(1, clock.progress * 5, (1 - clock.progress) * 6) : 0, sea, view, X, Y);
    this.drawGlow(g, clock.night, X, Y, time);
    this.drawLabels(dt, X, Y);
    this.drawPointers(g, X, Y);
    if (!this.vignette) this.makeVignette(W, H);
    c.fillStyle = this.vignette!;
    c.fillRect(0, 0, W, H);
    if (this.hurtFlash > 0) {
      const v = c.createRadialGradient(W / 2, H / 2, H * 0.35, W / 2, H / 2, H * 0.85);
      v.addColorStop(0, 'rgba(228,60,50,0)');
      v.addColorStop(1, `rgba(228,60,50,${this.hurtFlash * 1.1})`);
      c.fillStyle = v;
      c.fillRect(0, 0, W, H);
    }
    if (time > this.smokeAt || time < this.smokeAt - 1) {
      this.smokeAt = time + 0.22;
      for (const b of g.buildings) if (b.kind === 'fire' && !b.out && seen(b.tx, b.ty)) {
        this.bits.push({ x: b.tx + 0.5 + (Math.random() - 0.5) * 0.2, y: b.ty + 0.5, z: 0.7, vx: 0.15, vy: 0, vz: 1.1, life: 1.3, max: 1.3, color: Math.random() < 0.4 ? FLAME[this.look.fire].colors[1] : 'rgba(120,116,120,.5)', size: 0.08 });
      }
    }
  }

  /** Heller Bogen in Schlagrichtung, beim dritten Treffer einmal rundherum. */
  private drawSlash(p: Game['player'], X: (x: number) => number, Y: (y: number) => number) {
    const s = this.slash, c = this.c;
    if (!s) return;
    const t = (performance.now() - s.at) / (s.wide ? 260 : 170);
    if (t >= 1) { this.slash = null; return; }
    if (s.lunge) {
      // Stoß aus der Rolle: ein langer Lichtkeil nach vorn.
      const far = this.unit * (s.reach + 1.1) * Math.min(1, 0.45 + t * 1.6), fade = 1 - t;
      c.save(); c.translate(X(p.x), Y(p.y - 0.3)); c.rotate(Math.atan2(Math.sin(s.angle) * 0.85, Math.cos(s.angle)));
      for (const [w, a, col] of [[0.5, 0.25, '143,240,255'], [0.3, 0.5, '200,248,255'], [0.12, 0.95, '255,255,255']] as const) {
        c.fillStyle = `rgba(${col},${a * fade})`; c.beginPath(); c.moveTo(this.unit * (0.2 + t * 0.9), 0); c.quadraticCurveTo(far * 0.55, -this.unit * w, far, 0); c.quadraticCurveTo(far * 0.55, this.unit * w, this.unit * (0.2 + t * 0.9), 0); c.fill();
      }
      c.restore();
      return;
    }
    const half = s.wide ? 2.6 : 0.95, from = s.angle - half, head = from + half * 2 * Math.min(1, t * 1.7), tail = Math.max(from, head - half * (1.5 - t)), r = this.unit * (s.reach - 0.15), x = X(p.x), y = Y(p.y - 0.3);
    c.save();
    c.translate(x, y);
    c.scale(1, 0.82);
    c.lineCap = 'butt';
    for (const [w, a, col] of [[0.42, 0.22, s.wide ? '255,214,110' : '255,255,255'], [0.24, 0.45, s.wide ? '255,232,160' : '255,255,255'], [0.08, 0.95, '255,255,255']] as const) {
      c.strokeStyle = `rgba(${col},${a * (1 - t)})`; c.lineWidth = this.unit * w * (1 - t * 0.5);
      c.beginPath(); c.arc(0, 0, r - (this.unit * w) / 2, tail, head); c.stroke();
    }
    c.restore();
  }

  /** Alle Schlagschatten in einer Schicht, damit sie sich nicht gegenseitig verdunkeln. */
  private drawShadows(casts: ((q: CanvasRenderingContext2D, k: number) => void)[], strength: number) {
    const k = 0.5, w = Math.ceil(this.canvas.width * k), h = Math.ceil(this.canvas.height * k);
    if (this.shade.width !== w || this.shade.height !== h) { this.shade.width = w; this.shade.height = h; }
    const q = this.shade.getContext('2d')!;
    q.clearRect(0, 0, w, h);
    for (const cast of casts) { q.globalAlpha = 1; cast(q, k); }
    q.globalAlpha = 1;
    this.c.globalAlpha = strength;
    this.c.drawImage(this.shade, 0, 0, w / k, h / k);
    this.c.globalAlpha = 1;
  }

  /** Kleine Tiere: tags Möwen und Schmetterlinge, nachts Glühwürmchen. Reine Zierde. */
  private drawLife(look: string, night: boolean, sea: number, view: { x0: number; y0: number; x1: number; y1: number }, X: (x: number) => number, Y: (y: number) => number) {
    if (this.calm || look === 'volcano') return;
    const c = this.c, u = this.unit, t = performance.now() / 1000;
    const inView = (x: number, y: number) => x > view.x0 - 2 && x < view.x1 + 2 && y > view.y0 - 6 && y < view.y1 + 2;
    if (!night) {
      if (look === 'beach') for (let i = 0; i < 4; i++) {
        const a = t * (0.11 + i * 0.017) + i * 1.9, r = 15 + i * 5, x = MAP / 2 + Math.cos(a) * r, y = MAP / 2 + Math.sin(a) * r * 0.85, flap = Math.sin(t * 5 + i * 2) * (Math.sin(t * 0.6 + i) > 0 ? 1 : 0.15), dir = -Math.sin(a) > 0 ? 1 : -1;
        if (!inView(x, y)) continue;
        c.fillStyle = 'rgba(14,26,40,.2)'; c.beginPath(); c.ellipse(X(x), Y(y), u * 0.42, u * 0.1, 0, 0, 7); c.fill();
        const px = X(x), py = Y(y - 3.4);
        c.lineCap = 'round'; c.lineJoin = 'round';
        for (const [col, lw] of [['rgba(29,38,48,.75)', 0.17], ['#fbfaf4', 0.11]] as const) {
          c.strokeStyle = c.fillStyle = col; c.lineWidth = u * lw;
          c.beginPath(); c.moveTo(px - u * 0.62, py - flap * u * 0.3); c.quadraticCurveTo(px - u * 0.28, py - u * 0.2, px, py); c.quadraticCurveTo(px + u * 0.28, py - u * 0.2, px + u * 0.62, py - flap * u * 0.3); c.stroke();
          c.beginPath(); c.ellipse(px, py + u * 0.02, u * (0.16 + lw * 0.5), u * (0.03 + lw * 0.5), 0, 0, 7); c.fill();
        }
        c.fillStyle = '#ffb03c'; c.beginPath(); c.arc(px + dir * u * 0.25, py + u * 0.02, u * 0.045, 0, 7); c.fill();
      }
      const wings = ['#ffd66e', '#ff9db8', '#9fd0ff', '#ffb37a'];
      for (let i = 0; i < 26; i++) {
        const x = 14 + (i * 17.3) % 52 + Math.sin(t * 0.7 + i) * 1.3, y = 14 + (i * 29.7) % 52 + Math.cos(t * 0.53 + i * 2) * 1.1;
        if (!inView(x, y) || this.heightOf(x, y) < Math.max(2.4, sea + 0.4)) continue;
        const w = u * 0.11 * (0.25 + Math.abs(Math.sin(t * 9 + i))), px = X(x), py = Y(y - 0.8 - Math.sin(t * 2.3 + i) * 0.2);
        c.fillStyle = wings[i % 4];
        for (const s of [-1, 1]) { c.beginPath(); c.ellipse(px + s * w, py, w, u * 0.1, s * 0.5, 0, 7); c.fill(); }
        c.fillStyle = '#3b2a2a'; c.fillRect(px - u * 0.015, py - u * 0.07, u * 0.03, u * 0.15);
      }
    }
  }

  private drawFireflies(look: string, dusk: number, sea: number, view: { x0: number; y0: number; x1: number; y1: number }, X: (x: number) => number, Y: (y: number) => number) {
    if (this.calm || look === 'volcano' || dusk <= 0) return;
    const c = this.c, u = this.unit, t = performance.now() / 1000;
    c.globalCompositeOperation = 'lighter';
    for (let i = 0; i < (look === 'jungle' ? 150 : look === 'glow' ? 260 : 60); i++) {
      const x = 12 + (i * 13.7) % 56 + Math.sin(t * 0.5 + i) * 0.9, y = 12 + (i * 31.3) % 56 + Math.cos(t * 0.4 + i * 1.7) * 0.8, on = Math.max(0, Math.sin(t * 1.4 + i * 2.4)) * dusk;
      if (on < 0.05 || x < view.x0 || x > view.x1 || y < view.y0 || y > view.y1 || this.heightOf(x, y) < Math.max(2.2, sea + 0.3)) continue;
      const px = X(x), py = Y(y - 0.7);
      for (const r of [0.24, 0.16, 0.09]) { c.fillStyle = look === 'glow' ? `rgba(120,230,255,${on * 0.1})` : `rgba(190,255,110,${on * 0.1})`; c.beginPath(); c.arc(px, py, u * r, 0, 7); c.fill(); }
      c.fillStyle = look === 'glow' ? `rgba(215,250,255,${on * 0.9})` : `rgba(235,255,170,${on * 0.9})`; c.beginPath(); c.arc(px, py, u * 0.04, 0, 7); c.fill();
    }
    c.globalCompositeOperation = 'source-over';
  }

  private heightOf = (x: number, y: number) => this.fine[Math.floor(Math.max(0, Math.min(MAP - 0.01, y)) * 8) * MAP * 8 + Math.floor(Math.max(0, Math.min(MAP - 0.01, x)) * 8)];

  private facesRock(g: Game) {
    const p = g.player;
    const near = g.objects.filter((o) => o.kind !== 'chest' && Math.hypot(o.tx + 0.5 - p.x - Math.cos(p.facing), o.ty + 0.5 - p.y - Math.sin(p.facing)) < 1);
    return near.length > 0 && near.every((o) => o.kind === 'rock' || o.kind === 'obsidian');
  }

  private bar(x: number, y: number, w: number, v: number) {
    const c = this.c, h = this.unit * 0.1;
    c.fillStyle = 'rgba(16,36,44,.75)';
    c.fillRect(x - w / 2 - 2, y - 2, w + 4, h + 4);
    c.fillStyle = v > 0.4 ? '#ffd66e' : '#ff7a55';
    c.fillRect(x - w / 2, y, w * Math.max(0, v), h);
  }

  private drawGhost(g: Game, w: World, ghost: Ghost, X: (x: number) => number, Y: (y: number) => number) {
    const c = this.c, d = BUILDS[ghost.kind], ok = !placeProblem(g, w, ghost.kind, ghost.tx, ghost.ty);
    c.fillStyle = ok ? 'rgba(200,255,190,.35)' : 'rgba(255,110,80,.4)';
    c.strokeStyle = ok ? '#e9ffdf' : '#ff8d6e';
    c.lineWidth = this.unit * 0.05;
    c.beginPath();
    c.roundRect(X(ghost.tx) + 2, Y(ghost.ty) + 2, d.w * this.unit - 4, d.h * this.unit - 4, this.unit * 0.12);
    c.fill();
    c.stroke();
    c.globalAlpha = ok ? 0.75 : 0.4;
    draw(c, buildingSprite(ghost.kind, 1), X(ghost.tx + d.w / 2), Y(ghost.ty + d.h / 2), this.unit);
    c.globalAlpha = 1;
  }

  private drawBits(dt: number, X: (x: number) => number, Y: (y: number) => number) {
    const c = this.c;
    this.bits = this.bits.filter((b) => (b.life -= dt) > 0);
    for (const b of this.bits) {
      b.x += b.vx * dt; b.y += b.vy * dt; b.z += b.vz * dt;
      if (b.max < 1) { b.vz -= 9 * dt; if (b.z < 0) { b.z = 0; b.vz *= -0.4; } }
      c.globalAlpha = Math.min(1, (b.life / b.max) * 1.6);
      c.fillStyle = b.color;
      const s = b.size * this.unit * (b.max > 1 ? 2 - b.life / b.max : 1);
      c.beginPath();
      c.arc(X(b.x), Y(b.y - b.z), s, 0, 7);
      c.fill();
    }
    c.globalAlpha = 1;
  }

  /** Dunkelheit als halbtransparente Schicht, in die Feuer und Spieler Löcher leuchten. */
  private drawNight(g: Game, w: World, night: boolean, progress: number, X: (x: number) => number, Y: (y: number) => number, fog: number, evening: EveningKind | null, party: boolean) {
    const c = this.c, W = this.canvas.width, H = this.canvas.height;
    const dusk = night ? Math.min(1, progress * 7) * Math.min(1, (1 - progress) * 9 + 0.15) : 0;
    const warm = night ? 0 : this.title ? 0.17 : Math.max(0, (progress - 0.78) / 0.22) * 0.3 + Math.max(0, 1 - progress * 9) * 0.14;
    if (warm > 0) {
      // Tief stehende Sonne: morgens von links, abends von rechts. Die Gegenseite wird violett, Lichtbahnen ziehen über den Boden.
      const setting = this.title || progress > 0.5, near = setting ? W : 0, far = W - near, p = warm / 0.3;
      const tint = c.createLinearGradient(near, H * 0.1, far, H * 0.9);
      tint.addColorStop(0, `rgba(255,${setting ? 158 : 196},${setting ? 84 : 120},${0.75 * p})`); tint.addColorStop(0.55, `rgba(255,${setting ? 140 : 190},${setting ? 110 : 150},${0.55 * p})`); tint.addColorStop(1, `rgba(${setting ? '150,110,190' : '190,190,230'},${0.62 * p})`);
      c.globalCompositeOperation = 'multiply'; c.fillStyle = tint; c.fillRect(0, 0, W, H);
      const sun = c.createRadialGradient(near, -H * 0.1, 0, near, -H * 0.1, W * 0.8);
      sun.addColorStop(0, `rgba(255,190,90,${0.5 * p})`); sun.addColorStop(0.5, `rgba(255,140,70,${0.16 * p})`); sun.addColorStop(1, 'rgba(255,120,60,0)');
      c.globalCompositeOperation = 'lighter'; c.fillStyle = sun; c.fillRect(0, 0, W, H);
      c.globalCompositeOperation = 'source-over';
    }
    if (dusk <= 0) return;
    const k = 0.25, dw = Math.ceil(W * k), dh = Math.ceil(H * k);
    if (this.dark.width !== dw || this.dark.height !== dh) { this.dark.width = dw; this.dark.height = dh; }
    const d = this.dark.getContext('2d')!;
    d.globalCompositeOperation = 'source-over';
    d.clearRect(0, 0, dw, dh);
    // Bei Vollmond bleibt es silbrig hell.
    d.fillStyle = evening === 'moon' ? `rgba(14,30,90,${0.12 * dusk})` : `rgba(14,22,66,${(0.74 + fog * 0.08) * dusk})`;
    d.fillRect(0, 0, dw, dh);
    d.globalCompositeOperation = 'destination-out';
    const hole = (x: number, y: number, r: number, power: number) => {
      const gx = X(x) * k, gy = Y(y) * k, gr = r * (1 - fog * 0.22) * this.unit * k;
      const grad = d.createRadialGradient(gx, gy, 0, gx, gy, gr);
      grad.addColorStop(0, `rgba(0,0,0,${power})`);
      grad.addColorStop(0.45, `rgba(0,0,0,${power * 0.7})`);
      grad.addColorStop(1, 'rgba(0,0,0,0)');
      d.fillStyle = grad;
      d.fillRect(gx - gr, gy - gr, gr * 2, gr * 2);
    };
    hole(g.player.x, g.player.y, 4.2, 0.55);
    for (const b of g.buildings) if (b.kind === 'fire' && !b.out) hole(b.tx + 0.5, b.ty + 0.4, b.strong ? 8.6 : 6.4, 0.95);
    const tower = g.buildings.find((b) => b.kind === 'tower'), turn = performance.now() / 2600;
    if (tower) {
      hole(tower.tx + 1, tower.ty + 1, 6, 0.8);
      this.beam(d, X(tower.tx + 1) * k, Y(tower.ty - 2.1) * k, this.unit * k, turn, 'rgba(0,0,0,.3)');
    }
    for (const q of g.crabs) if (q.kind === 'boss') hole(q.x, q.y - 0.5, 3.4, 0.7);
    // Leuchtpilze und Quallen: ein kleines Loch in der Nacht und darüber farbiges Licht.
    const lamps: { x: number; y: number; r: number; color: string; power: number }[] = [], view = (x: number, y: number) => X(x) > -99 && X(x) < W + 99 && Y(y) > -99 && Y(y) < H + 199, now = performance.now() / 1000;
    if (this.glows) for (const o of g.objects) {
      if ((o.kind !== 'palm' && o.kind !== 'tree' && o.kind !== 'giant' && o.kind !== 'bounce') || !view(o.tx, o.ty)) continue;
      const big = o.kind === 'giant', cap = o.kind === 'bounce', throb = this.calm ? 0.85 : 0.82 + Math.sin(now * 1.1 + o.id * 1.7) * 0.18;
      lamps.push({ x: o.tx + 0.5, y: o.ty + (cap ? 0.4 : big ? -1.7 : -0.6), r: big ? 4.2 : cap ? 1.3 : 2.5, color: GLOW_LIGHT[shroomLight(o.kind, o.look)], power: throb });
    }
    for (const q of g.crabs) if (q.kind === 'jelly' && view(q.x, q.y)) lamps.push({ x: q.x, y: q.y - 0.6, r: 2.3, color: '110,235,255', power: 1 });
    // Brennende Angreifer und der Grillspieß leuchten in der Farbe des Feuers.
    const glow = FLAME[this.look.fire].glow;
    const alight = g.crabs.filter((q) => (q.burn ?? -1) > g.time && view(q.x, q.y)), each = 0.75 / Math.sqrt(alight.length || 1);
    for (const q of alight) lamps.push({ x: q.x, y: q.y - 0.4, r: q.kind === 'boss' ? 3.6 : 2.2, color: glow, power: each * (1 + Math.sin(now * 17 + q.id) * 0.12) });
    if (isHoned(g, 'spear') && !g.line) lamps.push({ x: g.player.x + Math.cos(g.player.facing) * 0.9, y: g.player.y - 0.4 + Math.sin(g.player.facing) * 0.8, r: 2.6, color: glow, power: 0.5 + Math.sin(now * 13) * 0.1 });
    for (const b of g.buildings) if (lanternOn(b) && view(b.tx, b.ty)) lamps.push({ x: b.tx + 0.5, y: b.ty + 0.35, r: 2.3, color: '255,205,110', power: 0.8 + Math.sin(now * 3.1 + b.id * 2) * 0.06 });
    if (season.festive) for (const o of g.objects) if (o.kind === 'palm' && (w.island.def.look === 'beach' || w.island.def.look === 'jungle') && view(o.tx, o.ty)) lamps.push({ x: o.tx + 0.5, y: o.ty - 1, r: 2.2, color: ['255,120,80', '255,214,110', '110,225,140', '110,200,255'][(o.id + Math.floor(now / 1.3)) % 4], power: 0.7 });
    // Der Boss steht im Mondlicht, beim Auftritt im Scheinwerfer.
    for (const q of g.crabs) if (q.kind === 'boss') lamps.push(this.focus === q ? { x: q.x, y: q.y - 0.6, r: 5.5, color: '255,226,170', power: 0.8 } : { x: q.x, y: q.y - 0.5, r: 2.9, color: '190,205,255', power: 0.55 });
    if (g.taxi) lamps.push({ x: g.taxi.x, y: g.taxi.y - 1, r: 2.4, color: '255,225,120', power: 0.75 });
    if (g.ride) lamps.push({ x: g.player.x + Math.cos(g.player.facing) * 2.2, y: g.player.y + Math.sin(g.player.facing) * 2.2, r: 3.4, color: '255,236,170', power: 0.7 });
    // Wer nachts durchs Wasser watet, wirbelt das Meeresleuchten auf.
    for (const q of [g.player, ...g.crabs]) if (view(q.x, q.y) && depthAt(g, w, q.x, q.y) > 0.12) lamps.push({ x: q.x, y: q.y + 0.1, r: 1.25, color: '70,205,255', power: 0.85 + Math.sin(now * 5 + q.x * 3) * 0.15 });
    // Glut in verkohlten Bäumen und Licht im Obsidian.
    if (w.island.def.look === 'volcano') for (const o of g.objects) if ((o.kind === 'palm' || o.kind === 'tree' || o.kind === 'obsidian') && view(o.tx, o.ty)) {
      const kind = o.kind === 'obsidian' ? null : treeKind('volcano', o.tx, o.ty, this.heightOf(o.tx + 0.5, o.ty + 0.5), o.look);
      if (kind === 'dragon') continue;
      if (kind === 'ember') lamps.push({ x: o.tx + 0.5, y: o.ty - 1.1, r: 1.9, color: '255,120,45', power: 0.75 + Math.sin(now * 1.6 + o.id) * 0.15 });
      const gem = o.kind === 'obsidian', throb = this.calm ? 0.8 : 0.72 + Math.sin(now * (gem ? 0.9 : 2.1) + o.id * 1.7) * 0.2;
      lamps.push({ x: o.tx + 0.5, y: o.ty + (gem ? 0.1 : -0.1), r: gem ? 1.35 : 1.15, color: gem ? '170,110,255' : '255,110,40', power: throb * (gem ? 1 : 0.9) });
    }
    if (evening === 'disco') for (let i = 0; i < 7; i++) {
      // Bunte Scheinwerfer wandern um den Spieler. Beim Tanzen blitzen sie im Takt.
      const t = this.calm ? 0 : now, a = t * (0.35 + i * 0.05) * (i % 2 ? 1 : -1) + i * 0.9, r = 3.2 + i * 0.85 + Math.sin(t * 0.7 + i) * 1.2, beat = party && !this.calm ? 0.75 + Math.abs(Math.sin(g.time * BEAT * Math.PI)) * 0.5 : 0.7;
      lamps.push({ x: this.cam.x + Math.cos(a) * r * 1.5, y: this.cam.y + Math.sin(a) * r, r: 2.9, color: DISCO_LIGHT[i % DISCO_LIGHT.length], power: beat * 1.7 });
    }
    this.blasts = this.blasts.filter((q) => q.until > performance.now());
    for (const q of this.blasts) lamps.push({ x: q.x, y: q.y, r: 5.5, color: q.color, power: (q.until - performance.now()) / 380 * 1.6 });
    const spot = this.light('0,0,0');
    for (const l of lamps) { d.globalAlpha = Math.min(1, 0.62 * l.power); d.drawImage(spot, (X(l.x) - l.r * this.unit) * k, (Y(l.y) - l.r * this.unit) * k, l.r * 2 * this.unit * k, l.r * 2 * this.unit * k); }
    d.globalAlpha = 1;
    if (this.crater) hole(this.crater.x, this.crater.y, this.crater.r + 5, 0.9);
    if (evening === 'moon') { const f = (v: number) => Math.round(255 - (255 - v) * dusk); c.globalCompositeOperation = 'multiply'; c.fillStyle = `rgb(${f(112)},${f(150)},${f(236)})`; c.fillRect(0, 0, W, H); c.globalCompositeOperation = 'source-over'; }
    c.drawImage(this.dark, 0, 0, W, H);
    this.ground?.shine(c, dusk * (1 - fog * 0.4) * (evening === 'moon' ? 0.75 : 1));
    c.globalCompositeOperation = 'lighter';
    for (const l of lamps) { c.globalAlpha = 0.3 * l.power * dusk; c.drawImage(this.light(l.color), X(l.x) - l.r * this.unit, Y(l.y) - l.r * this.unit, l.r * 2 * this.unit, l.r * 2 * this.unit); }
    c.globalAlpha = 1;
    c.globalCompositeOperation = 'source-over';
    if (tower) {
      c.globalCompositeOperation = 'lighter';
      this.beam(c, X(tower.tx + 1), Y(tower.ty - 2.1), this.unit, turn, `rgba(255,232,160,${0.1 * dusk})`);
      c.globalCompositeOperation = 'source-over';
    }
    // Krabbenaugen glimmen im Dunkeln, damit man sie kommen sieht.
    const eyes: Record<string, string> = { crab: `rgba(255,214,110,${dusk * 0.9})`, frog: `rgba(226,150,255,${dusk * 0.95})`, brute: `rgba(255,130,60,${dusk * 0.95})`, runner: `rgba(150,240,255,${dusk * 0.9})`, hermit: `rgba(255,214,150,${dusk * 0.9})` };
    // Der Kugelfisch hat große weiße Augen und braucht das nicht.
    for (const q of g.crabs) if (q.kind !== 'boss' && q.kind !== 'jelly' && q.kind !== 'puffer' && !q.vip && !q.pest && !party) for (const s of [-1, 1]) {
      const wide = q.kind === 'frog' ? 0.19 : q.kind === 'brute' ? 0.206 : q.kind === 'runner' ? 0.088 : 0.125, up = q.kind === 'brute' ? 0.67 : q.kind === 'runner' ? 0.23 : 0.37;
      c.fillStyle = eyes[q.kind];
      c.beginPath();
      c.arc(X(q.x + s * wide + Math.cos(q.angle) * 0.1), Y(q.y - up + Math.sin(q.angle) * 0.1), this.unit * 0.055, 0, 7);
      c.fill();
    }
  }

  /** Zwei Lichtkegel des Leuchtturms, die sich im Kreis drehen. */
  private beam(c: CanvasRenderingContext2D, x: number, y: number, unit: number, turn: number, color: string) {
    const far = unit * 17;
    for (const a of this.calm ? [0.35] : [turn, turn + Math.PI]) {
      // Von schräg oben gesehen ist der Kreis flach.
      const end = (b: number): [number, number] => [x + Math.cos(b) * far, y + unit * 3 * Math.max(0, Math.sin(b)) + Math.sin(b) * far * 0.6];
      const grad = c.createRadialGradient(x, y, unit * 0.3, x, y, far);
      grad.addColorStop(0, color); grad.addColorStop(1, color.replace(/[\d.]+\)$/, '0)'));
      c.fillStyle = grad;
      // Mehrere Kegel übereinander geben weiche Ränder.
      for (const w of [0.17, 0.12, 0.07]) { c.beginPath(); c.moveTo(x, y - unit * w * 2); c.lineTo(...end(a - w)); c.lineTo(...end(a + w)); c.lineTo(x, y + unit * w * 2); c.fill(); }
    }
  }

  /** Ascheflocken, dazwischen ein paar Funken. */
  private drawAsh(t: number, W: number, H: number, ox: number, oy: number) {
    const c = this.c, u = this.unit, wrap = (v: number, m: number) => ((v % m) + m) % m;
    for (let i = 0; i < 70; i++) {
      const x = wrap(i * 397 + t * u * (0.25 + (i % 5) * 0.06) + ox * 0.9, W), y = wrap(i * 211 + t * u * (0.5 + (i % 7) * 0.09) + oy * 0.9, H);
      c.fillStyle = i % 9 === 0 ? 'rgba(255,150,70,.85)' : 'rgba(196,186,190,.38)';
      c.fillRect(x + Math.sin(t * 1.3 + i) * u * 0.15, y, u * (0.04 + (i % 3) * 0.018), u * 0.045);
    }
  }

  private drawGlow(g: Game, dark: boolean, X: (x: number) => number, Y: (y: number) => number, time: number) {
    const c = this.c;
    c.globalCompositeOperation = 'lighter';
    for (const b of g.buildings) {
      if (b.kind !== 'fire' || b.out) continue;
      if (dark) {
        // Feuerschein färbt alles ringsum warm, sonst bliebe Gras auch am Feuer kaltgrün.
        const far = this.unit * (b.strong ? 8 : 6), gx = X(b.tx + 0.5), gy = Y(b.ty + 0.4), warm = c.createRadialGradient(gx, gy, 0, gx, gy, far);
        const tint = (part: number) => `rgb(${FLAME[this.look.fire].glow.split(',').map((v) => Math.round(255 - (255 - +v) * part)).join(',')})`;
        warm.addColorStop(0, tint(0.68)); warm.addColorStop(0.45, tint(0.48)); warm.addColorStop(1, 'rgb(255,255,255)');
        c.globalCompositeOperation = 'multiply'; c.fillStyle = warm; c.fillRect(gx - far, gy - far, far * 2, far * 2); c.globalCompositeOperation = 'lighter';
      }
      const r = this.unit * (b.strong ? 4 : 3) * (1 + Math.sin(time * 9 + b.id) * 0.04), x = X(b.tx + 0.5), y = Y(b.ty + 0.4);
      const grad = c.createRadialGradient(x, y, 0, x, y, r);
      grad.addColorStop(0, `rgba(${FLAME[this.look.fire].glow},${dark ? 0.28 : 0.09})`);
      grad.addColorStop(1, `rgba(${FLAME[this.look.fire].glow},0)`);
      c.fillStyle = grad;
      c.fillRect(x - r, y - r, r * 2, r * 2);
    }
    c.globalCompositeOperation = 'source-over';
  }

  private drawLabels(dt: number, X: (x: number) => number, Y: (y: number) => number) {
    const c = this.c;
    c.textAlign = 'center';
    this.labels = this.labels.filter((l) => (l.life -= dt) > 0);
    for (const l of this.labels) {
      l.y -= dt * 0.55;
      c.font = `800 ${Math.round(this.unit * 0.32 * (l.size ?? 1))}px Figtree, system-ui, sans-serif`;
      c.globalAlpha = Math.min(1, l.life * 2.5);
      c.lineWidth = this.unit * 0.08;
      c.lineJoin = 'round';
      c.strokeStyle = 'rgba(16,48,56,.85)';
      c.strokeText(l.text, X(l.x), Y(l.y));
      c.fillStyle = l.color;
      c.fillText(l.text, X(l.x), Y(l.y));
    }
    c.globalAlpha = 1;
  }

  /** Pfeile am Bildrand zum Boot und zu Wrackteilen, wenn sie nicht zu sehen sind. */
  private drawPointers(g: Game, X: (x: number) => number, Y: (y: number) => number) {
    const c = this.c, W = this.canvas.width, H = this.canvas.height, u = this.unit, boat = boatOf(g);
    const point = (x: number, y: number, boatMark: boolean, sprite = wreckSprite()) => {
      const sx = X(x), sy = Y(y);
      if (sx > 0 && sy > 0 && sx < W && sy < H) return;
      const dx = sx - W / 2, dy = sy - H / 2, k = Math.min((W / 2 - u * 2.6) / Math.abs(dx || 1), (H / 2 - u * 3.7) / Math.abs(dy || 1));
      const px = W / 2 + dx * k, py = H / 2 + dy * k, a = Math.atan2(dy, dx), r = u * 0.48;
      c.fillStyle = boatMark ? (boat!.leak ? '#ff7a55' : '#fff3d6') : '#ffd66e';
      c.beginPath(); c.arc(px, py, r, 0, 7); c.fill();
      c.beginPath(); c.moveTo(px + Math.cos(a) * r * 1.6, py + Math.sin(a) * r * 1.6);
      c.lineTo(px + Math.cos(a + 0.6) * r, py + Math.sin(a + 0.6) * r); c.lineTo(px + Math.cos(a - 0.6) * r, py + Math.sin(a - 0.6) * r); c.fill();
      if (boatMark) draw(c, buildingSprite('boat', 1, 3, this.look.sail), px, py + r * 0.35, u * 0.24);
      else draw(c, sprite, px, py + (sprite.h > 100 ? r * 0.45 : 0), u * (sprite.h > 100 ? 0.17 : 0.6));
    };
    if (g.parcel) point(g.parcel.tx + 0.5, g.parcel.ty + 0.5, false, parcelSprite());
    for (const o of g.objects) if (o.holds === 'parcel') point(o.tx + 0.5, o.ty + 0.5, false, parcelSprite());
    if (g.task && !g.task.done && g.task.spots.length) {
      // Beim Muschelsuchen zeigt der Pfeil nur zur nächsten.
      const t = g.task, q = t.kind === 'race' ? t.spots[t.have] : [...t.spots].sort((a, b) => Math.hypot(a.x - g.player.x, a.y - g.player.y) - Math.hypot(b.x - g.player.x, b.y - g.player.y))[0];
      if (q) point(q.x, q.y, false, t.kind === 'shells' ? pearlSprite() : flagSprite(true, 0));
    }
    if (g.bottle) point(g.bottle.x, g.bottle.y, false, bottleSprite());
    if (g.treasure) point(g.treasure.x, g.treasure.y, false, treasureSprite());
    if (g.gull && !g.gull.tame && g.gull.seen) point(g.gull.x, g.gull.y, false, itemSprite('berry'));
    if (g.taxi) point(g.taxi.x, g.taxi.y, false, itemSprite('berry'));
    if (g.trader && !g.trader.sold) point(g.trader.x, g.trader.y, false, traderSprite(false));
    const gold = g.crabs.find((q) => q.kind === 'gold');
    if (gold) point(gold.x, gold.y, false, crabMark());
    const chief = g.crabs.find((q) => q.kind === 'boss');
    if (chief) point(chief.x, chief.y, false, buildingSprite('trap', 1));
    if (boat) { const m = centerOf(boat); point(m.x, m.y, true); }
    for (const d of g.drops) if (d.item === 'wreck') point(d.x, d.y, false);
    const from = (o: { tx: number; ty: number }) => Math.hypot(o.tx - g.player.x, o.ty - g.player.y);
    const bag = g.objects.filter((o) => o.holds === 'luggage').sort((a, b) => from(a) - from(b))[0];
    if (bag) point(bag.tx + 0.5, bag.ty + 0.5, false, objectSprite('chest', bag.look, 0, true, undefined, true));
    const tower = g.buildings.find((b) => b.kind === 'tower');
    if (tower) point(tower.tx + 1, tower.ty + 1, false, buildingSprite('tower', 1));
  }
}
