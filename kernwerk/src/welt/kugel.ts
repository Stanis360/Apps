import { Matrix4, Ray, Vector3 } from 'three';
import { MITTE_X, MITTE_Y, RADIUS as R } from '../karte';

/** Karte auf Kugel: x läuft um die z-Achse, y von Pol zu Pol. Im Modell zeigt +x nach Osten, +y nach oben, +z nach Süden. */
export function punkt(x: number, y: number, h: number, v: Vector3): Vector3 {
  const a = (x - MITTE_X) / R, b = (y - MITTE_Y) / R, c = Math.cos(b);
  return v.set((R + h) * Math.sin(a) * c, (R + h) * Math.cos(a) * c, (R + h) * Math.sin(b));
}
export function rahmenBei(x: number, y: number, ost: Vector3, auf: Vector3, sued: Vector3): void {
  const a = (x - MITTE_X) / R, b = (y - MITTE_Y) / R, sa = Math.sin(a), ca = Math.cos(a), sb = Math.sin(b), cb = Math.cos(b);
  ost.set(ca, -sa, 0); auf.set(sa * cb, ca * cb, sb); sued.set(-sa * sb, -ca * sb, cb);
}
const ost = new Vector3(), auf = new Vector3(), sued = new Vector3(), ort = new Vector3();
/** Matrix für etwas, das am Punkt (x, y) aufrecht auf dem Boden steht. Nach Norden und Süden werden die Felder schmaler. */
export function stelle(x: number, y: number, h: number, m: Matrix4): Matrix4 {
  rahmenBei(x, y, ost, auf, sued);
  return m.makeBasis(ost.multiplyScalar(Math.cos((y - MITTE_Y) / R)), auf, sued).setPosition(punkt(x, y, h, ort));
}
/** Kartenpunkt unter einem Strahl oder null. Läuft den Strahl ab, bis er im Gelände steckt. */
export function triff({ origin: o, direction: d }: Ray, hoehe: (x: number, y: number) => number): [number, number] | null {
  const b = o.dot(d), schnitt = (r: number) => { const w = b * b - o.lengthSq() + r * r; return w < 0 ? null : -b - Math.sqrt(w); };
  let t = schnitt(R + 7.2);
  if (t === null) return null;
  const ende = schnitt(R - 0.02) ?? -b;
  t = Math.max(0, t);
  const lies = (t: number): [number, number, number] => {
    const x = o.x + d.x * t, y = o.y + d.y * t, z = o.z + d.z * t, l = Math.hypot(x, y, z);
    return [Math.atan2(x, y) * R + MITTE_X, Math.asin(z / l) * R + MITTE_Y, l - R];
  };
  for (const n = Math.max(0.1, (ende - t) / 260); t < ende; t += n) {
    const [x, y, h] = lies(t);
    if (h <= hoehe(x, y)) {
      let a = t - n, c = t;
      for (let i = 0; i < 6; i++) { const m = (a + c) / 2, [u, v, w] = lies(m); if (w <= hoehe(u, v)) c = m; else a = m; }
      const [u, v] = lies(c);
      return [u, v];
    }
  }
  if (schnitt(R) === null) return null;
  const [x, y] = lies(ende);
  return [x, y];
}
