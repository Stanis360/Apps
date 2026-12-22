import { AmbientLight, DirectionalLight, Matrix4, PerspectiveCamera, Scene, Vector3 } from 'three';
import type { Texture } from 'three';
import { GEBAEUDE } from '../daten';
import type { PlanetId, Typ } from '../daten';
import type { Buehne } from './buehne';
import { spiegelwelt } from './himmel';
import { bandmodell, modell } from './modelle';
import { Schar } from './schar';
import { Umwelt, glasstoff, teilestoff } from './stoff';

let buehne: Buehne | null = null;
const fertig = new Map<string, HTMLCanvasElement>(), spiegel = new Map<PlanetId, Texture>();
/** Die Bühne, auf der die Bilder für Bauleiste und Forschung entstehen. */
export const setzeFotostudio = (b: Buehne): void => { buehne = b; };

const hoehe = (typ: Typ, id: PlanetId) => (typ === 'band' ? 0.25 : modell(typ, id).hoehe);
/** Kantenlänge des Bildausschnitts in Feldern. */
const weite = (s: number, hoch: number) => Math.max(s * 1.5, hoch * 1.12 + s * 0.42);

/** Bild eines Gebäudes mit durchsichtigem Grund, quadratisch und eng beschnitten. */
export function gebaeudebild(typ: Typ, id: PlanetId): HTMLCanvasElement {
  const name = `${typ}-${typ === 'mine' ? id : ''}`;
  let c = fertig.get(name);
  if (c) return c;
  const szene = new Scene(), w = new Umwelt(id), stoff = teilestoff(w), glas = glasstoff(w), licht = new DirectionalLight('#fff4e2', 3.2), s = GEBAEUDE[typ].groesse, m = new Matrix4(), scharen: Schar[] = [];
  w.u.uSonne.value.set(0, 1, 0);
  const teile = typ === 'band' ? [bandmodell(1)[0]] : modell(typ, id).fein, hoch = hoehe(typ, id);
  for (const t of teile) {
    // Die Stoffe rechnen mit einem Ort auf der Kugel. Einmal nach oben gerückt, scheint überall die Sonne.
    m.identity();
    if (t.gelenk && t.gelenk(m, 0.9, { arbeitet: true, wahl: 'motor', neigung: -0.3 } as never) === false) continue;
    m.premultiply(new Matrix4().makeTranslation(0, 100, 0));
    const schar = new Schar(t.geo, t.glas ? glas : stoff, szene, 1, false, !t.glas);
    schar.lege(m); schar.schliesse(); scharen.push(schar);
  }
  if (!spiegel.has(id)) spiegel.set(id, spiegelwelt(buehne!, id));
  szene.environment = spiegel.get(id)!; szene.environmentIntensity = 0.8;
  licht.position.set(-4, 108, 5); licht.target.position.set(0, 100, 0);
  szene.add(licht, licht.target, new AmbientLight('#d8d4ff', 0.75));
  const kam = new PerspectiveCamera(20, 1, 1, 60), weit = weite(s, hoch), mitte = new Vector3(0, 100 + hoch * 0.44, 0);
  kam.position.copy(mitte).add(new Vector3(0.52, 0.62, 1).normalize().multiplyScalar(weit / 2 / Math.tan(Math.PI / 18)));
  kam.lookAt(mitte); kam.updateMatrixWorld();
  c = buehne!.foto(szene, kam, 96, 96);
  for (const n of scharen) n.netz.dispose();
  stoff.dispose(); glas.dispose(); w.dispose();
  fertig.set(name, c);
  return c;
}
/** Malt ein Gebäude im Maßstab in ein Feld von (0, 0) bis (groesse, groesse), Hohes ragt nach oben. */
export function maleGebaeude(x: CanvasRenderingContext2D, typ: Typ, id: PlanetId): void {
  const s = GEBAEUDE[typ].groesse, h = hoehe(typ, id), b = weite(s, h);
  x.drawImage(gebaeudebild(typ, id), (s - b) / 2, s / 2 - h * 0.39 - b / 2, b, b);
}
