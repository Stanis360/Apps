import { RepeatWrapping, SRGBColorSpace, Texture, TextureLoader } from 'three';

const BILDER = import.meta.glob<string>('../texturen/*.webp', { eager: true, query: '?url', import: 'default' });
const da = new Map<string, Texture>(), wartet: Promise<unknown>[] = [];
const lader = new TextureLoader();

/** Textur nach Namen. „-n“ am Ende: Rot und Grün Neigung, Blau Höhe. */
export function textur(name: string): Texture {
  let t = da.get(name);
  if (t) return t;
  const url = BILDER[`../texturen/${name}.webp`];
  if (!url) throw new Error(`Textur ${name} fehlt`);
  let los!: () => void;
  wartet.push(new Promise<void>((r) => { los = r; }));
  t = lader.load(url, () => los(), undefined, () => los());
  t.wrapS = t.wrapT = RepeatWrapping;
  t.flipY = false;
  t.anisotropy = 8;
  if (!name.endsWith('-n') && name !== 'rauschen') t.colorSpace = SRGBColorSpace;
  da.set(name, t);
  return t;
}
/** Fertig, sobald alle bisher verlangten Texturen da sind. */
export function texturenDa(): Promise<unknown> {
  for (const pfad of Object.keys(BILDER)) textur(pfad.slice(pfad.lastIndexOf('/') + 1, -5));
  return Promise.all(wartet);
}
