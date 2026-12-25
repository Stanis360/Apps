import type {ReactNode} from 'react';
import {F} from './basis';

/** Karte mit Schatten. */
export const Tafel = ({x, y, b, h, an = 1, farbe = F.hell, children}: {x: number; y: number; b: number; h: number; an?: number; farbe?: string; children?: ReactNode}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${an})`}>
      <rect x={-b / 2 + 8} y={-h / 2 + 10} width={b} height={h} rx={26} fill={F.tinte} opacity={0.2} />
      <rect x={-b / 2} y={-h / 2} width={b} height={h} rx={26} fill={farbe} stroke={F.tinte} strokeWidth={6} />
      {children}
    </g>
  );
export const Kreuz = ({x, y, g = 60, an}: {x: number; y: number; g?: number; an: number}) =>
  an <= 0 ? null : <path d={`M${-g} ${-g}L${g} ${g}M${g} ${-g}L${-g} ${g}`} stroke={F.rot} strokeWidth={g * 0.3} strokeLinecap="round" transform={`translate(${x} ${y}) scale(${an})`} />;
export const Haken = ({x, y, g = 40, an}: {x: number; y: number; g?: number; an: number}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${an})`}>
      <circle r={g} fill={F.gruen} stroke={F.tinte} strokeWidth={5} />
      <path d={`M${-g * 0.45} 0 L${-g * 0.1} ${g * 0.35} L${g * 0.5} ${-g * 0.35}`} fill="none" stroke={F.hell} strokeWidth={g * 0.24} strokeLinecap="round" strokeLinejoin="round" />
    </g>
  );
export const Pfeil = ({x1, y1, x2, y2, an, farbe = F.rot}: {x1: number; y1: number; x2: number; y2: number; an: number; farbe?: string}) => {
  if (an <= 0) return null;
  const l = Math.hypot(x2 - x1, y2 - y1) * an;
  return (
    <g transform={`translate(${x1} ${y1}) rotate(${(Math.atan2(y2 - y1, x2 - x1) * 180) / Math.PI})`} stroke={farbe} strokeWidth={14} strokeLinecap="round" strokeLinejoin="round" fill="none">
      <path d={`M0 0H${l}M${l - 30} -26L${l} 0L${l - 30} 26`} />
    </g>
  );
};
