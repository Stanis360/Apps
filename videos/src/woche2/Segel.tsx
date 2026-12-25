import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Schild} from '../teile';
import {Haken, Kreuz} from '../zeichen';
import zeiten from '../segel-zeiten.json';
import {LINIE, Ort, Titel} from './hilfen';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const ALL = '#0E1330';
const SONNE = '#FFC94A';
const FOLIE = '#A9E4F5';

const Sterne = () => <g>{Array.from({length: 60}, (_, i) => <circle key={i} cx={(i * 397) % 1080} cy={(i * 653) % 1920} r={2 + (i % 4)} fill={F.hell} opacity={0.35 + (i % 3) * 0.2} />)}</g>;
export const Sonne = ({t, x, y, r}: {t: number; x: number; y: number; r: number}) => (
  <g transform={`translate(${x} ${y})`}><circle r={r * (1.45 + 0.04 * Math.sin(t * 3))} fill={SONNE} opacity={0.14} /><circle r={r * 1.2} fill={SONNE} opacity={0.25} /><circle r={r} fill={SONNE} /><circle r={r * 0.78} fill="#FFE08A" /></g>
);
/** Sechseckiges Sonnensegel. */
export const Folie = ({x, y, g = 1, w = 0}: {x: number; y: number; g?: number; w?: number}) => (
  <Ort x={x} y={y} g={g} w={w}><path d="M0 -100L87 -50V50L0 100L-87 50V-50Z" fill={FOLIE} {...LINIE} /><path d="M0 -100V100M-87 -50L87 50M87 -50L-87 50" stroke="#4C9DB8" strokeWidth={6} /><circle r={20} fill={F.gelb} {...LINIE} strokeWidth={6} /></Ort>
);
/** Werfer: Schienenkanone auf einem Sockel, Fuß bei x/y, w ist die Neigung nach rechts. */
const Werfer = ({x, y, g = 1, w = 0, an = 1, dreh = 0}: {x: number; y: number; g?: number; w?: number; an?: number; dreh?: number}) => (
  <g transform={`translate(${x} ${y}) rotate(${dreh}) scale(${g * an})`} {...LINIE}>
    <path d="M-110 0L-70 -90H70L110 0Z" fill="#5B636A" />
    <g transform={`translate(0 -100) rotate(${w})`}><rect x={-58} y={-270} width={34} height={280} rx={10} fill={F.hell} /><rect x={24} y={-270} width={34} height={280} rx={10} fill={F.hell} />{[-60, -130, -200].map((q) => <rect key={q} x={-66} y={q} width={132} height={24} rx={8} fill="#3FB4D6" />)}</g>
    <circle cy={-95} r={46} fill={F.gelb} />
  </g>
);
const Planet = ({y = 2380, r = 1180}: {y?: number; r?: number}) => <g><circle cx={540} cy={y} r={r} fill="#4E8D7C" {...LINIE} strokeWidth={10} /><circle cx={540} cy={y} r={r - 70} fill="#3F7768" /></g>;

const g = s.segel[0].von;
const re = s.rechnung;
const bo = s.boden;
const po = s.pol[0].von;
const plopps = [0.3, 0.9, 1.5, g + 1, g + 2.8, re[0].von + 1.2, re[1].von + 4.6, bo[0].von + 1.4, bo[1].von + 1.5, bo[1].von + 3.2, po + 2.2, po + 3];

export const SegelReel = () => (
  <ReelRahmen name="segel" spiel="Dyson Sphere Program" szenen={szenen} grund={ALL} plopps={plopps} untertitelY={1430}>
    {(t) => {
      const hell = {farbe: F.hell, farbe2: SONNE};
      if (t < g - 0.1) {
        return (
          <g><Sterne /><Titel a="Der schießt" b="Kraftwerke!" gr={136} {...hell} /><Sonne t={t} x={870} y={610} r={120} /><Planet />
            {[0, 1, 2, 3].map((i) => { const u = (t - 0.2 - i * 0.6) / 1.1; return u > 0 && u < 1 ? <Folie key={i} x={395 + 420 * u} y={890 - 260 * u} g={0.75 - 0.5 * u} w={u * 300} /> : null; })}
            <Werfer x={270} y={1240} g={1.15} w={45} />
          </g>
        );
      }
      if (t < re[0].von - 0.1) {
        const rest = weg(t, g + 2.8, g + 4.3, 1, 0, (n) => n);
        return (
          <g><Sterne /><Titel a="1 Sonnensegel" gr={124} {...hell} />
            <Folie x={540} y={600 + 14 * Math.sin(t * 2)} g={2.1 * plopp(t, g)} w={8 * Math.sin(t)} />
            <Text x={540} y={1010} gr={190} farbe={SONNE} an={weg(t, g + 1, g + 1.3)}>36 kW</Text>
            <Ort x={540} y={1190} g={plopp(t, g + 2.8)}><rect x={-400} y={-70} width={800} height={140} rx={70} fill={F.tinte} stroke={F.hell} strokeWidth={8} /><rect x={-384} y={-54} width={768 * (0.25 + 0.75 * rest)} height={108} rx={54} fill={FOLIE} /><Text x={0} y={26} gr={76} farbe={rest > 0.6 ? F.tinte : F.hell}>1,5 Stunden</Text></Ort>
          </g>
        );
      }
      if (t < bo[0].von - 0.1) {
        const viele = t > re[1].von - 0.1;
        const n = viele ? weg(t, re[1].von + 0.3, re[1].von + 3.6, 20, 1800, rund) : 20 * weg(t, re[0].von + 0.4, re[0].von + 1.6, 0, 1, rund);
        const zeige = viele ? Math.round(20 + 220 * ((n - 20) / 1780)) : Math.round(n);
        const mw = t > re[1].von + 4.5;
        return (
          <g><Sterne />
            <Text x={540} y={250} gr={mw ? 170 : 150} farbe={mw ? SONNE : F.hell}>{mw ? '64,8 MW' : `${Math.round(n)} Segel`}</Text><Text x={540} y={345} gr={70} dick={600} farbe={F.hell}>{mw ? 'aus einem Werfer' : viele ? 'gleichzeitig' : 'pro Minute'}</Text>
            {[0, 1].map((h) => <g key={h}>{h ? <Sonne t={t} x={540} y={850} r={165} /> : null}{Array.from({length: zeige}, (_, i) => { const w = i * 2.39996 + t * 0.5; const bahn = 330 + ((i * 7) % 11) * 15; const vorn = Math.sin(w) > 0; return vorn === Boolean(h) ? <path key={i} d="M0 -13L11 -6V6L0 13L-11 6V-6Z" fill={FOLIE} stroke={F.tinte} strokeWidth={2.5} transform={`translate(540 850) rotate(-18) translate(${Math.cos(w) * bahn} ${Math.sin(w) * bahn * 0.42})`} /> : null; })}</g>)}
            <Text x={540} y={1290} gr={54} dick={600} farbe={F.hell} an={mw ? weg(t, re[1].von + 4.9, re[1].von + 5.2) : 0}>1800 × 36 kW</Text>
          </g>
        );
      }
      if (t < po - 0.1) {
        const b = bo[1].von;
        return (
          <g><Sterne /><Titel a="Unten fangen:" b="Strahlenempfänger" gr={98} {...hell} an={weg(t, bo[0].von + 1.2, bo[0].von + 1.5)} /><Sonne t={t} x={190} y={570} r={100} /><Planet />
            <path d="M250 640L560 1000L700 900Z" fill={SONNE} opacity={0.35 + 0.15 * Math.sin(t * 9)} />
            <Ort x={620} y={1235} g={plopp(t, bo[0].von + 0.3)}><path d="M-40 0L-20 -170H20L40 0Z" fill="#5B636A" {...LINIE} /><g transform="translate(0 -210) rotate(-40)"><path d="M-170 -60A170 150 0 0 0 170 -60Z" fill={F.hell} {...LINIE} /><path d="M0 -60V-150" {...LINIE} /><circle cy={-160} r={24} fill={F.rot} {...LINIE} /></g></Ort>
            <Ort x={910} y={850} g={plopp(t, b + 0.2)}><rect x={-80} y={-290} width={160} height={580} rx={40} fill={F.tinte} stroke={F.hell} strokeWidth={8} />{(() => { const h = 556 * weg(t, b + 0.6, b + 1.7, 1, 0.3, rund); return <rect x={-68} y={278 - h} width={136} height={h} rx={30} fill={SONNE} />; })()}<Text x={0} y={-320} gr={90} farbe={SONNE}>{`${Math.round(100 * weg(t, b + 0.6, b + 1.7, 1, 0.3, rund))} %`}</Text></Ort>
            <Schild t={t} x={320} y={1290} text="Forschung: mehr!" ab={b + 3.2} gr={62} farbe={F.gruen} />
          </g>
        );
      }
      if (t < s.ende[0].von - 0.1) {
        const w = weg(t, po, po + 3.6, 180, 0, (n) => n);
        const seite = Math.cos((w * Math.PI) / 180);
        const hinten = Math.sin((w * Math.PI) / 180) < 0;
        const aequator = <Werfer x={620 + seite * 300} y={920} g={0.42} dreh={90 * seite} />;
        return (
          <g><Sterne /><Titel a="Bester Platz:" b="am Pol!" gr={130} {...hell} an={weg(t, po + 2, po + 2.3)} /><Sonne t={t} x={60} y={900} r={130} />
            {hinten ? aequator : null}
            <circle cx={620} cy={900} r={300} fill="#4E8D7C" {...LINIE} strokeWidth={10} /><path d="M620 605A295 295 0 0 1 620 1195Z" fill={ALL} opacity={0.55} />
            <path d="M330 900Q620 990 910 900" fill="none" stroke="#7FC4B0" strokeWidth={8} strokeDasharray="22 18" />
            {hinten ? null : aequator}
            <Werfer x={620} y={608} g={0.55 * plopp(t, po + 2.1)} w={-52} />
            {t > po + 3 ? [0, 1, 2].map((i) => { const u = ((t - po) * 0.8 + i / 3) % 1; return <Folie key={i} x={480 - 350 * u} y={470 + 310 * u} g={0.3} w={u * 200} />; }) : null}
            <Haken x={850} y={530} g={56} an={plopp(t, po + 3)} /><Kreuz x={620} y={1290} g={36} an={plopp(t, po + 3.6)} /><Text x={680} y={1310} gr={52} farbe={F.hell} anker="start" an={weg(t, po + 3.6, po + 3.9)}>Äquator: Nacht</Text>
          </g>
        );
      }
      const e = s.ende[0].von;
      return (
        <g><Sterne /><Titel a="So fängt" b="deine Sphäre an" gr={120} {...hell} />
          <Sonne t={t} x={540} y={860} r={170} />
          {Array.from({length: 54}, (_, i) => { const z = i / 53; const y = -1 + 2 * z; const r = Math.sqrt(Math.max(0, 1 - y * y)); const w = i * 2.39996 + t * 0.4; const v = Math.sin(w) * r; return z > 1 - weg(t, e, e + 1.5) * 0.95 ? <Folie key={i} x={540 + Math.cos(w) * r * 370} y={860 + y * 370} g={0.3 + 0.13 * v} /> : null; })}
        </g>
      );
    }}
  </ReelRahmen>
);

export const SegelBild = () => (
  <g>
    <rect width={1080} height={1920} fill={ALL} /><Sterne />
    <Text x={540} y={400} gr={230} farbe={SONNE}>65 MW</Text><Text x={540} y={550} gr={104} farbe={F.hell}>aus einem Werfer</Text>
    <Sonne t={0} x={850} y={840} r={150} /><Planet y={2480} /><Werfer x={270} y={1350} g={1.4} w={45} />
    {[0.1, 0.45, 0.75].map((u) => <Folie key={u} x={450 + 360 * u} y={990 - 190 * u} g={0.9 - 0.65 * u} w={u * 200} />)}
  </g>
);
