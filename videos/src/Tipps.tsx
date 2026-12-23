import type {ReactNode} from 'react';
import {Audio} from '@remotion/media';
import {AbsoluteFill, Easing, Sequence, interpolate, random, staticFile, useCurrentFrame} from 'remotion';
import {F, FPS, Text, Welt, kamera, plopp, rund, weg, type Satz, type Szene} from './basis';
import {ANZAHL, simuliere} from './fuellung';
import {FERTIG, PlattenFabrik} from './Platten';
import {Band, Ding, Knoten, Maschine, Schild, type Ware} from './teile';
import zeiten from './tipps-zeiten.json';

const szenen: (Szene & {karte: string})[] = zeiten;
export const tippsDauer = szenen[szenen.length - 1].saetze[2].bis + 5;
const FARBEN = [F.rot, F.blau, F.gruen, F.gelb, F.lila];
const TIPPS = szenen.filter((z) => z.karte && z.id !== 'beispiel' && z.id !== 'bonus');

type P = {t: number; s: Satz[]};

/* ---------- Bausteine ---------- */
const Tafel = ({x, y, b, h, an = 1, farbe = F.hell, children}: {x: number; y: number; b: number; h: number; an?: number; farbe?: string; children?: ReactNode}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${an})`}>
      <rect x={-b / 2 + 8} y={-h / 2 + 10} width={b} height={h} rx={26} fill={F.tinte} opacity={0.2} />
      <rect x={-b / 2} y={-h / 2} width={b} height={h} rx={26} fill={farbe} stroke={F.tinte} strokeWidth={6} />
      {children}
    </g>
  );
const Titel = ({t, ab, bis = 1e9, y = 215, farbe, children}: {t: number; ab: number; bis?: number; y?: number; farbe?: string; children: ReactNode}) =>
  t < ab || t > bis ? null : <Text x={960} y={y} gr={76} farbe={farbe} an={weg(t, ab, ab + 0.4)}>{children}</Text>;
const Kreuz = ({x, y, g = 60, an}: {x: number; y: number; g?: number; an: number}) =>
  an <= 0 ? null : <path d={`M${-g} ${-g}L${g} ${g}M${g} ${-g}L${-g} ${g}`} stroke={F.rot} strokeWidth={g * 0.3} strokeLinecap="round" transform={`translate(${x} ${y}) scale(${an})`} />;
const Haken = ({x, y, g = 40, an}: {x: number; y: number; g?: number; an: number}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${an})`}>
      <circle r={g} fill={F.gruen} stroke={F.tinte} strokeWidth={5} />
      <path d={`M${-g * 0.45} 0 L${-g * 0.1} ${g * 0.35} L${g * 0.5} ${-g * 0.35}`} fill="none" stroke={F.hell} strokeWidth={g * 0.24} strokeLinecap="round" strokeLinejoin="round" />
    </g>
  );
const Pfeil = ({x1, y1, x2, y2, an, farbe = F.rot}: {x1: number; y1: number; x2: number; y2: number; an: number; farbe?: string}) => {
  if (an <= 0) return null;
  const l = Math.hypot(x2 - x1, y2 - y1) * an;
  return (
    <g transform={`translate(${x1} ${y1}) rotate(${(Math.atan2(y2 - y1, x2 - x1) * 180) / Math.PI})`} stroke={farbe} strokeWidth={14} strokeLinecap="round" strokeLinejoin="round" fill="none">
      <path d={`M0 0H${l}M${l - 30} -26L${l} 0L${l - 30} 26`} />
    </g>
  );
};
/** Füllstand als senkrechter Balken. */
const Stand = ({x, y, b = 40, h, voll, farbe = F.gruen}: {x: number; y: number; b?: number; h: number; voll: number; farbe?: string}) => (
  <g transform={`translate(${x} ${y})`}>
    <rect width={b} height={h} rx={8} fill={F.hell} stroke={F.tinte} strokeWidth={5} />
    <rect x={5} y={5 + (h - 10) * (1 - voll)} width={b - 10} height={(h - 10) * voll} rx={4} fill={farbe} />
  </g>
);
const Person = ({x, y, t}: {x: number; y: number; t: number}) => (
  <g transform={`translate(${x} ${y + Math.abs(Math.sin(t * 11)) * -8})`} stroke={F.tinte} strokeWidth={5}>
    <rect x={-24} y={-20} width={48} height={52} rx={16} fill={F.rot} />
    <circle cy={-42} r={27} fill={F.gelb} />
    <rect x={-14} y={-53} width={34} height={19} rx={9} fill={F.blau} />
    <path d={`M-10 32V${46 + Math.sin(t * 11) * 6}M10 32V${46 - Math.sin(t * 11) * 6}`} strokeWidth={13} strokeLinecap="round" />
  </g>
);

/* ---------- Einstieg ---------- */
const Intro = ({t, s}: P) => {
  const stau = t < s[1].von - 0.1;
  const zehn = plopp(t, s[1].von);
  return (
    <>
      <Welt blick={{t, x: 700 + t * 12, y: 560 + t * 50, z: 1}} breite={1920} hoehe={1080}>
        <g transform="translate(560 0)"><PlattenFabrik t={stau ? 0 : t} p={FERTIG} zahlen={false} /></g>
      </Welt>
      {stau ? (
        <Tafel x={520} y={520} b={820} h={330} an={plopp(t, 0)}>
          <Text x={0} y={-20} gr={120}>Schon wieder</Text>
          <Text x={0} y={105} gr={130} farbe={F.rot}>Stau?</Text>
        </Tafel>
      ) : (
        <Tafel x={520} y={520} b={860} h={620} an={zehn}>
          <Text x={0} y={60} gr={390} farbe={F.rot}>10</Text>
          <Text x={0} y={175} gr={104}>Fabrik-Tipps</Text>
          <Text x={0} y={250} gr={54} dick={600} an={weg(t, s[2].von, s[2].von + 0.4)}>{t < s[3].von ? 'Ohne Mods, mit etwas Planung' : 'Tipp 7 spart eine ganze Reihe'}</Text>
        </Tafel>
      )}
    </>
  );
};

/* ---------- 1 Rechnen ---------- */
const Rechnen = ({t, s}: P) => {
  const plan = t >= s[4].von - 0.1;
  if (!plan) {
    const ziel = s[2].von;
    return (
      <>
        <Band t={t} p={[[60, 440], [900, 440]]} ware="platte" rate={9} fluss={0} />
        <Band t={t} p={[[60, 640], [900, 640]]} ware="schraube" rate={14} fluss={0} />
        <Band t={t} p={[[1020, 540], [1920, 540]]} ware="verstaerkt" rate={7} fluss={t < ziel ? 1e9 : ziel} />
        <Maschine t={t} x={960} y={540} b={460} h={330} art="fabrikator" name="Fabrikator" ware="verstaerkt" laeuft={ziel} />
        {t < ziel ? <Titel t={t} ab={s[1].bis - 2.2} farbe={F.rot}>Wartet auf Nachschub …</Titel> : null}
        <Titel t={t} ab={ziel + 0.8} bis={s[3].von}>Was soll hinten rauskommen?</Titel>
        <Pfeil x1={1500} y1={300} x2={1500} y2={470} an={weg(t, ziel + 1, ziel + 1.4)} />
        <Schild t={t} x={1500} y={700} text="5 pro Minute" ab={s[3].von + 0.2} gr={76} farbe={F.rot} />
      </>
    );
  }
  const k = s[5].von;
  const r = s[6].von;
  const m = s[7].von;
  return (
    <>
      <Band t={t} p={[[480, 380], [1330, 380], [1330, 520]]} ware="platte" rate={30} fluss={k} />
      <Band t={t} p={[[480, 780], [1330, 780], [1330, 600]]} ware="schraube" fluss={r} />
      <Band t={t} p={[[1400, 560], [1920, 560]]} ware="verstaerkt" rate={7} fluss={r + 2} />
      {t > m ? <Band t={t} p={[[190, 640], [190, 780], [400, 780]]} ware="stange" rate={15} ab={m + 1.4} /> : null}
      <Maschine t={t} x={1330} y={560} b={340} h={210} art="fabrikator" name="Fabrikator" ware="verstaerkt" laeuft={r + 1} />
      <Schild t={t} x={1700} y={460} text="5/min" gr={52} farbe={F.rot} />
      <Schild t={t} x={980} y={300} text="30 Platten" ab={s[4].von + 1.3} gr={56} />
      <Schild t={t} x={980} y={870} text="60 Schrauben" ab={s[4].von + 2.6} gr={56} />
      <Maschine t={t} x={440} y={380} art="konstruktor" name="Konstruktor" ware="platte" ab={k} laeuft={k} b={220} h={150} />
      {t > m ? <Maschine t={t} x={440} y={215} art="konstruktor" name="Konstruktor" ware="platte" ab={m} laeuft={m} b={220} h={150} /> : null}
      {t > m ? <Band t={t} p={[[570, 215], [640, 215], [640, 380]]} ware="platte" rate={10} ab={m + 0.4} /> : null}
      <Maschine t={t} x={440} y={780} art="konstruktor" name="Konstruktor" ware="schraube" ab={r} laeuft={r} b={220} h={150} />
      {t > m ? <Maschine t={t} x={440} y={945} art="konstruktor" name="Konstruktor" ware="schraube" ab={m + 0.4} laeuft={m} b={220} h={150} /> : null}
      {t > m ? <Band t={t} p={[[570, 945], [640, 945], [640, 780]]} ware="schraube" rate={30} ab={m + 0.8} /> : null}
      {t > m ? <Maschine t={t} x={190} y={580} art="konstruktor" name="Konstruktor" ware="stange" ab={m + 1.2} laeuft={m + 1.4} b={220} h={150} /> : null}
      {t > k + 1 && t < m ? <Text x={850} y={500} gr={78} an={weg(t, k + 2.2, k + 2.6)}>30 : 20 = 1,5</Text> : null}
      {t > r + 1 && t < m ? <Text x={850} y={690} gr={78} an={weg(t, r + 1.8, r + 2.2)}>60 : 40 = 1,5</Text> : null}
      {t > m ? <Text x={860} y={595} gr={110} farbe={F.rot} an={weg(t, m + 1.6, m + 2)}>2 + 2 + 1</Text> : null}
    </>
  );
};

/* ---------- 2 Fülllinie ---------- */
const FUELL = simuliere(40);
const Linie = ({t, s}: P) => {
  const bau = s[2].von;
  const strom = s[3].von - 0.3;
  const X = [420, 780, 1140, 1500];
  const y = 330;
  const m = 640;
  const st = FUELL[Math.min(FUELL.length - 1, Math.max(0, Math.round((t - strom) * FPS)))];
  const neu = s[7].von + 1.5;
  const laeuft = t > strom;
  if (t < bau) {
    return (
      <>
        <Band t={t} p={[[0, y], [960, y]]} ware="barren" fluss={0} />
        {X.map((x, i) => <Maschine key={x} t={t} x={x} y={m} art="konstruktor" name="Konstruktor" ware="platte" ab={s[1].von + i * 0.15} b={230} h={170} />)}
        <Text x={1080} y={y + 50} gr={150} farbe={F.rot} an={weg(t, s[1].von + 2, s[1].von + 2.4)}>?</Text>
      </>
    );
  }
  return (
    <>
      <Band t={t} p={[[60, y], [1500, y]]} ab={bau + 0.6} dauer={1.4} tempo={300} />
      {X.map((x, i) => <Band key={x} t={t} p={[[x, y], [x, m - 80]]} ab={bau + 2.6 + i * 0.25} tempo={300} />)}
      {t > neu ? <Band t={t} p={[[1500, y], [1790, y], [1790, m - 80]]} ab={neu} ware="barren" rate={30} /> : null}
      {laeuft ? st.haupt.flatMap((b, i) => b.map((d, k) => <Ding key={`h${i}-${k}`} art="barren" x={60 + i * 360 + d} y={y} />)) : null}
      {laeuft ? st.zweig.flatMap((b, i) => b.map((d, k) => <Ding key={`z${i}-${k}`} art="barren" x={X[i]} y={y + d} />)) : null}
      {X.map((x, i) => <Knoten key={x} t={t} x={x} y={y} art="split" ab={bau + 2.6 + i * 0.25} />)}
      {X.map((x, i) => (
        <g key={x}>
          <Maschine t={t} x={x} y={m} art="konstruktor" name="Konstruktor" ware="platte" laeuft={laeuft && st.laeuft[i] ? 0 : 1e9} b={230} h={170} />
          <Stand x={x - 115} y={m + 105} b={230} h={46} voll={1} farbe={F.hell} />
          {Array.from({length: 5}, (_, k) => (
            <rect key={k} x={x - 108 + k * 44} y={m + 112} width={39} height={32} rx={5} fill={laeuft && st.voll[i] > k ? F.gruen : F.raster} />
          ))}
        </g>
      ))}
      {t > neu ? <Maschine t={t} x={1790} y={m} art="konstruktor" name="Konstruktor" ware="platte" ab={neu + 0.2} laeuft={neu + 1.8} b={220} h={170} /> : null}
      {t > neu ? <Knoten t={t} x={1500} y={y} art="split" ab={neu} /> : null}
      <Text x={960} y={m + 220} gr={42} dick={600} an={weg(t, strom, strom + 0.4)}>Vorrat in der Maschine</Text>
      <Titel t={t} ab={s[4].von + 1.5} bis={s[6].von - 0.2}>Voll? Dann geht alles weiter.</Titel>
      <Titel t={t} ab={s[6].von} bis={s[7].von - 0.2}>Vorne muss genug rein!</Titel>
      {t > s[6].von && t < s[7].von ? <Pfeil x1={150} y1={500} x2={150} y2={385} an={weg(t, s[6].von, s[6].von + 0.4)} /> : null}
      <Titel t={t} ab={s[7].von}>Einfach hinten verlängern</Titel>
    </>
  );
};

/* ---------- 3 Bänder ---------- */
const BAENDER = [60, 120, 270, 480, 780, 1200];
const Baender = ({t, s}: P) => {
  const rein = s[2].von;
  const mk2 = s[4].von;
  const liste = s[5].von - 0.1;
  const suche = s[6].von - 0.1;
  if (t < liste) {
    const haufen = Math.min(18, Math.floor(Math.max(0, t - rein - 1.5) * 3.2));
    const schnell = t > mk2 + 0.4;
    return (
      <>
        {t > rein ? <circle cx={330} cy={540} r={235 * plopp(t, rein)} fill="#D9B79A" stroke="#B98A6A" strokeWidth={6} /> : null}
        {schnell
          ? <Band key="b" t={t} p={[[400, 540], [1920, 540]]} ware="erz" voll={120} rate={120} tempo={300} ab={mk2 + 0.4} fluss={mk2 + 0.4} dicke={62} />
          : <Band key="a" t={t} p={[[400, 540], [1920, 540]]} ware="erz" fluss={0} />}
        <Maschine t={t} x={330} y={540} art="miner" name="Miner Mk.1" ware="erz" laeuft={0} b={270} h={190} />
        {t < mk2 + 0.4 ? Array.from({length: haufen}, (_, i) => <Ding key={i} art="erz" x={300 + (i % 6) * 46} y={790 + Math.floor(i / 6) * 44} g={42} />) : null}
        <Schild t={t} x={1200} y={410} text={schnell ? 'Band Mk.2: 120/min' : 'Band Mk.1: 60/min'} ab={schnell ? mk2 + 0.4 : s[1].von + 1} gr={70} farbe={schnell ? F.gruen : F.tinte} />
        <Schild t={t} x={330} y={260} text="120/min" ab={rein + 2.8} gr={62} farbe={F.rot} />
        {t > rein ? <Text x={330} y={400} gr={40} dick={600} an={schnell ? 0 : weg(t, rein + 0.3, rein + 0.7)}>Reiner Erzknoten</Text> : null}
        {t > s[3].von && t < mk2 + 0.4 ? <Text x={620} y={860} gr={76} farbe={F.rot} anker="start" an={weg(t, s[3].von, s[3].von + 0.3)}>60 bleiben liegen!</Text> : null}
      </>
    );
  }
  if (t < suche) {
    return (
      <>
        {BAENDER.map((w, i) => {
          const an = weg(t, liste + 0.3 + [0, 0.2, 1.6, 3, 4.4, 6.4][i], liste + 0.9 + [0, 0.2, 1.6, 3, 4.4, 6.4][i]);
          const y = 215 + i * 132;
          return (
            <g key={w} opacity={Math.min(1, an * 3)}>
              <Text x={330} y={y + 24} gr={64} anker="end">{`Mk.${i + 1}`}</Text>
              <rect x={370} y={y - 40} width={(1180 * w * an) / 1200} height={80} rx={14} fill={i === 5 ? F.rot : F.blau} stroke={F.tinte} strokeWidth={5} />
              <Text x={400 + (1180 * w * an) / 1200} y={y + 24} gr={64} anker="start">{Math.round(w * an)}</Text>
            </g>
          );
        })}
        <Text x={1840} y={215} gr={44} dick={600} anker="end">Teile pro Minute</Text>
      </>
    );
  }
  const fund = s[7].von + 1.2;
  const lupe = 250 + weg(t, suche + 0.4, fund, 0, 860, rund);
  return (
    <>
      <Band t={t} p={[[0, 540], [980, 540]]} ware="erz" voll={120} rate={120} tempo={t < fund + 1 ? 150 : 300} dicke={66} fluss={-20} />
      <Band t={t} p={[[1240, 540], [1920, 540]]} ware="erz" voll={120} rate={t < fund + 1 ? 60 : 120} tempo={300} dicke={66} fluss={-20} />
      <Band t={t} p={[[980, 540], [1240, 540]]} ware="erz" voll={t < fund + 1 ? 60 : 120} rate={t < fund + 1 ? 60 : 120} tempo={t < fund + 1 ? 150 : 300} dicke={t < fund + 1 ? 44 : 66} fluss={-20} />
      <Schild t={t} x={480} y={410} text="Mk.2" gr={56} />
      <Schild t={t} x={1600} y={410} text="Mk.2" gr={56} />
      {t < fund + 1
        ? <Schild key="1" t={t} x={1110} y={790} text="Mk.1" ab={fund} gr={80} farbe={F.rot} />
        : <Schild key="2" t={t} x={1110} y={790} text="Mk.2" ab={fund + 1} gr={80} farbe={F.gruen} />}
      <g transform={`translate(${lupe} 540)`} fill="none" stroke={F.tinte} strokeLinecap="round">
        <circle r={150} strokeWidth={20} />
        <circle r={150} strokeWidth={8} stroke={F.gelb} />
        <path d="M110 110L220 220" strokeWidth={36} />
      </g>
      <Titel t={t} ab={suche + 0.2}>Such das langsamste Band!</Titel>
    </>
  );
};

/* ---------- 4 Materiallager ---------- */
const TEILE: [Ware, string][] = [['platte', 'Platten'], ['stange', 'Stangen'], ['kabel', 'Kabel'], ['beton', 'Beton'], ['verstaerkt', 'Verstärkte']];
const Lager = ({t, s}: P) => {
  if (t < s[2].von - 0.1) {
    return (
      <>
        <Tafel x={960} y={560} b={620} h={330} farbe={F.gelb}><Text x={0} y={-80} gr={64}>Werkbank</Text>
          <rect x={-240} y={-30} width={480} height={56} rx={16} fill={F.hell} stroke={F.tinte} strokeWidth={5} />
          <rect x={-234} y={-24} width={468 * ((t / 3) % 1)} height={44} rx={12} fill={F.rot} />
          <Ding art="platte" x={0} y={95} g={80} />
        </Tafel>
        <Person x={480} y={640} t={0} />
        <Text x={480} y={530} gr={70} an={weg(t, s[1].von + 0.8, s[1].von + 1.2)}>{'.'.repeat(1 + (Math.floor(t * 2.5) % 3))}</Text>
        <Titel t={t} ab={s[1].von + 0.5}>Warten statt bauen</Titel>
      </>
    );
  }
  const ab = s[2].von + 1.9;
  const box = s[3].von;
  const los = s[4].von - 0.6;
  const hol = s[5].von;
  const voll = Math.min(1, weg(t, los, s[6].von + 0.4, 0, 1, Easing.linear));
  const X = [280, 620, 960, 1300, 1640];
  const px = t < hol ? weg(t, los, hol - 0.4, 960, 2100, rund) : weg(t, hol, s[5].bis, -100, 2050, Easing.linear);
  return (
    <>
      {TEILE.map(([w, name], i) => {
        const a = ab + i * 0.62;
        return (
          <g key={w}>
            {t < box ? <Tafel x={X[i]} y={500} b={270} h={300} an={plopp(t, a)}><Ding art={w} x={0} y={-30} g={130} /><Text x={0} y={115} gr={46}>{name}</Text></Tafel> : null}
            {t >= box ? (
              <>
                <Band t={t} p={[[X[i], 400], [X[i], 640]]} ware={w} rate={30} ab={box + 0.9 + i * 0.1} fluss={los - 0.5} stopp={s[6].von + 0.6} />
                <Maschine t={t} x={X[i]} y={330} b={270} h={180} art={i === 4 ? 'fabrikator' : 'konstruktor'} name={i === 4 ? 'Fabrikator' : 'Konstruktor'} ware={w} ab={box + i * 0.1} laeuft={t > s[6].von + 0.6 ? 1e9 : los - 0.5} />
                <Maschine t={t} x={X[i]} y={720} b={270} h={180} art="lager" name="Container" ware={w} ab={box + 2 + i * 0.1} />
                {t > box + 2.5 ? <Stand x={X[i] - 135} y={825} b={270} h={40} voll={1} farbe={F.raster} /> : null}
                {t > box + 2.5 ? <rect x={X[i] - 129} y={831} width={258 * voll} height={28} rx={6} fill={F.gruen} /> : null}
                {t > s[6].von + 1.4 ? <Schild t={t} x={X[i]} y={520} text="Pause" ab={s[6].von + 1.4 + i * 0.08} gr={44} farbe={F.gruen} /> : null}
              </>
            ) : null}
          </g>
        );
      })}
      {t > los && t < s[6].von ? <Person x={px} y={950} t={t} /> : null}
      <Titel t={t} ab={s[2].von} bis={box - 0.1}>Was brauchst du ständig?</Titel>
    </>
  );
};

/* ---------- 5 Strom ---------- */
const Strom = ({t, s}: P) => {
  if (t < s[2].von - 0.1) {
    const knall = s[1].von + 2.7;
    const bedarf = 0.35 + weg(t, s[1].von, knall, 0, 0.55, Easing.linear);
    const aus = t > knall;
    return (
      <>
        {[0, 1, 2, 3, 4, 5].map((i) => (
          <Maschine key={i} t={t} x={1130 + (i % 3) * 270} y={430 + Math.floor(i / 3) * 260} art={aus ? 'generator' : i % 2 ? 'ofen' : 'konstruktor'} name={i % 2 ? 'Schmelzofen' : 'Konstruktor'} ware={i % 2 ? 'barren' : 'platte'} ab={s[1].von - 0.6 + i * 0.5} laeuft={aus ? 1e9 : 0} b={230} h={180} />
        ))}
        <rect x={190} y={280} width={620} height={600} rx={30} fill={F.hell} stroke={F.tinte} strokeWidth={7} />
        <rect x={270} y={840 - 500 * (aus ? 0.02 : bedarf)} width={170} height={500 * (aus ? 0.02 : bedarf)} fill={bedarf > 0.8 ? F.rot : F.gelb} />
        <path d="M230 440H770" stroke={F.gruen} strokeWidth={12} strokeDasharray="28 16" />
        <Text x={500} y={420} gr={52} anker="start" farbe={F.gruen}>Erzeugt</Text>
        <Text x={480} y={800} gr={52} anker="start">Bedarf</Text>
        {aus ? <Tafel x={960} y={560} b={1040} h={220} an={plopp(t, knall)} farbe={F.rot}><Text x={0} y={42} gr={124} farbe={F.hell}>Sicherung raus!</Text></Tafel> : null}
      </>
    );
  }
  const drei = s[3].von;
  const mw = s[4].von;
  const falle = s[5].von;
  const zwei = s[6].von + 0.3;
  const regel = s[7].von - 0.1;
  if (t > regel) {
    return (
      <>
        <Tafel x={560} y={560} b={640} h={420} an={plopp(t, regel + 1.3)}><Text x={0} y={-80} gr={130} farbe={F.gruen}>1.</Text><Text x={0} y={40} gr={88}>Neuer Strom</Text><path d="M20 95L-35 160H0L-20 210L40 135H5Z" fill={F.gelb} stroke={F.tinte} strokeWidth={5} transform="translate(-3 -18)" /></Tafel>
        <Pfeil x1={920} y1={560} x2={1010} y2={560} an={weg(t, regel + 2.1, regel + 2.4)} />
        <Tafel x={1370} y={560} b={640} h={420} an={plopp(t, regel + 2.4)}><Text x={0} y={-90} gr={150} farbe={F.blau}>2.</Text><Text x={0} y={70} gr={88}>Neue Maschinen</Text></Tafel>
      </>
    );
  }
  const X = [500, 830, 1160, 1490];
  const leer = t > falle + 3.8 && t < zwei + 0.6;
  return (
    <>
      <Band t={t} p={[[1920, 560], [380, 560]]} ware="kohle" ab={drei - 1.4} rate={60} dauer={1} />
      {[0, 1].map((r) => X.map((x, i) => (
        <Maschine key={`${r}${i}`} t={t} x={x} y={r ? 700 : 420} art="generator" name="Generator" ware={leer && r && i > 1 ? undefined : 'kohle'} ab={drei + (r * 4 + i) * 0.14} laeuft={leer && r && i > 1 ? 1e9 : drei + 1} b={250} h={170} />
      )))}
      {t > drei + 1.8 ? (
        <>
          <Band t={t} p={[[150, 280], [1620, 280]]} ware="wasser" ab={drei + 2.6} rate={45} tempo={200} dicke={36} rohr />
          {t > zwei ? <Band t={t} p={[[150, 850], [1620, 850]]} ware="wasser" ab={zwei} rate={45} tempo={200} dicke={36} rohr /> : null}
          {t <= zwei ? <Band t={t} p={[[1620, 280], [1720, 280], [1720, 850], [380, 850]]} ware="wasser" ab={drei + 3} rate={leer ? 12 : 30} tempo={200} dicke={36} rohr /> : null}
          <Band t={t} p={[[150, 850], [150, 280]]} ab={drei + 2.4} dicke={36} rohr />
          {[0, 1, 2].map((i) => <Maschine key={i} t={t} x={150} y={250 + i * 300} art="wasser" name="Wasser" ware="wasser" ab={drei + 2 + i * 0.2} laeuft={drei + 2.4} b={210} h={170} />)}
        </>
      ) : null}
      <Schild t={t} x={960} y={190} text="8 Generatoren : 3 Wasserextraktoren" ab={drei + 1} bis={mw} gr={56} />
      <Schild t={t} x={640} y={190} text="600 Megawatt" ab={mw + 0.4} bis={falle} gr={66} farbe={F.rot} />
      <Schild t={t} x={1250} y={190} text="120 Kohle/min" ab={mw + 2.2} bis={falle} gr={66} />
      <Schild t={t} x={620} y={190} text="Bedarf: 360 Wasser" ab={falle + 1.4} bis={zwei} gr={60} farbe={F.blau} />
      <Schild t={t} x={1310} y={190} text="1 Rohr: nur 300" ab={falle + 4} bis={zwei} gr={60} farbe={F.rot} />
      <Schild t={t} x={960} y={190} text="2 Rohre = genug für alle" ab={zwei + 0.1} gr={66} farbe={F.gruen} />
    </>
  );
};

/* ---------- 6 Taktrate ---------- */
const Balken = ({x, y, b, wert, max, farbe, text}: {x: number; y: number; b: number; wert: number; max: number; farbe: string; text: string}) => (
  <g>
    <rect x={x} y={y} width={b} height={62} rx={14} fill={F.hell} stroke={F.tinte} strokeWidth={5} />
    <rect x={x + 5} y={y + 5} width={Math.max(8, ((b - 10) * wert) / max)} height={52} rx={10} fill={farbe} />
    <Text x={x} y={y - 18} gr={48} anker="start">{text}</Text>
  </g>
);
const komma = (n: number, st = 1) => n.toFixed(st).replace('.', ',');
const Takt = ({t, s}: P) => {
  if (t < s[2].von - 0.1) {
    const w = Math.sin(t * 5) * 8;
    return (
      <>
        <g transform={`translate(620 600) scale(2.4)`}>
          <path d={`M-110 30 C-110 -20 -50 ${-55 + w / 3} 0 -40 C40 ${-30 - w / 3} 70 -10 100 -8 C130 -5 125 32 100 34 H-95 C-105 36 -110 36 -110 30Z`} fill="#5FB4D8" stroke={F.tinte} strokeWidth={4} />
          <path d={`M88 -8 L${98 + w / 3} -42 M108 -5 L${124 + w / 3} -34`} stroke={F.tinte} strokeWidth={4} strokeLinecap="round" />
          <circle cx={98} cy={8} r={5} fill={F.tinte} />
          {[-60, -20, 20].map((x) => <path key={x} d={`M${x} -32 l12 14 l-10 2 l12 16`} stroke={F.hell} strokeWidth={5} fill="none" strokeLinejoin="round" opacity={0.6 + 0.4 * Math.sin(t * 9 + x)} />)}
        </g>
        <Pfeil x1={960} y1={600} x2={1090} y2={600} an={weg(t, s[1].von + 1.5, s[1].von + 1.9)} />
        <Tafel x={1430} y={600} b={560} h={320} an={plopp(t, s[1].von + 0.5)}><Text x={0} y={-30} gr={100}>MAM</Text><Text x={0} y={80} gr={62} dick={600}>Taktrate frei</Text></Tafel>
      </>
    );
  }
  const hoch = s[3].von;
  const halb = s[4].von - 0.1;
  const miner = s[5].von - 0.1;
  if (t < halb) {
    const p = 100 + 150 * weg(t, hoch + 0.4, hoch + 1.8, 0, 1, rund);
    const mw = 4 * (p / 100) ** 1.321928;
    return (
      <>
        <Maschine t={t} x={480} y={560} b={460} h={360} art="konstruktor" name="Konstruktor" ware="platte" laeuft={s[2].von} takt={p > 200 ? 0.6 : 1.5} />
        <Schild t={t} x={480} y={830} text={`${Math.round(p)} %`} gr={84} farbe={p > 200 ? F.rot : F.tinte} />
        <Balken x={900} y={420} b={840} wert={p} max={340} farbe={F.gruen} text={`Ausstoß: ${komma(p / 100)}-fach`} />
        <Balken x={900} y={620} b={840} wert={(mw / 4) * 100} max={340} farbe={F.rot} text={`Strom: ${komma(mw)} Megawatt`} />
      </>
    );
  }
  if (t < miner) {
    const zwei = halb + 1.6;
    const fazit = halb + 5.2;
    return (
      <>
        <Maschine t={t} x={480} y={440} b={300} h={220} art="konstruktor" name="Konstruktor" ware="platte" laeuft={0} takt={1} />
        <Schild t={t} x={480} y={610} text="100 %" gr={52} />
        <Text x={960} y={470} gr={130} an={weg(t, zwei, zwei + 0.3)}>=</Text>
        <Maschine t={t} x={1270} y={440} b={280} h={220} art="konstruktor" name="Konstruktor" ware="platte" ab={zwei} laeuft={0} takt={2} />
        <Maschine t={t} x={1600} y={440} b={280} h={220} art="konstruktor" name="Konstruktor" ware="platte" ab={zwei + 0.2} laeuft={0} takt={2} />
        <Schild t={t} x={1270} y={610} text="50 %" ab={zwei + 0.4} gr={52} farbe={F.gruen} />
        <Schild t={t} x={1600} y={610} text="50 %" ab={zwei + 0.5} gr={52} farbe={F.gruen} />
        <Text x={480} y={800} gr={92} an={weg(t, fazit - 1.4, fazit - 1)}>4 MW</Text>
        <Text x={1435} y={800} gr={92} farbe={F.gruen} an={weg(t, fazit - 0.8, fazit - 0.4)}>3,2 MW</Text>
        <Schild t={t} x={960} y={910} text="20 % weniger Strom" ab={fazit} gr={72} farbe={F.gruen} />
      </>
    );
  }
  const n = Math.min(3, Math.max(0, Math.floor((t - miner - 0.9) / 0.6) + 1));
  return (
    <>
      <circle cx={620} cy={570} r={280} fill="#D9B79A" stroke="#B98A6A" strokeWidth={6} />
      <Band t={t} p={[[800, 570], [1920, 570]]} ware="erz" voll={270} rate={60 + n * 30} tempo={360} fluss={miner - 5} dicke={62} />
      <Maschine t={t} x={620} y={570} b={400} h={300} art="miner" name="Miner Mk.1" ware="erz" laeuft={miner} takt={1.6 / (1 + n / 2)} />
      {[0, 1, 2].map((i) => {
        const a = plopp(t, miner + 0.9 + i * 0.6);
        return a > 0 && n > i ? <path key={i} d="M0 -48L24 -10L12 44H-12L-24 -10Z" fill="#5FB4D8" stroke={F.tinte} strokeWidth={6} transform={`translate(${520 + i * 100} 345) scale(${a})`} /> : null;
      })}
      <Schild t={t} x={1350} y={420} text={`${60 + n * 30} Erz pro Minute`} gr={78} farbe={n === 3 ? F.rot : F.tinte} />
      <Text x={1350} y={730} gr={56} dick={600} an={weg(t, miner + 1.8, miner + 2.2)}>{`${100 + n * 50} % mit ${n} Energiefragment${n === 1 ? '' : 'en'}`}</Text>
    </>
  );
};

/* ---------- 7 Festplatten ---------- */
const Rezept = ({x, an, titel, von, nach, farbe = F.hell, dreh = 1}: {x: number; an: number; titel: string; von: Ware; nach: Ware; farbe?: string; dreh?: number}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} 600) scale(${an * Math.abs(dreh)} ${an})`}>
      <rect x={-240} y={-190} width={480} height={380} rx={28} fill={farbe} stroke={F.tinte} strokeWidth={7} />
      <Text x={0} y={-105} gr={titel.length > 13 ? 50 : 56}>{titel}</Text>
      <Ding art={von} x={-120} y={45} g={120} />
      <Ding art={nach} x={125} y={45} g={120} />
      <Pfeil x1={-38} y1={45} x2={38} y2={45} an={1} farbe={F.tinte} />
    </g>
  );
const Platte = ({t, s}: P) => {
  if (t < s[2].von - 0.1) {
    return (
      <>
        <path d="M330 260 C600 170 900 250 1150 210 C1450 170 1650 330 1600 560 C1570 800 1300 930 1000 890 C700 930 380 900 310 680 C260 520 250 330 330 260Z" fill="#CFDDB8" stroke={F.tinte} strokeWidth={7} />
        {Array.from({length: 16}, (_, i) => {
          const a = plopp(t, s[1].von + 0.2 + i * 0.12);
          const x = 420 + (i % 6) * 205 + random(`fx${i}`) * 90;
          const y = 340 + Math.floor(i / 6) * 190 + random(`fy${i}`) * 90;
          return a > 0 ? (
            <g key={i} transform={`translate(${x} ${y}) scale(${a})`}>
              <rect x={-36} y={-28} width={72} height={56} rx={8} fill={F.gelb} stroke={F.tinte} strokeWidth={5} />
              <circle cx={-8} r={17} fill={F.hell} stroke={F.tinte} strokeWidth={4} /><circle cx={-8} r={4} fill={F.tinte} />
              <path d="M22 -14V14" stroke={F.tinte} strokeWidth={5} />
            </g>
          ) : null;
        })}
      </>
    );
  }
  const wahl = s[2].von + 2.6;
  const wurf = s[3].von + 1.5;
  const guss = s[4].von - 0.1;
  const lang = s[5].von - 0.1;
  if (t < guss) {
    const rest = 600 * (1 - weg(t, s[2].von, wahl - 0.1, 0, 1, Easing.linear));
    const d = Math.cos(weg(t, wurf, wurf + 0.9, 0, Math.PI * 3, rund));
    const neu = t > wurf + 0.45;
    return t < wahl ? (
      <Tafel x={960} y={580} b={900} h={420}><Text x={0} y={-70} gr={80}>Analyse im MAM</Text><Text x={0} y={120} gr={190} farbe={F.rot}>{`${Math.floor(rest / 60)}:${String(Math.floor(rest % 60)).padStart(2, '0')}`}</Text></Tafel>
    ) : (
      <>
        <Titel t={t} ab={wahl} bis={s[3].von}>Such dir eins aus</Titel>
        <Titel t={t} ab={wurf - 0.8} farbe={F.rot}>1x neu würfeln</Titel>
        <Rezept x={620} an={plopp(t, wahl)} dreh={d} titel={neu ? 'Gussschraube' : 'Eisendraht'} von="barren" nach={neu ? 'schraube' : 'draht'} />
        <Rezept x={1300} an={plopp(t, wahl + 0.25)} dreh={d} titel={neu ? 'Genietete Platte' : 'Verschr. Rahmen'} von={neu ? 'draht' : 'schraube'} nach={neu ? 'verstaerkt' : 'rahmen'} />
      </>
    );
  }
  if (t < lang) return <Rezept x={960} an={plopp(t, guss) * 1.35} titel="Gussschraube" von="barren" nach="schraube" farbe="#F9DFA6" />;
  const direkt = s[6].von;
  const y1 = 370;
  const y2 = 740;
  return (
    <>
      <Band t={t} p={[[60, y1], [1860, y1]]} fluss={1e9} ab={lang} dauer={1} />
      <Band t={t} p={[[60, y1], [560, y1]]} ware="barren" rate={30} ab={lang} />
      <Band t={t} p={[[700, y1], [1150, y1]]} ware="stange" rate={30} ab={lang + 1.4} />
      <Band t={t} p={[[1300, y1], [1860, y1]]} ware="schraube" ab={lang + 2.6} />
      <Maschine t={t} x={640} y={y1} b={280} h={200} art="konstruktor" name="Konstruktor" ware="stange" ab={lang + 0.6} laeuft={lang + 1.4} />
      <Maschine t={t} x={1230} y={y1} b={280} h={200} art="konstruktor" name="Konstruktor" ware="schraube" ab={lang + 2.2} laeuft={lang + 2.6} />
      {t > direkt ? (
        <>
          <Band t={t} p={[[60, y2], [860, y2]]} ware="barren" rate={30} ab={direkt} />
          <Band t={t} p={[[1060, y2], [1860, y2]]} ware="schraube" ab={direkt + 1.8} />
          <Maschine t={t} x={960} y={y2} b={320} h={220} art="konstruktor" name="Konstruktor" ware="schraube" ab={direkt + 0.5} laeuft={direkt + 1.5} />
          <Text x={960} y={y2 + 180} gr={60} farbe={F.gruen} an={weg(t, direkt + 0.8, direkt + 1.2)}>Gussschraube</Text>
        </>
      ) : null}
      <Kreuz x={640} y={y1} g={110} an={plopp(t, s[7].von + 0.6)} />
    </>
  );
};

/* ---------- 8 Schredder ---------- */
const Schredder = ({t, s}: P) => {
  const voll1 = s[1].von + 0.6;
  const umbau = s[2].von;
  const start = s[4].von;
  const ueber = start + 1.9;
  const punkte = s[5].von;
  const neu = t >= umbau + 0.4;
  const stand = !neu ? weg(t, voll1 - 2, voll1, 0.7, 1, Easing.linear) : weg(t, start, ueber, 0.25, 1, Easing.linear);
  const punkteZahl = Math.floor(Math.max(0, t - punkte) * 137);
  return (
    <>
      {!neu ? <Band key="a" t={t} p={[[420, 420], [1500, 420]]} ware="platte" fluss={-20} stopp={voll1} /> : (
        <>
          <Band t={t} p={[[420, 420], [960, 420]]} ware="platte" fluss={umbau - 9} stopp={t < start ? umbau : 1e9} tempo={260} />
          <Band t={t} p={[[960, 420], [1500, 420]]} ware="platte" ab={umbau} fluss={start} stopp={ueber + 0.2} tempo={260} />
          <Band t={t} p={[[960, 420], [960, 800], [1400, 800]]} ware="platte" ab={s[3].von + 1.4} fluss={ueber} tempo={260} />
        </>
      )}
      <Maschine t={t} x={330} y={420} b={300} h={220} art="konstruktor" name="Konstruktor" ware="platte" laeuft={(!neu && t > voll1) || (neu && t < start) ? 1e9 : 0} />
      <Maschine t={t} x={1570} y={420} b={300} h={220} art="lager" name="Lager" ware="platte" />
      <Stand x={1740} y={310} b={56} h={220} voll={stand} farbe={stand > 0.98 ? F.rot : F.gruen} />
      {!neu && t > voll1 ? <Schild t={t} x={940} y={300} text="Alles steht!" ab={voll1 + 0.5} gr={76} farbe={F.rot} /> : null}
      <Knoten t={t} x={960} y={420} art="schlau" ab={umbau + 0.5} />
      {t > umbau + 0.8 && t < s[3].von ? <Text x={960} y={320} gr={60} farbe={F.lila} an={weg(t, umbau + 0.8, umbau + 1.2)}>Intelligenter Splitter</Text> : null}
      <Schild t={t} x={1210} y={330} text="Lager" ab={s[3].von + 0.5} gr={48} />
      <Schild t={t} x={1140} y={715} text="Überlauf" ab={s[3].von + 2.2} gr={48} farbe={F.lila} />
      {t > s[3].von + 1.8 ? <Maschine t={t} x={1500} y={800} b={360} h={230} art="schredder" name="Schredder" ab={s[3].von + 1.8} laeuft={ueber + 1.5} takt={0.5} /> : null}
      {t > ueber + 1.5 ? [0, 1, 2].map((i) => <rect key={i} x={1400 + i * 80} y={795} width={42} height={42} rx={6} fill={F.lila} transform={`rotate(${t * 260 * (i % 2 ? 1 : -1)} ${1421 + i * 80} 816)`} />) : null}
      {t > punkte ? (
        <Tafel x={460} y={780} b={640} h={290} an={plopp(t, punkte)}>
          <Text x={0} y={-15} gr={110} farbe={F.lila}>{punkteZahl.toLocaleString('de-DE')}</Text>
          <Text x={0} y={90} gr={58} dick={600}>{t < punkte + 1.6 ? 'Punkte' : 'Punkte → Coupons'}</Text>
        </Tafel>
      ) : null}
      <Schild t={t} x={1500} y={960} text="30 Megawatt" ab={s[6].von + 1.2} gr={62} farbe={F.rot} />
    </>
  );
};

/* ---------- 9 Fehlersuche ---------- */
const Fehler = ({t, s}: P) => {
  const X = [260, 660, 1060, 1460];
  const N: [string, Ware, 'ofen' | 'konstruktor' | 'fabrikator'][] = [['Schmelzofen', 'barren', 'ofen'], ['Konstruktor', 'stange', 'konstruktor'], ['Konstruktor', 'schraube', 'konstruktor'], ['Fabrikator', 'verstaerkt', 'fabrikator']];
  const zwei = s[4].von - 0.1;
  const y = 540;
  if (t < zwei) {
    const h1 = s[2].von + 1;
    const h2 = s[3].von;
    const i = t < h1 ? 3 : t < h2 + 0.3 ? 2 : 1;
    const zx = t < h1 ? X[3] : t < h2 + 0.3 ? weg(t, h1, h1 + 0.6, X[3], X[2], rund) : weg(t, h2 + 0.3, h2 + 0.9, X[2], X[1], rund);
    const fund = h2 + 1.1;
    const heil = s[3].bis - 0.5;
    return (
      <>
        <Band t={t} p={[[0, y], [X[1] - 210, y]]} ware="barren" fluss={-20} stopp={heil < t ? 1e9 : -5} />
        <Band t={t} p={[[X[1] - (t > heil ? 215 : 130), y], [X[1], y]]} ware="barren" fluss={heil} />
        <Band t={t} p={[[X[1], y], [X[2], y]]} ware="stange" fluss={heil + 0.5} />
        <Band t={t} p={[[X[2], y], [X[3], y]]} ware="schraube" fluss={heil + 1} />
        <Band t={t} p={[[X[3], y], [1920, y]]} ware="verstaerkt" fluss={heil + 1.5} rate={20} />
        {N.map(([n, w, a], k) => <Maschine key={k} t={t} x={X[k]} y={y} b={250} h={190} art={a} name={n} ware={w} laeuft={t > heil + k * 0.3 ? 0 : 1e9} />)}
        {t > s[1].von ? <Pfeil x1={zx - 60} y1={250} x2={zx - 60} y2={410} an={weg(t, s[1].von, s[1].von + 0.4)} /> : null}
        {t > s[1].von + 1.8 && t < fund ? <Schild t={t} x={X[i]} y={740} text="Eingang leer" ab={s[1].von + 1.8} gr={56} farbe={F.rot} /> : null}
        {t > fund && t < heil ? <Schild t={t} x={X[1] - 170} y={740} text="Hier fehlt ein Stück Band!" ab={fund} gr={62} farbe={F.rot} /> : null}
        <Haken x={X[1] - 170} y={740} g={60} an={plopp(t, heil)} />
      </>
    );
  }
  const ende = s[5].von - 0.1;
  if (t < ende)
    return (
      <>
        <Band t={t} p={[[0, y], [560, y]]} ware="stange" fluss={-20} stopp={zwei - 1} />
        <Band t={t} p={[[560, y], [1360, y]]} ware="schraube" fluss={-20} stopp={zwei - 1} />
        <Maschine t={t} x={560} y={y} b={300} h={220} art="konstruktor" name="Konstruktor" ware="schraube" />
        <Maschine t={t} x={1360} y={y} b={340} h={240} art="fabrikator" name="Fabrikator" ware="verstaerkt" />
        <Schild t={t} x={920} y={420} text="Ausgang voll" ab={zwei + 0.5} gr={60} farbe={F.rot} />
        <Pfeil x1={760} y1={780} x2={1240} y2={780} an={weg(t, zwei + 1.5, zwei + 2)} />
        <Text x={1000} y={880} gr={70} an={weg(t, zwei + 1.5, zwei + 1.9)}>Such dahinter!</Text>
      </>
    );
  return (
    <>
      <Tafel x={560} y={570} b={660} h={400} an={plopp(t, ende + 0.1)}><Text x={0} y={-60} gr={68}>Rückwärts suchen</Text><Haken x={0} y={70} g={75} an={plopp(t, ende + 0.6)} /></Tafel>
      <Tafel x={1360} y={570} b={660} h={400} an={plopp(t, ende + 1.2)}><Text x={0} y={-60} gr={68}>Alles abreißen</Text><g transform="translate(0 70)"><Kreuz x={0} y={0} g={55} an={plopp(t, ende + 1.7)} /></g></Tafel>
    </>
  );
};

/* ---------- 10 Fundamente ---------- */
const Boden = ({x, y, n, m, an = 1}: {x: number; y: number; n: number; m: number; an?: number}) => (
  <g transform={`translate(${x} ${y})`}>
    {Array.from({length: n * m}, (_, i) => {
      const a = Math.min(1, Math.max(0, an * (n * m + 3) - i));
      return a > 0 ? <rect key={i} x={(i % n) * 130 + 65 - 63 * a} y={Math.floor(i / n) * 130 + 65 - 63 * a} width={126 * a} height={126 * a} rx={8} fill="#C9CDD0" stroke={F.grau} strokeWidth={5} /> : null;
    })}
  </g>
);
const Modul = ({t, x, y, ab = -9}: {t: number; x: number; y: number; ab?: number}) => {
  const a = plopp(t, ab);
  return a <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${a})`}>
      <Boden x={-195} y={-195} n={3} m={3} />
      <Band t={t} p={[[-195, 0], [195, 0]]} ware="barren" rate={40} fluss={ab + 0.4} />
      <Maschine t={t} x={0} y={-100} b={220} h={130} art="konstruktor" name="Konstruktor" ware="platte" laeuft={0} />
      <Maschine t={t} x={0} y={110} b={220} h={130} art="konstruktor" name="Konstruktor" ware="platte" laeuft={0} />
    </g>
  );
};
const RasterTipp = ({t, s}: P) => {
  const grund = s[2].von - 0.1;
  const weit = s[3].von - 0.1;
  const platz = s[4].von - 0.1;
  const plan = s[5].von - 0.1;
  if (t < grund)
    return (
      <>
        {[[430, 420, -14], [900, 560, 9], [1390, 400, 21], [620, 800, 17], [1230, 800, -8]].map(([x, y, w], i) => (
          <g key={i} transform={`rotate(${w} ${x} ${y})`}><Maschine t={t} x={x} y={y} b={260} h={180} art={i % 2 ? 'ofen' : 'konstruktor'} name={i % 2 ? 'Schmelzofen' : 'Konstruktor'} ware={i % 2 ? 'barren' : 'platte'} ab={s[1].von - 0.5 + i * 0.25} /></g>
        ))}
        <Band t={t} p={[[560, 390], [770, 545]]} ab={s[1].von + 1.4} />
        <Band t={t} p={[[1035, 590], [1210, 500], [1265, 370]]} ab={s[1].von + 1.8} />
        <Kreuz x={670} y={470} g={55} an={plopp(t, s[1].von + 2.6)} />
        <Kreuz x={1210} y={500} g={55} an={plopp(t, s[1].von + 2.9)} />
      </>
    );
  if (t < weit) {
    const ein = grund + 2.9;
    const p = weg(t, ein, ein + 0.35);
    return (
      <>
        {t < ein + 0.4
          ? <g transform={`translate(${760 + 20 * (1 - p)} ${430 - 25 * (1 - p)}) rotate(${17 * (1 - p)} 195 195)`} opacity={0.6 + 0.4 * p}><Boden x={65} y={65} n={2} m={2} /></g>
          : <Boden x={435} y={300} n={8} m={4} an={weg(t, ein + 0.4, ein + 1.8, 0, 1, Easing.linear)} />}
        <g transform={`translate(330 830) scale(${1 - 0.08 * weg(t, grund + 1.6, grund + 1.8)})`}>
          <rect x={-170} y={-70} width={340} height={150} rx={26} fill={F.tinte} />
          <rect x={-170} y={-84} width={340} height={140} rx={26} fill={t > grund + 1.6 ? F.gelb : F.hell} stroke={F.tinte} strokeWidth={7} />
          <Text x={0} y={16} gr={80}>Strg</Text>
        </g>
        <Schild t={t} x={960} y={200} text="Weltraster eingerastet" ab={ein + 0.4} gr={66} farbe={F.gruen} />
      </>
    );
  }
  if (t < platz)
    return (
      <>
        <Boden x={100} y={280} n={4} m={4} />
        <Boden x={1270} y={280} n={4} m={4} />
        <Band t={t} p={[[360, 605], [1560, 605]]} ware="barren" ab={weit + 1.6} dauer={1} />
        <Maschine t={t} x={360} y={605} b={280} h={200} art="ofen" name="Schmelzofen" ware="barren" laeuft={weit} />
        <Maschine t={t} x={1560} y={605} b={280} h={200} art="konstruktor" name="Konstruktor" ware="platte" laeuft={weit + 3} />
        <Haken x={960} y={450} g={70} an={plopp(t, weit + 2.6)} />
      </>
    );
  if (t < plan) {
    const a = weg(t, platz + 1.1, platz + 1.5);
    return (
      <>
        <Boden x={310} y={210} n={10} m={6} />
        {[0, 1, 2, 3].map((i) => <Maschine key={i} t={t} x={505 + i * 300} y={340} b={240} h={180} art="ofen" name="Schmelzofen" ware="barren" laeuft={0} />)}
        {[0, 1, 2, 3].map((i) => <Maschine key={i} t={t} x={505 + i * 300} y={860} b={240} h={180} art="konstruktor" name="Konstruktor" ware="platte" laeuft={0} />)}
        <rect x={960 - 650 * a} y={472} width={1300 * a} height={256} rx={20} fill={F.gruen} opacity={0.35} />
        <Text x={960} y={630} gr={100} farbe={F.tinte} an={a}>Platz lassen!</Text>
        {t > platz + 3.6 ? <Band t={t} p={[[310, 675], [1610, 675]]} ware="barren" ab={platz + 3.6} /> : null}
      </>
    );
  }
  return (
    <>
      <Titel t={t} ab={plan + 1.6} y={195}>1x planen, immer wieder setzen</Titel>
      <Modul t={t} x={400} y={560} ab={plan} />
      <Modul t={t} x={960} y={560} ab={plan + 3.4} />
      <Modul t={t} x={1520} y={560} ab={plan + 4.1} />
      <rect x={185} y={345} width={430} height={430} rx={18} fill="none" stroke={F.blau} strokeWidth={12} strokeDasharray="34 20" opacity={weg(t, plan + 0.6, plan + 1)} />
      <Text x={400} y={860} gr={56} farbe={F.blau} an={weg(t, plan + 0.8, plan + 1.2)}>Bauplan-Designer</Text>
    </>
  );
};

/* ---------- Beispiel, Bonus, Ende ---------- */
const Beispiel = ({t, s}: P) => {
  const o = s[0].von;
  const v = {
    miner: s[2].von, ofen: s[3].von, fusion: s[3].von + 1, linie: s[4].von, teilen: s[4].von + 3, schrauben: s[5].von, fabrikator: s[6].von, ausgang: s[6].von + 1.7,
  };
  const fahrt = [
    {t: o, x: 540, y: 850, z: 0.55}, {t: s[2].von, x: 540, y: 200, z: 1.7}, {t: s[3].von + 0.6, x: 540, y: 400, z: 1.45}, {t: s[4].von + 0.8, x: 540, y: 760, z: 1.45},
    {t: s[5].von + 0.6, x: 830, y: 1050, z: 1.6}, {t: s[6].von + 0.6, x: 580, y: 1350, z: 1.35}, {t: s[7].von + 0.3, x: 200, y: 850, z: 0.55},
  ];
  const vorschau = t < s[2].von - 0.5;
  return (
    <>
      <Welt blick={kamera(t, fahrt)} breite={1920} hoehe={1080}>
        <PlattenFabrik t={t} p={vorschau ? FERTIG : v} zahlen={!vorschau && t < s[7].von} />
      </Welt>
      {vorschau ? <Schild t={t} x={1500} y={540} text="5 pro Minute" ab={s[1].von + 1} gr={72} farbe={F.rot} /> : null}
      {t > s[7].von ? (
        <Tafel x={530} y={560} b={760} h={520} an={plopp(t, s[7].von + 0.1)}>
          <Text x={0} y={-60} gr={190} farbe={F.rot}>48 MW</Text>
          <Text x={0} y={60} gr={64}>8 Maschinen + Miner</Text>
          <Text x={0} y={150} gr={64}>5 Platten pro Minute</Text>
        </Tafel>
      ) : null}
    </>
  );
};
const Kugel = ({x, y, r, t}: {x: number; y: number; r: number; t: number}) => (
  <g transform={`translate(${x} ${y + Math.sin(t * 2.4) * 12})`}>
    <circle r={r} fill="#B0467B" stroke={F.tinte} strokeWidth={7} />
    <circle r={r * 0.62} fill="none" stroke="#F0A8C8" strokeWidth={r * 0.1} strokeDasharray={`${r * 0.5} ${r * 0.3}`} transform={`rotate(${t * 60})`} />
    <circle r={r * 0.22} fill="#F0A8C8" />
  </g>
);
const Bonus = ({t, s}: P) => {
  if (t < s[2].von - 0.1) return <><Kugel x={960} y={560} r={210} t={t} /><Titel t={t} ab={s[1].von}>Mercer-Sphären suchen!</Titel></>;
  const los = s[2].von + 0.2;
  return (
    <>
      <Band t={t} p={[[0, 560], [420, 560]]} ware="platte" fluss={los - 3} />
      <Tafel x={500} y={560} b={380} h={380} farbe={F.lila}><Text x={0} y={155} gr={46} farbe={F.hell}>Depot</Text></Tafel>
      <Kugel x={500} y={520} r={95} t={t} />
      {(['platte', 'kabel', 'beton', 'verstaerkt'] as Ware[]).map((w, i) => {
        const p = ((t - los) * 0.55 + i / 4) % 1;
        return t > los + 0.6 ? <g key={w} opacity={Math.min(1, 4 * p, 4 * (1 - p))}><Ding art={w} x={640 + 780 * p} y={500 - 260 * Math.sin(p * Math.PI)} g={74} /></g> : null;
      })}
      <g transform="translate(1500 600) scale(2)"><Person x={0} y={0} t={0} /></g>
      <Text x={960} y={900} gr={84} an={weg(t, s[3].von, s[3].von + 0.4)}>Nie wieder zum Lager rennen</Text>
    </>
  );
};
const Ende = ({t, s}: P) => {
  const cta = s[1].von - 0.1;
  if (t < cta)
    return (
      <>
        {TIPPS.map((z, i) => {
          const a = weg(t, s[0].von + i * 0.18, s[0].von + i * 0.18 + 0.4);
          return (
            <g key={z.id} opacity={a} transform={`translate(${150 + Math.floor(i / 5) * 850 + (1 - a) * -60} ${220 + (i % 5) * 160})`}>
              <rect x={0} y={-58} width={116} height={116} rx={24} fill={FARBEN[i % 5]} stroke={F.tinte} strokeWidth={5} />
              <Text x={58} y={24} gr={68} farbe={FARBEN[i % 5] === F.gelb ? F.tinte : F.hell}>{i + 1}</Text>
              <Text x={150} y={20} gr={58} anker="start">{z.karte}</Text>
            </g>
          );
        })}
      </>
    );
  const abo = s[2].von;
  return (
    <>
      <Welt blick={{t, x: 540, y: 500 + (t - cta) * 40, z: 1.15}} breite={1920} hoehe={1080}><PlattenFabrik t={t} p={FERTIG} zahlen={false} /></Welt>
      <Tafel x={960} y={230} b={1420} h={220} an={plopp(t, cta)}>
        <Text x={0} y={36} gr={88}>{t < abo ? 'Welcher Tipp hilft dir am meisten?' : 'Mehr Baupläne? Abonnieren!'}</Text>
      </Tafel>
    </>
  );
};

/* ---------- Film ---------- */
const BILD: Record<string, (p: P) => ReactNode> = {
  intro: Intro, rechnen: Rechnen, linie: Linie, band: Baender, lager: Lager, strom: Strom, takt: Takt, platte: Platte, schredder: Schredder, fehler: Fehler, raster: RasterTipp, beispiel: Beispiel, bonus: Bonus, ende: Ende,
};
const START = szenen.map((z, i) => (i ? z.von - 0.45 : 0));

const Karte = ({t, z, nr}: {t: number; z: (typeof szenen)[number]; nr: number}) => {
  const farbe = nr < 0 ? (z.id === 'beispiel' ? F.gruen : F.rot) : FARBEN[nr % 5];
  const schrift = farbe === F.gelb ? F.tinte : F.hell;
  const ab = z.von - 0.45;
  const raus = weg(t, z.saetze[1].von - 0.45, z.saetze[1].von - 0.05, 0, 1, rund);
  if (raus >= 1) return null;
  const rein = weg(t, ab, ab + 0.4, 0, 1);
  return (
    <g transform={`translate(${-1920 * (1 - rein) + 1920 * raus} 0)`}>
      <rect width={1920} height={1080} fill={farbe} />
      <path d="M-60 0V1080M1980 0V1080" stroke={F.tinte} strokeWidth={120} />
      {nr >= 0 ? (
        <>
          <Text x={960} y={560} gr={480} farbe={schrift}>{nr + 1}</Text>
          <Text x={960} y={800} gr={130} farbe={schrift} an={weg(t, z.von + 0.3, z.von + 0.7)}>{z.karte}</Text>
        </>
      ) : <Text x={960} y={590} gr={z.karte.length > 16 ? 130 : 160} farbe={schrift}>{z.karte}</Text>}
    </g>
  );
};

export const Tipps = () => {
  const frame = useCurrentFrame();
  const t = frame / FPS;
  let i = 0;
  while (i + 1 < szenen.length && t >= START[i + 1] + (szenen[i + 1].karte ? 0.4 : 0)) i++;
  // Während die Karte hereinfährt, bleibt die alte Szene darunter sichtbar.
  const karte = szenen.findIndex((z, k) => z.karte && t >= START[k] && t < z.saetze[1].von);
  const z = szenen[i];
  const Szenenbild = BILD[z.id];
  const nr = TIPPS.indexOf(z);
  return (
    <AbsoluteFill style={{backgroundColor: F.grund}}>
      <svg viewBox="0 0 1920 1080" style={{position: 'absolute', inset: 0}}>
        <path d={[...Array.from({length: 24}, (_, k) => `M${k * 80 + 40} 0V1080`), ...Array.from({length: 14}, (_, k) => `M0 ${k * 80 + 20}H1920`)].join('')} stroke={F.raster} strokeWidth={3} />
        <Szenenbild t={t} s={z.saetze} />
        {z.karte ? (
          <g transform="translate(50 40)">
            <rect width={z.karte.length * 24 + (nr >= 0 ? 110 : 50)} height={74} rx={18} fill={F.tinte} />
            {nr >= 0 ? <><rect width={80} height={74} rx={18} fill={FARBEN[nr % 5]} /><Text x={40} y={53} gr={46} farbe={FARBEN[nr % 5] === F.gelb ? F.tinte : F.hell}>{nr + 1}</Text></> : null}
            <Text x={nr >= 0 ? 102 : 24} y={52} gr={42} farbe={F.hell} anker="start">{z.karte}</Text>
          </g>
        ) : null}
        {karte >= 0 ? <Karte t={t} z={szenen[karte]} nr={TIPPS.indexOf(szenen[karte])} /> : null}
        <rect y={1066} width={(1920 * t) / tippsDauer} height={14} fill={F.rot} />
      </svg>
      <Audio src={staticFile('ton/tipps.wav')} />
      <Audio src={staticFile('ton/musik.wav')} loop volume={(f) => 0.07 * interpolate(f, [0, 8, (tippsDauer - 2.5) * FPS, tippsDauer * FPS - 1], [0, 1, 1, 0], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'})} />
      {szenen.filter((k) => k.karte).map((k) => (
        <Sequence key={k.id} from={Math.round((k.von - 0.3) * FPS)} durationInFrames={10} layout="none"><Audio src={staticFile('ton/plopp.wav')} volume={0.4} /></Sequence>
      ))}
    </AbsoluteFill>
  );
};
