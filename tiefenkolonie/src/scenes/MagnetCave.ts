import Phaser from 'phaser';
import { audio } from '../audio';
import { BALANCE } from '../logic/balance';
import { depthMult } from '../logic/endless';
import { isFloor, isOpen, TILE } from '../logic/cave';
import { shotClear } from '../logic/flowfield';
import { isBossKind } from '../logic/layers';
import { catcherFor, inMagnet, KolossCycle, magnetProgress, makeMagnets, pullAt, stepMagnet, type Magnet } from '../logic/magnet';
import { dangerMult } from '../logic/prestige';
import { beamEnd } from '../logic/queen';
import { T } from '../texts/de';
import { ENEMY_RADIUS, type Enemy, type RunScene } from './RunScene';

const M = BALANCE.magnet, A = BALANCE.rollassel, F = BALANCE.kugelfaenger, K = BALANCE.eisenkoloss;
/** Körper des Spielers, zählt bei Flächentreffern mit. */
const BODY = 13;
const PULLING = 0x6fd6ff, WARN = 0xffd24a, HURT = 0xff5a46;

type Pt = { x: number; y: number };
/** Rollassel beim Zielen oder Rollen; t zählt herunter. */
interface Roll { t: number; rolling: boolean; angle: number; len: number; hit: boolean }
interface Koloss { e: Enemy; cycle: KolossCycle }
/** Geworfene Platte: fliegt hinaus und dann zum Koloss zurück. */
interface Plate { x: number; y: number; vx: number; vy: number; t: number; back: boolean; hit: boolean; dmg: number; img: Phaser.GameObjects.Image }
type Bullet = Phaser.Physics.Arcade.Image & { hit?: Set<Enemy> };

/** Alles, was nur die Magnethallen können: Magnetfelsen, Rollassel, Kugelfänger und der Eisenkoloss. */
export class MagnetCave {
  readonly magnets: (Magnet & { img: Phaser.GameObjects.Image })[];
  koloss: Koloss | null = null;
  plates: Plate[] = [];
  /** Zähler für den Rauchtest. */
  blasts = 0;
  rolls = 0;
  crashes = 0;
  bent = 0;
  torn = 0;
  stomps = 0;
  private rolling = new Map<Enemy, Roll>();
  /** Rollasseln auf dem Rücken, bis zu dieser Spielzeit. */
  private flipped = new Map<Enemy, number>();
  private catchers: Enemy[] = [];
  private ground: Phaser.GameObjects.Graphics;
  private air: Phaser.GameObjects.Graphics;

  constructor(private run: RunScene) {
    this.magnets = makeMagnets(run.map, run.rng).map((m) => ({ ...m, img: run.add.image(m.x, m.y, 'magnetfels').setDepth(6) }));
    this.ground = run.add.graphics().setDepth(3.5);
    this.air = run.add.graphics().setDepth(12);
  }

  private get now() { return this.run.state.timeSec; }
  /** Die Höhle soll auch bei Gefahr und Tiefe noch etwas ausrichten. */
  private get enemyScale() { return dangerMult(this.run.danger).hp * depthMult(this.run.depth).hp; }
  private get playerScale() { return dangerMult(this.run.danger).dmg * depthMult(this.run.depth).dmg; }

  private playerWithin(at: Pt, r: number) {
    return Math.hypot(this.run.player.x - at.x, this.run.player.y - at.y) <= r;
  }

  private seen(at: Pt, pad = 160) {
    const v = this.run.cameras.main.worldView;
    return at.x > v.x - pad && at.x < v.right + pad && at.y > v.y - pad && at.y < v.bottom + pad;
  }

  /** Läuft nach der Bewegung von Spieler und Gegnern: der Zug kommt auf ihr Tempo obendrauf. */
  update(dt: number) {
    const run = this.run, p = run.player;
    // ein Dash reißt sich los
    if (!run.dash.active) {
      const v = pullAt(this.magnets, p, M.playerPull);
      if (v.x || v.y) p.setVelocity(p.body!.velocity.x + v.x, p.body!.velocity.y + v.y);
    }
    const enemies = run.activeEnemies();
    this.catchers = enemies.filter((e) => e.kind === 'kugelfaenger');
    const pulling = this.magnets.filter((m) => m.phase === 'ziehen');
    if (pulling.length) {
      for (const e of enemies) {
        if (isBossKind(e.kind) || this.rolling.get(e)?.rolling) continue;
        const v = pullAt(pulling, e, M.enemyPull);
        if (v.x || v.y) e.setVelocity(e.body!.velocity.x + v.x, e.body!.velocity.y + v.y);
      }
      const k = this.koloss;
      const m = k?.e.active ? pulling.find((o) => inMagnet(o, k.e)) : undefined;
      if (k && m && k.cycle.tearOff()) this.tear(k, m);
    }
    for (const m of this.magnets) {
      if (stepMagnet(m, dt)) this.blast(m);
      if (run.over) return;
    }
    if (this.koloss && !this.koloss.e.active) this.koloss = null;
    this.updatePlates(dt);
    this.draw();
  }

  /** Der Magnetfelsen stößt alles weg: trifft alle im Kreis, den Spieler schwächer. */
  private blast(m: Magnet) {
    const run = this.run;
    this.blasts++;
    if (this.seen(m)) {
      audio.play('hitzestoss');
      this.shock(m, M.radius, 0xbfeaff);
    }
    if (this.playerWithin(m, M.radius) && !run.dash.active) {
      run.hurtPlayer(M.playerDamage * this.playerScale);
      this.shove(m);
    }
    for (const e of run.activeEnemies()) {
      if (Math.hypot(e.x - m.x, e.y - m.y) > M.radius + ENEMY_RADIUS[e.kind]) continue;
      run.damageEnemy(e, M.enemyDamage * this.enemyScale);
      if (run.over) return;
      if (e.active && !isBossKind(e.kind)) run.push(e, m.x, m.y);
    }
    if (this.playerWithin(m, 400)) run.cameras.main.shake(120, 0.004);
  }

  /** Stößt den Spieler vom Felsen weg, nur so weit, wie der Weg frei ist. */
  private shove(m: Pt) {
    const { map, player: p } = this.run;
    const a = Math.atan2(p.y - m.y, p.x - m.x);
    for (const d of [M.push, M.push * 0.66, M.push * 0.33]) {
      const to = { x: p.x + Math.cos(a) * d, y: p.y + Math.sin(a) * d };
      if (!isFloor(map, Math.floor(to.x / TILE), Math.floor(to.y / TILE)) || !shotClear(map, p, to, BODY)) continue;
      p.setPosition(to.x, to.y);
      return;
    }
  }

  private shock(at: Pt, r: number, color: number) {
    const run = this.run;
    const ring = run.add.circle(at.x, at.y, r, color, 0.35).setStrokeStyle(7, 0xffffff, 0.9).setDepth(12).setScale(0.35);
    run.tweens.add({ targets: ring, scale: 1, alpha: 0, duration: 360, ease: 'Quad.easeOut', onComplete: () => ring.destroy() });
  }

  // ---- Treffer ----

  /** Schadensfaktor eines Gegners: Platten halten ab, auf dem Rücken trifft es doppelt. */
  taken(e: Enemy): number {
    if (e === this.koloss?.e) return this.koloss.cycle.taken;
    return this.flipped.has(e) ? A.dazeDamage : 1;
  }

  /** Lenkt eine Kugel des Spielers zum nächsten Kugelfänger. */
  bend(s: Bullet) {
    if (!this.catchers.length) return;
    const hit = s.hit;
    // eine durchschlagende Kugel kehrt nicht zu ihm zurück
    const c = catcherFor(s, this.catchers.filter((e) => e.active && !hit?.has(e)));
    if (!c) return;
    const v = s.body!.velocity, speed = Math.hypot(v.x, v.y), a = Math.atan2(c.y - s.y, c.x - s.x);
    s.setVelocity(Math.cos(a) * speed, Math.sin(a) * speed);
    this.bent++;
  }

  /** Ein Gegner ist gestorben. */
  onKill(e: Enemy) {
    this.rolling.delete(e);
    this.flipped.delete(e);
  }

  // ---- Bewegung ----

  /** Rollen, Zielen und der stehende Koloss; true = die übliche Bewegung entfällt. */
  moves(e: Enemy, dt: number): boolean {
    if (e.kind === 'eisenkoloss') return this.moveKoloss(e, dt);
    return e.kind === 'rollassel' && this.moveAssel(e, dt);
  }

  private moveAssel(e: Enemy, dt: number): boolean {
    const run = this.run, p = run.player;
    const up = this.flipped.get(e);
    if (up !== undefined) {
      if (up > this.now) return false; // liegt betäubt da
      this.flipped.delete(e);
      e.setTexture('rollassel');
    }
    const r = this.rolling.get(e);
    if (e.stunUntil > this.now) {
      if (r) this.stopRoll(e);
      return false;
    }
    if (!r) {
      e.shotMs += dt * 1000;
      if (e.shotMs < A.restSec * 1000 || Math.hypot(p.x - e.x, p.y - e.y) > A.range || !shotClear(run.map, e, p, A.rollWidth)) return false;
      const angle = Math.atan2(p.y - e.y, p.x - e.x), end = beamEnd(run.map, e, angle, A.rollSpeed * A.rollSec);
      this.rolling.set(e, { t: A.aimSec, rolling: false, angle, len: Math.hypot(end.x - e.x, end.y - e.y), hit: false });
      e.setVelocity(0, 0).setRotation(angle);
      return true;
    }
    r.t -= dt;
    if (!r.rolling) {
      e.setVelocity(0, 0);
      if (r.t > 0) return true;
      r.rolling = true;
      r.t = A.rollSec;
      this.rolls++;
      e.setTexture('rollasselKugel');
    } else if (!e.body!.blocked.none) {
      this.crash(e);
      return true;
    } else if (r.t <= 0) {
      this.stopRoll(e);
      return false;
    }
    e.setVelocity(Math.cos(r.angle) * A.rollSpeed, Math.sin(r.angle) * A.rollSpeed).setRotation(e.rotation + 22 * dt);
    if (!r.hit && !run.dash.active && this.playerWithin(e, ENEMY_RADIUS.rollassel + BODY)) {
      r.hit = true;
      run.hurtPlayer(A.damage * run.enemyDmg);
    }
    return true;
  }

  private stopRoll(e: Enemy) {
    this.rolling.delete(e);
    e.shotMs = 0;
    e.setTexture('rollassel').setVelocity(0, 0);
  }

  /** Gegen Fels gerollt: liegt auf dem Rücken. */
  private crash(e: Enemy) {
    this.stopRoll(e);
    this.crashes++;
    e.setTexture('rollasselRuecken');
    e.stunUntil = this.now + A.dazeSec;
    this.flipped.set(e, e.stunUntil);
    if (this.seen(e)) this.shock(e, 34, 0xc6d2dc);
  }

  // ---- Eisenkoloss ----

  addKoloss(e: Enemy) {
    this.koloss = { e, cycle: new KolossCycle() };
  }

  private moveKoloss(e: Enemy, dt: number): boolean {
    const k = this.koloss, run = this.run, p = run.player;
    if (!k || k.e !== e) return false;
    const c = k.cycle;
    const ev = c.update(dt, Math.hypot(p.x - e.x, p.y - e.y));
    if (ev === 'werfen') this.throwPlates(e);
    else if (ev === 'stampfen') {
      this.stomps++;
      this.shock(e, K.stompRadius, HURT);
      audio.play('hitzestoss');
      run.cameras.main.shake(220, 0.008);
      if (this.playerWithin(e, K.stompRadius + BODY)) run.hurtPlayer(K.stompDamage * run.enemyDmg * e.rageDmg);
    } else if (ev === 'plattenDran') e.setTexture('eisenkoloss');
    if (!c.stands) return false;
    e.setVelocity(0, 0);
    return true;
  }

  private throwPlates(e: Enemy) {
    const run = this.run, a = Math.atan2(run.player.y - e.y, run.player.x - e.x);
    for (let i = 0; i < K.throwCount; i++) {
      const q = a + (i - (K.throwCount - 1) / 2) * K.throwSpread;
      const img = run.add.image(e.x, e.y, 'platte').setDepth(11);
      this.plates.push({ x: e.x, y: e.y, vx: Math.cos(q) * K.throwSpeed, vy: Math.sin(q) * K.throwSpeed, t: K.throwOutSec, back: false, hit: false, dmg: e.rageDmg, img });
    }
    audio.play('ruf');
  }

  private updatePlates(dt: number) {
    const run = this.run, home = this.koloss?.e;
    this.plates = this.plates.filter((s) => {
      s.t -= dt;
      if (!s.back) {
        const nx = s.x + s.vx * dt, ny = s.y + s.vy * dt;
        // an Felsen kehrt sie früher um
        if (s.t <= 0 || !isOpen(run.map, Math.floor(nx / TILE), Math.floor(ny / TILE))) s.back = true;
        else { s.x = nx; s.y = ny; }
      } else {
        const d = home ? Math.hypot(home.x - s.x, home.y - s.y) : 0;
        if (!home || d < 30) { s.img.destroy(); return false; }
        const v = Math.min(d, K.throwSpeed * dt);
        s.x += ((home.x - s.x) / d) * v;
        s.y += ((home.y - s.y) / d) * v;
      }
      s.img.setPosition(s.x, s.y).setRotation(this.now * 14);
      if (!s.hit && !run.dash.active && this.playerWithin(s, K.throwRadius + BODY)) {
        s.hit = true;
        run.hurtPlayer(K.throwDamage * run.enemyDmg * s.dmg);
      }
      return true;
    });
  }

  /** Der Magnet reißt die Platten ab: sie fliegen zum Felsen. */
  private tear(k: Koloss, m: Pt) {
    const run = this.run, e = k.e;
    this.torn++;
    e.setTexture('eisenkolossNackt');
    audio.play('platzt');
    run.cameras.main.shake(250, 0.006);
    run.events.emit('hint', T.hud.platesOff, '#ffe14d');
    for (let i = 0; i < 8; i++) {
      const a = (i / 8) * Math.PI * 2;
      const img = run.add.image(e.x + Math.cos(a) * 42, e.y + Math.sin(a) * 42, 'platte').setDepth(11);
      run.tweens.add({ targets: img, x: m.x, y: m.y, angle: 400, scale: 0.6, duration: 500, ease: 'Quad.easeIn', onComplete: () => img.destroy() });
    }
  }

  // ---- Zeichnen ----

  private draw() {
    const g = this.ground.clear(), a = this.air.clear(), t = this.now;
    for (const m of this.magnets) {
      if (!this.seen(m)) continue;
      const k = magnetProgress(m);
      m.img.setTexture(m.phase === 'ruhe' ? 'magnetfels' : 'magnetfelsAn').setScale(m.phase === 'warnen' ? 1 + Math.sin(t * 40) * 0.05 : 1);
      if (m.phase === 'ruhe') g.lineStyle(2, 0xaadcf0, 0.25).strokeCircle(m.x, m.y, M.radius);
      else if (m.phase === 'warnen') {
        g.fillStyle(PULLING, 0.14).fillCircle(m.x, m.y, M.radius).lineStyle(4, WARN, 0.95).strokeCircle(m.x, m.y, M.radius).lineStyle(4, PULLING, 1).strokeCircle(m.x, m.y, M.radius * k);
      } else {
        // Ringe laufen nach innen; der Rand wird zum Ende hin rot, dann knallt es
        g.fillStyle(k > 0.6 ? HURT : PULLING, 0.2).fillCircle(m.x, m.y, M.radius).lineStyle(4, k > 0.6 ? HURT : PULLING, 1).strokeCircle(m.x, m.y, M.radius);
        for (let i = 0; i < 3; i++) {
          const q = 1 - ((t * 1.2 + i / 3) % 1);
          g.lineStyle(3, 0xbeebff, 0.85).strokeCircle(m.x, m.y, M.radius * q);
        }
      }
    }
    for (const c of this.catchers) if (c.active && this.seen(c)) g.lineStyle(2, PULLING, 0.45).strokeCircle(c.x, c.y, F.catchRadius);
    for (const [e, r] of this.rolling) {
      if (r.rolling || !this.seen(e, 500)) continue;
      const w = A.rollWidth, c = Math.cos(r.angle), s = Math.sin(r.angle);
      const at = (d: number, o: number) => new Phaser.Math.Vector2(e.x + c * d - s * o, e.y + s * d + c * o);
      const [p1, p2, p3, p4] = [at(0, -w), at(r.len, -w), at(r.len, w), at(0, w)];
      g.fillStyle(HURT, 0.35).fillPoints([p1, p2, p3, p4], true).lineStyle(3, HURT, 0.95).lineBetween(p1.x, p1.y, p2.x, p2.y).lineBetween(p4.x, p4.y, p3.x, p3.y);
    }
    const stars = (x: number, y: number, r: number) => {
      for (let i = 0; i < 4; i++) {
        const q = t * 4 + (i * Math.PI) / 2, sx = x + Math.cos(q) * r, sy = y + Math.sin(q) * r * 0.3;
        a.fillStyle(0x1b1230).fillCircle(sx, sy, r / 5 + 3).fillStyle(0xffe14d).fillCircle(sx, sy, r / 5);
      }
    };
    for (const e of this.flipped.keys()) if (this.seen(e)) stars(e.x, e.y - 24, 16);
    const k = this.koloss;
    if (!k?.e.active) return;
    if (k.cycle.stomp > 0) {
      g.fillStyle(HURT, 0.28).fillCircle(k.e.x, k.e.y, K.stompRadius).lineStyle(5, HURT, 1).strokeCircle(k.e.x, k.e.y, K.stompRadius)
        .lineStyle(4, 0xffffff, 1).strokeCircle(k.e.x, k.e.y, K.stompRadius * (1 - k.cycle.stomp / K.stompWarnSec));
    }
    if (k.cycle.dazed > 0) stars(k.e.x, k.e.y - 54, 34);
  }
}
