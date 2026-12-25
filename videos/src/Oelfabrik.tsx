import type {ReactNode} from 'react';
import {F, Raster, Text, Welt, kamera, plopp, rund, weg, type Blick} from './basis';
import {LangRahmen, Liste, type Bilder, type Kapitel} from './Lang';
import {Rohr, Traeger} from './Stahlfabrik';
import {Band, Ding, Maschine, Schild, type Ware} from './teile';
import {LINIE, Ort} from './woche2/hilfen';
import {Haken, Kreuz, Pfeil, Tafel} from './zeichen';
import zeiten from './oelfabrik-zeiten.json';

export const oelfabrikSzenen: Kapitel[] = zeiten;
const NIE = 1e9;
const ROHR = '#C5CDD2';

/** Bauzustand der Ölfabrik: Zeitpunkt, zu dem ein Teil erscheint. stau = Rückstand voll, alles steht. */
type Bau = {pumpe: number; oel: number; kunst: number; gummi: number; waren: number; rest: number; fuenf: number; gen: number; puffer?: number; stau?: number};
export const FERTIG: Bau = {pumpe: -60, oel: -60, kunst: -60, gummi: -60, waren: -60, rest: -60, fuenf: -60, gen: -60};
const LEER: Bau = {pumpe: NIE, oel: NIE, kunst: NIE, gummi: NIE, waren: NIE, rest: NIE, fuenf: NIE, gen: NIE};
const RAFF = [500, 820, 1140, 1460];

export const Oelwerk = ({t, p}: {t: number; p: Bau}) => {
  const stopp = p.stau ?? NIE;
  const steht = t > stopp;
  const ab = (i: number) => (i < 2 ? p.kunst + i * 0.4 : p.gummi + (i - 2) * 0.4);
  return (
    <g>
      <ellipse cx={120} cy={760} rx={190} ry={120} fill="#6A5F73" stroke="#3B3344" strokeWidth={6} />
      <ellipse cx={60} cy={840} rx={60} ry={22} fill="#17131C" /><ellipse cx={210} cy={680} rx={46} ry={16} fill="#17131C" />
      <Band t={t} p={[[120, 760], [1410, 760]]} rohr farbe={ROHR} ware="rohoel" ab={p.oel} dauer={1.2} stopp={stopp} />
      {RAFF.map((x, i) => <Band key={x} t={t} p={[[x - 50, 760], [x - 50, 560]]} rohr farbe={ROHR} ware="rohoel" rate={30} ab={ab(i) + 0.4} stopp={stopp} />)}
      <Band t={t} p={[[550, 940], [1860, 940]]} rohr farbe={ROHR} ware="rueckstand" ab={p.rest + 0.4} dauer={1.2} stopp={stopp} />
      {RAFF.map((x) => (
        <g key={x}>
          <path d="M0 700V820" transform={`translate(${x + 50} 0)`} stroke={F.grund} strokeWidth={70} opacity={weg(t, p.rest, p.rest + 0.3)} />
          <Band t={t} p={[[x + 50, 560], [x + 50, 940]]} rohr farbe={ROHR} ware="rueckstand" rate={x < 900 ? 20 : 40} ab={p.rest} stopp={stopp} />
        </g>
      ))}
      <Band t={t} p={[[820, 420], [820, 250], [120, 250]]} ware="kunststoff" rate={40} ab={p.waren} stopp={stopp} /><Band t={t} p={[[500, 420], [500, 275]]} ware="kunststoff" rate={20} ab={p.waren} stopp={stopp} />
      <Band t={t} p={[[1140, 420], [1140, 250], [1860, 250]]} ware="gummi" rate={40} ab={p.waren + 0.3} stopp={stopp} /><Band t={t} p={[[1460, 420], [1460, 275]]} ware="gummi" rate={20} ab={p.waren + 0.3} stopp={stopp} />
      <Band t={t} p={[[1860, 940], [2150, 940]]} rohr farbe={ROHR} ware="treibstoff" rate={40} ab={p.fuenf + 1} />
      {[640, 1140].map((y) => <Band key={y} t={t} p={[[2150, 940], [2150, y], [2380, y]]} rohr farbe={ROHR} ware="treibstoff" rate={20} ab={p.gen} />)}
      <Maschine t={t} x={120} y={760} b={250} h={185} art="pumpe" name="Ölpumpe" ware="rohoel" ab={p.pumpe} laeuft={steht ? NIE : p.pumpe + 0.5} />
      {RAFF.map((x, i) => <Maschine key={x} t={t} x={x} y={490} b={260} h={200} art="raffinerie" name="Raffinerie" ware={i < 2 ? 'kunststoff' : 'gummi'} ab={ab(i)} laeuft={steht ? NIE : Math.max(p.oel, ab(i)) + 1} />)}
      {steht ? RAFF.map((x) => <circle key={x} cx={x + 120} cy={400} r={30} fill={Math.floor(t * 3) % 2 ? '#FF5A3C' : '#7A2A1C'} {...LINIE} />) : null}
      <Maschine t={t} x={120} y={250} b={240} h={175} art="lager" name="Lager" ware="kunststoff" ab={p.waren + 0.6} /><Maschine t={t} x={1900} y={250} b={240} h={175} art="lager" name="Lager" ware="gummi" ab={p.waren + 0.8} />
      <Maschine t={t} x={1860} y={940} b={260} h={200} art="raffinerie" name="Raffinerie" ware="treibstoff" ab={p.fuenf} laeuft={p.fuenf + 0.8} />
      {[640, 1140].map((y, i) => <Maschine key={y} t={t} x={2430} y={y} b={290} h={210} art="generator" name="Generator" ware="treibstoff" ab={p.gen + 0.3 + i * 0.4} laeuft={p.gen + 1.2} />)}
      <Maschine t={t} x={2170} y={940} b={230} h={180} art="puffer" name="Puffer" ware="treibstoff" ab={p.puffer ?? NIE} />
    </g>
  );
};

const GANZ: Blick = {t: 0, x: 1270, y: 630, z: 0.71};
const VORN: Blick = {t: 0, x: 975, y: 590, z: 0.9};
const Szene = ({t, p, fahrt, children}: {t: number; p: Bau; fahrt: Blick[]; children?: ReactNode}) => (
  <Welt blick={kamera(t, fahrt)} breite={1920} hoehe={1080}><Oelwerk t={t} p={p} />{children}</Welt>
);
const Grund = () => <Raster x={960} y={540} b={2000} h={1200} />;
const Blitz = ({x, y, g = 1, an = 1}: {x: number; y: number; g?: number; an?: number}) => <Ort x={x} y={y} g={g * an}><path d="M14 -80L-46 14H-6L-20 80L46 -20H6Z" fill={F.gelb} {...LINIE} /></Ort>;
const Motor = () => <g {...LINIE}><rect x={-60} y={-42} width={104} height={84} rx={14} fill={F.gelb} /><path d="M-34 -42V42M-8 -42V42M18 -42V42" strokeWidth={6} /><rect x={44} y={-12} width={34} height={24} rx={5} fill="#C3CBD1" /></g>;

/** Karte mit Bild, Zahl und Name. */
const Teil = ({t, x, y, zahl, name, ab, children, g = 1}: {t: number; x: number; y: number; zahl: string; name: string; ab: number; children: ReactNode; g?: number}) => (
  <Tafel x={x} y={y} b={500 * g} h={330 * g} an={plopp(t, ab)}>
    <g transform={`scale(${g})`}><g transform="translate(-125 -40)">{children}</g><Text x={105} y={-2} gr={130} farbe={F.rot}>{zahl}</Text><Text x={0} y={125} gr={name.length > 14 ? 50 : 60}>{name}</Text></g>
  </Tafel>
);
/** Große Raffinerie mit Zu- und Abläufen. */
const Rezept = ({t, y, ware, name, aus, rest, ab, abAus, abRest}: {t: number; y: number; ware: Ware; name: string; aus: number; rest: number; ab: number; abAus: number; abRest: number}) => (
  <g>
    <Band t={t} p={[[-40, y], [800, y]]} rohr farbe={ROHR} ware="rohoel" rate={30} ab={ab} dicke={84} teil={62} />
    <Band t={t} p={[[1080, y - 60], [1960, y - 60]]} ware={ware} rate={20} ab={abAus} dicke={78} teil={60} />
    <Band t={t} p={[[1080, y + 80], [1960, y + 80]]} rohr farbe={ROHR} ware="rueckstand" rate={rest} ab={abRest} dicke={70} teil={54} />
    <Maschine t={t} x={940} y={y} b={410} h={300} art="raffinerie" name="Raffinerie" ware={ware} ab={ab} laeuft={ab + 1} />
    <Schild t={t} x={380} y={y - 100} text="30 Rohöl" ab={ab + 0.6} gr={64} />
    <Schild t={t} x={1540} y={y - 145} text={`${aus} ${name}`} ab={abAus + 0.4} gr={62} farbe={F.blau} /><Schild t={t} x={1540} y={y + 160} text={`${rest} Rückstand`} ab={abRest + 0.4} gr={56} farbe={F.lila} />
  </g>
);

const bilder: Bilder = {
  intro: (t, s) => (t < s[1].von - 0.1 ? (
    <g><Grund />
      {([['kunststoff', 'Kunststoff', 0.1], ['gummi', 'Gummi', 0.8]] as const).map(([w, n, ab], i) => <Tafel key={w} x={400 + i * 560} y={590} b={500} h={500} an={plopp(t, ab)}><Ding art={w} x={0} y={-50} g={270} /><Text x={0} y={200} gr={84}>{n}</Text></Tafel>)}
      <Tafel x={1520} y={590} b={500} h={500} an={plopp(t, 1.6)}><Blitz x={0} y={-50} g={1.7} /><Text x={0} y={200} gr={72}>Strom gratis</Text></Tafel>
    </g>
  ) : (
    <Szene t={t} p={FERTIG} fahrt={[GANZ, {t: s[2].von + 1, x: 1000, y: 460, z: 0.9}, {...GANZ, t: s[3].von + 0.8}]}>
      <Schild t={t} x={700} y={150} text="40 Kunststoff" ab={s[2].von + 0.2} gr={70} farbe={F.blau} /><Schild t={t} x={1530} y={160} text="40 Gummi" ab={s[2].von + 1.2} gr={70} farbe={F.blau} />
      <Haken x={1270} y={1120} g={90} an={plopp(t, s[3].von + 1.6)} />
    </Szene>
  )),
  vorher: (t, s) => (
    <g><Grund />
      {t < s[2].von - 0.1 ? (
        <g><Text x={960} y={330} gr={150} farbe={F.rot}>Stufe 5</Text><Text x={960} y={450} gr={84} an={weg(t, s[0].von + 1.4, s[0].von + 1.8)}>Meilenstein Ölaufbereitung</Text>
          <Maschine t={t} x={620} y={690} b={430} h={320} art="pumpe" name="Ölpumpe" ware="rohoel" ab={s[1].von + 0.7} laeuft={s[1].von + 1} /><Maschine t={t} x={1300} y={690} b={430} h={320} art="raffinerie" name="Raffinerie" ware="kunststoff" ab={s[1].von + 1.8} laeuft={s[1].von + 2} /></g>
      ) : t < s[3].von - 0.1 ? (
        <g><Maschine t={t} x={330} y={560} b={400} h={300} art="pumpe" name="Ölpumpe" ware="rohoel" ab={s[2].von + 1} /><Text x={330} y={820} gr={92}>1 ×</Text>
          {[0, 1, 2, 3, 4].map((i) => <Maschine key={i} t={t} x={830 + (i % 3) * 370 + (i > 2 ? 185 : 0)} y={i > 2 ? 670 : 400} b={320} h={240} art="raffinerie" name="Raffinerie" ab={s[2].von + 2 + i * 0.15} />)}<Text x={1200} y={900} gr={92} an={weg(t, s[2].von + 2.4, s[2].von + 2.7)}>5 ×</Text></g>
      ) : (
        <g>
          <Teil t={t} x={650} y={390} zahl="65" name="Motoren" ab={s[3].von + 0.4}><Motor /></Teil><Teil t={t} x={1270} y={390} zahl="70" name="Stahlbetonträger" ab={s[3].von + 1.7}><Traeger x={0} y={0} g={150} /></Teil>
          <Teil t={t} x={380} y={770} zahl="150" name="Stahlrohre" ab={s[4].von + 0.5}><Rohr x={-20} y={0} g={125} /></Teil><Teil t={t} x={960} y={770} zahl="100" name="Kupferbleche" ab={s[4].von + 1.9}><rect x={-65} y={-45} width={120} height={86} rx={8} fill="#D98245" {...LINIE} /></Teil><Teil t={t} x={1540} y={770} zahl="60" name="Kabel" ab={s[4].von + 3}><Ding art="kabel" x={-10} y={0} g={120} /></Teil>
        </g>
      )}
    </g>
  ),
  oel: (t, s) => (t < s[2].von - 0.1 ? (
    <Szene t={t} p={{...LEER, pumpe: s[0].von + 1.8, oel: s[1].von + 0.6}} fahrt={[{t: 0, x: 420, y: 720, z: 1.5}]}>
      <Text x={120} y={580} gr={56}>Normaler Knoten</Text><Schild t={t} x={720} y={650} text="120 Rohöl pro Minute" ab={s[1].von + 1.4} gr={50} /><Schild t={t} x={620} y={870} text="Rohr Mk.1: bis 300" ab={s[1].von + 4} gr={44} farbe={F.gruen} />
    </Szene>
  ) : (
    <g><Grund /><path d="M0 860H1920V1080H0Z" fill="#B9C79F" {...LINIE} />
      <Band t={t} p={[[420, 780], [980, 780], [980, 380]]} rohr farbe={ROHR} ware="rohoel" ab={t < s[3].von ? s[2].von : NIE} dicke={80} teil={56} dauer={1.6} />
      <Band t={t} p={[[420, 780], [1380, 780]]} rohr farbe={ROHR} ware="rohoel" rate={45} ab={s[3].von} fluss={s[3].von - 7} dicke={80} teil={56} />
      {t < s[3].von ? <g><Pfeil x1={1160} y1={850} x2={1160} y2={390} an={weg(t, s[2].von + 1.2, s[2].von + 2)} /><Text x={1210} y={620} gr={130} farbe={F.rot} anker="start" an={weg(t, s[2].von + 1.6, s[2].von + 2)}>10 Meter</Text><path d="M880 320H1700" stroke={F.rot} strokeWidth={10} strokeDasharray="34 24" /></g> : <g><path d="M200 640H1720" stroke={F.gruen} strokeWidth={10} strokeDasharray="34 24" /><Haken x={960} y={500} g={90} an={plopp(t, s[3].von + 1.8)} /></g>}
      <Maschine t={t} x={330} y={740} b={330} h={240} art="pumpe" name="Ölpumpe" ware="rohoel" laeuft={0} /><Maschine t={t} x={1480} y={740} b={330} h={240} art="raffinerie" name="Raffinerie" ware="kunststoff" ab={s[3].von + 0.5} laeuft={s[3].von + 1.5} />
    </g>
  )),
  rezepte: (t, s) => (
    <g><Grund />
      {t < s[1].von - 0.1 ? <g><Band t={t} p={[[-40, 580], [800, 580]]} rohr farbe={ROHR} ware="rohoel" rate={30} ab={s[0].von + 1} dicke={110} teil={84} /><Maschine t={t} x={1150} y={580} b={700} h={500} art="raffinerie" name="Raffinerie" ware="rohoel" ab={s[0].von + 0.6} laeuft={s[0].von + 1.5} /><Schild t={t} x={400} y={430} text="30 pro Minute" ab={s[0].von + 2.4} gr={76} /></g>
        : <g><Rezept t={t} y={380} ware="kunststoff" name="Kunststoff" aus={20} rest={10} ab={s[1].von} abAus={s[1].von + 1.2} abRest={s[1].von + 2.7} /><Rezept t={t} y={800} ware="gummi" name="Gummi" aus={20} rest={20} ab={s[2].von} abAus={s[2].von + 1} abRest={s[2].von + 2.4} /></g>}
      {t > s[3].von ? <g><rect x={1230} y={479} width={620} height={122} rx={60} fill="none" stroke={F.rot} strokeWidth={12} opacity={0.6 + 0.4 * Math.sin(t * 7)} /><rect x={1230} y={899} width={620} height={122} rx={60} fill="none" stroke={F.rot} strokeWidth={12} opacity={0.6 + 0.4 * Math.sin(t * 7)} /></g> : null}
    </g>
  ),
  teilen: (t, s) => (
    <Szene t={t} p={{...LEER, pumpe: -60, oel: -60, kunst: s[1].von, gummi: s[1].von + 1.5, waren: s[2].von, rest: s[3].von}} fahrt={[VORN]}>
      {t < s[1].von - 0.05 ? <Text x={960} y={480} gr={130} farbe={F.rot} an={weg(t, s[0].von + 1.4, s[0].von + 1.8)}>120 : 30 = 4</Text> : null}
      <Schild t={t} x={700} y={150} text="40 Kunststoff" ab={s[2].von + 0.8} gr={62} farbe={F.blau} /><Schild t={t} x={1370} y={160} text="40 Gummi" ab={s[2].von + 2} gr={62} farbe={F.blau} />
      <Schild t={t} x={690} y={1010} text="20" ab={s[3].von + 2.8} gr={56} farbe={F.lila} /><Schild t={t} x={1330} y={1010} text="40" ab={s[3].von + 4} gr={56} farbe={F.lila} /><Schild t={t} x={1010} y={1010} text="60 Rückstand" ab={s[3].von + 1} gr={56} farbe={F.lila} />
    </Szene>
  ),
  falle: (t, s) => {
    const voll = weg(t, s[1].von, s[2].von + 1, 0.15, 1, (n) => n);
    return (
      <Szene t={t} p={{...FERTIG, fuenf: NIE, gen: NIE, stau: s[2].von + 1}} fahrt={[VORN]}>
        <g transform="translate(1880 1090)"><rect x={-110} y={-330} width={220} height={330} rx={30} fill={F.hell} /><rect x={-100} y={-10 - 310 * voll} width={200} height={310 * voll} rx={24} fill="#8A4FA0" /><rect x={-110} y={-330} width={220} height={330} rx={30} fill="none" {...LINIE} strokeWidth={10} /><Text x={0} y={-355} gr={48}>Rückstand</Text></g>
        {RAFF.map((x, i) => <Kreuz key={x} x={x} y={500} g={70} an={plopp(t, s[2].von + 1.6 + i * 0.12)} />)}
        <Schild t={t} x={980} y={840} text="Ausgang voll: Stillstand!" ab={s[2].von + 1.4} gr={74} farbe={F.rot} />
      </Szene>
    );
  },
  loesung: (t, s) => (
    <Szene t={t} p={{...FERTIG, fuenf: s[0].von + 0.8, gen: s[2].von + 0.4}} fahrt={[{t: 0, x: 1750, y: 810, z: 1}, {t: s[2].von + 0.8, x: 1960, y: 810, z: 1}]}>
      <Schild t={t} x={1450} y={1030} text="60 Rückstand" ab={s[1].von + 0.8} gr={58} farbe={F.lila} /><Schild t={t} x={1860} y={775} text="40 Treibstoff" ab={s[1].von + 2.4} gr={58} farbe="#C96510" />
      <Schild t={t} x={2430} y={800} text="20 pro Minute" ab={s[2].von + 1.6} gr={50} /><Schild t={t} x={2430} y={980} text="20 pro Minute" ab={s[3].von + 0.8} gr={50} />
      <Haken x={2150} y={810} g={60} an={plopp(t, s[3].von + 2.4)} />
    </Szene>
  ),
  strom: (t, s) => (
    <g>
      <Grund />
      {t < s[3].von - 0.1 ? (
        <g>
          {[0, 1].map((i) => <g key={i}><Maschine t={t} x={560 + i * 800} y={480} b={480} h={350} art="generator" name="Generator" ware="treibstoff" ab={s[0].von + 0.2 + i * 0.3} laeuft={0} /><Schild t={t} x={560 + i * 800} y={720} text="250 Megawatt" ab={s[1].von + 0.8 + i * 0.2} gr={76} farbe={F.gruen} /></g>)}
          <Blitz x={960} y={480} g={1.5} an={plopp(t, s[0].von + 0.8)} />
          <Schild t={t} x={960} y={890} text={t < s[2].von ? '= 500 Megawatt' : '− 150 MW Raffinerien − 40 MW Pumpe'} ab={t < s[2].von ? s[1].von + 2.8 : s[2].von} gr={t < s[2].von ? 96 : 72} farbe={t < s[2].von ? F.gruen : F.rot} />
        </g>
      ) : (
        <g>
          <Text x={960} y={440} gr={250} farbe={F.gruen} an={weg(t, s[3].von, s[3].von + 0.3)}>+310 MW</Text>
          <rect x={260} y={540} width={1400} height={110} rx={20} fill={F.hell} {...LINIE} /><rect x={266} y={546} width={1388 * 0.38 * weg(t, s[3].von, s[3].von + 0.8, 0, 1, rund)} height={98} rx={14} fill={F.rot} /><rect x={266 + 1388 * 0.38} y={546} width={1388 * 0.62 * weg(t, s[3].von + 0.6, s[3].von + 1.6, 0, 1, rund)} height={98} rx={14} fill={F.gruen} />
          <Text x={530} y={612} gr={54} farbe={F.hell}>190 Fabrik</Text><Text x={1230} y={612} gr={54} farbe={F.hell} an={weg(t, s[3].von + 1.2, s[3].von + 1.5)}>310 frei</Text>
          {[0, 1, 2, 3].map((i) => <Maschine key={i} t={t} x={420 + i * 280} y={820} b={240} h={175} art="generator" name="Kohle" ware="kohle" ab={s[4].von + 0.4 + i * 0.15} />)}<Text x={1590} y={845} gr={76} an={weg(t, s[4].von + 1.2, s[4].von + 1.5)}>= 300 MW</Text>
        </g>
      )}
    </g>
  ),
  anfang: (t, s) => (t > s[3].von - 0.1 && t < s[5].von - 0.1 ? (
    <Szene t={t} p={{...FERTIG, gen: NIE, puffer: s[3].von + 1.2}} fahrt={[{t: 0, x: 1880, y: 800, z: 1}]}>
      <Schild t={t} x={2170} y={790} text="Puffer: 400" ab={s[4].von + 0.4} gr={60} farbe="#C96510" /><Schild t={t} x={2170} y={1100} text="reicht 10 Minuten" ab={s[4].von + 1.8} gr={60} />
      <rect x={2320} y={840} width={70} height={200} rx={16} fill={F.hell} {...LINIE} /><rect x={2328} y={1032 - 184 * weg(t, s[3].von + 2, s[4].bis, 0, 1, (n) => n)} width={54} height={184 * weg(t, s[3].von + 2, s[4].bis, 0, 1, (n) => n)} rx={10} fill="#F08A24" />
    </Szene>
  ) : (
    <g><Grund />
      {t < s[1].von - 0.1 ? <g><Maschine t={t} x={960} y={570} b={640} h={460} art="generator" name="Generator" ware="treibstoff" ab={s[0].von + 0.6} /><g transform={`translate(1290 780) scale(${plopp(t, s[0].von + 1.6) * 1.5})`}><path d="M-34 -10V-44A34 34 0 0 1 34 -44V-10" fill="none" {...LINIE} strokeWidth={16} /><rect x={-54} y={-14} width={108} height={86} rx={14} fill={F.gelb} {...LINIE} /></g></g>
        : t < s[3].von ? <g><Text x={960} y={270} gr={92}>{t < s[2].von ? 'Meilenstein Petrolenergie' : 'Je Generator'}</Text>
          {t < s[2].von ? <g><Teil t={t} x={560} y={600} g={1.35} zahl="200" name="Kunststoff" ab={s[1].von + 1.8}><Ding art="kunststoff" x={-10} y={0} g={125} /></Teil><Teil t={t} x={1360} y={600} g={1.35} zahl="200" name="Gummi" ab={s[1].von + 3}><Ding art="gummi" x={-10} y={0} g={120} /></Teil></g>
            : <g><Teil t={t} x={560} y={600} g={1.35} zahl="50" name="Gummi" ab={s[2].von + 0.9}><Ding art="gummi" x={-10} y={0} g={120} /></Teil><Teil t={t} x={1360} y={600} g={1.35} zahl="50" name="Turbodraht" ab={s[2].von + 2}><path d="M-60 0C-60 -70 50 -70 50 0C50 50 -34 50 -34 4C-34 -30 26 -30 26 4" fill="none" stroke={F.tinte} strokeWidth={30} strokeLinecap="round" /><path d="M-60 0C-60 -70 50 -70 50 0C50 50 -34 50 -34 4C-34 -30 26 -30 26 4" fill="none" stroke={F.gelb} strokeWidth={17} strokeLinecap="round" /></Teil></g>}</g>
        : <Liste t={t} x={960} y={590} b={1240} gr={80} ab={s[5].von} titel="In 10 Minuten: je 400" zeilen={[{ab: s[5].von + 0.4, text: 'Kunststoff übrig', wert: '200', farbe: F.gruen}, {ab: s[5].von + 1.2, text: 'Gummi übrig', wert: '100', farbe: F.gruen}]} />}
    </g>
  )),
  start: (t, s) => {
    return (
      <g><Grund />
        {t < s[3].von - 0.1 ? (
          <g>{[{a: 'Rohre verbinden', ab: s[1].von}, {a: 'Strom anschließen', ab: s[1].von + 1.7}, {a: 'Rezepte prüfen', ab: s[2].von}].map((z, i) => (
            <Tafel key={z.a} x={360 + i * 600} y={600} b={540} h={560} an={plopp(t, z.ab)}>
              {i === 0 ? <g><path d="M-170 -60H170" stroke={F.tinte} strokeWidth={80} /><path d="M-170 -60H170" stroke={ROHR} strokeWidth={62} /><path d={`M-170 -60H170`} stroke="#17131C" strokeWidth={26} strokeDasharray="30 30" strokeDashoffset={-t * 120} /></g> : i === 1 ? <Blitz x={0} y={-60} g={1.7} /> : <g><rect x={-130} y={-170} width={260} height={210} rx={24} fill="#B4532F" {...LINIE} /><rect x={-100} y={-140} width={200} height={150} rx={14} fill={F.hell} {...LINIE} /><Ding art={Math.floor(t * 1.2) % 2 ? 'gummi' : 'kunststoff'} x={0} y={-66} g={110} /></g>}
              <Text x={0} y={190} gr={56}>{z.a}</Text><circle cx={-240} cy={-250} r={54} fill={F.gelb} {...LINIE} /><Text x={-240} y={-226} gr={68}>{i + 1}</Text>
            </Tafel>))}
            {t < s[1].von ? <Text x={960} y={620} gr={150} an={weg(t, s[0].von + 0.3, s[0].von + 0.7)}>Die Reihenfolge</Text> : null}</g>
        ) : (
          <g>
            <Band t={t} p={[[-40, 420], [1960, 420]]} rohr farbe={ROHR} ware="rohoel" rate={36} ab={s[3].von} fluss={s[3].von - 14} dicke={120} teil={84} dauer={0.9} /><Band t={t} p={[[-40, 760], [1960, 760]]} rohr farbe={ROHR} ware="rueckstand" rate={36} ab={s[3].von + 0.8} fluss={s[3].von - 14} dicke={120} teil={84} dauer={0.9} />
            <Schild t={t} x={400} y={290} text="nur Rohöl" ab={s[3].von + 1.2} gr={76} /><Schild t={t} x={400} y={630} text="nur Rückstand" ab={s[3].von + 2} gr={76} farbe={F.lila} />
            {t > s[4].von ? <g><Haken x={1500} y={290} g={64} an={plopp(t, s[4].von + 0.5)} /><Haken x={1500} y={630} g={64} an={plopp(t, s[4].von + 0.7)} /></g> : null}
          </g>
        )}
      </g>
    );
  },
  nutzen: (t, s) => {
    const zeile = (y: number, w: Ware, ziele: {n: string; ab: number; bild: ReactNode}[], ab: number) => (
      <g><Tafel x={330} y={y} b={400} h={320} an={plopp(t, ab)}><Ding art={w} x={0} y={-35} g={180} /><Text x={0} y={128} gr={64}>{w === 'gummi' ? 'Gummi' : 'Kunststoff'}</Text></Tafel><Pfeil x1={560} y1={y} x2={680} y2={y} an={weg(t, ab + 0.5, ab + 0.9)} />
        {ziele.map((z, i) => <Tafel key={z.n} x={960 + i * 560} y={y} b={500} h={320} an={plopp(t, z.ab)}>{z.bild}<Text x={0} y={128} gr={64}>{z.n}</Text></Tafel>)}</g>
    );
    return (
      <g><Grund />
        {t < s[1].von - 0.1 ? <g><Ding art="kunststoff" x={600} y={560} g={380 * plopp(t, s[0].von)} /><Ding art="gummi" x={1320} y={560} g={360 * plopp(t, s[0].von + 0.3)} /></g>
          : t < s[3].von - 0.1 ? <g>
            {zeile(390, 'kunststoff', [{n: 'Platinen', ab: s[1].von + 1, bild: <Ding art="leiterplatte" x={0} y={-35} g={170} />}, {n: 'Computer', ab: s[1].von + 2, bild: <g {...LINIE}><rect x={-90} y={-125} width={180} height={120} rx={12} fill="#5B636A" /><rect x={-70} y={-107} width={140} height={84} rx={6} fill="#8FE3A0" /><path d="M-60 40H60M0 -5V40" /></g>}], s[1].von)}
            {zeile(770, 'gummi', [{n: 'Generatoren', ab: s[2].von + 1, bild: <Blitz x={0} y={-35} g={1.1} />}, {n: 'Logistik Mk.4', ab: s[2].von + 2.6, bild: <g><path d="M-190 -35H190" stroke={F.tinte} strokeWidth={96} /><path d="M-190 -35H190" stroke={F.band} strokeWidth={76} />{[0, 1, 2, 3].map((i) => <path key={i} d="M-14 -24L10 0L-14 24" fill="none" stroke={F.gelb} strokeWidth={12} transform={`translate(${-150 + ((t * 160 + i * 90) % 330)} -35)`} />)}</g>}], s[2].von)}</g>
          : <g>{([['kunststoff', 390], ['gummi', 770]] as const).map(([w, y], i) => <g key={w}><Band t={t} p={[[-40, y], [1200, y]]} ware={w} rate={30} ab={s[3].von} fluss={s[3].von - 6} dicke={110} teil={84} tempo={260} /><Maschine t={t} x={1380} y={y} b={440} h={320} art="lager" name="Lager" ware={w} ab={s[3].von + 0.5 + i * 0.3} /></g>)}</g>}
      </g>
    );
  },
  ende: (t, s) => (
    <Szene t={t} p={FERTIG} fahrt={[GANZ, {t: s[1].von + 0.5, x: 975, y: 590, z: 0.9}, {t: s[2].von + 0.7, x: 1960, y: 810, z: 1}, {...GANZ, t: s[3].von + 0.7}]}>
      <Schild t={t} x={440} y={860} text="120 Rohöl" ab={s[1].von + 1.4} gr={60} /><Schild t={t} x={700} y={150} text="40 Kunststoff" ab={s[1].von + 2.6} gr={66} farbe={F.blau} /><Schild t={t} x={1480} y={140} text="40 Gummi" ab={s[1].von + 3.4} gr={66} farbe={F.blau} />
      <Schild t={t} x={2230} y={450} text="+310 MW" ab={s[3].von + 1.8} gr={92} farbe={F.gruen} />
      {t > s[4].von ? <Tafel x={1270} y={1165} b={1400} h={190} an={plopp(t, s[4].von)}><Text x={0} y={34} gr={100} farbe={F.rot}>{t < s[5].von ? 'Kunststoff oder Gummi?' : 'Abonnier Fließbandwissen!'}</Text></Tafel> : null}
    </Szene>
  ),
};

export const Oelfabrik = () => <LangRahmen name="oelfabrik" spiel="Satisfactory" szenen={oelfabrikSzenen} bilder={bilder} />;
