import {F, Text, plopp, weg} from './basis';

export type Ware = 'erz' | 'barren' | 'platte' | 'stange' | 'schraube' | 'verstaerkt' | 'kohle' | 'kunststoff' | 'gummi' | 'rohoel' | 'rueckstand' | 'treibstoff' | 'kalkstein' | 'draht' | 'rahmen' | 'kabel' | 'beton' | 'wasser' | 'geschenk' | 'zweig' | 'kugelrot' | 'kugelblau' | 'kupfererz' | 'kupferbarren' | 'stahl' | 'rotor' | 'magnet' | 'spule' | 'leiterplatte' | 'wuerfel';

/** Kleines Symbol einer Ware, Kantenlänge etwa g. */
export const Ding = ({art, x, y, g = 34}: {art: Ware; x: number; y: number; g?: number}) => {
  const r = {stroke: F.tinte, strokeWidth: 3.5, strokeLinejoin: 'round' as const, strokeLinecap: 'round' as const};
  const formen = {
    erz: <path d="M-15 6 L-10 -11 L4 -15 L15 -4 L12 11 L-4 15Z" fill="#A8593F" {...r} />,
    kohle: <path d="M-15 6 L-10 -11 L4 -15 L15 -4 L12 11 L-4 15Z" fill="#4A4F55" {...r} />,
    kunststoff: <g><path d="M-16 -6L0 -15L16 -6V8L0 16L-16 8Z" fill="#3E9BD6" {...r} /><path d="M-16 -6L0 2L16 -6M0 2V16" fill="none" {...r} /></g>,
    gummi: <g><circle r={15} fill="#3A3F45" {...r} /><circle r={6} fill={F.hell} {...r} /></g>,
    rohoel: <path d="M0 -17 C10 -4 13 2 13 6 A13 11 0 0 1 -13 6 C-13 2 -10 -4 0 -17Z" fill="#17131C" stroke={F.hell} strokeWidth={3} />,
    rueckstand: <path d="M0 -17 C10 -4 13 2 13 6 A13 11 0 0 1 -13 6 C-13 2 -10 -4 0 -17Z" fill="#8A4FA0" stroke={F.hell} strokeWidth={3} />,
    treibstoff: <path d="M0 -17 C10 -4 13 2 13 6 A13 11 0 0 1 -13 6 C-13 2 -10 -4 0 -17Z" fill="#F08A24" stroke={F.hell} strokeWidth={3} />,
    kalkstein: <path d="M-15 6 L-10 -11 L4 -15 L15 -4 L12 11 L-4 15Z" fill="#F1EBDC" {...r} />,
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
    geschenk: (
      <g>
        <rect x={-15} y={-8} width={30} height={23} rx={2} fill={F.rot} {...r} />
        <rect x={-18} y={-13} width={36} height={9} rx={2} fill={F.rot} {...r} />
        <path d="M0 -13V15" stroke={F.gelb} strokeWidth={6} />
        <path d="M0 -13C-14 -26 -16 -10 0 -13C16 -10 14 -26 0 -13" fill={F.gelb} {...r} strokeWidth={3} />
      </g>
    ),
    zweig: <path d="M-15 13L13 -15M-6 4L-15 -2M-6 4L0 14M1 -3L-8 -10M1 -3L8 6M7 -9L1 -16M7 -9L15 -3" fill="none" stroke={F.gruen} strokeWidth={6} strokeLinecap="round" />,
    kugelrot: <g><rect x={-4} y={-18} width={8} height={7} fill={F.gelb} {...r} strokeWidth={3} /><circle cy={2} r={13} fill={F.rot} {...r} /><path d="M-6 -1A7 7 0 0 1 0 -5" fill="none" stroke={F.hell} strokeWidth={3} strokeLinecap="round" /></g>,
    kugelblau: <g><rect x={-4} y={-18} width={8} height={7} fill={F.gelb} {...r} strokeWidth={3} /><circle cy={2} r={13} fill={F.blau} {...r} /><path d="M-6 -1A7 7 0 0 1 0 -5" fill="none" stroke={F.hell} strokeWidth={3} strokeLinecap="round" /></g>,
    kupfererz: <path d="M-15 6 L-10 -11 L4 -15 L15 -4 L12 11 L-4 15Z" fill="#D98245" {...r} />,
    kupferbarren: <path d="M-17 9 L-11 -9 H11 L17 9Z" fill="#E59A5C" {...r} />,
    stahl: <g><path d="M-17 9 L-11 -9 H11 L17 9Z" fill="#6F8798" {...r} /><path d="M-8 -3H8" stroke={F.hell} strokeWidth={4} strokeLinecap="round" /></g>,
    rotor: <g><path d="M0 0L-5 -17H9ZM0 0L17 4L9 15ZM0 0L-13 13L-17 1Z" fill="#C3CBD1" {...r} /><circle r={6} fill={F.gelb} {...r} /></g>,
    magnet: <g><path d="M-14 -13V2A14 14 0 0 0 14 2V-13H5V2A5 5 0 0 1 -5 2V-13Z" fill={F.rot} {...r} /><path d="M-14 -13H-5V-6H-14ZM5 -13H14V-6H5Z" fill={F.hell} {...r} strokeWidth={3} /></g>,
    spule: <g><rect x={-17} y={-6} width={34} height={12} rx={3} fill="#AEB8BF" {...r} /><path d="M-10 -13V13M-3 -13V13M4 -13V13M11 -13V13" stroke="#D98245" strokeWidth={5} strokeLinecap="round" /></g>,
    leiterplatte: <g><rect x={-16} y={-13} width={32} height={26} rx={3} fill="#3F9A6B" {...r} /><rect x={-6} y={-6} width={12} height={12} fill={F.tinte} /><path d="M-6 -2H-12M-6 3H-12M6 -2H12M6 3H12" stroke={F.gelb} strokeWidth={3} /></g>,
    wuerfel: <g><path d="M0 -17L15 -9V8L0 17L-15 8V-9Z" fill="#2F86E8" {...r} /><path d="M0 -17L15 -9L0 -1L-15 -9Z" fill="#8CC6FF" {...r} /><path d="M0 -1V17" {...r} /></g>,
    rahmen: <path d="M-14 -14 H14 V14 H-14Z M-14 -14 L14 14 M14 -14 L-14 14" fill="none" stroke={F.tinte} strokeWidth={6} strokeLinejoin="round" />,
  };
  return <g transform={`translate(${x} ${y}) scale(${g / 34})`}>{formen[art]}</g>;
};

const FARBE = {miner: F.gruen, ofen: F.rot, konstruktor: F.gelb, fabrikator: F.blau, manufaktor: F.lila, generator: '#5B636A', schredder: F.lila, lager: '#B08F5F', wasser: '#4B9CB5', giesserei: '#A8593F', labor: '#2F86E8', montage: '#C98A2B', raffinerie: '#B4532F', pumpe: '#4A4356', puffer: '#7D8A93'};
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
export const Band = ({t, p, ware, rate = 60, ab = -9, fluss, stopp = 1e9, tempo = 150, voll = 60, dicke = 50, dauer = 0.6, rohr = false, farbe = rohr ? '#A9CBD6' : F.band, teil = 34}: {
  t: number; p: Punkt[]; ware?: Ware; rate?: number; ab?: number; fluss?: number; stopp?: number; tempo?: number; voll?: number; dicke?: number; dauer?: number; rohr?: boolean; farbe?: string; teil?: number;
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
      waren.push(<Ding key={k} art={ware} x={o.x} y={o.y} g={teil} />);
    }
  }
  return (
    <g>
      <path d={d} stroke={F.bandRand} strokeWidth={dicke} {...strich} />
      <path d={d} stroke={farbe} strokeWidth={dicke - 10} {...strich} />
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

/** Name des Spiels, vom ersten Bild an sichtbar, damit sofort klar ist, worum es geht. x und y sind die Mitte. */
export const Spielschild = ({t, x, y, name, bis, gr}: {t: number; x: number; y: number; name: string; bis: number; gr: number}) => {
  const an = weg(t, bis - 0.35, bis, 1, 0);
  const b = spielschildBreite(name, gr);
  return an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${an})`}>
      <rect x={-b / 2} y={-gr * 0.8} width={b} height={gr * 1.6} rx={gr * 0.3} fill={F.gelb} stroke={F.tinte} strokeWidth={8} />
      <Text x={0} y={gr * 0.34} gr={gr}>{name}</Text>
    </g>
  );
};
export const spielschildBreite = (name: string, gr: number) => name.length * gr * 0.54 + gr;

/** Zahlenschild, z. B. „60/min“. */
export const Schild = ({t, x, y, text, ab = -9, bis = 1e9, farbe = F.tinte, gr = 38}: {t: number; x: number; y: number; text: string; ab?: number; bis?: number; farbe?: string; gr?: number}) => {
  if (t < ab || t > bis) return null;
  const b = text.length * gr * 0.57 + gr * 1.1;
  return (
    <g transform={`translate(${x} ${y}) scale(${plopp(t, ab)})`}>
      <rect x={-b / 2} y={-gr * 0.8} width={b} height={gr * 1.6} rx={gr * 0.8} fill={farbe} stroke={F.hell} strokeWidth={5} />
      <Text x={0} y={gr * 0.34} gr={gr} farbe={F.hell}>{text}</Text>
    </g>
  );
};
