import { PerspectiveCamera, Raycaster, Vector2, Vector3 } from 'three';
import { BREITE, HOEHE, MITTE_Y, RADIUS as R, dX } from '../karte';
import { weich } from '../rauschen';
import { punkt, rahmenBei, triff } from './kugel';

const klemme = (n: number, a: number, b: number) => Math.min(b, Math.max(a, n)), mix = (a: number, b: number, t: number) => a + (b - a) * t;
export const FERN = 205, NAH = 4.5, FERNSTART = 62;
type Blick = { x: number; y: number; d: number; gier: number; neig: number };

/** Blick auf den Planeten: Feld in der Bildmitte, Abstand, Drehung und Neigung. Aus der Ferne dreht sich der ganze Planet. */
export class Kamera implements Blick {
  x = 22; y = 14; d = 24; gier = 0.32; neig = 0.92;
  readonly ziel: Blick = { x: 22, y: 14, d: 24, gier: 0.32, neig: 0.92 };
  hoehe: (x: number, y: number) => number = () => 0;
  /** Höhe samt Gebäuden, damit ein Klick auf ein Dach das Haus trifft. */
  dach: (x: number, y: number) => number = () => 0;
  readonly mitte = new Vector3();
  readonly ost = new Vector3();
  readonly auf = new Vector3();
  readonly sued = new Vector3();
  private readonly strahl = new Raycaster();
  private readonly p = new Vector2();
  private zittern = 0;

  constructor(readonly kam: PerspectiveCamera) {}
  /** 0 nah, 1 der ganze Planet. */
  get fern(): number { return weich(FERNSTART, FERN * 0.85, this.d); }

  begrenze(): void {
    const z = this.ziel, rand = mix(HOEHE / 2, HOEHE * 0.85, weich(FERNSTART, FERN * 0.85, z.d));
    z.d = klemme(z.d, NAH, FERN);
    z.y = klemme(z.y, MITTE_Y - rand, MITTE_Y + rand);
    z.neig = klemme(z.neig, 0.3, 1.5);
  }
  springe(b: Partial<Blick>): void { Object.assign(this.ziel, b); this.begrenze(); Object.assign(this, this.ziel); this.stelle(); }
  /** Fliegt auf dem kürzesten Weg zu einem Feld. */
  fliege(x: number, y: number, d = this.ziel.d): void { this.ziel.x = this.ziel.x + dX(x, this.ziel.x); this.ziel.y = y; this.ziel.d = d; this.begrenze(); }
  bebe(staerke: number): void { this.zittern = Math.max(this.zittern, staerke); }

  schritt(dt: number, tempo = 11): void {
    this.begrenze();
    const e = 1 - Math.exp(-dt * tempo), z = this.ziel;
    // Runde um Runde nach Osten: Beide Werte wandern gemeinsam zurück.
    if (Math.abs(z.x) > BREITE * 2) { const s = Math.sign(z.x) * BREITE * 2; z.x -= s; this.x -= s; }
    for (const n of ['x', 'y', 'd', 'gier', 'neig'] as const) this[n] = mix(this[n], z[n], e);
    this.zittern = Math.max(0, this.zittern - dt * 1.4);
    this.stelle();
  }
  stelle(): void {
    const w = this.fern, neig = mix(this.neig, 1.35, w), g = this.gier * (1 - w), { ost, auf, sued, kam, mitte } = this;
    rahmenBei(this.x, this.y, ost, auf, sued);
    punkt(this.x, this.y, Math.max(0, this.hoehe(this.x, this.y)) * 0.6, mitte).addScaledVector(auf, -R * w);
    const c = Math.cos(neig), s = Math.sin(neig);
    kam.position.copy(mitte).addScaledVector(auf, s * this.d).addScaledVector(sued, c * Math.cos(g) * this.d).addScaledVector(ost, c * Math.sin(g) * this.d);
    // Nie unter das Gelände tauchen.
    const l = kam.position.length();
    if (l < R + 1.2) kam.position.multiplyScalar((R + 1.2) / l);
    if (this.zittern) kam.position.addScaledVector(ost, Math.sin(performance.now() * 0.05) * this.zittern * 0.25).addScaledVector(auf, Math.cos(performance.now() * 0.063) * this.zittern * 0.2);
    kam.up.copy(auf).multiplyScalar(c).addScaledVector(sued, -s * Math.cos(g)).addScaledVector(ost, -s * Math.sin(g));
    kam.near = Math.max(0.3, this.d * 0.03); kam.far = this.d + 400;
    kam.fov = kam.aspect < 1 ? 55 : 38;
    kam.updateProjectionMatrix();
    kam.lookAt(mitte);
    kam.updateMatrixWorld();
  }
  /** Feld unter einem Bildpunkt, sonst null. */
  welt(px: number, py: number, dach = false): [number, number] | null {
    this.strahl.setFromCamera(this.p.set((px / innerWidth) * 2 - 1, 1 - (py / innerHeight) * 2), this.kam);
    return triff(this.strahl.ray, dach ? this.dach : this.hoehe);
  }
  private readonly v = new Vector3();
  /** Bildpunkt eines Kartenpunkts. */
  pixel(x: number, y: number): [number, number] {
    punkt(x, y, this.hoehe(x, y), this.v).project(this.kam);
    return [((this.v.x + 1) / 2) * innerWidth, ((1 - this.v.y) / 2) * innerHeight];
  }
  /** Der Punkt unter der Maus bleibt beim Zoomen möglichst stehen. */
  zoomeUm(faktor: number, px: number, py: number): void {
    const p = faktor < 1 ? null : this.welt(px, py), z = this.ziel, alt = z.d;
    z.d = klemme(alt / faktor, NAH, FERN);
    if (p && z.d < FERNSTART * 1.6) { const q = 1 - z.d / alt; z.x += dX(p[0], z.x) * q; z.y += (p[1] - z.y) * q; }
    this.begrenze();
  }
  /** Verschiebt die Karte um Bildpunkte. */
  schiebe(dx: number, dy: number): void {
    const f = (2 * Math.tan((this.kam.fov * Math.PI) / 360) * this.d) / innerHeight, w = this.fern, g = this.gier * (1 - w), q = mix(1, 0.76, w), a = dx * f * q, b = (dy * f * q) / mix(Math.sin(this.neig), 1, w);
    this.ziel.x -= (Math.cos(g) * a + Math.sin(g) * b) / Math.max(0.6, Math.cos((this.y - MITTE_Y) / R)); this.ziel.y -= -Math.sin(g) * a + Math.cos(g) * b;
    this.begrenze();
  }
  drehe(gier: number, neig: number): void { this.ziel.gier += gier; this.ziel.neig += neig; this.begrenze(); }
}
