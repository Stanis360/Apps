import type {ReactNode} from 'react';
import {F, Text} from '../basis';

export const LINIE = {stroke: F.tinte, strokeWidth: 8, strokeLinejoin: 'round' as const, strokeLinecap: 'round' as const};

/** Zweizeilige Überschrift oben im Reel. */
export const Titel = ({a, b, gr = 116, farbe = F.tinte, farbe2 = F.rot, an = 1}: {a: string; b?: string; gr?: number; farbe?: string; farbe2?: string; an?: number}) => (
  <g><Text x={540} y={250} gr={gr} farbe={farbe}>{a}</Text>{b ? <Text x={540} y={250 + gr * 1.12} gr={gr} farbe={farbe2} an={an}>{b}</Text> : null}</g>
);

/** Verschieben und vergrößern in einem Schritt. */
export const Ort = ({x, y, g = 1, w = 0, children}: {x: number; y: number; g?: number; w?: number; children: ReactNode}) =>
  g <= 0 ? null : <g transform={`translate(${x} ${y}) rotate(${w}) scale(${g})`}>{children}</g>;

/** Kugel mit Buchstaben, für Gase. */
export const Gas = ({x, y, r = 40, text = 'H', farbe = '#8FD3F0'}: {x: number; y: number; r?: number; text?: string; farbe?: string}) => (
  <g transform={`translate(${x} ${y})`}><circle r={r} fill={farbe} stroke={F.tinte} strokeWidth={Math.max(3, r * 0.12)} /><Text x={0} y={r * 0.38} gr={r * 1.1}>{text}</Text></g>
);

/** Würfel in beliebigen Farben. */
export const Wuerfel = ({x, y, g = 100, dunkel = F.rot, hell = '#FF9A80'}: {x: number; y: number; g?: number; dunkel?: string; hell?: string}) => (
  <g transform={`translate(${x} ${y}) scale(${g / 34})`} stroke={F.tinte} strokeWidth={2.6} strokeLinejoin="round"><path d="M0 -17L15 -9V8L0 17L-15 8V-9Z" fill={dunkel} /><path d="M0 -17L15 -9L0 -1L-15 -9Z" fill={hell} /><path d="M0 -1V17" /></g>
);
