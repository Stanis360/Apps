import type {ReactNode} from 'react';
import {loadFont} from '@remotion/fonts';
import {Easing, interpolate, staticFile} from 'remotion';

export const FPS = 30;
export const SCHRIFT = 'Bricolage';
for (const weight of ['600', '800']) {
  void loadFont({family: SCHRIFT, weight, url: staticFile(`schrift/bricolage-grotesque-latin-${weight}-normal.woff2`)});
}

export const F = {
  grund: '#EFE8DA',
  raster: '#E0D7C4',
  tinte: '#20262B',
  band: '#3B434A',
  bandRand: '#262C31',
  bandPfeil: '#59636C',
  hell: '#FFFBF2',
  rot: '#D9482B',
  gelb: '#EFA42F',
  blau: '#23748F',
  gruen: '#4F7F4B',
  grau: '#8A9197',
  lila: '#76528B',
};

export type Satz = {text: string; von: number; bis: number};
export type Szene = {id: string; von: number; saetze: Satz[]};

const weich = Easing.bezier(0.16, 1, 0.3, 1);
export const rund = Easing.inOut(Easing.cubic);
/** Weg von a nach b zwischen den Sekunden von und bis. */
export const weg = (t: number, von: number, bis: number, a = 0, b = 1, easing: (n: number) => number = weich) =>
  interpolate(t, [von, bis], [a, b], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing});
/** Erscheinen mit kleinem Überschwung. */
export const plopp = (t: number, ab: number) => weg(t, ab, ab + 0.4, 0, 1, Easing.out(Easing.back(1.7)));

export const Text = ({x, y, gr = 60, dick = 800, farbe = F.tinte, anker = 'middle', an = 1, children}: {
  x: number; y: number; gr?: number; dick?: number; farbe?: string; anker?: 'start' | 'middle' | 'end'; an?: number; children: ReactNode;
}) =>
  an <= 0 ? null : (
    <text x={x} y={y + (1 - an) * gr * 0.4} fontSize={gr} fontWeight={dick} fill={farbe} opacity={Math.min(1, an)} textAnchor={anker} letterSpacing={-gr * 0.02} fontFamily={SCHRIFT}>
      {children}
    </text>
  );

export type Blick = {t: number; x: number; y: number; z: number};
/** Kamera: fährt zwischen Blickpunkten (Mitte x/y, Vergrößerung z). Jede Fahrt dauert höchstens 1 Sekunde vor ihrem Zeitpunkt. */
export const kamera = (t: number, blicke: Blick[]) => {
  let a = blicke[0];
  for (const b of blicke.slice(1)) {
    const p = weg(t, b.t - 0.9, b.t, 0, 1, rund);
    a = {t: b.t, x: a.x + (b.x - a.x) * p, y: a.y + (b.y - a.y) * p, z: a.z * (b.z / a.z) ** p};
  }
  return a;
};
export const Welt = ({blick, breite, hoehe, mitteY = hoehe / 2, raster, children}: {blick: Blick; breite: number; hoehe: number; mitteY?: number; raster?: string; children: ReactNode}) => (
  <g transform={`translate(${breite / 2} ${mitteY}) scale(${blick.z}) translate(${-blick.x} ${-blick.y})`}>
    <Raster x={blick.x} y={blick.y} b={breite / blick.z + 200} h={(hoehe * 1.4) / blick.z + 200} farbe={raster} />
    {children}
  </g>
);
export const Raster = ({x, y, b, h, farbe = F.raster}: {x: number; y: number; b: number; h: number; farbe?: string}) => {
  const s = 80;
  const linien: string[] = [];
  for (let i = Math.floor((x - b / 2) / s); i <= (x + b / 2) / s; i++) linien.push(`M${i * s} ${y - h}V${y + h}`);
  for (let i = Math.floor((y - h) / s); i <= (y + h) / s; i++) linien.push(`M${x - b} ${i * s}H${x + b}`);
  return <path d={linien.join('')} stroke={farbe} strokeWidth={3} />;
};
