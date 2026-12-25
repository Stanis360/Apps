import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Maschine, Schild, type Ware} from '../teile';
import {Haken, Kreuz, Pfeil} from '../zeichen';
import zeiten from '../spray-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const LABOR = '#DDF1EC';
const LACK = '#12A594';
const PINK = '#E0457B';
const LINIE = {stroke: F.tinte, strokeWidth: 8, strokeLinejoin: 'round' as const, strokeLinecap: 'round' as const};

/** Ware mit oder ohne Sprühschicht. */
const Teil = ({t, art, x, y, g, lack}: {t: number; art: Ware; x: number; y: number; g: number; lack: boolean}) => (
  <g>
    {lack ? <g><circle cx={x} cy={y} r={g * (0.72 + 0.04 * Math.sin(t * 5 + x))} fill={LACK} opacity={0.32} /><circle cx={x} cy={y} r={g * 0.72} fill="none" stroke={LACK} strokeWidth={g * 0.05} strokeDasharray={`${g * 0.3} ${g * 0.18}`} strokeDashoffset={-t * g * 0.4} /></g> : null}
    <Ding art={art} x={x} y={y} g={g} />
  </g>
);

const Duese = ({t, x, y, g = 1}: {t: number; x: number; y: number; g?: number}) => (
  <g transform={`translate(${x} ${y}) scale(${g})`}>
    {Array.from({length: 16}, (_, i) => {
      const p = (t * 1.7 + i / 16) % 1;
      return <circle key={i} cx={Math.sin(i * 2.4) * p * 95} cy={70 + p * 210} r={6 + p * 9} fill={LACK} opacity={0.75 * (1 - p)} />;
    })}
    <path d="M-50 -210H50V-20L22 40V66H-22V40L-50 -20Z" fill={LACK} {...LINIE} /><rect x={-64} y={-250} width={128} height={56} rx={14} fill={F.tinte} /><path d="M-22 -160V-60" stroke={F.hell} strokeWidth={13} strokeLinecap="round" />
  </g>
);

/** Förderband mit Sprühdüse: links unlackiert, rechts lackiert. */
const Strasse = ({t, y, art = 'wuerfel'}: {t: number; y: number; art?: Ware}) => (
  <g>
    <Band t={t} p={[[-40, y], [1120, y]]} dicke={170} tempo={190} />
    {Array.from({length: 6}, (_, i) => { const x = ((t * 190 + i * 230) % 1380) - 150; return <Teil key={i} t={t} art={art} x={x} y={y} g={125} lack={x > 540} />; })}
    <Duese t={t} x={540} y={y - 330} g={1.05} />
  </g>
);

const Dose = ({x, y, g = 1, an = 1}: {x: number; y: number; g?: number; an?: number}) => (
  <g transform={`translate(${x} ${y}) scale(${g * an})`}>
    <rect x={-60} y={-330} width={120} height={70} rx={16} fill={F.grau} {...LINIE} /><path d="M-150 -190C-150 -250 -90 -265 -60 -265H60C90 -265 150 -250 150 -190Z" fill={F.hell} {...LINIE} />
    <rect x={-150} y={-190} width={300} height={450} rx={26} fill={LACK} {...LINIE} /><rect x={-150} y={-90} width={300} height={220} fill={F.hell} {...LINIE} />
    <Text x={0} y={68} gr={160} farbe={PINK}>3</Text>
  </g>
);

const k = s.kette;
const STUFEN = [{n: 100, ab: k[0].von}, {n: 125, ab: k[1].von + 1.3}, {n: 156, ab: k[1].von + 3}, {n: 195, ab: k[1].von + 5.5}];
const e = s.eins[0].von;
const r = s.regel;
const plopps = [1.4, s.was[0].von + 1.4, e + 1.2, e + 2.6, ...STUFEN.map((q) => q.ab), r[0].von + 1.6, r[1].von + 0.7, s.preis[0].von + 0.9, s.ende[0].von + 0.4];

export const SprayReel = () => (
  <ReelRahmen name="spray" szenen={szenen} grund={LABOR} plopps={plopps} untertitelY={1430}>
    {(t) => {
      const haken = t < s.was[0].von - 0.1;
      const strom = weg(t, s.preis[0].von + 0.6, s.preis[0].von + 1.8, 1, 2.5, rund);
      const fehlt = t > r[1].von - 0.1;
      return (
        <g>
          <g opacity={0.6}>{Array.from({length: 9}, (_, i) => <path key={i} d={`M${i * 135} 0V1920M0 ${i * 215}H1080`} stroke="#C3E2DB" strokeWidth={4} />)}</g>
          <path d="M0 1380H1080V1920H0Z" fill="#B4D8D0" />
          {haken ? (
            <g><Text x={540} y={250} gr={130}>Einsprühen,</Text><Text x={540} y={385} gr={130} farbe={PINK}>mehr kriegen!</Text><Strasse t={t} y={1130} /><Schild t={t} x={820} y={860} text="+95 %" ab={1.4} gr={110} farbe={PINK} /></g>
          ) : t < e - 0.1 ? (
            <g><Text x={540} y={220} gr={62} dick={600}>Dyson Sphere Program</Text><Text x={540} y={370} gr={150} farbe={LACK} an={weg(t, s.was[0].von + 1.3, s.was[0].von + 1.6)}>Proliferator</Text><Dose x={540} y={880} g={1.35} an={plopp(t, s.was[0].von + 0.2)} /></g>
          ) : t < k[0].von - 0.1 ? (
            <g>
              <Text x={540} y={230} gr={104}>Stufe 3:</Text><Text x={540} y={365} gr={150} farbe={PINK} an={weg(t, e + 1, e + 1.3)}>+25 %</Text>
              {[0, 1, 2, 3].map((i) => <Teil key={i} t={t} art="wuerfel" x={165 + i * 250} y={570} g={130} lack={false} />)}
              <Text x={540} y={740} gr={62} dick={600}>normal: 4 Stück</Text>
              <Pfeil x1={540} y1={790} x2={540} y2={900} an={weg(t, e + 1.6, e + 2)} farbe={LACK} />
              {[0, 1, 2, 3, 4].map((i) => { const an = plopp(t, i < 4 ? e + 2 + i * 0.1 : e + 2.7); return an > 0 ? <g key={i} transform={`translate(${130 + i * 205} 1050) scale(${an})`}>{i === 4 ? <circle r={105} fill={PINK} opacity={0.3} /> : null}<Ding art="wuerfel" x={0} y={0} g={130} /></g> : null; })}
              <Text x={540} y={1230} gr={78} farbe={PINK} an={weg(t, e + 2.7, e + 3)}>jetzt: 5 Stück</Text>
            </g>
          ) : t < r[0].von - 0.1 ? (
            <g>
              <Text x={540} y={230} gr={120}>{t < k[1].von ? 'Klingt wenig?' : 'Jeder Schritt'}</Text>{t < k[1].von ? null : <Text x={540} y={350} gr={120} farbe={PINK}>zählt mit</Text>}
              <path d="M70 1290H1010" stroke={F.tinte} strokeWidth={10} strokeLinecap="round" />
              {STUFEN.map((q, i) => {
                const h = q.n * 3.7 * weg(t, q.ab, q.ab + 0.6, 0, 1, rund);
                const x = 185 + i * 237;
                return t > q.ab ? (
                  <g key={q.n}>
                    <rect x={x - 90} y={1290 - h} width={180} height={h} rx={18} fill={i === 3 ? PINK : i ? LACK : F.grau} {...LINIE} />
                    <Text x={x} y={1262 - h} gr={i === 3 ? 116 : 92} farbe={i === 3 ? PINK : F.tinte}>{q.n}</Text>
                    <Text x={x} y={1355} gr={42} dick={600}>{i ? `Schritt ${i}` : 'Start'}</Text>
                    {i ? <Dose x={x} y={1200} g={0.22} an={plopp(t, q.ab + 0.4)} /> : null}
                  </g>
                ) : null;
              })}
            </g>
          ) : t < s.preis[0].von - 0.1 ? (
            <g>
              <Text x={540} y={230} gr={116}>{fehlt ? 'Eine fehlt?' : 'Alle Zutaten'}</Text><Text x={540} y={350} gr={116} farbe={fehlt ? F.rot : LACK}>{fehlt ? 'Kein Bonus!' : 'einsprühen!'}</Text>
              <Band t={t} p={[[300, 480], [300, 760], [430, 900]]} dicke={90} tempo={90} /><Band t={t} p={[[780, 480], [780, 760], [650, 900]]} dicke={90} tempo={90} />
              <Teil t={t} art="barren" x={300} y={580} g={190} lack /><Teil t={t} art="kupferbarren" x={780} y={580} g={190} lack={!fehlt} />
              <Maschine t={t} x={540} y={1020} b={470} h={330} art="montage" name="Maschine" ware="leiterplatte" laeuft={0} />
              <Haken x={930} y={1020} g={92} an={fehlt ? 0 : plopp(t, r[0].von + 1.6)} /><Kreuz x={930} y={1020} g={74} an={fehlt ? plopp(t, r[1].von + 0.6) : 0} />
              <Schild t={t} x={540} y={1275} text={fehlt ? '+0 %' : '+25 %'} ab={fehlt ? r[1].von + 0.6 : r[0].von + 1.6} gr={82} farbe={fehlt ? F.rot : LACK} />
            </g>
          ) : t < s.ende[0].von - 0.1 ? (
            <g>
              <Text x={540} y={240} gr={120}>Der Preis:</Text><Text x={540} y={390} gr={160} farbe={F.rot}>{`${strom.toFixed(1).replace('.', ',')} × Strom`}</Text>
              <rect x={330} y={520} width={420} height={760} rx={50} fill={F.hell} {...LINIE} strokeWidth={14} /><rect x={440} y={470} width={200} height={56} rx={16} fill={F.tinte} />
              {(() => { const h = 288 * strom; return <rect x={352} y={1258 - h} width={376} height={h} rx={34} fill={strom > 1.8 ? F.rot : F.gelb} />; })()}
              <path d="M585 700L440 930H535L500 1110L650 860H552Z" fill={F.hell} {...LINIE} />
            </g>
          ) : (
            <g><Text x={540} y={250} gr={120}>Zuerst sprühen:</Text><Text x={540} y={395} gr={150} farbe={PINK}>Würfel!</Text><Strasse t={t} y={1130} /></g>
          )}
        </g>
      );
    }}
  </ReelRahmen>
);

export const SprayBild = () => (
  <g>
    <rect width={1080} height={1920} fill={LABOR} />
    <Text x={540} y={380} gr={280} farbe={PINK}>+95 %</Text><Text x={540} y={530} gr={94}>aus denselben Teilen</Text>
    <Strasse t={2.45} y={1330} /><Dose x={190} y={960} g={0.85} />
  </g>
);
