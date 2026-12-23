import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Schild} from '../teile';
import {Haken} from '../zeichen';
import zeiten from '../windrad-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const HIMMEL = '#F3B66B';
const LINIE = {stroke: F.tinte, strokeWidth: 8, strokeLinejoin: 'round' as const, strokeLinecap: 'round' as const};

/** Windrad von vorne, x/y ist der Fuß. */
export const Windrad = ({t, x, y, g = 1, w = 0, an = 1}: {t: number; x: number; y: number; g?: number; w?: number; an?: number}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) rotate(${w}) scale(${g * an})`} {...LINIE}>
      <path d="M-13 0L-6 -230H6L13 0Z" fill={F.hell} />
      <g transform={`translate(0 -235) rotate(${t * 150 + x})`}>
        {[0, 120, 240].map((r) => <path key={r} d="M-8 0C-26 -40 -14 -110 0 -140C10 -100 14 -40 8 0Z" fill="#DCE8EC" transform={`rotate(${r})`} />)}
      </g>
      <circle cy={-235} r={15} fill={F.rot} />
    </g>
  );

/** Wärmekraftwerk, x/y ist die Mitte der Unterkante. last von 0 bis 1 steuert Rauch und Glut. */
export const Kraftwerk = ({t, x, y, g = 1, last = 1, an = 1}: {t: number; x: number; y: number; g?: number; last?: number; an?: number}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${g * an})`} {...LINIE}>
      {[0, 1, 2, 3].map((i) => {
        const p = (t * 0.45 + i / 4) % 1;
        return <circle key={i} cx={95 + p * 70} cy={-300 - p * 170} r={(18 + p * 38) * (0.4 + 0.6 * last)} fill={F.hell} stroke="none" opacity={(1 - p) * 0.85 * last} />;
      })}
      <path d="M65 -160V-295H125V-160Z" fill={F.rot} /><path d="M65 -255H125" />
      <path d="M-170 0V-170H170V0Z" fill="#5B636A" />
      <path d="M-120 -170L-95 -215H-15L10 -170Z" fill="#8A9197" />
      <circle cx={-70} cy={-85} r={55} fill={F.tinte} />
      <path d="M-70 -135C-45 -105 -30 -90 -38 -65C-46 -42 -94 -42 -102 -65C-110 -92 -85 -100 -70 -135Z" fill={F.gelb} stroke="none" transform={`translate(-70 -60) scale(${(0.55 + 0.45 * last) * (1 + 0.06 * Math.sin(t * 14))}) translate(70 60)`} />
      {[45, 95, 145].map((a) => <path key={a} d={`M${a - 10} -120V-45`} stroke={F.tinte} strokeWidth={12} />)}
    </g>
  );

const Planet = () => (
  <g>
    <circle cx={540} cy={1170} r={430} fill="#FFD894" />
    <circle cx={540} cy={2860} r={1720} fill="#7FA66B" {...LINIE} strokeWidth={10} />
    <path d="M-20 1330C200 1290 300 1370 520 1330S900 1290 1100 1350V1920H-20Z" fill="#5F8A57" />
  </g>
);

/** Waage: links sieben Windräder, rechts das Kraftwerk. neigung in Grad, positiv heißt rechts schwerer. */
export const Waage = ({t, neigung}: {t: number; neigung: number}) => {
  const r = (neigung * Math.PI) / 180;
  const dx = Math.cos(r) * 330;
  const dy = Math.sin(r) * 330;
  const Schale = ({x, y}: {x: number; y: number}) => <g {...LINIE}><path d={`M${x} ${y}V${y + 60}`} /><path d={`M${x - 215} ${y + 60}H${x + 215}L${x + 150} ${y + 115}H${x - 150}Z`} fill={F.gelb} /></g>;
  return (
    <g transform="translate(540 1220) scale(0.86) translate(-540 -1220)">
      <path d="M540 640L620 1220H460Z" fill={F.blau} {...LINIE} />
      <path d={`M${540 - dx} ${660 - dy + 180}L540 840L${540 + dx} ${660 + dy + 180}`} fill="none" stroke={F.tinte} strokeWidth={34} strokeLinecap="round" />
      <circle cx={540} cy={840} r={34} fill={F.gelb} {...LINIE} />
      <Schale x={540 - dx} y={840 - dy} /><Schale x={540 + dx} y={840 + dy} />
      {[0, 1, 2, 3, 4, 5, 6].map((i) => <Windrad key={i} t={t} x={540 - dx - 174 + i * 58} y={900 - dy} g={i % 2 ? 0.72 : 0.98} />)}
      <Kraftwerk t={t} x={540 + dx} y={900 + dy} g={1.05} />
    </g>
  );
};

const w = s.wind;
const start = w[0].von + 0.9;
const plopps = [start, ...[0, 1, 2, 3, 4, 5].map((i) => w[1].von + i * 0.22), s.kraft[0].von + 0.1, s.kosten[0].von + 1.3, s.kosten[1].von, s.ende[0].von + 0.4, s.ende[1].von + 0.3];

const Barren = ({n, x, y, spalten, ab, t}: {n: number; x: number; y: number; spalten: number; ab: number; t: number}) => (
  <g>{Array.from({length: n}, (_, i) => t > ab + i * 0.05 ? <Ding key={i} art="barren" x={x + (i % spalten) * 66} y={y - Math.floor(i / spalten) * 47 - weg(t, ab + i * 0.05, ab + i * 0.05 + 0.25, 60, 0)} g={62} /> : null)}</g>
);

export const WindradReel = () => (
  <ReelRahmen name="windrad" szenen={szenen} grund={HIMMEL} plopps={plopps} untertitelY={1430}>
    {(t) => {
      const sieg = t > s.kraft[0].von - 0.1;
      const neigung = sieg ? weg(t, s.kraft[0].von + 0.9, s.kraft[0].von + 1.7, 0, 7, rund) + Math.sin(t * 5) * 1.2 * (1 - weg(t, s.kraft[0].von + 1.7, s.kraft[0].von + 3)) : Math.sin(t * 2.2) * 5;
      const n = t < w[1].von ? 1 : Math.min(7, 2 + Math.floor((t - w[1].von) / 0.22));
      const last = t > s.kohle[1].von ? weg(t, s.kohle[1].von + 0.3, s.kohle[1].von + 1.3, 1, 0.5, rund) : 1;
      // Kohle fällt im Sekundentakt, bei halber Last alle zwei Sekunden.
      const k0 = s.kohle[0].von;
      return (
        <g>
          <Planet />
          {t < w[0].von - 0.1 || (sieg && t < s.kosten[0].von - 0.1) ? (
            <g>
              <Waage t={t} neigung={neigung} />
              {sieg ? (
                <g>
                  <Text x={540} y={260} gr={98}>1 Kraftwerk gewinnt</Text>
                  <Schild t={t} x={250} y={400} text="2,1 MW" ab={s.kraft[0].von + 0.1} gr={78} />
                  <Schild t={t} x={810} y={400} text="2,16 MW" ab={s.kraft[0].von + 1.1} gr={86} farbe={F.rot} />
                </g>
              ) : (
                <g><Text x={540} y={260} gr={130}>7 gegen 1</Text><Text x={540} y={370} gr={74} dick={600} an={weg(t, s.haken[1].von, s.haken[1].von + 0.4)}>Wer macht mehr Strom?</Text></g>
              )}
            </g>
          ) : null}
          {t >= w[0].von - 0.1 && !sieg ? (
            <g>
              <Text x={540} y={230} gr={62} dick={600}>Dyson Sphere Program</Text>
              <Text x={540} y={450} gr={210} farbe={F.tinte} an={weg(t, start, start + 0.3)}>{n === 7 ? '2,1 MW' : `${n * 300} kW`}</Text>
              <Text x={540} y={545} gr={70} dick={600} an={weg(t, start, start + 0.3)}>{n === 1 ? 'pro Windrad' : `${n} Windräder`}</Text>
              {Array.from({length: 7}, (_, i) => {
                const platz = [0, 1, -1, 2, -2, 3, -3][i]; // von der Mitte nach außen
                const grad = platz * 4.6;
                const b = ((grad - 90) * Math.PI) / 180;
                return i < n ? <Windrad key={i} t={t} x={540 + Math.cos(b) * 1720} y={2860 + Math.sin(b) * 1720 + 6} w={grad} g={1.35} an={plopp(t, i === 0 ? start - 0.6 : w[1].von + (i - 1) * 0.22)} /> : null;
              })}
            </g>
          ) : null}
          {t >= s.kosten[0].von - 0.1 && t < k0 - 0.1 ? (
            <g>
              <Text x={540} y={240} gr={120}>Was kostet das?</Text>
              {[0, 1].map((i) => {
                const ab = i ? s.kosten[1].von - 0.2 : s.kosten[0].von + 0.9;
                return (
                  <g key={i} transform={`translate(${i ? 795 : 285} 760) scale(${plopp(t, ab)})`}>
                    <rect x={-240} y={-420} width={480} height={900} rx={36} fill={F.hell} stroke={i ? F.rot : F.tinte} strokeWidth={10} />
                    {i ? <Kraftwerk t={t} x={-10} y={-185} g={0.6} /> : [0, 1, 2, 3, 4, 5, 6].map((k) => <Windrad key={k} t={t} x={-150 + k * 50} y={-185} g={k % 2 ? 0.42 : 0.56} />)}
                    <path d="M-200 -160H200" stroke={F.raster} strokeWidth={6} />
                    <Text x={0} y={-50} gr={110} farbe={i ? F.rot : F.tinte} an={weg(t, i ? ab + 0.5 : s.kosten[0].von + 2.4, i ? ab + 0.8 : s.kosten[0].von + 2.8)}>{i ? '10' : '42'}</Text>
                    <Text x={0} y={5} gr={42} dick={600}>Eisenbarren</Text>
                    <Text x={0} y={400} gr={38} dick={600} an={weg(t, i ? s.kosten[1].von + 0.9 : s.kosten[0].von + 4.4, i ? s.kosten[1].von + 1.2 : s.kosten[0].von + 4.7)}>{i ? '+ 4 Zahnräder, 4 Spulen' : '+ 7 Zahnräder, 21 Spulen'}</Text>
                    {i ? <Text x={0} y={450} gr={38} dick={600} an={weg(t, s.kosten[1].von + 1.1, s.kosten[1].von + 1.4)}>und 4 Steinziegel</Text> : null}
                    <Barren t={t} n={i ? 10 : 42} x={-165} y={325} spalten={6} ab={i ? ab + 0.3 : s.kosten[0].von + 1.7} />
                  </g>
                );
              })}
            </g>
          ) : null}
          {t >= k0 - 0.1 && t < s.ende[0].von - 0.1 ? (
            <g>
              <Text x={540} y={240} gr={110}>{t < s.kohle[1].von ? 'Aber: es hat Hunger' : 'Halbe Last,'}</Text>
              {t < s.kohle[1].von ? null : <Text x={540} y={350} gr={110} farbe={F.blau}>halber Hunger</Text>}
              <Band t={t} p={[[-40, 1135], [560, 1135]]} ware="kohle" rate={t < s.kohle[1].von + 0.8 ? 60 : 30} fluss={-20} tempo={92} dicke={100} teil={76} voll={120} />
              <Kraftwerk t={t} x={740} y={1190} g={1.75} last={last} />
              {t < s.kohle[1].von ? <g transform={`translate(320 560) scale(${plopp(t, k0 + 1.7)})`}><rect x={-265} y={-130} width={530} height={270} rx={36} fill={F.tinte} /><circle cx={-160} r={88} fill={F.hell} /><Ding art="kohle" x={-160} y={0} g={115} /><Text x={90} y={-5} gr={92} farbe={F.gelb}>1 pro</Text><Text x={90} y={78} gr={74} farbe={F.hell}>Sekunde</Text></g> : null}
              <g transform="translate(120 1235)"><rect width={840} height={70} rx={35} fill={F.hell} {...LINIE} strokeWidth={7} /><rect x={8} y={8} width={824 * last} height={54} rx={27} fill={last > 0.9 ? F.rot : F.gruen} /><Text x={40} y={52} gr={48} farbe={F.hell} anker="start">{`Last ${Math.round(last * 100)} %`}</Text></g>
            </g>
          ) : null}
          {t >= s.ende[0].von - 0.1 ? (
            <g>
              {[{y: 520, a: '1. Ganz am Anfang', b: 'Windräder', ab: s.ende[0].von + 0.1}, {y: 1010, a: '2. Kohle auf dem Band', b: 'Kraftwerke', ab: s.ende[1].von}].map((k, i) => (
                <g key={k.b} transform={`translate(540 ${k.y}) scale(${plopp(t, k.ab)})`}>
                  <rect x={-470} y={-210} width={940} height={420} rx={40} fill={F.hell} stroke={i ? F.rot : F.blau} strokeWidth={12} />
                  <Text x={-425} y={-125} gr={56} dick={600} anker="start">{k.a}</Text>
                  <Text x={-425} y={20} gr={92} anker="start" farbe={i ? F.rot : F.blau}>{k.b}</Text>
                  {i ? <Kraftwerk t={t} x={295} y={175} g={0.8} /> : [0, 1, 2].map((q) => <Windrad key={q} t={t} x={215 + q * 95} y={185} g={q === 1 ? 0.95 : 0.7} />)}
                  <Haken x={-370} y={125} g={44} an={plopp(t, k.ab + 0.7)} />
                </g>
              ))}
            </g>
          ) : null}
        </g>
      );
    }}
  </ReelRahmen>
);

export const WindradBild = () => (
  <g>
    <rect width={1080} height={1920} fill={HIMMEL} /><Planet />
    <g transform="translate(0 200)"><Waage t={1} neigung={9} /></g>
    <Text x={540} y={350} gr={250}>7 : 1</Text>
    <Text x={540} y={520} gr={120} farbe={F.rot}>Wer gewinnt?</Text>
  </g>
);
