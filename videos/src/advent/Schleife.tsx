import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Maschine, Schild, type Ware} from '../teile';
import {Haken, Kreuz, Pfeil} from '../zeichen';
import zeiten from '../schleife-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const NACHT = '#2A1B3F';
const GLUT = '#FF6A8B';
const LINIE = {stroke: F.tinte, strokeWidth: 8, strokeLinejoin: 'round' as const, strokeLinecap: 'round' as const};
const ACHT = 'M0 0C45 -75 130 -80 130 0S45 75 0 0S-130 -80 -130 0S-45 75 0 0Z';

/** Somersloop, eigene Zeichnung: eine verdrehte Schleife mit laufendem Licht. g ist die Breite. */
export const Loop = ({t, x, y, g = 200, an = 1}: {t: number; x: number; y: number; g?: number; an?: number}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) rotate(${Math.sin(t * 1.6) * 8}) scale(${(g / 290) * an})`} fill="none" strokeLinecap="round">
      <ellipse rx={175} ry={105} fill={GLUT} opacity={0.16 + 0.05 * Math.sin(t * 4)} />
      <path d={ACHT} stroke={F.tinte} strokeWidth={54} />
      <path d={ACHT} stroke="#C23B63" strokeWidth={38} />
      <path d={ACHT} stroke="#FFD0DB" strokeWidth={11} strokeDasharray="70 90" strokeDashoffset={-t * 160} />
    </g>
  );

const Buehne = ({t}: {t: number}) => (
  <g>
    <path d="M540 -100L-150 1500H1230Z" fill="#3B2858" opacity={0.75} />
    <path d="M0 1380H1080V1920H0Z" fill="#1C122B" />
    {[0, 1, 2, 3, 4, 5, 6, 7].map((i) => <circle key={i} cx={80 + i * 133} cy={150 + ((i * 397) % 1100)} r={4 + 3 * Math.sin(t * 3 + i)} fill="#FFD0DB" opacity={0.5} />)}
  </g>
);

const Huegel = ({t, ab, n = 3}: {t: number; ab: number; n?: number}) => (
  <g>
    <circle cx={860} cy={430} r={85} fill="#F6E7C8" />
    <path d="M0 900L180 620L330 830L560 500L800 860L930 700L1080 880V1920H0Z" fill="#4B3A6B" {...LINIE} />
    <path d="M0 1100C200 960 380 1140 600 1020S920 990 1080 1090V1920H0Z" fill="#35604F" {...LINIE} />
    <path d="M0 1310C300 1220 640 1350 1080 1260V1920H0Z" fill="#264A3D" />
    {([[250, 960, 190], [560, 590, 170], [850, 1150, 240], [150, 1280, 170], [930, 780, 140]] as const).slice(0, n).map(([x, y, g], i) => <Loop key={x} t={t + i} x={x} y={y} g={g} an={plopp(t, ab + i * 0.45)} />)}
  </g>
);

/** Steckplätze eines Gebäudes, gefüllt ab dem jeweiligen Zeitpunkt. */
const Plaetze = ({t, x, y, n, ab, g = 100}: {t: number; x: number; y: number; n: number; ab: number; g?: number}) => (
  <g>{Array.from({length: n}, (_, i) => {
    const cx = x + (i - (n - 1) / 2) * g * 1.12;
    const p = weg(t, ab + i * 0.18, ab + i * 0.18 + 0.4, 0, 1, rund);
    return <g key={i}><rect x={cx - g / 2} y={y - g / 2} width={g} height={g} rx={g * 0.18} fill="#1C122B" stroke={GLUT} strokeWidth={6} strokeDasharray={p < 1 ? '14 10' : undefined} />{p > 0 ? <Loop t={t} x={cx} y={y - (1 - p) * 220} g={g * 0.82} /> : null}</g>;
  })}</g>
);

const w = s.wirkung;
const drin = w[0].von + 1.1;
const Verstaerkt = ({t}: {t: number}) => {
  const an = t > drin + 0.5;
  const strom = weg(t, w[1].von + 0.2, w[1].von + 1.2, 4, 16, rund);
  return (
    <g>
      <Text x={540} y={230} gr={104} farbe={F.hell}>{an ? 'Gleich viel rein,' : 'Konstruktor'}</Text>
      {an ? <Text x={540} y={345} gr={104} farbe={GLUT} an={weg(t, drin + 0.5, drin + 0.8)}>doppelt raus!</Text> : null}
      <Band t={t} p={[[-40, 800], [400, 800]]} ware="kupferbarren" rate={30} fluss={-9} dicke={96} teil={72} />
      <Band t={t} p={[[680, 700], [1120, 700]]} ware="draht" rate={60} voll={90} fluss={-9} dicke={90} teil={66} />
      {an ? <Band t={t} p={[[680, 900], [1120, 900]]} ware="draht" rate={60} voll={90} ab={drin + 0.5} dicke={90} teil={66} /> : null}
      <Maschine t={t} x={540} y={800} b={420} h={380} art="konstruktor" name="Konstruktor" ware="draht" laeuft={0} />
      <Plaetze t={t} x={540} y={510} n={1} ab={drin} g={150} />
      <Schild t={t} x={190} y={655} text="15 rein" gr={62} /><Schild t={t} x={900} y={585} text={an ? '60 raus' : '30 raus'} ab={an ? drin + 0.5 : -9} gr={66} farbe={an ? F.rot : F.tinte} />
      {t > w[1].von - 0.1 ? (
        <g transform="translate(120 1130)">
          <Text x={0} y={-10} gr={58} farbe={F.hell} anker="start">Strom</Text><Text x={840} y={-10} gr={78} farbe={F.gelb} anker="end">{`${Math.round(strom)} MW`}</Text>
          <rect y={20} width={840} height={78} rx={39} fill={F.hell} {...LINIE} strokeWidth={7} /><rect x={8} y={28} width={(824 * strom) / 16} height={62} rx={31} fill={F.gelb} />
          {[1, 2, 3].map((i) => <path key={i} d={`M${8 + i * 206} 28V90`} stroke={F.tinte} strokeWidth={5} opacity={0.5} />)}
        </g>
      ) : null}
    </g>
  );
};

const q = s.trick;
const KETTE: {name: string; ware: Ware}[] = [{name: 'Schrauben', ware: 'schraube'}, {name: 'Verst. Platte', ware: 'verstaerkt'}, {name: 'Mod. Rahmen', ware: 'rahmen'}];
const Kette = ({t}: {t: number}) => {
  const richtig = q[0].von + 2.7;
  const doppelt = q[1].von + 0.5;
  const wo = weg(t, richtig, richtig + 0.7, 0, 1, rund);
  const falsch = t < richtig;
  return (
    <g>
      <Text x={540} y={210} gr={104} farbe={F.hell}>{t < q[1].von ? 'Wohin damit?' : 'Alles zählt'}</Text>
      {t < q[1].von ? null : <Text x={540} y={325} gr={110} farbe={GLUT} an={weg(t, q[1].von, q[1].von + 0.3)}>doppelt!</Text>}
      <Band t={t} p={[[330, 480], [330, 1290]]} dicke={90} />
      {KETTE.map((k, i) => {
        const y = 500 + i * 330;
        return (
          <g key={k.name}>
            <Maschine t={t} x={330} y={y} b={380} h={230} art={i ? 'fabrikator' : 'konstruktor'} name={k.name} ware={k.ware} laeuft={0} />
            {t > doppelt + (2 - i) * 0.5 ? <Schild t={t} x={820} y={y} text="× 2" ab={doppelt + (2 - i) * 0.5} gr={110} farbe={i === 2 ? F.rot : '#6B4A8F'} /> : null}
          </g>
        );
      })}
      {t < doppelt ? [0, 1].map((i) => <Loop key={i} t={t + i} x={635 + i * 185} y={500 + wo * 660 - Math.sin(wo * Math.PI) * 60} g={175} an={plopp(t, q[0].von + 0.6 + i * 0.15)} />) : null}
      <Kreuz x={985} y={500} g={50} an={falsch ? plopp(t, q[0].von + 1.9) : 0} />
      <Haken x={985} y={1160} g={58} an={!falsch && t < doppelt ? plopp(t, richtig + 0.8) : 0} />
    </g>
  );
};

const plopps = [1.2, ...[0, 0.45, 0.9].map((d) => s.ding[1].von + d), s.mam[0].von + 1.2, drin + 0.4, w[1].von + 0.3, ...[0, 0.9, 1.8].map((d) => s.zahl[0].von + d), q[0].von + 1.9, q[0].von + 3.5, ...[0, 0.5, 1].map((d) => q[1].von + 0.5 + d)];

export const SchleifeReel = () => (
  <ReelRahmen name="schleife" szenen={szenen} grund={NACHT} plopps={plopps} untertitelY={1430}>
    {(t) => {
      const suche = (t > s.ding[1].von - 0.1 && t < s.mam[0].von - 0.1) || t > s.ende[0].von - 0.1;
      return (
        <g>
          {suche ? null : <Buehne t={t} />}
          {t < s.ding[0].von - 0.1 ? (
            <g>
              <Text x={540} y={250} gr={130} farbe={F.hell}>Verdopple</Text><Text x={540} y={385} gr={130} farbe={GLUT}>deine Fabrik</Text>
              <Loop t={t} x={540} y={700} g={420} />
              {[0, 1].map((k) => {
                const p = weg(t, 1.1, 1.8, 0, 1, rund);
                return <g key={k}>{[0, 1, 2, 3, 4, 5].map((i) => <Ding key={i} art="verstaerkt" x={540 + (k ? 1 : -1) * p * 260 + ((i % 3) - 1) * 120} y={1240 - Math.floor(i / 3) * 120} g={100} />)}</g>;
              })}
            </g>
          ) : t < s.ding[1].von - 0.1 ? (
            <g><Loop t={t} x={540} y={720} g={760} /><Text x={540} y={1190} gr={150} farbe={F.hell}>Somersloop</Text></g>
          ) : t < s.mam[0].von - 0.1 ? (
            <g><Huegel t={t} ab={s.ding[1].von} /><Text x={390} y={250} gr={104} farbe={F.hell}>Gut versteckt</Text></g>
          ) : t < w[0].von - 0.1 ? (
            <g>
              <Text x={540} y={250} gr={110} farbe={F.hell}>Erst forschen</Text>
              <g transform="translate(540 660)">
                <rect x={-400} y={-290} width={800} height={500} rx={44} fill={F.hell} {...LINIE} /><rect x={-355} y={-245} width={710} height={410} rx={24} fill="#1C122B" />
                <Text x={0} y={-160} gr={64} farbe={GLUT}>MAM</Text><Loop t={t} x={0} y={10} g={300} an={plopp(t, s.mam[0].von + 0.3)} />
                <path d="M-90 210V300H90V210" fill={F.grau} {...LINIE} />
              </g>
              <Pfeil x1={540} y1={985} x2={540} y2={1080} an={weg(t, s.mam[0].von + 1, s.mam[0].von + 1.3)} farbe={GLUT} />
              <Schild t={t} x={540} y={1190} text="Produktionsverstärker" ab={s.mam[0].von + 1.2} gr={76} farbe="#C23B63" />
            </g>
          ) : t < s.zahl[0].von - 0.1 ? <Verstaerkt t={t} />
            : t < q[0].von - 0.1 ? (
              <g>
                <Text x={540} y={220} gr={110} farbe={F.hell}>Wie viele Stück?</Text>
                {([['Konstruktor', 'konstruktor', 1], ['Fabrikator', 'fabrikator', 2], ['Manufaktor', 'manufaktor', 4]] as const).map(([n, art, z], i) => {
                  const ab = s.zahl[0].von + [0, 0.1, 1.3][i];
                  return (
                    <g key={n} transform={`translate(0 ${480 + i * 330})`}>
                      <rect x={60} y={-140} width={960} height={280} rx={36} fill="#4B3570" opacity={weg(t, ab, ab + 0.3)} />
                      <Maschine t={t} x={245} y={0} b={300} h={210} art={art} name={n} ware={(['draht', 'rotor', 'rahmen'] as const)[i]} ab={ab} laeuft={ab + 0.3} />
                      {t > ab ? <Plaetze t={t} x={705} y={0} n={z} ab={ab + 0.3} g={118} /> : null}
                    </g>
                  );
                })}
              </g>
            ) : t < s.ende[0].von - 0.1 ? <Kette t={t} /> : (
              <g><Huegel t={t} ab={s.ende[0].von - 0.1} n={5} /><Text x={540} y={250} gr={190} farbe={F.gelb}>? von 106</Text></g>
            )}
        </g>
      );
    }}
  </ReelRahmen>
);

export const SchleifeBild = () => (
  <g>
    <rect width={1080} height={1920} fill={NACHT} /><Buehne t={1} />
    <Text x={540} y={370} gr={250} farbe={F.hell}>× 2</Text>
    <Text x={540} y={530} gr={120} farbe={GLUT}>ohne mehr Erz</Text>
    <Loop t={1} x={540} y={900} g={820} />
    <Maschine t={9} x={540} y={1330} b={440} h={330} art="konstruktor" name="Konstruktor" ware="draht" />
  </g>
);
