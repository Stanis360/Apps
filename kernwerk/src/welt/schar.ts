import { BufferGeometry, Color, DynamicDrawUsage, InstancedBufferAttribute, InstancedMesh, Matrix4 } from 'three';
import type { Material, Object3D } from 'three';

/** Viele Kopien einer Form in einem Zug gezeichnet. Wächst mit. Vor jedem Bild leeren, füllen und abschließen. */
export class Schar {
  readonly netz: InstancedMesh;
  private daten!: InstancedBufferAttribute;
  n = 0;
  constructor(form: BufferGeometry, stoff: Material, eltern: Object3D, private platz = 16, private readonly bunt = false, schatten = true) {
    const g = new BufferGeometry();
    g.setIndex(form.index);
    for (const [k, a] of Object.entries(form.attributes)) g.setAttribute(k, a);
    this.netz = new InstancedMesh(g, stoff, platz);
    this.netz.frustumCulled = false;
    this.netz.castShadow = schatten;
    this.netz.receiveShadow = true;
    this.lege_an();
    eltern.add(this.netz);
  }
  private lege_an(): void {
    const n = this.netz, alt = n.instanceMatrix.array as Float32Array, altD = this.daten?.array as Float32Array | undefined, altC = n.instanceColor?.array as Float32Array | undefined;
    n.instanceMatrix = new InstancedBufferAttribute(new Float32Array(this.platz * 16), 16);
    this.daten = new InstancedBufferAttribute(new Float32Array(this.platz * 4), 4);
    if (this.n) { (n.instanceMatrix.array as Float32Array).set(alt.subarray(0, this.n * 16)); (this.daten.array as Float32Array).set(altD!); }
    n.instanceMatrix.setUsage(DynamicDrawUsage); this.daten.setUsage(DynamicDrawUsage);
    n.geometry.setAttribute('iDaten', this.daten);
    if (this.bunt) { n.instanceColor = new InstancedBufferAttribute(new Float32Array(this.platz * 3), 3); if (altC && this.n) (n.instanceColor.array as Float32Array).set(altC.subarray(0, this.n * 3)); }
  }
  leere(): void { this.n = 0; }
  /** a: Phase der Animation, b: 1 wenn an, c: Aufblitzen, d: frei. */
  lege(m: Matrix4, a = 0, b = 1, c = 0, d = 0, farbe?: Color): void {
    if (this.n >= this.platz) { this.platz *= 2; this.netz.dispose(); this.lege_an(); }
    m.toArray(this.netz.instanceMatrix.array as Float32Array, this.n * 16);
    const q = this.daten.array as Float32Array, k = this.n * 4;
    q[k] = a; q[k + 1] = b; q[k + 2] = c; q[k + 3] = d;
    if (farbe && this.netz.instanceColor) farbe.toArray(this.netz.instanceColor.array as Float32Array, this.n * 3);
    this.n++;
  }
  schliesse(): void {
    this.netz.count = this.n;
    this.netz.visible = this.n > 0;
    if (!this.n) return;
    for (const [a, g] of [[this.netz.instanceMatrix, 16], [this.daten, 4], [this.netz.instanceColor, 3]] as const) if (a) { a.clearUpdateRanges(); a.addUpdateRange(0, this.n * g); a.needsUpdate = true; }
  }
  dispose(): void { this.netz.removeFromParent(); this.netz.geometry.dispose(); this.netz.dispose(); }
}
