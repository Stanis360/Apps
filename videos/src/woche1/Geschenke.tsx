import {random} from 'remotion';
import {F, Text, plopp, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Maschine, type Ware} from '../teile';
import {Haken, Kreuz, Pfeil, Tafel} from '../zeichen';
import zeiten from '../geschenke-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const NACHT = '#234A63';
const BODEN = 1130;

export const Schnee = ({t, n = 70}: {t: number; n?: number}) => (
  <g fill={F.hell} opacity={0.75}>
    {Array.from({length: n}, (_, i) => {
      const y = (random(`y${i}`) * 1960 + t * (60 + random(`v${i}`) * 90)) % 1960;
      return <circle key={i} cx={random(`x${i}`) * 1080 + Math.sin(t + i) * 22} cy={y - 20} r={3 + random(`r${i}`) * 6} />;
    })}
  </g>
);

const LICHT: [number, number][] = [[0, -520], [-70, -400], [60, -380], [-130, -260], [10, -270], [135, -245], [-190, -110], [-60, -125], [75, -115], [195, -105]];
/** Geschenkbaum von der Seite, x/y ist der Fuß. */
export const Baum = ({t, x, y, g = 1, an = true}: {t: number; x: number; y: number; g?: number; an?: boolean}) => {
  const r = {stroke: F.tinte, strokeWidth: 8, strokeLinejoin: 'round' as const};
  const stoss = an ? 1 + 0.025 * Math.max(0, Math.sin(t * 8)) : 1;
  const gruen = an ? '#3F8A55' : '#4A6A62';
  return (
    <g transform={`translate(${x} ${y}) scale(${g * (2 - stoss)} ${g * stoss})`}>
      <rect x={-35} y={-60} width={70} height={60} fill="#8A5A3C" {...r} />
      <path d="M0 -330L230 -60H-230Z" fill={gruen} {...r} />
      <path d="M0 -460L180 -200H-180Z" fill={gruen} {...r} />
      <path d="M0 -580L125 -340H-125Z" fill={gruen} {...r} />
      {LICHT.map(([a, b], i) => (
        <circle key={i} cx={a} cy={b} r={19} {...r} strokeWidth={5} fill={an ? [F.rot, F.gelb, '#5FB3D1'][(i + Math.floor(t * 2.5)) % 3] : F.grau} />
      ))}
      <path d="M0 -650L17 -606L64 -604L27 -575L40 -530L0 -556L-40 -530L-27 -575L-64 -604L-17 -606Z" fill={an ? F.gelb : F.grau} {...r} />
    </g>
  );
};

const KOSTEN: {ware: Ware; zahl: string; wort: string; wert: number; ab: number}[] = [
  {ware: 'geschenk', zahl: '50', wort: 'Geschenke', wert: 50, ab: 1.1},
  {ware: 'zweig', zahl: '100', wort: 'Zweige', wert: 100, ab: 2.1},
  {ware: 'kugelrot', zahl: '30', wort: 'rote Kugeln', wert: 30, ab: 3.1},
  {ware: 'kugelblau', zahl: '30', wort: 'blaue Kugeln', wert: 15, ab: 3.9},
];
const z = {mam: s.mam[0].von - 0.2, kosten: s.kosten[0].von - 0.2, rechnung: s.rechnung[0].von - 0.2, bauen: s.bauen[0].von - 0.2, ende: s.ende[0].von - 0.2};
const plopps = [s.rate[0].von, z.mam + 0.3, ...KOSTEN.map((k) => s.kosten[0].von + k.ab), s.bauen[1].von, s.bauen[1].von + 0.9, z.ende + 0.4];

export const Geschenke = () => (
  <ReelRahmen name="geschenke" szenen={szenen} grund={NACHT} plopps={plopps}>
    {(t) => {
      const zaehlen = weg(t, s.rate[1].von, s.rate[1].bis - 0.3, 0, 1, (n) => n);
      const band = t < z.mam || (t > z.rechnung && t < z.bauen) || t > s.bauen[1].von;
      const aus = s.ende[0].bis - 1.6;
      const voll = weg(t, z.rechnung + 0.3, s.rechnung[0].von + 2.2, 0, 1, (n) => n);
      const tafel = t >= z.mam && t < z.rechnung;
      return (
        <g>
          <path d={`M0 ${BODEN - 60}C250 ${BODEN - 150} 420 ${BODEN - 20} 640 ${BODEN - 60}S960 ${BODEN - 110} 1080 ${BODEN - 70}V1920H0Z`} fill="#BFD3DC" />
          <path d={`M0 ${BODEN}C300 ${BODEN - 40} 700 ${BODEN + 30} 1080 ${BODEN - 10}V1920H0Z`} fill={F.hell} />
          {tafel ? null : (
            <g>
              <Baum t={t} x={340} y={1120} an={band && t < aus} />
              {band ? <Band t={t} p={[[360, 1150], [860, 1150]]} ware="geschenk" rate={26} ab={t > z.bauen ? s.bauen[1].von : -9} fluss={t > z.bauen ? s.bauen[1].von + 0.5 : -9} stopp={t > z.ende ? aus : 1e9} dicke={70} teil={64} /> : null}
              {band ? <Maschine t={t} x={890} y={1120} art="lager" name="Lager" ware="geschenk" ab={t > z.bauen ? s.bauen[1].von + 0.9 : -9} b={260} h={190} /> : null}
            </g>
          )}
          <Schnee t={t} />

          {t < s.rate[0].von - 0.1 ? (
            <g>
              <Text x={540} y={300} gr={108} farbe={F.hell}>Geschenke</Text>
              <Text x={540} y={410} gr={108} farbe={F.gelb}>ohne Ende</Text>
              <g transform={`translate(860 640) scale(${plopp(t, 1.3)})`}>
                <circle r={135} fill={F.hell} stroke={F.tinte} strokeWidth={8} />
                <path d="M18 -85L-45 15H-3L-18 88L48 -20H5Z" fill={F.gelb} stroke={F.tinte} strokeWidth={7} strokeLinejoin="round" />
                <Kreuz x={0} y={0} g={62} an={plopp(t, 1.8)} />
              </g>
            </g>
          ) : null}
          {t >= s.rate[0].von - 0.1 && t < z.mam ? (
            <g>
              <Text x={540} y={330} gr={210} farbe={F.gelb}>{t < s.rate[1].von ? '15' : String(Math.round(zaehlen * 900))}</Text>
              <Text x={540} y={430} gr={76} farbe={F.hell}>{t < s.rate[1].von ? 'pro Minute' : 'pro Stunde'}</Text>
              <g transform="translate(860 650)">
                <circle r={130} fill={F.hell} stroke={F.tinte} strokeWidth={10} />
                <path d={`M0 0L${Math.sin(zaehlen * 6.283) * 130} ${-Math.cos(zaehlen * 6.283) * 130}A130 130 0 ${zaehlen > 0.5 ? 1 : 0} 0 0 -130Z`} fill={F.gelb} opacity={zaehlen < 0.995 && zaehlen > 0 ? 0.7 : 0} />
                <path d="M0 -112V-92M0 112V92M112 0H92M-112 0H-92" stroke={F.tinte} strokeWidth={9} strokeLinecap="round" />
                <path d="M0 0V-88" stroke={F.rot} strokeWidth={13} strokeLinecap="round" transform={`rotate(${zaehlen * 360})`} />
                <circle r={13} fill={F.tinte} />
              </g>
            </g>
          ) : null}
          {t >= z.mam && t < z.kosten ? (
            <Tafel x={540} y={720} b={940} h={860} an={plopp(t, z.mam + 0.05)}>
              <Text x={0} y={-310} gr={88}>Forschung im MAM</Text>
              <Text x={0} y={-225} gr={54} dick={600}>einmalig freischalten</Text>
              {(['zweig', 'kugelrot', 'kugelblau'] as Ware[]).map((w, i) => (
                <g key={w} transform={`translate(${-290 + i * 290} -50) scale(${plopp(t, z.mam + 0.4 + i * 0.25)})`}>
                  <circle r={100} fill="#DCE8EC" stroke={F.tinte} strokeWidth={6} />
                  <Ding art={w} x={0} y={-15} g={95} />
                  <Text x={0} y={72} gr={48}>50</Text>
                </g>
              ))}
              <Pfeil x1={0} y1={80} x2={0} y2={150} an={weg(t, z.mam + 1.3, z.mam + 1.7)} />
              <g transform={`translate(0 0) scale(${plopp(t, z.mam + 1.6)})`}><Baum t={t} x={0} y={400} g={0.36} /></g>
            </Tafel>
          ) : null}
          {t >= z.kosten && t < z.rechnung ? (
            <Tafel x={540} y={740} b={960} h={1000} an={plopp(t, z.kosten + 0.05)}>
              <Text x={0} y={-390} gr={92}>Ein Geschenkbaum</Text>
              <Text x={440} y={-300} gr={44} dick={600} anker="end" an={weg(t, s.kosten[2].von, s.kosten[2].von + 0.4)}>in Geschenken</Text>
              {KOSTEN.map((k, i) => {
                const y = -200 + i * 135;
                const an = weg(t, s.kosten[0].von + k.ab, s.kosten[0].von + k.ab + 0.35);
                return (
                  <g key={k.ware}>
                    <g transform={`translate(${-395 + (1 - an) * -80} ${y}) scale(${an})`}><Ding art={k.ware} x={0} y={-22} g={92} /></g>
                    <Text x={-180} y={y} gr={78} anker="end" farbe={F.rot} an={an}>{k.zahl}</Text>
                    <Text x={-155} y={y} gr={58} anker="start" an={an}>{k.wort}</Text>
                    <Text x={440} y={y} gr={78} anker="end" farbe={F.blau} an={weg(t, s.kosten[2].von + 0.2 + i * 0.25, s.kosten[2].von + 0.6 + i * 0.25)}>{k.wert}</Text>
                  </g>
                );
              })}
              <rect x={-440} y={265} width={880 * weg(t, s.kosten[2].von + 1.6, s.kosten[2].von + 2.1)} height={8} fill={F.tinte} />
              <Text x={-440} y={395} gr={78} anker="start" an={weg(t, s.kosten[2].von + 2, s.kosten[2].von + 2.4)}>Zusammen</Text>
              <Text x={440} y={405} gr={130} anker="end" farbe={F.blau} an={weg(t, s.kosten[2].von + 2, s.kosten[2].von + 2.4)}>195</Text>
            </Tafel>
          ) : null}
          {t >= z.rechnung && t < z.bauen ? (
            <g>
              <Text x={540} y={300} gr={170} farbe={F.gelb}>{`${Math.floor(voll * 13)} Minuten`}</Text>
              <rect x={90} y={350} width={900} height={84} rx={42} fill={F.hell} stroke={F.tinte} strokeWidth={8} />
              <rect x={102} y={362} width={Math.max(60, 876 * voll)} height={60} rx={30} fill={F.rot} />
              <Text x={540} y={412} gr={50} farbe={voll > 0.55 ? F.hell : F.tinte}>{`${Math.round(voll * 195)} von 195 Geschenken`}</Text>
              <g transform="translate(840 650)"><Haken x={0} y={0} g={110} an={plopp(t, s.rechnung[0].von + 2.3)} /></g>
              <Text x={840} y={840} gr={62} farbe={F.hell} an={weg(t, s.rechnung[0].von + 2.6, s.rechnung[0].von + 3)}>bezahlt!</Text>
            </g>
          ) : null}
          {t >= z.bauen && t < z.ende ? (
            <g>
              <Text x={540} y={330} gr={104} farbe={F.hell}>{t < s.bauen[1].von ? 'Ohne Band' : 'Band dran,'}</Text>
              <Text x={540} y={440} gr={104} farbe={F.gelb}>{t < s.bauen[1].von ? 'kommt nichts' : 'läuft!'}</Text>
              {t < s.bauen[1].von ? <g><Pfeil x1={600} y1={1040} x2={800} y2={1040} an={weg(t, z.bauen + 0.6, z.bauen + 1)} farbe={F.gelb} /><Kreuz x={700} y={1040} g={75} an={plopp(t, z.bauen + 1.3)} /></g> : null}
            </g>
          ) : null}
          {t >= z.ende ? (
            <g transform={`translate(810 560) rotate(5) scale(${plopp(t, z.ende + 0.3)})`}>
              <rect x={-215} y={-200} width={430} height={400} rx={26} fill={F.hell} stroke={F.tinte} strokeWidth={9} />
              <path d="M-215 -90V-174A26 26 0 0 1 -189 -200H189A26 26 0 0 1 215 -174V-90Z" fill={F.rot} stroke={F.tinte} strokeWidth={9} />
              <Text x={0} y={-118} gr={68} farbe={F.hell}>Januar</Text>
              <Text x={0} y={45} gr={92}>Mitte</Text>
              <Text x={0} y={145} gr={76} farbe={F.rot}>Schluss!</Text>
            </g>
          ) : null}
          {t >= z.ende ? <Text x={540} y={265} gr={82} farbe={F.hell} an={weg(t, z.ende, z.ende + 0.4)}>Nur im FICSMAS-Event</Text> : null}
        </g>
      );
    }}
  </ReelRahmen>
);
