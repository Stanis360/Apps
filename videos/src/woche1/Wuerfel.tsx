import {random} from 'remotion';
import {F, Raster, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Maschine, Schild} from '../teile';
import {Haken, Kreuz, Pfeil, Tafel} from '../zeichen';
import zeiten from '../wuerfel-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
export const ALL = '#0C1530';
export const CYAN = '#5AD1FF';
const Z = {labor: s.labor[1].von + 0.3, montage: s.montage[0].von + 0.8, montage2: s.montage[0].von + 2.2, kupfer: s.ofen[0].von + 2, eisen: s.ofen[0].von + 3, magnet: s.ofen[0].von + 4.1};
const AB = [Z.labor, Z.labor + 0.3, Z.labor + 0.6, Z.montage, Z.montage2, Z.kupfer, Z.eisen, Z.magnet, Z.magnet + 0.3];
const plopps = [s.teile[0].von + 1.5, s.teile[0].von + 2.6, s.teile[0].von + 3.9, ...AB, s.falle[0].von + 0.4];

/** Weltraum mit Raster und Planetenrand, Hintergrund der Dyson-Reels. */
export const Weltraum = ({t}: {t: number}) => (
  <g>
    <rect width={1080} height={1920} fill={ALL} />
    {Array.from({length: 60}, (_, i) => <circle key={i} cx={random(`a${i}`) * 1080} cy={random(`b${i}`) * 1500} r={1.5 + random(`c${i}`) * 3} fill={F.hell} opacity={0.35 + 0.35 * Math.sin(t * 2 + i)} />)}
    <g opacity={0.5}><Raster x={540} y={960} b={1200} h={2000} farbe="#1B2B55" /></g>
    <circle cx={540} cy={3050} r={1500} fill="#1E5A6B" stroke={CYAN} strokeWidth={10} />
    <circle cx={540} cy={3050} r={1545} fill="none" stroke={CYAN} strokeWidth={18} opacity={0.18} />
  </g>
);

/** Drehender Würfel in Schrägansicht. */
export const Kubus = ({x, y, g, t}: {x: number; y: number; g: number; t: number}) => {
  const w = t * 0.9;
  const e = [0, 1, 2, 3].map((i) => [Math.cos(w + (i * Math.PI) / 2) * g * 0.7, Math.sin(w + (i * Math.PI) / 2) * g * 0.25]);
  const h = g * 0.42;
  const seiten = [0, 1, 2, 3].map((i) => ({a: e[i], b: e[(i + 1) % 4]})).filter((q) => q.a[1] + q.b[1] > 0);
  return (
    <g transform={`translate(${x} ${y + Math.sin(t * 2) * g * 0.05})`} stroke={F.tinte} strokeWidth={g * 0.035} strokeLinejoin="round">
      <circle r={g * 1.15} fill="#2F86E8" opacity={0.18} stroke="none" />
      {seiten.map(({a, b}) => <path key={a.join()} d={`M${a[0]} ${a[1] - h}L${b[0]} ${b[1] - h}V${b[1] + h}L${a[0]} ${a[1] + h}Z`} fill={a[0] + b[0] > 0 ? '#2F86E8' : '#1F66BD'} />)}
      <path d={`M${e.map((q) => `${q[0]} ${q[1] - h}`).join('L')}Z`} fill="#9BD4FF" />
    </g>
  );
};

export const Baukette = ({t}: {t: number}) => (
  <g>
    <Band t={t} p={[[290, 640], [290, 510], [440, 510], [440, 420]]} ware="spule" rate={30} ab={Z.montage + 0.4} fluss={Z.montage + 0.9} />
    <Band t={t} p={[[790, 640], [790, 510], [640, 510], [640, 420]]} ware="leiterplatte" rate={30} ab={Z.montage2 + 0.4} fluss={Z.montage2 + 0.9} />
    <Band t={t} p={[[140, 900], [140, 790], [250, 790], [250, 690]]} ware="magnet" rate={20} ab={Z.magnet + 0.4} />
    <Band t={t} p={[[400, 900], [400, 790], [250, 790]]} ware="magnet" rate={20} ab={Z.magnet + 0.6} />
    <Band t={t} p={[[640, 900], [640, 720], [345, 720], [345, 690]]} ware="kupferbarren" rate={20} ab={Z.kupfer + 0.4} />
    <Band t={t} p={[[640, 720], [750, 720], [750, 690]]} ware="kupferbarren" rate={20} ab={Z.kupfer + 0.4} />
    <Band t={t} p={[[900, 900], [900, 790], [840, 790], [840, 690]]} ware="barren" rate={35} ab={Z.eisen + 0.4} />
    {[140, 400, 640, 900].map((x, i) => <Band key={x} t={t} p={[[x, 1240], [x, 990]]} ware={i === 2 ? 'kupfererz' : 'erz'} rate={i < 2 ? 25 : 45} ab={[Z.magnet, Z.magnet + 0.3, Z.kupfer, Z.eisen][i] + 0.6} />)}
    {[0, 1, 2].map((i) => {
      const an = plopp(t, AB[i]);
      return an > 0 ? (
        <g key={i} transform={`translate(540 ${385 - i * 78}) scale(${an})`}>
          <path d="M-190 -34H190L215 0L190 34H-190L-215 0Z" fill="#2F86E8" stroke={F.tinte} strokeWidth={6} strokeLinejoin="round" />
          <Text x={0} y={14} gr={38} farbe={F.hell}>Matrixlabor</Text>
        </g>
      ) : null;
    })}
    <Maschine t={t} x={290} y={630} b={230} h={155} art="montage" name="Spulen" ware="spule" ab={Z.montage} laeuft={Z.montage + 0.5} />
    <Maschine t={t} x={790} y={630} b={230} h={155} art="montage" name="Platinen" ware="leiterplatte" ab={Z.montage2} laeuft={Z.montage2 + 0.5} />
    <Maschine t={t} x={140} y={930} art="ofen" name="Magnet" ware="magnet" ab={Z.magnet} laeuft={Z.magnet + 0.5} />
    <Maschine t={t} x={400} y={930} art="ofen" name="Magnet" ware="magnet" ab={Z.magnet + 0.3} laeuft={Z.magnet + 0.8} />
    <Maschine t={t} x={640} y={930} art="ofen" name="Kupfer" ware="kupferbarren" ab={Z.kupfer} laeuft={Z.kupfer + 0.5} />
    <Maschine t={t} x={900} y={930} art="ofen" name="Eisen" ware="barren" ab={Z.eisen} laeuft={Z.eisen + 0.5} />
  </g>
);

export const Wuerfel = () => (
  <ReelRahmen name="wuerfel" szenen={szenen} grund={ALL} plopps={plopps} untertitelY={1430}>
    {(t) => {
      const teile = s.teile[0].von;
      const auf = weg(t, teile + 1.3, teile + 2, 0, 1, rund);
      const nah = 1.1 - 0.1 * weg(t, s.ofen[0].von - 0.2, s.ofen[0].von + 0.8, 0, 1, rund);
      const zahl = AB.filter((a) => t >= a).length;
      return (
        <g>
          <Weltraum t={t} />
          {t < teile - 0.1 ? (
            <g>
              <Text x={540} y={290} gr={150} farbe={F.hell}>60 Würfel</Text>
              <Text x={540} y={400} gr={84} farbe={CYAN}>mit nur 9 Maschinen</Text>
              <Kubus x={540} y={830} g={290} t={t} />
              <Text x={540} y={1300} gr={62} dick={600} farbe={F.hell} an={weg(t, s.haken[1].von, s.haken[1].von + 0.4)}>Dyson Sphere Program</Text>
            </g>
          ) : t < s.labor[0].von - 0.1 ? (
            <g>
              <Text x={540} y={250} gr={96} farbe={F.hell}>Was steckt drin?</Text>
              <Kubus x={540} y={560 - auf * 60} g={250 - auf * 60} t={t} />
              {[{x: 280, w: 'spule' as const, n: 'Magnetspule', ab: teile + 2.6}, {x: 800, w: 'leiterplatte' as const, n: 'Leiterplatte', ab: teile + 3.9}].map((k) => (
                <g key={k.n}>
                  <Pfeil x1={540 + (k.x - 540) * 0.35} y1={740} x2={k.x} y2={850} an={weg(t, k.ab - 0.4, k.ab)} farbe={CYAN} />
                  <g transform={`translate(${k.x} 1050) scale(${plopp(t, k.ab)})`}>
                    <rect x={-215} y={-180} width={430} height={390} rx={34} fill={F.hell} stroke={CYAN} strokeWidth={8} />
                    <Ding art={k.w} x={0} y={-35} g={210} />
                    <Text x={0} y={165} gr={62}>{k.n}</Text>
                  </g>
                </g>
              ))}
            </g>
          ) : (
            <g>
              <g transform={`translate(${540 - 540 * nah} ${100 - 180 * (nah - 1)}) scale(${nah})`}><Baukette t={t} /></g>
              {t < Z.labor ? <g><Kubus x={540} y={560} g={210} t={t} /><Text x={540} y={960} gr={92} farbe={F.hell}>1 Labor = 20 / min</Text></g> : null}
              <g transform="translate(540 135)">
                <rect x={-420} y={-68} width={840} height={128} rx={64} fill={F.hell} stroke={CYAN} strokeWidth={7} />
                <Text x={0} y={24} gr={70}>{t < s.ende[1].von ? `Maschinen: ${zahl} von 9` : '9 Maschinen'}</Text>
              </g>
              {t > Z.labor + 0.9 && t < Z.montage ? <Schild t={t} x={540} y={620} text="3 × 20 = 60" ab={Z.labor + 0.9} gr={70} farbe="#2F86E8" /> : null}
              {t > s.falle[0].von && t < s.ende[0].von ? (
                <Tafel x={540} y={760} b={940} h={720} an={plopp(t, s.falle[0].von + 0.05)}>
                  <Text x={0} y={-240} gr={92}>Magnete: Achtung!</Text>
                  <Ding art="erz" x={-280} y={-60} g={150} /><Pfeil x1={-160} y1={-60} x2={10} y2={-60} an={weg(t, s.falle[0].von + 0.9, s.falle[0].von + 1.3)} farbe={F.tinte} /><Ding art="magnet" x={130} y={-60} g={150} /><Haken x={330} y={-60} g={62} an={plopp(t, s.falle[0].von + 1.4)} />
                  <Ding art="barren" x={-280} y={190} g={150} /><Pfeil x1={-160} y1={190} x2={10} y2={190} an={weg(t, s.falle[0].von + 2.2, s.falle[0].von + 2.6)} farbe={F.tinte} /><Ding art="magnet" x={130} y={190} g={150} /><Kreuz x={330} y={190} g={52} an={plopp(t, s.falle[0].von + 2.8)} />
                </Tafel>
              ) : null}
              <Schild t={t} x={270} y={1345} text="120 Eisenerz" ab={s.ende[0].von + 0.5} bis={s.ende[1].von} gr={52} farbe="#A8593F" />
              <Schild t={t} x={790} y={1345} text="60 Kupfererz" ab={s.ende[0].von + 1.6} bis={s.ende[1].von} gr={52} farbe="#C96F2F" />
              {t > s.ende[1].von ? (
                <g transform={`scale(${plopp(t, s.ende[1].von)})`} style={{transformOrigin: '540px 780px'}}>
                  <rect x={70} y={440} width={940} height={720} rx={50} fill={ALL} stroke={CYAN} strokeWidth={9} />
                  <Kubus x={300} y={760} g={185} t={t} />
                  <Text x={730} y={830} gr={300} farbe={CYAN}>60</Text>
                  <Text x={540} y={1080} gr={92} farbe={F.hell}>jede Minute</Text>
                </g>
              ) : null}
            </g>
          )}
        </g>
      );
    }}
  </ReelRahmen>
);
