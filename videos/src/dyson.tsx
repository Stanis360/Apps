import type {ReactNode} from 'react';
import {F, Text, plopp} from './basis';
import {Ding} from './teile';
import {Gas, LINIE, Ort, Wuerfel} from './woche2/hilfen';

/** Die sechs Forschungswürfel mit Farbe, Sekunden je Durchgang und Laboren für 60 Stück pro Minute. */
export const WUERFEL = [
  {name: 'Blau', dunkel: '#2F86E8', hell: '#8CC6FF', sek: 3, labore: 3},
  {name: 'Rot', dunkel: '#D9482B', hell: '#FF9A80', sek: 6, labore: 6},
  {name: 'Gelb', dunkel: '#E3AE1C', hell: '#FFE98A', sek: 8, labore: 8},
  {name: 'Lila', dunkel: '#8A4FD0', hell: '#CDA8F7', sek: 10, labore: 10},
  {name: 'Grün', dunkel: '#37A862', hell: '#9AE6B4', sek: 24, labore: 12},
  {name: 'Weiß', dunkel: '#C3CEDA', hell: '#FFFFFF', sek: 15, labore: 15},
];
export const Farbwuerfel = ({i, x, y, g, an = 1}: {i: number; x: number; y: number; g: number; an?: number}) => (
  <Ort x={x} y={y} g={an}><Wuerfel x={0} y={0} g={g} dunkel={WUERFEL[i].dunkel} hell={WUERFEL[i].hell} /></Ort>
);

export type Stoff = 'spule' | 'leiterplatte' | 'graphit' | 'wasserstoff' | 'diamant' | 'titankristall' | 'titanbarren' | 'orgkristall' | 'prozessor' | 'breitband' | 'bauteil' | 'nano' | 'silizium' | 'kunststoff' | 'linse' | 'quantenchip' | 'materie' | 'deuterium' | 'photon' | 'antimaterie' | 'kohle' | 'eisen' | 'kupfer';
const kristall = (farbe: string, hell: string) => <g {...LINIE} strokeWidth={6}><path d="M-34 60L-60 -10L-22 -72L10 -10L0 60Z" fill={farbe} /><path d="M0 60L10 -36L44 -62L62 0L36 60Z" fill={hell} /></g>;
const chip = (farbe: string, kern: string) => <g {...LINIE} strokeWidth={6}>{[-36, 0, 36].map((a) => <path key={a} d={`M${a} -76V76M-76 ${a}H76`} />)}<rect x={-58} y={-58} width={116} height={116} rx={12} fill={farbe} /><rect x={-28} y={-28} width={56} height={56} rx={6} fill={kern} /></g>;

/** Symbol eines Zwischenteils, etwa 150 Einheiten groß bei g = 1. */
export const Stoffbild = ({art, x = 0, y = 0, g = 1, t = 0}: {art: Stoff; x?: number; y?: number; g?: number; t?: number}) => {
  const bilder: Record<Stoff, ReactNode> = {
    spule: <Ding art="spule" x={0} y={0} g={130} />,
    leiterplatte: <Ding art="leiterplatte" x={0} y={0} g={135} />,
    graphit: <g {...LINIE} strokeWidth={6}><path d="M0 -66L58 -33V33L0 66L-58 33V-33Z" fill="#4A4F55" /><path d="M0 -34L30 -17V17L0 34L-30 17V-17Z" fill="#6D747B" /></g>,
    wasserstoff: <Gas x={0} y={0} r={62} />,
    diamant: <g {...LINIE} strokeWidth={6}><path d="M-66 -20L-36 -60H36L66 -20L0 66Z" fill="#BDEFFB" /><path d="M-66 -20H66M-24 -20L0 66L24 -20L0 -60Z" fill="none" /></g>,
    titankristall: kristall('#4FB7D9', '#9FE0F2'),
    titanbarren: <Ding art="stahl" x={0} y={0} g={135} />,
    orgkristall: kristall('#7DB84B', '#C2E59A'),
    prozessor: chip('#2B6B52', F.gelb),
    breitband: <g fill="none" strokeLinecap="round">{[-40, 0, 40].map((a, i) => <g key={a}><path d={`M-70 ${a}C-30 ${a - 46} 30 ${a + 46} 70 ${a}`} stroke={F.tinte} strokeWidth={28} /><path d={`M-70 ${a}C-30 ${a - 46} 30 ${a + 46} 70 ${a}`} stroke={['#C46BE0', '#5AD1FF', '#C46BE0'][i]} strokeWidth={15} /></g>)}</g>,
    bauteil: <g {...LINIE} strokeWidth={6}><rect x={-62} y={-44} width={124} height={88} rx={12} fill="#7A8A99" /><circle cx={-28} r={18} fill={F.gelb} /><circle cx={28} r={18} fill="#5AD1FF" /></g>,
    nano: <g {...LINIE} strokeWidth={6}><path d="M-60 40L30 -62L64 -32L-26 70Z" fill="#59626B" /><path d="M-38 16L-4 46M-8 -18L26 12M20 -50L54 -20" /></g>,
    silizium: kristall('#7C86C9', '#B9C0EE'),
    kunststoff: <Ding art="kunststoff" x={0} y={0} g={135} />,
    linse: <g {...LINIE} strokeWidth={6}><ellipse rx={70} ry={52} fill="#7B3FC4" /><ellipse rx={42} ry={30} fill="#CDA8F7" /><circle r={12} fill={F.tinte} /></g>,
    quantenchip: chip('#3B2B87', '#5AF0C8'),
    materie: <g><circle r={62} fill="#2A1240" {...LINIE} strokeWidth={6} />{[0, 1, 2].map((i) => <ellipse key={i} rx={52} ry={18} fill="none" stroke="#E07BFF" strokeWidth={6} transform={`rotate(${i * 60 + t * 60})`} />)}<circle r={14} fill={F.hell} /></g>,
    deuterium: <Gas x={0} y={0} r={62} text="D" farbe="#FFD257" />,
    photon: <g><circle r={60} fill="#FFF3B0" opacity={0.35} /><path d="M0 -62L14 -14L62 0L14 14L0 62L-14 14L-62 0L-14 -14Z" fill="#FFE36B" {...LINIE} strokeWidth={6} /></g>,
    antimaterie: <g><circle r={62} fill="#F2F6FF" {...LINIE} strokeWidth={6} /><circle r={40} fill="#14172B" /><circle r={16} fill="#8AF0FF" /><circle r={62} fill="none" stroke="#8AF0FF" strokeWidth={6} strokeDasharray="40 30" strokeDashoffset={-t * 60} /></g>,
    kohle: <Ding art="kohle" x={0} y={0} g={140} />,
    eisen: <Ding art="barren" x={0} y={0} g={140} />,
    kupfer: <Ding art="kupferbarren" x={0} y={0} g={140} />,
  };
  return <Ort x={x} y={y} g={g}>{bilder[art]}</Ort>;
};

/** Karte mit Zutat, Anzahl und Name. */
export const Zutat = ({t, x, y, art, n, name, ab, g = 1}: {t: number; x: number; y: number; art: Stoff; n?: number; name: string; ab: number; g?: number}) => (
  <Ort x={x} y={y} g={plopp(t, ab) * g}>
    <rect x={-150} y={-135} width={300} height={270} rx={34} fill={F.hell} {...LINIE} />
    <Stoffbild art={art} x={n ? 42 : 0} y={-30} g={0.95} t={t} />{n ? <Text x={-88} y={-6} gr={72} farbe={F.rot}>{`${n}×`}</Text> : null}
    <Text x={0} y={105} gr={Math.min(42, 500 / name.length)}>{name}</Text>
  </Ort>
);

/** Gestapelte Matrixlabore, y ist die Unterkante. */
export const Laborturm = ({t, x, y, n, farbe, ab, h = 62, b = 300, takt = 0.12}: {t: number; x: number; y: number; n: number; farbe: string; ab: number; h?: number; b?: number; takt?: number}) => (
  <g>{Array.from({length: n}, (_, i) => { const an = plopp(t, ab + i * takt); return an > 0 ? <g key={i} transform={`translate(${x} ${y - (i + 0.5) * h}) scale(${an})`}><path d={`M${-b / 2 + 24} ${-h * 0.42}H${b / 2 - 24}L${b / 2} 0L${b / 2 - 24} ${h * 0.42}H${-b / 2 + 24}L${-b / 2} 0Z`} fill="#E8EEF4" {...LINIE} strokeWidth={6} /><rect x={-b * 0.28} y={-h * 0.2} width={b * 0.56} height={h * 0.4} rx={h * 0.16} fill={farbe} opacity={0.75 + 0.25 * Math.sin(t * 5 - i * 0.7)} /></g> : null; })}</g>
);
