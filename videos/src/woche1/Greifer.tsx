import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Maschine} from '../teile';
import {Haken, Kreuz} from '../zeichen';
import {ALL, CYAN, Weltraum} from './Wuerfel';
import zeiten from '../greifer-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const FELD = 165;
const WAND = 790; // linke Kante der Maschine
const FARBEN = [F.gruen, F.gelb, F.rot];
const plopps = [s.zahlen[0].von, s.zahlen[1].von, s.zahlen[2].von, s.folge[1].von + 0.5, s.nah[0].von + 1.2, s.zwei[1].von, s.ende[0].von + 0.4, s.ende[0].von + 1.6, s.ende[1].von];

/** Greifarm vom Band (Abstand in Feldern) zur Maschine. rate = Teile pro Sekunde. */
const Arm = ({t, y, felder, rate, farbe}: {t: number; y: number; felder: number; rate: number; farbe: string}) => {
  const p = (((t * rate) % 1) + 1) % 1;
  const hin = p < 0.5;
  const weite = felder * FELD;
  const x = WAND - weite * (1 - (hin ? rund(p * 2) : 1 - rund(p * 2 - 1)));
  return (
    <g>
      <path d={`M${WAND - weite} ${y}H${WAND}`} stroke={F.hell} strokeWidth={10} opacity={0.35} strokeDasharray="4 22" strokeLinecap="round" />
      <path d={`M${WAND} ${y}L${(WAND + x) / 2} ${y - 46}L${x} ${y}`} fill="none" stroke={F.tinte} strokeWidth={34} strokeLinejoin="round" strokeLinecap="round" />
      <path d={`M${WAND} ${y}L${(WAND + x) / 2} ${y - 46}L${x} ${y}`} fill="none" stroke={farbe} strokeWidth={20} strokeLinejoin="round" strokeLinecap="round" />
      {hin ? <Ding art="erz" x={x} y={y + 22} g={56} /> : null}
      <path d={`M${x - 24} ${y + 24}L${x - 14} ${y - 4}H${x + 14}L${x + 24} ${y + 24}`} fill="none" stroke={F.tinte} strokeWidth={11} strokeLinecap="round" strokeLinejoin="round" />
    </g>
  );
};
const Felder = ({y, n, an = 1}: {y: number; n: number; an?: number}) => (
  <g opacity={an}>{Array.from({length: n}, (_, i) => <rect key={i} x={WAND - (i + 1) * FELD + 6} y={y - FELD / 2 + 6} width={FELD - 12} height={FELD - 12} rx={14} fill="#1B2B55" stroke={CYAN} strokeWidth={4} opacity={0.75} />)}</g>
);

export const Rennen = ({t}: {t: number}) => (
  <g>
    {[1, 2, 3].map((d, i) => {
      const y = 480 + i * 330;
      const rate = 1.5 / d;
      const da = s.zahlen[i].von;
      return (
        <g key={d}>
          <Felder y={y} n={d} />
          <Band t={t} p={[[WAND - d * FELD - 45, y - 140], [WAND - d * FELD - 45, y + 140]]} ware="erz" fluss={-9} dicke={74} teil={48} />
          <Arm t={t} y={y} felder={d} rate={rate} farbe={FARBEN[i]} />
          <rect x={WAND} y={y - 95} width={200} height={190} rx={22} fill={F.hell} stroke={FARBEN[i]} strokeWidth={12} />
          <Text x={WAND + 100} y={y + 42} gr={120}>{Math.floor(t * rate)}</Text>
          <Text x={d === 3 ? 330 : 50} y={d === 3 ? y - 102 : y + 24} anker="start" gr={72} farbe={CYAN} an={weg(t, da, da + 0.35)}>{['1,5 / s', '0,75 / s', '0,5 / s'][i]}</Text>
        </g>
      );
    })}
  </g>
);

const Werk = ({t}: {t: number}) => {
  const nah = weg(t, s.nah[0].von + 0.4, s.nah[0].von + 1.3, 0, 1, rund);
  const zwei = t > s.zwei[0].von - 0.1;
  const d = zwei ? 3 : 3 - 2 * nah;
  const naeher = nah > 0.98 && !zwei;
  const doppelt = zwei && t > s.zwei[0].von + 1.4;
  const kommt = naeher ? '1,5' : doppelt ? '1,0' : '0,5';
  const gut = naeher || doppelt;
  const y = 700;
  const last = gut ? 1 : 0.5;
  // Der Ofen arbeitet eine Sekunde pro Erz und wartet beim langen Arm genauso lange.
  const pause = !gut && (t % 2) > 1;
  return (
    <g>
      <Felder y={y} n={Math.round(d)} an={nah > 0.02 && nah < 0.98 && !zwei ? 0 : 1} />
      {doppelt ? <Felder y={y + 175} n={3} /> : null}
      <Band t={t} p={[[WAND - d * FELD - 45, 430], [WAND - d * FELD - 45, 1010]]} ware="erz" fluss={-9} dicke={80} teil={52} />
      {nah > 0.02 && nah < 0.98 && !zwei ? null : <Arm t={t} y={y} felder={Math.round(d)} rate={1.5 / Math.round(d)} farbe={naeher ? F.gruen : F.rot} />}
      {doppelt ? <Arm t={t + 1} y={y + 175} felder={3} rate={0.5} farbe={F.gelb} /> : null}
      <Maschine t={t} x={WAND + 125} y={doppelt ? y + 87 : y} b={250} h={doppelt ? 370 : 260} art="ofen" name="Schmelzofen" ware="barren" laeuft={pause ? 1e9 : Math.floor(t)} takt={1} />
      <g transform="translate(540 1200)">
        <Text x={-440} y={-40} gr={62} anker="start" farbe={F.hell}>Braucht 1 / Sek.</Text>
        <Text x={440} y={-40} gr={62} anker="end" farbe={gut ? '#7FD08A' : '#FF8A6B'}>{`kommt ${kommt}`}</Text>
        <rect x={-440} y={0} width={880} height={84} rx={42} fill={F.hell} stroke={CYAN} strokeWidth={6} />
        <rect x={-430} y={10} width={860 * last} height={64} rx={32} fill={gut ? F.gruen : F.rot} />
        <Text x={-215} y={58} gr={52} farbe={F.hell}>{`${last * 100} % Leistung`}</Text>
      </g>
      <Haken x={980} y={470} g={62} an={gut ? plopp(t, zwei ? s.zwei[1].bis - 1.2 : s.nah[0].von + 1.4) : 0} />
      <Kreuz x={980} y={470} g={48} an={!gut && !zwei ? plopp(t, s.folge[1].von + 0.5) : 0} />
    </g>
  );
};

const Tabelle = ({t}: {t: number}) => {
  const a = s.ende[0].von;
  const zeile = (y: number, name: string, w: string[], ab: number, farbe: string) => (
    <g opacity={weg(t, ab, ab + 0.3)} transform={`translate(${(1 - weg(t, ab, ab + 0.4)) * 80} 0)`}>
      <rect x={70} y={y - 90} width={940} height={180} rx={34} fill={farbe} stroke={F.hell} strokeWidth={6} />
      <Text x={115} y={y + 28} gr={78} anker="start" farbe={F.hell}>{name}</Text>
      {w.map((x, i) => <Text key={i} x={460 + i * 215} y={y + 30} gr={84} farbe={F.hell}>{x}</Text>)}
    </g>
  );
  return (
    <g>
      <Text x={540} y={450} gr={62} dick={600} farbe={CYAN}>Teile pro Sekunde</Text>
      {[1, 2, 3].map((n, i) => <Text key={n} x={460 + i * 215} y={560} gr={46} dick={600} farbe={F.hell}>{`${n} ${n === 1 ? 'Feld' : 'Felder'}`}</Text>)}
      {zeile(700, 'Mk.1', ['1,5', '0,75', '0,5'], a + 0.3, '#3B4A72')}
      {zeile(920, 'Mk.2', ['3', '1,5', '1'], a + 1.5, '#2F86E8')}
      <Text x={540} y={1190} gr={96} farbe={F.hell} an={weg(t, s.ende[1].von, s.ende[1].von + 0.3)}>Kurze Arme,</Text>
      <Text x={540} y={1300} gr={96} farbe={CYAN} an={weg(t, s.ende[1].von + 0.6, s.ende[1].von + 0.9)}>schnelle Fabrik!</Text>
    </g>
  );
};

export const Greifer = () => (
  <ReelRahmen name="greifer" szenen={szenen} grund={ALL} plopps={plopps} untertitelY={1430}>
    {(t) => {
      const kopf = t < s.regel[0].von ? ['Wer greift', 'am schnellsten?'] : t < s.zahlen[0].von ? ['Dyson Sphere Program', 'Der Abstand zählt'] : t < s.folge[0].von ? ['Gleicher Sortierer,', 'anderer Abstand'] : t < s.nah[0].von ? ['3 Felder Abstand:', 'halbe Leistung'] : t < s.zwei[0].von ? ['Band ran', 'an die Maschine!'] : t < s.ende[0].von ? ['Kein Platz?', 'Nimm zwei!'] : ['Oder aufrüsten:', 'Sortierer Mk.2'];
      return (
        <g>
          <Weltraum t={t} />
          <Text x={540} y={180} gr={74} farbe={F.hell}>{kopf[0]}</Text>
          <Text x={540} y={285} gr={100} farbe={CYAN}>{kopf[1]}</Text>
          {t < s.folge[0].von - 0.1 ? <Rennen t={t} /> : t < s.ende[0].von - 0.1 ? <Werk t={t} /> : <Tabelle t={t} />}
        </g>
      );
    }}
  </ReelRahmen>
);
