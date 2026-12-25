import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Schild} from '../teile';
import {Haken, Kreuz, Pfeil} from '../zeichen';
import zeiten from '../pumpe-zeiten.json';
import {LINIE, Ort, Titel} from './hilfen';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const HIMMEL = '#D5E9EF';
const WASSER = '#2F9CC4';
const FUSS = 1235;
/** Höhe in Metern als y im Bild. */
const hoch = (m: number) => FUSS - m * 15;

const Pumpe = ({t, m, an = 1, x = 540}: {t: number; m: number; an?: number; x?: number}) => (
  <Ort x={x} y={hoch(m) - 32} g={an}>
    <rect x={-80} y={-38} width={160} height={76} rx={18} fill={F.gelb} {...LINIE} />
    <g transform={`rotate(${t * 320})`}><circle r={27} fill={F.hell} {...LINIE} strokeWidth={6} /><path d="M0 -22V22M-22 0H22" stroke={F.tinte} strokeWidth={7} /></g>
  </Ort>
);

/** Turm im Querschnitt mit Höhenskala, stand ist die Wasserhöhe in Metern. */
const Turm = ({t, stand}: {t: number; stand: number}) => (
  <g>
    <rect x={300} y={hoch(54)} width={560} height={FUSS - hoch(54)} fill="#F7F3E8" {...LINIE} />
    {[10, 20, 30, 40, 50].map((m) => (
      <g key={m}><path d={`M300 ${hoch(m)}H480M600 ${hoch(m)}H860`} stroke="#B9B2A2" strokeWidth={10} /><path d={`M225 ${hoch(m)}H285`} stroke={F.tinte} strokeWidth={8} /><Text x={205} y={hoch(m) + 18} gr={54} anker="end">{`${m} m`}</Text></g>
    ))}
    <path d={`M540 ${FUSS + 40}V${hoch(52)}`} stroke={F.tinte} strokeWidth={84} /><path d={`M540 ${FUSS + 40}V${hoch(52)}`} stroke="#E4EDF0" strokeWidth={66} />
    <path d={`M540 ${FUSS + 40}V${hoch(stand)}`} stroke={WASSER} strokeWidth={66} />
    <ellipse cx={540} cy={hoch(stand) + Math.sin(t * 5) * 3} rx={33} ry={10} fill="#8FD3EA" />
    <path d={`M0 ${FUSS + 14}C180 ${FUSS - 6 + Math.sin(t * 2) * 6} 360 ${FUSS + 34} 540 ${FUSS + 14}S900 ${FUSS - 6} 1080 ${FUSS + 14}V1920H0Z`} fill={WASSER} stroke={F.tinte} strokeWidth={8} />
  </g>
);

const p = s.pumpe[0].von;
const fa = s.falsch[0].von;
const ri = s.richtig;
const q = s.quer[0].von;
const plopps = [0.5, 0.8, s.zehn[0].von + 1.9, p + 0.3, p + 1.6, fa + 0.2, fa + 2.4, ri[0].von + 0.9, ri[0].von + 2.8, ri[1].von + 0.2, ri[1].von + 1.4, q + 1.2];

export const PumpeReel = () => (
  <ReelRahmen name="pumpe" spiel="Satisfactory" szenen={szenen} grund={HIMMEL} plopps={plopps} untertitelY={1430}>
    {(t) => {
      const z = s.zehn[0].von;
      if (t >= s.ende[0].von - 0.1) {
        const e = s.ende[0].von;
        return (
          <g>
            <Titel a="Wie hoch" b="ist deiner?" gr={140} farbe2={WASSER} />
            <path d="M0 1240H1080V1920H0Z" fill="#7FA66B" {...LINIE} />
            {[[150, 420], [370, 640], [610, 780], [850, 540]].map(([x, h], i) => { const k = 0.86 * h * weg(t, e + i * 0.12, e + 0.6 + i * 0.12, 0, 1, rund); return <g key={x}><rect x={x - 85} y={1240 - k} width={170} height={k} fill={[F.gelb, F.blau, F.rot, F.lila][i]} {...LINIE} /><path d={`M${x} 1240V${1240 - k}`} stroke={WASSER} strokeWidth={30} />{k > h * 0.82 ? [0, 1, 2, 3, 4, 5].map((n) => { const u = (t * 1.3 + n / 6) % 1; return <circle key={n} cx={x + (n % 2 ? 1 : -1) * u * 60} cy={1240 - h * 0.86 - 60 * Math.sin(u * 3.1)} r={12} fill={WASSER} />; }) : null}</g>; })}
          </g>
        );
      }
      if (t >= q - 0.1) {
        return (
          <g>
            <Titel a="Quer ist egal," b="nur hoch zählt" gr={118} farbe2={WASSER} />
            <path d="M0 1240H1080V1920H0Z" fill="#7FA66B" {...LINIE} />
            <path d="M80 1120H900V620" fill="none" stroke={F.tinte} strokeWidth={84} strokeLinejoin="round" /><path d="M80 1120H900V620" fill="none" stroke="#E4EDF0" strokeWidth={66} strokeLinejoin="round" />
            <path d="M80 1120H900V620" fill="none" stroke={WASSER} strokeWidth={66} strokeLinejoin="round" strokeDasharray={`${1320 * weg(t, q, q + 1.6, 0, 1, rund)} 2000`} />
            <Pfeil x1={150} y1={1000} x2={780} y2={1000} an={weg(t, q + 0.2, q + 0.8)} farbe={F.grau} /><Text x={465} y={950} gr={76} farbe="#5B636A" an={weg(t, q + 0.3, q + 0.6)}>zählt nicht</Text>
            <Pfeil x1={760} y1={920} x2={760} y2={620} an={weg(t, q + 1.1, q + 1.5)} /><Text x={715} y={770} gr={76} farbe={F.rot} anker="end" an={weg(t, q + 1.2, q + 1.5)}>zählt!</Text>
          </g>
        );
      }
      const stand = t < z - 0.1 ? weg(t, 0.8, 2, 0, 20, rund)
        : t < p - 0.1 ? weg(t, z + 0.4, z + 2, 0, 10, rund)
        : t < fa - 0.1 ? weg(t, p + 0.6, p + 1.8, 10, 20, rund)
        : t < ri[0].von - 0.1 ? 20
        : t < ri[1].von + 0.3 ? weg(t, ri[0].von + 1.6, ri[0].von + 3.2, 10, 30, rund)
        : weg(t, ri[1].von + 0.4, ri[1].von + 1.5, 30, 50, rund);
      const doppelt = t < z - 0.1 || (t >= fa - 0.1 && t < ri[0].von - 0.1);
      const kopf = t < z - 0.1 ? ['2 Pumpen,', 'kein Wasser?'] : t < p - 0.1 ? ['Extraktor:', '10 Meter'] : t < fa - 0.1 ? ['Pumpe Mk.1:', '+20 Meter'] : t < ri[0].von - 0.1 ? ['20 + 20 =', '20!'] : ['So geht es:', t > ri[1].von + 1.3 ? '50 Meter' : '30 Meter'];
      return (
        <g>
          <Turm t={t} stand={stand} />
          <rect width={1080} height={hoch(54) - 10} fill={HIMMEL} />
          <g transform="translate(0 -60)"><Titel a={kopf[0]} b={kopf[1]} gr={112} farbe2={t < z || (t > fa - 0.1 && t < ri[0].von - 0.1) ? F.rot : WASSER} /></g>
          {doppelt ? <g><Pumpe t={t} m={1} an={plopp(t, t < z ? 0.4 : fa - 0.1)} /><Pumpe t={t} m={6.5} an={plopp(t, t < z ? 0.7 : fa + 0.2)} /></g> : null}
          {t < z - 0.1 ? <Text x={730} y={hoch(38)} gr={190} farbe={F.rot} an={weg(t, 2.2, 2.6)}>?</Text> : null}
          {t >= z - 0.1 && t < p - 0.1 ? <Schild t={t} x={730} y={hoch(14)} text="Schluss!" ab={z + 2.4} gr={64} farbe={F.rot} /> : null}
          {t >= p - 0.1 && t < fa - 0.1 ? <g><Pumpe t={t} m={1} an={plopp(t, p + 0.2)} /><Pfeil x1={680} y1={hoch(2)} x2={680} y2={hoch(20)} an={weg(t, p + 1.6, p + 2.2)} /><Text x={715} y={hoch(15.5)} gr={56} anker="start" farbe={F.rot} an={weg(t, p + 2.6, p + 2.9)}>ab</Text><Text x={715} y={hoch(15.5) + 54} gr={56} anker="start" farbe={F.rot} an={weg(t, p + 2.6, p + 2.9)}>hier</Text></g> : null}
          {t >= fa - 0.1 && t < ri[0].von - 0.1 ? <g><path d={`M300 ${hoch(40)}H860`} stroke={F.rot} strokeWidth={10} strokeDasharray="26 20" /><Kreuz x={735} y={hoch(40) + 5} g={56} an={plopp(t, fa + 2.4)} /></g> : null}
          {t >= ri[0].von - 0.1 ? (
            <g>
              <Pumpe t={t} m={10} an={plopp(t, ri[0].von + 0.8)} /><Pumpe t={t} m={30} an={plopp(t, ri[1].von)} />
              <Pfeil x1={690} y1={hoch(11)} x2={690} y2={hoch(29)} an={weg(t, ri[0].von + 2, ri[0].von + 2.8)} farbe={WASSER} /><Text x={725} y={hoch(13.5)} gr={62} anker="start" farbe={WASSER} an={weg(t, ri[0].von + 2.4, ri[0].von + 2.8)}>+20</Text>
              <Pfeil x1={690} y1={hoch(31)} x2={690} y2={hoch(49)} an={weg(t, ri[1].von + 0.6, ri[1].von + 1.3)} farbe={WASSER} /><Text x={725} y={hoch(33.5)} gr={62} anker="start" farbe={WASSER} an={weg(t, ri[1].von + 0.9, ri[1].von + 1.3)}>+20</Text>
              <Haken x={950} y={hoch(50)} g={62} an={plopp(t, ri[1].von + 1.4)} />
            </g>
          ) : null}
        </g>
      );
    }}
  </ReelRahmen>
);

export const PumpeBild = () => (
  <g>
    <rect width={1080} height={1920} fill={HIMMEL} />
    <g transform="translate(0 130)"><Turm t={1} stand={20} /><Pumpe t={0} m={1} /><Pumpe t={0} m={6.5} /></g>
    <rect width={1080} height={655} fill={HIMMEL} />
    <Text x={540} y={360} gr={190}>20 + 20</Text><Text x={540} y={570} gr={220} farbe={F.rot}>= 20 m?</Text>
  </g>
);
