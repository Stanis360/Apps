import {F, Text, plopp, weg} from './basis';

export type Ware = 'erz' | 'barren' | 'platte' | 'stange' | 'schraube' | 'verstaerkt' | 'kohle' | 'draht' | 'rahmen' | 'kabel' | 'beton' | 'wasser';

/** Kleines Symbol einer Ware, Kantenlänge etwa g. */
export const Ding = ({art, x, y, g = 34}: {art: Ware; x: number; y: number; g?: number}) => {
  const r = {stroke: F.tinte, strokeWidth: 3.5, strokeLinejoin: 'round' as const, strokeLinecap: 'round' as const};
  const formen = {
    erz: <path d="M-15 6 L-10 -11 L4 -15 L15 -4 L12 11 L-4 15Z" fill="#A8593F" {...r} />,
    kohle: <path d="M-15 6 L-10 -11 L4 -15 L15 -4 L12 11 L-4 15Z" fill="#4A4F55" {...r} />,
    barren: <path d="M-17 9 L-11 -9 H11 L17 9Z" fill="#C3CBD1" {...r} />,
    platte: <rect x={-16} y={-12} width={32} height={24} rx={2} fill="#DCE2E6" {...r} />,
    stange: <rect x={-18} y={-5} width={36} height={10} rx={4} fill="#AEB8BF" {...r} transform="rotate(-35)" />,
    schraube: (
      <g transform="rotate(35)">
        <rect x={-4.5} y={-6} width={9} height={22} rx={2} fill="#B9C2C8" {...r} />
        <rect x={-10} y={-15} width={20} height={10} rx={3} fill="#D5DBDF" {...r} />
      </g>
    ),
    verstaerkt: (
      <g>
        <rect x={-17} y={-15} width={34} height={30} rx={3} fill="#F4C46A" {...r} />
        {[[-9, -8], [9, -8], [-9, 8], [9, 8]].map(([a, b]) => <circle key={`${a}${b}`} cx={a} cy={b} r={3} fill={F.tinte} />)}
      </g>
    ),
    draht: <path d="M-14 0 C-14 -16 14 -16 14 0 C14 12 -8 12 -8 1 C-8 -7 7 -7 7 1" fill="none" stroke="#C97B3A" strokeWidth={6} strokeLinecap="round" />,
    kabel: <path d="M-15 8 C-6 -20 6 20 15 -8" fill="none" stroke={F.tinte} strokeWidth={8} strokeLinecap="round" />,
    beton: <path d="M-15 -7 L-4 -15 L15 -9 V8 L4 15 L-15 9Z M-15 -7 L4 0 V15 M4 0 L15 -9" fill="#C9C2B4" {...r} />,
    wasser: <path d="M0 -17 C10 -4 13 2 13 6 A13 11 0 0 1 -13 6 C-13 2 -10 -4 0 -17Z" fill="#4B9CB5" {...r} />,
    rahmen: <path d="M-14 -14 H14 V14 H-14Z M-14 -14 L14 14 M14 -14 L-14 14" fill="none" stroke={F.tinte} strokeWidth={6} strokeLinejoin="round" />,
  };
  return <g transform={`translate(${x} ${y}) scale(${g / 34})`}>{formen[art]}</g>;
};

const FARBE = {miner: F.gruen, ofen: F.rot, konstruktor: F.gelb, fabrikator: F.blau, manufaktor: F.lila, generator: '#5B636A', schredder: F.lila, lager: '#B08F5F', wasser: '#4B9CB5'};
export type Art = keyof typeof FARBE;

/** Maschine von oben. ab = Zeitpunkt des Aufbaus, laeuft = Zeitpunkt, ab dem sie arbeitet. */
export const Maschine = ({t, x, y, art, name, ware, ab = -9, laeuft = 1e9, b: breite = 200, h: hoehe = 140, takt = 1.6}: {
  t: number; x: number; y: number; art: Art; name: string; ware?: Ware; ab?: number; laeuft?: number; b?: number; h?: number; takt?: number;
}) => {
  if (t < ab) return null;
  const k = Math.min(breite / 200, hoehe / 140); // Schrift und Symbol wachsen mit
  const b = breite / k;
  const h = hoehe / k;
  const an = t >= laeuft;
  const lauf = an ? ((t - laeuft) / takt) % 1 : 0;
  return (
    <g transform={`translate(${x} ${y}) scale(${plopp(t, ab) * k})`}>
      <rect x={-b / 2 + 7} y={-h / 2 + 9} width={b} height={h} rx={16} fill={F.tinte} opacity={0.22} />
      <rect x={-b / 2} y={-h / 2} width={b} height={h} rx={16} fill={FARBE[art]} stroke={F.tinte} strokeWidth={5} />
      <Text x={0} y={-h / 2 + 40} gr={29} farbe={art === 'konstruktor' || art === 'lager' ? F.tinte : F.hell}>{name}</Text>
      <rect x={-b / 2 + 16} y={-h / 2 + 54} width={b - 32} height={h - 70} rx={9} fill={F.hell} stroke={F.tinte} strokeWidth={3.5} />
      {ware ? <Ding art={ware} x={0} y={16 + (an ? Math.sin(lauf * Math.PI * 2) * 3 : 0)} g={46} /> : null}
      <rect x={-b / 2 + 18} y={h / 2 - 25} width={(b - 36) * lauf} height={7} fill={FARBE[art]} />
    </g>
  );
};

type Punkt = [number, number];
/** Förderband entlang der Punkte. rate = Teile pro Minute (60 ist ein volles einfaches Band). */
export const Band = ({t, p, ware, rate = 60, ab = -9, fluss, stopp = 1e9, tempo = 150, voll = 60, dicke = 50, dauer = 0.6, rohr = false}: {
  t: number; p: Punkt[]; ware?: Ware; rate?: number; ab?: number; fluss?: number; stopp?: number; tempo?: number; voll?: number; dicke?: number; dauer?: number; rohr?: boolean;
}) => {
  if (t < ab) return null;
  const stuecke = p.slice(1).map((q, i) => ({a: p[i], b: q, l: Math.hypot(q[0] - p[i][0], q[1] - p[i][1])}));
  const lang = stuecke.reduce((s, k) => s + k.l, 0);
  const ort = (d: number) => {
    let r = d;
    for (const s of stuecke) {
      if (r <= s.l) return {x: s.a[0] + ((s.b[0] - s.a[0]) * r) / s.l, y: s.a[1] + ((s.b[1] - s.a[1]) * r) / s.l, w: (Math.atan2(s.b[1] - s.a[1], s.b[0] - s.a[0]) * 180) / Math.PI};
      r -= s.l;
    }
    return {x: p[p.length - 1][0], y: p[p.length - 1][1], w: 0};
  };
  const d = `M${p.map((q) => q.join(' ')).join('L')}`;
  const da = weg(t, ab, ab + dauer) * lang;
  const strich = {fill: 'none', strokeLinejoin: 'round' as const, strokeDasharray: `${da} ${lang + 9}`};
  const lauf = Math.min(t, stopp);
  const pfeile = [];
  for (let k = (((lauf * tempo) % 50) + 50) % 50; k < da; k += 50) {
    const o = ort(k);
    pfeile.push(<path key={k} d="M-6 -9 L4 0 L-6 9" fill="none" stroke={F.bandPfeil} strokeWidth={4} transform={`translate(${o.x} ${o.y}) rotate(${o.w})`} />);
  }
  const waren = [];
  const start = fluss ?? ab + 0.3;
  if (ware && lauf > start && rate > 0) {
    const abstand = (46 * voll) / rate;
    const front = (lauf - start) * tempo;
    for (let k = 0; front - k * abstand >= 0; k++) {
      const s = front - k * abstand;
      if (s > Math.min(lang, da)) continue;
      const o = ort(s);
      waren.push(<Ding key={k} art={ware} x={o.x} y={o.y} g={34} />);
    }
  }
  return (
    <g>
      <path d={d} stroke={F.bandRand} strokeWidth={dicke} {...strich} />
      <path d={d} stroke={rohr ? '#A9CBD6' : F.band} strokeWidth={dicke - 10} {...strich} />
      {pfeile}
      {waren}
    </g>
  );
};

/** Splitter (teilt) oder Fusionator (führt zusammen). */
export const Knoten = ({t, x, y, art, ab = -9}: {t: number; x: number; y: number; art: 'split' | 'fusion' | 'schlau'; ab?: number}) =>
  t < ab ? null : (
    <g transform={`translate(${x} ${y}) scale(${plopp(t, ab)})`}>
      <rect x={-34} y={-34} width={68} height={68} rx={12} fill={art === 'schlau' ? F.lila : F.hell} stroke={F.tinte} strokeWidth={5} />
      <path
        d={art === 'fusion' ? 'M-20 -12 H-8 L2 0 M-20 12 H-8 L2 0 H20 M11 -9 L20 0 L11 9' : 'M-20 0 H-4 L6 -12 H20 M-4 0 L6 12 H20 M12 -19 L20 -12 L12 -5 M12 5 L20 12 L12 19'}
        fill="none" stroke={art === 'schlau' ? F.hell : F.tinte} strokeWidth={5} strokeLinecap="round" strokeLinejoin="round"
      />
    </g>
  );

/** Zahlenschild, z. B. „60/min“. */
export const Schild = ({t, x, y, text, ab = -9, bis = 1e9, farbe = F.tinte, gr = 38}: {t: number; x: number; y: number; text: string; ab?: number; bis?: number; farbe?: string; gr?: number}) => {
  if (t < ab || t > bis) return null;
  const b = text.length * gr * 0.56 + gr * 0.9;
  return (
    <g transform={`translate(${x} ${y}) scale(${plopp(t, ab)})`}>
      <rect x={-b / 2} y={-gr * 0.8} width={b} height={gr * 1.6} rx={gr * 0.8} fill={farbe} stroke={F.hell} strokeWidth={5} />
      <Text x={0} y={gr * 0.34} gr={gr} farbe={F.hell}>{text}</Text>
    </g>
  );
};
