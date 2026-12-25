import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Kreuz, Pfeil} from '../zeichen';
import zeiten from '../bruch-zeiten.json';
import {Gas, LINIE, Ort, Titel} from './hilfen';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const NACHT = '#1D2C66';
const GOLD = '#FFD257';
const GAS = '#8FD3F0';

/** Fraktionator von oben: ein Ring, durch den das Band läuft. */
const Ring = ({t, x, y, g = 1}: {t: number; x: number; y: number; g?: number}) => (
  <g transform={`translate(${x} ${y}) scale(${g})`} {...LINIE}>
    <circle r={150} fill="#D7DEE6" /><circle r={112} fill={F.lila} />
    <g transform={`rotate(${t * 90})`}>{[0, 60, 120, 180, 240, 300].map((w) => <path key={w} d="M-14 -108L0 -66L14 -108Z" fill={GOLD} strokeWidth={5} transform={`rotate(${w})`} />)}</g>
    <circle r={52} fill={F.tinte} /><g stroke="none"><Text x={0} y={16} gr={46} farbe={GOLD}>1 %</Text></g>
  </g>
);

const B = 330;
const H = 300;
const MX = 540;
const MY = 830;
const UMFANG = 4 * (B + H);
/** Punkt auf dem rechteckigen Kreisband, d in Bildpunkten ab links oben im Uhrzeigersinn. */
const runde = (d: number) => {
  let r = ((d % UMFANG) + UMFANG) % UMFANG;
  if (r < 2 * B) return [MX - B + r, MY - H];
  r -= 2 * B;
  if (r < 2 * H) return [MX + B, MY - H + r];
  r -= 2 * H;
  if (r < 2 * B) return [MX + B - r, MY + H];
  return [MX - B, MY + H - (r - 2 * B)];
};
/** Kreisband mit vier Fraktionatoren. luecke = jede wievielte Kugel fehlt, stau = Kugeln stehen. */
const Kreis = ({t, stau = false}: {t: number; stau?: boolean}) => (
  <g>
    <rect x={MX - B} y={MY - H} width={2 * B} height={2 * H} rx={36} fill="none" stroke={F.tinte} strokeWidth={104} /><rect x={MX - B} y={MY - H} width={2 * B} height={2 * H} rx={36} fill="none" stroke={F.band} strokeWidth={88} />
    <path d={`M-40 ${MY + H}H${MX - B}`} stroke={F.tinte} strokeWidth={104} /><path d={`M-40 ${MY + H}H${MX - B + 40}`} stroke={F.band} strokeWidth={88} />
    {Array.from({length: 28}, (_, i) => { const [x, y] = runde(i * 90 + (stau ? 0 : t * 260)); return <Gas key={i} x={x} y={y} r={33} farbe={stau ? '#B9C4CC' : GAS} />; })}
    {[[MX, MY - H], [MX, MY + H], [MX - B, MY - 20], [MX + B, MY - 20]].map(([x, y]) => <Ring key={`${x}${y}`} t={stau ? 0 : t} x={x} y={y} g={0.72} />)}
  </g>
);

const w = s.was[0].von;
const r = s.rest[0].von;
const k = s.kreis;
const te = s.tempo[0].von;
const ti = s.tipp;
const plopps = [1.2, w + 0.3, w + 3.4, r + 2, k[1].von, k[1].von + 0.6, te + 1.9, te + 3, te + 5, ti[0].von + 0.6, ti[1].von + 0.2];

export const BruchReel = () => (
  <ReelRahmen name="bruch" spiel="Dyson Sphere Program" szenen={szenen} grund={NACHT} plopps={plopps} untertitelY={1430}>
    {(t) => {
      if (t < w - 0.1) {
        const an = weg(t, 1.1, 1.5);
        return (
          <g>
            <Titel a="Nur 1 von 100" b="gewinnt!" gr={132} farbe={F.hell} farbe2={GOLD} an={an} />
            {Array.from({length: 100}, (_, i) => { const x = 153 + (i % 10) * 86; const y = 500 + Math.floor(i / 10) * 79; const sieger = i === 46; return sieger ? null : <circle key={i} cx={x} cy={y + Math.sin(t * 7 + i) * 4} r={29} fill={GAS} stroke={F.tinte} strokeWidth={5} opacity={1 - 0.6 * an} />; })}
            <Ort x={669} y={816} g={1 + 1.7 * plopp(t, 1.2)}><circle r={29} fill={t > 1.2 ? GOLD : GAS} stroke={F.tinte} strokeWidth={5} />{t > 1.2 ? <Text x={0} y={13} gr={36}>D</Text> : null}</Ort>
          </g>
        );
      }
      if (t < k[0].von - 0.1) {
        const rest = t > r - 0.1;
        return (
          <g>
            <Titel a={rest ? 'Und der Rest?' : 'Fraktionator'} b={rest ? 'läuft weiter' : '1 % Chance'} gr={124} farbe={F.hell} farbe2={rest ? GAS : GOLD} an={rest ? weg(t, r + 1.8, r + 2.1) : weg(t, w + 3.2, w + 3.5)} />
            <path d="M-40 900H1120" stroke={F.tinte} strokeWidth={124} /><path d="M-40 900H1120" stroke={F.band} strokeWidth={106} />
            <path d="M540 900V1250" stroke={F.tinte} strokeWidth={104} /><path d="M540 900V1250" stroke={F.band} strokeWidth={88} />
            {Array.from({length: 12}, (_, i) => <Gas key={i} x={((t * 230 + i * 110) % 1320) - 100} y={900} r={40} />)}
            <Ort x={540} y={rest ? 1200 : 1050 + 150 * weg(t, w + 2.2, w + 3.6, 0, 1, rund)} g={t > w + 2.2 ? 1 : 0}><circle r={50} fill={GOLD} {...LINIE} /><Text x={0} y={22} gr={60}>D</Text></Ort>
            <Ring t={t} x={540} y={850} g={1.35} />
            <Text x={185} y={690} gr={56} farbe={GAS} an={weg(t, w + 0.4, w + 0.8)}>Wasserstoff</Text><Text x={640} y={1190} gr={64} farbe={GOLD} anker="start" an={weg(t, w + 2.6, w + 3)}>Deuterium</Text>
            <Text x={910} y={760} gr={130} farbe={F.hell} an={rest ? weg(t, r + 0.4, r + 0.8) : 0}>99</Text>
          </g>
        );
      }
      if (t < te - 0.1) {
        return <g><Titel a="Der Rest fährt" b="im Kreis!" gr={124} farbe={F.hell} farbe2={GOLD} an={weg(t, k[0].von + 0.8, k[0].von + 1.1)} /><Kreis t={t} /><Text x={540} y={855} gr={120} farbe={GOLD}>{`${1 + Math.floor((t - k[0].von) / 1.1)} × D`}</Text></g>;
      }
      if (t < ti[0].von - 0.1) {
        return (
          <g>
            <Titel a="Nur das Tempo" b="zählt" gr={124} farbe={F.hell} farbe2={GOLD} />
            {[{y: 570, v: 90, n: '3,6', b: 'Band Mk.1', ab: te + 1.7}, {y: 830, v: 180, n: '7,2', b: 'Band Mk.2', ab: te + 3.6}, {y: 1090, v: 450, n: '18', b: 'Band Mk.3', ab: te + 4.9}].map((z, i) => (
              <g key={z.y}>
                <Text x={50} y={z.y - 75} gr={56} farbe={F.hell} anker="start">{z.b}</Text>
                <path d={`M-20 ${z.y}H700`} stroke={F.tinte} strokeWidth={100} /><path d={`M-20 ${z.y}H700`} stroke={F.band} strokeWidth={84} />
                {Array.from({length: 7}, (_, n) => { const x = ((t * z.v + n * 105) % 735) - 40; return <Gas key={n} x={x} y={z.y} r={33} />; })}
                <rect x={690} y={z.y - 85} width={350} height={170} rx={34} fill={i === 2 ? GOLD : F.hell} {...LINIE} />
                <Text x={865} y={z.y + 15} gr={112} an={weg(t, z.ab, z.ab + 0.3)}>{z.n}</Text><Text x={865} y={z.y + 66} gr={42} dick={600}>pro Minute</Text>
              </g>
            ))}
          </g>
        );
      }
      if (t < s.ende[0].von - 0.1) {
        const stau = t > ti[1].von - 0.05;
        return (
          <g>
            <Titel a={stau ? 'Sonst:' : 'Der Kreis hat'} b={stau ? 'Stau!' : 'Vorfahrt'} gr={128} farbe={F.hell} farbe2={stau ? '#FF8A6B' : GOLD} />
            <Kreis t={t} stau={stau} />
            <Pfeil x1={50} y1={1305} x2={210} y2={1305} an={weg(t, ti[0].von + 1.6, ti[0].von + 2)} farbe={GAS} /><Text x={235} y={1322} gr={50} farbe={GAS} anker="start" an={weg(t, ti[0].von + 1.8, ti[0].von + 2.1)}>frisch: nur in Lücken</Text>
            {stau ? <Kreuz x={540} y={820} g={110} an={plopp(t, ti[1].von + 0.2)} /> : <Ort x={540} y={820} w={45} g={plopp(t, ti[0].von + 0.6)}><rect x={-105} y={-105} width={210} height={210} rx={22} fill={F.hell} {...LINIE} /><rect x={-74} y={-74} width={148} height={148} rx={12} fill={GOLD} {...LINIE} strokeWidth={6} /></Ort>}
          </g>
        );
      }
      const e = s.ende[0].von;
      return (
        <g>
          <Titel a="Später wird daraus" b="Fusionsstrom" gr={102} farbe={F.hell} farbe2={GOLD} an={weg(t, e + 1.4, e + 1.7)} />
          {Array.from({length: 14}, (_, i) => <path key={i} d="M-26 -300L0 -430L26 -300Z" fill={GOLD} opacity={0.75} transform={`translate(540 860) rotate(${i * 25.7 + t * 25}) scale(${1 + 0.08 * Math.sin(t * 6 + i)})`} />)}
          <circle cx={540} cy={860} r={270} fill="#FF9B3D" {...LINIE} /><circle cx={540} cy={860} r={200} fill={GOLD} />
          {[0, 1].map((i) => { const u = weg(t, e + 0.2, e + 1.3, 1, 0, rund); return <Ort key={i} x={540 + (i ? 1 : -1) * (75 + 420 * u)} y={860} g={1.5}><circle r={48} fill={F.hell} {...LINIE} /><Text x={0} y={20} gr={56}>D</Text></Ort>; })}
        </g>
      );
    }}
  </ReelRahmen>
);

export const BruchBild = () => (
  <g>
    <rect width={1080} height={1920} fill={NACHT} />
    <Text x={540} y={400} gr={290} farbe={GOLD}>1 %</Text><Text x={540} y={535} gr={104} farbe={F.hell}>Chance pro Kugel</Text>
    <g transform="translate(0 210)"><Kreis t={1.1} /><circle cx={540} cy={830} r={125} fill={GOLD} {...LINIE} /><Text x={540} y={885} gr={150}>D</Text></g>
  </g>
);
