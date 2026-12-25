import {Img, staticFile} from 'remotion';

/** Bild aus public/ innerhalb eines SVG, wartet beim Rendern, bis es geladen ist. */
export const Image = ({datei, x, y, g, rund = false}: {datei: string; x: number; y: number; g: number; rund?: boolean}) => (
  <foreignObject x={x} y={y} width={g} height={g}><Img src={staticFile(datei)} style={{width: g, height: g, borderRadius: rund ? '50%' : 0, display: 'block'}} /></foreignObject>
);
