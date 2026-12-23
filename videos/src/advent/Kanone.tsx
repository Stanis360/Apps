import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Schild} from '../teile';
import {Haken} from '../zeichen';
import zeiten from '../kanone-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const HIMMEL = '#9ED3E6';
const LINIE = {stroke: F.tinte, strokeWidth: 8, strokeLinejoin: 'round' as const, strokeLinecap: 'round' as const};

/** Fliegende Figur mit Helm, x/y ist die Körpermitte, w die Flugrichtung in Grad. */
const Figur = ({x, y, w = 0, g = 1, platt = 1}: {x: number; y: number; w?: number; g?: number; platt?: number}) => (
  <g transform={`translate(${x} ${y}) rotate(${w}) scale(${g * platt} ${g * (2 - platt)})`} {...LINIE}>
    <path d="M-45 -12L-125 -30M-45 14L-120 24" strokeWidth={30} /><path d="M-45 -12L-122 -30M-45 14L-117 24" stroke={F.blau} strokeWidth={16} />
    <rect x={-60} y={-36} width={105} height={72} rx={30} fill={F.gelb} />
    <rect x={-62} y={-62} width={70} height={34} rx={10} fill="#5B636A" />
    <path d="M20 10L100 4" strokeWidth={26} /><path d="M20 10L98 4" stroke={F.gelb} strokeWidth={12} />
    <circle cx={62} cy={-14} r={42} fill={F.hell} /><path d="M66 -44A32 32 0 0 1 98 -4L68 2Z" fill={F.blau} strokeWidth={6} />
  </g>
);

const Land = ({v = 0}: {v?: number}) => {
  const reihe = (tempo: number, breite: number, d: string, farbe: string) => {
    const x = -((v * tempo) % breite);
    return [0, 1, 2].map((i) => <path key={i} d={d} fill={farbe} transform={`translate(${x + i * breite} 0)`} />);
  };
  return (
    <g>
      <circle cx={950} cy={540} r={85} fill="#FFF0B8" />
      {[0, 1, 2].map((i) => <g key={i} transform={`translate(${((i * 470 + 200 - v * 40) % 1500 + 1500) % 1500 - 200} ${430 + i * 95})`} fill={F.hell} opacity={0.85}><ellipse rx={110} ry={34} /><ellipse cx={-30} cy={-26} rx={52} ry={40} /><ellipse cx={34} cy={-18} rx={42} ry={32} /></g>)}
      {reihe(90, 1080, 'M0 1100L160 860L300 1010L520 760L760 1040L900 900L1082 1100V1500H0Z', '#7FA9B0')}
      {reihe(260, 1080, 'M0 1230C200 1130 350 1240 540 1180S880 1120 1082 1230V1920H0Z', '#8DB06F')}
      <path d="M0 1340H1080V1920H0Z" fill="#6E9457" />
    </g>
  );
};

/** Eingang einer Hypertube von der Seite. */
const Eingang = ({x, y, g = 1, an = 1, t}: {x: number; y: number; g?: number; an?: number; t: number}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${g * an})`} {...LINIE}>
      <path d="M-30 90L-45 150H45L30 90Z" fill="#5B636A" />
      <rect x={-38} y={-95} width={76} height={190} rx={30} fill={F.rot} />
      <path d={`M${-20 + ((t * 60) % 26)} -30L${2 + ((t * 60) % 26)} 0L${-20 + ((t * 60) % 26)} 30`} fill="none" stroke={F.hell} strokeWidth={10} />
    </g>
  );

const Tacho = ({kmh, x, y}: {kmh: number; x: number; y: number}) => {
  const max = kmh > 125 ? 600 : 120;
  const w = -120 + 240 * Math.min(1, kmh / max);
  return (
    <g transform={`translate(${x} ${y})`}>
      <circle r={270} fill={F.tinte} /><circle r={245} fill={F.hell} />
      {Array.from({length: 13}, (_, i) => <path key={i} d={`M0 ${-225}V${i % 3 ? -200 : -185}`} stroke={i > 9 ? F.rot : F.tinte} strokeWidth={i % 3 ? 7 : 12} transform={`rotate(${-120 + i * 20})`} />)}
      <path d="M-12 20L0 -190L12 20Z" fill={F.rot} transform={`rotate(${w})`} /><circle r={26} fill={F.tinte} />
      <Text x={0} y={145} gr={112}>{kmh > 499 ? '500+' : Math.round(kmh)}</Text><Text x={0} y={200} gr={48} dick={600}>km/h</Text>
    </g>
  );
};

const f = s.fuenf;
const ANZAHL = [-99, f[0].von + 0.6, f[1].von + 0.1, f[1].von + 1.8, f[1].von + 2.1];
const tempo = (t: number) => {
  if (t < f[1].von) return weg(t, s.eins[0].von + 1.4, s.eins[0].von + 3, 0, 54, rund) + weg(t, ANZAHL[1], ANZAHL[1] + 0.6, 0, 11, rund);
  if (t < f[1].von + 1.9) return weg(t, f[1].von + 0.1, f[1].von + 1, 65, 79, rund);
  if (t < f[2].von) return weg(t, f[1].von + 1.9, f[1].von + 2.8, 79, 114, rund);
  return weg(t, f[2].von + 0.3, f[2].von + 1.6, 114, 520, rund);
};

const Reihe = ({t}: {t: number}) => {
  const viele = t > f[2].von;
  const zoom = viele ? 0.42 : 1;
  const n = viele ? Math.min(14, 5 + Math.floor((t - f[2].von) / 0.12)) : ANZAHL.filter((a) => t > a).length;
  const breite = viele ? 72 : 150;
  const mitte = 540 - ((n - 1) * breite) / 2;
  const p = (t * (0.5 + tempo(t) / 200)) % 1;
  return (
    <g>
      <Tacho kmh={tempo(t)} x={540} y={620} />
      <Text x={540} y={230} gr={104}>{viele ? 'Lange Reihe' : n === 1 ? '1 Eingang' : `${n} Eingänge`}</Text>
      <path d="M0 1345H1080" stroke={F.tinte} strokeWidth={10} />
      {Array.from({length: n}, (_, i) => <Eingang key={i} t={t} x={mitte + i * breite} y={viele ? 1281 : 1190} g={zoom} an={viele ? 1 : plopp(t, ANZAHL[i])} />)}
      <Figur x={-150 + p * 1400} y={viele ? 1270 : 1180} g={viele ? 0.5 : 0.85} />
    </g>
  );
};

const b0 = s.bau[0].von;
/** Rampe: erst waagerecht durch die Eingänge, dann schräg nach oben. */
const Rampe = ({t, kabel = false}: {t: number; kabel?: boolean}) => {
  const lauf = kabel ? 0 : Math.max(0, t - b0 - 3.2);
  const p = lauf * 1000;
  const L1 = 600;
  const [x, y, w] = p < L1 ? [40 + p, 1190, 0] : [40 + L1 + (p - L1) * 0.75, 1190 - (p - L1) * 0.66, -41];
  return (
    <g>
      <path d="M0 1345H1080" stroke={F.tinte} strokeWidth={10} />
      <path d="M560 1190H650L900 970" fill="none" {...LINIE} strokeWidth={130} opacity={weg(t, kabel ? -9 : b0 + 1.9, kabel ? -8 : b0 + 2.2)} strokeLinecap="butt" />
      <path d="M560 1190H650L900 970" fill="none" stroke="#CFE9F2" strokeWidth={112} strokeLinejoin="round" opacity={weg(t, kabel ? -9 : b0 + 1.9, kabel ? -8 : b0 + 2.2)} />
      <path d="M790 1100V1345M620 1255V1345" stroke={F.tinte} strokeWidth={18} />
      {lauf > 0 && p < 2200 ? <Figur x={x} y={y} w={w} g={0.8} /> : null}
      {[0, 1, 2, 3, 4].map((i) => <Eingang key={i} t={t} x={100 + i * 112} y={1190} an={kabel ? 1 : plopp(t, b0 + 0.2 + i * 0.22)} />)}
      {kabel ? null : <path d="M880 880L980 790M905 790H980V865" fill="none" stroke={F.rot} strokeWidth={18} strokeLinecap="round" strokeLinejoin="round" opacity={weg(t, b0 + 3.4, b0 + 3.7)} />}
    </g>
  );
};

const L = s.landung;
const plopps = [ANZAHL[1], ANZAHL[2], ANZAHL[3], ANZAHL[4], ...[0, 1, 2, 3, 4].map((i) => b0 + 0.2 + i * 0.22), ...[0, 1, 2, 3, 4].map((i) => s.strom[0].von + 0.4 + i * 0.25), L[1].von + 1.8, L[1].von + 2.6];

export const KanoneReel = () => (
  <ReelRahmen name="kanone" szenen={szenen} grund={HIMMEL} plopps={plopps} untertitelY={1430}>
    {(t) => {
      const flug = t < s.eins[0].von - 0.1 || t > s.ende[0].von - 0.1;
      const auf = L[1].von + 1.8;
      const wandX = 800;
      const fx = weg(t, L[0].von, auf, -150, wandX - 95, (n) => n);
      return (
        <g>
          <Land v={flug ? t * 5 : 0} />
          {flug ? (
            <g>
              {[0, 1, 2, 3, 4, 5].map((i) => <path key={i} d={`M${((i * 260 - t * 1700) % 1400 + 1400) % 1400 - 150} ${600 + i * 95}h170`} stroke={F.hell} strokeWidth={12} strokeLinecap="round" opacity={0.85} />)}
              <Figur x={540 + Math.sin(t * 2) * 40} y={860 + Math.sin(t * 3) * 30} w={-8 + Math.sin(t * 2.4) * 5} g={2} />
              {t < 5 ? <g><Text x={540} y={270} gr={120}>Die Hypertube-</Text><Text x={540} y={405} gr={150} farbe={F.rot}>Kanone</Text></g> : <Text x={540} y={300} gr={150} farbe={F.rot}>Wohin zuerst?</Text>}
            </g>
          ) : t < b0 - 0.1 ? <Reihe t={t} /> : t < s.strom[0].von - 0.1 ? (
            <g><Text x={540} y={250} gr={104}>Reihe bauen,</Text><Text x={540} y={365} gr={104} farbe={F.rot}>Rohr nach oben</Text><Rampe t={t} /></g>
          ) : t < L[0].von - 0.1 ? (
            <g>
              <Rampe t={t} kabel />
              {[0, 1, 2, 3, 4].map((i) => {
                const ab = s.strom[0].von + 0.4 + i * 0.25;
                return t > ab ? <g key={i}><path d={`M540 640C${400 - (4 - i) * 40} 800 ${100 + i * 112} 860 ${100 + i * 112} 1095`} fill="none" stroke={F.tinte} strokeWidth={14} /><path d={`M540 640C${400 - (4 - i) * 40} 800 ${100 + i * 112} 860 ${100 + i * 112} 1095`} fill="none" stroke={F.gelb} strokeWidth={7} strokeDasharray="30 14" strokeDashoffset={-t * 120} /></g> : null;
              })}
              <g transform="translate(540 520)"><rect x={-22} y={0} width={44} height={150} fill="#5B636A" {...LINIE} /><path d="M18 -110L-55 10H-6L-20 100L60 -25H10Z" fill={F.gelb} {...LINIE} /></g>
              <Text x={540} y={290} gr={140}>{`${Math.min(5, Math.max(1, Math.floor((t - s.strom[0].von - 0.4) / 0.25) + 1))} × 10 MW`}</Text>
              <Schild t={t} x={800} y={760} text="= 50 MW" ab={s.strom[0].von + 2.2} gr={84} farbe={F.rot} />
            </g>
          ) : (
            <g>
              <path d={`M${wandX} 480H${wandX + 300}V1345H${wandX}Z`} fill="#B9C0C5" {...LINIE} /><path d={`M${wandX} 700H1100M${wandX} 920H1100M${wandX} 1140H1100M930 480V700M960 700V920M930 920V1140M960 1140V1345`} stroke={F.tinte} strokeWidth={5} opacity={0.4} />
              <path d="M0 1345H1080" stroke={F.tinte} strokeWidth={10} />
              {t < auf ? [0, 1, 2].map((i) => <path key={i} d={`M${fx - 330 - i * 40} ${810 + i * 45}h150`} stroke={F.hell} strokeWidth={12} strokeLinecap="round" />) : null}
              <Figur x={fx} y={860 + weg(t, auf + 0.4, auf + 1.1, 0, 380, (n) => n * n)} g={1.3} platt={1 - 0.4 * (weg(t, auf, auf + 0.08) - weg(t, auf + 0.15, auf + 0.5))} />
              {t > auf && t < auf + 0.7 ? [0, 1, 2, 3, 4].map((i) => <path key={i} d="M0 -110V-170" stroke={F.gelb} strokeWidth={18} strokeLinecap="round" transform={`translate(${wandX - 20} 850) rotate(${-150 + i * 30})`} />) : null}
              <Text x={540} y={240} gr={104}>{t < auf ? 'Waagerecht' : 'Kein Schaden!'}</Text>{t < auf ? <Text x={540} y={355} gr={104} farbe={F.rot}>gegen die Wand</Text> : null}
              <Haken x={300} y={700} g={110} an={plopp(t, auf + 0.8)} />
            </g>
          )}
        </g>
      );
    }}
  </ReelRahmen>
);

export const KanoneBild = () => (
  <g>
    <rect width={1080} height={1920} fill={HIMMEL} /><Land v={1} />
    <Text x={540} y={350} gr={250} farbe={F.rot}>500+</Text><Text x={540} y={490} gr={130}>km/h zu Fuß</Text>
    {[0, 1, 2, 3, 4].map((i) => <path key={i} d={`M${40 + i * 30} ${760 + i * 70}h250`} stroke={F.hell} strokeWidth={16} strokeLinecap="round" />)}
    <Figur x={620} y={900} w={-14} g={2.7} />
    {[0, 1, 2, 3].map((i) => <Eingang key={i} t={0} x={150 + i * 260} y={1430} g={1.5} />)}
  </g>
);
