import type {ReactNode} from 'react';
import {F, Raster, Text, Welt, kamera, plopp, weg, type Blick, type Satz} from './basis';
import {LangRahmen, Liste, type Bilder, type Kapitel} from './Lang';
import {Band, Ding, Knoten, Maschine, Schild, type Ware} from './teile';
import {Haken, Kreuz, Pfeil, Tafel} from './zeichen';
import zeiten from './stahlfabrik-zeiten.json';

export const stahlSzenen: Kapitel[] = zeiten;
const NIE = 1e9;
const MK2 = '#48627A';

export const Traeger = ({x, y, g}: {x: number; y: number; g: number}) => (
  <g transform={`translate(${x} ${y}) scale(${g / 150})`} stroke={F.tinte} strokeWidth={8} strokeLinejoin="round">
    <path d="M10 -60L80 -95V-75L52 -61V5L80 5V25L10 60V40H-18V-40H10Z" fill="#8FA5B4" />
    <path d="M-70 -60H10V-40H-18V40H10V60H-70V40H-42V-40H-70Z" fill="#6F8798" />
  </g>
);
export const Rohr = ({x, y, g}: {x: number; y: number; g: number}) => (
  <g transform={`translate(${x} ${y}) scale(${g / 150}) rotate(-25)`} stroke={F.tinte} strokeWidth={8}>
    <path d="M-60 -35H70A18 35 0 0 1 70 35H-60Z" fill="#8FA5B4" /><ellipse cx={-60} rx={18} ry={35} fill="#6F8798" /><ellipse cx={-60} rx={9} ry={20} fill={F.tinte} />
  </g>
);

/** Bauzustand der Stahlfabrik: Zeitpunkt, zu dem ein Teil erscheint. */
type Bau = {erz: number; kohle: number; guss: number; zu: number; sammel: number; ende: number; lager: number; ausgleich?: number};
export const FERTIG: Bau = {erz: -60, kohle: -60, guss: -60, zu: -60, sammel: -60, ende: -60, lager: -60};
const LEER: Bau = {erz: NIE, kohle: NIE, guss: NIE, zu: NIE, sammel: NIE, ende: NIE, lager: NIE};

export const Stahlwerk = ({t, p}: {t: number; p: Bau}) => {
  const satt = t > (p.ausgleich ?? -60);
  const fleck = (x: number, y: number, ware: Ware) => <g key={`${x}${y}`}><ellipse cx={x} cy={y} rx={160} ry={95} fill={ware === 'erz' ? '#D9B79A' : '#B9B2A4'} stroke="#8E877A" strokeWidth={5} />{[[-115, -45], [105, 45], [-100, 50], [118, -35]].map(([a, b]) => <Ding key={a} art={ware} x={x + a} y={y + b} g={38} />)}</g>;
  return (
    <g>
      {fleck(80, 240, 'erz')}{fleck(80, 460, 'erz')}{fleck(80, 840, 'kohle')}{fleck(80, 1060, 'kohle')}
      <Band t={t} p={[[80, 240], [320, 240], [320, 350]]} ware="erz" ab={p.erz + 0.4} />
      <Band t={t} p={[[80, 460], [320, 460], [320, 350]]} ware="erz" ab={p.erz + 0.4} />
      <Band t={t} p={[[80, 840], [320, 840], [320, 950]]} ware="kohle" ab={p.kohle + 0.4} />
      <Band t={t} p={[[80, 1060], [320, 1060], [320, 950]]} ware="kohle" ab={p.kohle + 0.4} />
      <Band t={t} p={[[320, 350], [560, 350]]} ware="erz" rate={90} voll={120} tempo={230} farbe={MK2} ab={p.zu} />
      <Band t={t} p={[[320, 950], [680, 950]]} ware="kohle" rate={90} voll={120} tempo={230} farbe={MK2} ab={p.zu + 0.2} />
      <Band t={t} p={[[560, 350], [860, 350]]} ware="erz" rate={45} ab={p.zu + 0.6} />
      <Band t={t} p={[[680, 950], [860, 950]]} ware="kohle" rate={45} ab={p.zu + 0.8} />
      <Band t={t} p={[[680, 950], [680, 450], [860, 450]]} ware="kohle" rate={45} ab={p.zu + 0.8} />
      {/* Brücke: das Erzband läuft über das Kohleband */}
      <path d="M560 350V850H860" fill="none" stroke={F.hell} strokeWidth={66} strokeLinejoin="round" opacity={0.6 * weg(t, p.zu + 0.8, p.zu + 1.2)} />
      <Band t={t} p={[[560, 350], [560, 850], [860, 850]]} ware="erz" rate={45} ab={p.zu + 0.8} />
      <Band t={t} p={[[960, 400], [1200, 400], [1200, 650]]} ware="stahl" rate={45} ab={p.sammel} />
      <Band t={t} p={[[960, 900], [1200, 900], [1200, 650]]} ware="stahl" rate={45} ab={p.sammel} />
      <Band t={t} p={[[1200, 650], [1420, 650]]} ware="stahl" rate={90} voll={120} tempo={230} farbe={MK2} ab={p.sammel + 0.6} />
      <Band t={t} p={[[1420, 650], [1420, 400], [1640, 400]]} ware="stahl" rate={satt ? 60 : 45} ab={p.ende} />
      <Band t={t} p={[[1420, 650], [1420, 900], [1640, 900]]} ware="stahl" rate={satt ? 60 : 45} tempo={satt && p.ausgleich ? 45 : 150} ab={p.ende} />
      <Band t={t} p={[[1700, 400], [2080, 400]]} ab={p.lager} />
      <Band t={t} p={[[1700, 900], [2080, 900]]} ab={p.lager} />
      {t > p.lager + 0.5 ? [0, 1, 2].map((i) => { const x = 1790 + ((t * 60 + i * 80) % 240); return <g key={i}><Traeger x={x} y={400} g={40} /><Rohr x={x} y={900} g={40} /></g>; }) : null}
      <Knoten t={t} x={320} y={350} art="fusion" ab={p.zu} /><Knoten t={t} x={320} y={950} art="fusion" ab={p.zu + 0.2} />
      <Knoten t={t} x={560} y={350} art="split" ab={p.zu + 0.5} /><Knoten t={t} x={680} y={950} art="split" ab={p.zu + 0.7} />
      <Knoten t={t} x={1200} y={650} art="fusion" ab={p.sammel + 0.4} /><Knoten t={t} x={1420} y={650} art="split" ab={p.ende - 0.1} />
      {[240, 460].map((y) => <Maschine key={y} t={t} x={80} y={y} b={190} h={133} art="miner" name="Miner Mk.1" ware="erz" ab={p.erz} laeuft={p.erz + 0.5} />)}
      {[840, 1060].map((y) => <Maschine key={y} t={t} x={80} y={y} b={190} h={133} art="miner" name="Miner Mk.1" ware="kohle" ab={p.kohle} laeuft={p.kohle + 0.5} />)}
      {[400, 900].map((y, i) => <Maschine key={y} t={t} x={960} y={y} b={270} h={210} art="giesserei" name="Gießerei" ware="stahl" ab={p.guss + i * 0.3} laeuft={p.zu + 2} />)}
      {[400, 900].map((y, i) => (
        <g key={y}>
          <Maschine t={t} x={1680} y={y} b={250} h={185} art="konstruktor" name="Konstruktor" ab={p.ende + i * 0.3} laeuft={p.ende + 1} />
          {t > p.ende + i * 0.3 + 0.2 ? (i ? <Rohr x={1680} y={y + 22} g={62} /> : <Traeger x={1680} y={y + 22} g={58} />) : null}
          <Maschine t={t} x={2130} y={y} b={250} h={185} art="lager" name="Lager" ab={p.lager + 0.2} />
          {t > p.lager + 0.4 ? (i ? <Rohr x={2130} y={y + 22} g={62} /> : <Traeger x={2130} y={y + 22} g={58} />) : null}
        </g>
      ))}
    </g>
  );
};

const GANZ: Blick = {t: 0, x: 1080, y: 635, z: 0.83};
const Szene = ({t, p, fahrt, children}: {t: number; p: Bau; fahrt: Blick[]; children?: ReactNode}) => (
  <Welt blick={kamera(t, fahrt)} breite={1920} hoehe={1080}><Stahlwerk t={t} p={p} />{children}</Welt>
);
const Grund = () => <Raster x={960} y={540} b={2000} h={1200} />;

const ziel = (t: number, s: Satz[]) => (
  <g>
    <Grund />
    {t < s[3].von ? ([1, 2] as const).map((n) => {
      const y = n === 1 ? 370 : 770;
      const ab = s[n].von;
      return (
        <g key={n}>
          <Band t={t} p={[[-40, y], [820, y]]} ware="stahl" rate={n === 1 ? 60 : 30} ab={ab} dicke={84} teil={62} />
          <Band t={t} p={[[1100, y], [1960, y]]} ab={ab + 1.5} dicke={84} />
          {t > ab + 2 ? [0, 1, 2, 3].map((i) => { const x = 1130 + ((t * 80 + i * 220) % 880); return n === 1 ? <Traeger key={i} x={x} y={y} g={66} /> : <Rohr key={i} x={x} y={y} g={70} />; }) : null}
          <Maschine t={t} x={960} y={y} b={360} h={270} art="konstruktor" name="Konstruktor" ab={ab} laeuft={ab + 1} />
          {t > ab + 0.2 ? (n === 1 ? <Traeger x={960} y={y + 36} g={100} /> : <Rohr x={960} y={y + 36} g={105} />) : null}
          <Schild t={t} x={400} y={y - 110} text={n === 1 ? '60 Barren' : '30 Barren'} ab={ab + 1.6} gr={66} />
          <Schild t={t} x={1530} y={y - 110} text={n === 1 ? '15 Stahlträger' : '20 Stahlrohre'} ab={ab + 2.8} gr={66} farbe={F.rot} />
        </g>
      );
    }) : (
      <g>
        <Text x={960} y={330} gr={150} farbe={F.rot} an={weg(t, s[3].von, s[3].von + 0.4)}>60 + 30 = 90 Stahl</Text>
        {[0, 1].map((i) => <Maschine key={i} t={t} x={620 + i * 680} y={640} b={460} h={350} art="giesserei" name="Gießerei" ware="stahl" ab={s[4].von + 0.2 + i * 1.5} laeuft={s[4].von + 1} />)}
        {[0, 1].map((i) => <Schild key={i} t={t} x={620 + i * 680} y={900} text="45 pro Minute" ab={s[4].von + 0.9 + i * 1.5} gr={70} />)}
      </g>
    )}
    {t < s[1].von ? <Text x={960} y={590} gr={150} an={weg(t, s[0].von + 1.1, s[0].von + 1.5)}>Was soll rauskommen?</Text> : null}
  </g>
);

const rohstoff = (t: number, s: Satz[]) => {
  if (t > s[4].von) return (
    <g>
      <Szene t={t} p={{...LEER, erz: s[5].von, kohle: s[5].von + 1.2}} fahrt={[{t: 0, x: 640, y: 640, z: 0.92}]}>
        {[240, 460].map((y, i) => <Schild key={y} t={t} x={-130} y={y} text="60" ab={s[5].von + 0.8 + i * 0.2} gr={60} />)}
        {[840, 1060].map((y, i) => <Schild key={y} t={t} x={-130} y={y} text="60" ab={s[5].von + 1.9 + i * 0.2} gr={60} />)}
      </Szene>
      <Liste t={t} x={1430} y={560} b={800} gr={66} ab={s[4].von + 0.1} zeilen={[{ab: s[4].von + 0.5, text: '1 Knoten, Mk.1', wert: '60'}, {ab: s[5].von + 0.3, text: '2 × Eisen', wert: '120', farbe: F.gruen}, {ab: s[5].von + 1.4, text: '2 × Kohle', wert: '120', farbe: F.gruen}, {ab: s[5].bis - 1, text: 'gebraucht: je', wert: '90'}]} />
    </g>
  );
  const roh = t > s[3].von;
  return (
    <g>
      <Grund />
      {roh ? (
        <g>
          <Ding art="erz" x={560} y={480} g={330} /><Text x={560} y={800} gr={92}>Rohes Erz</Text><Haken x={760} y={300} g={80} an={plopp(t, s[3].von + 1.2)} />
          <Ding art="barren" x={1360} y={480} g={330} /><Text x={1360} y={800} gr={92}>Eisenbarren</Text><Kreuz x={1360} y={480} g={150} an={plopp(t, s[3].von + 2.3)} />
        </g>
      ) : (
        <g>
          <Band t={t} p={[[-40, 450], [780, 450]]} ware="erz" rate={45} ab={s[1].von} dicke={84} teil={62} />
          <Band t={t} p={[[-40, 720], [780, 720]]} ware="kohle" rate={45} ab={s[1].von + 1} dicke={84} teil={62} />
          <Band t={t} p={[[1200, 585], [1960, 585]]} ware="stahl" rate={45} ab={s[1].von + 1.6} dicke={84} teil={62} />
          <Maschine t={t} x={960} y={585} b={540} h={430} art="giesserei" name="Gießerei" ware="stahl" ab={s[0].von + 0.9} laeuft={s[1].von + 1} />
          <Schild t={t} x={370} y={340} text={t < s[2].von ? '45 Erz' : '2 × 45 = 90 Erz'} ab={s[1].von + 1} gr={70} /><Schild t={t} x={370} y={840} text={t < s[2].von ? '45 Kohle' : '2 × 45 = 90 Kohle'} ab={s[1].von + 2} gr={70} />
        </g>
      )}
    </g>
  );
};

const platz = (t: number, s: Satz[]) => {
  const lang = t > s[1].von + 1;
  return (
    <g>
      <Grund />
      <path d="M0 860C300 800 500 900 800 850S1500 900 1920 830V1080H0Z" fill="#B9C79F" stroke={F.tinte} strokeWidth={6} />
      <Band t={t} p={[[1500, 640], [1180, 640], [1180, 430], [700, 430]]} ware="kohle" rate={40} ab={lang ? s[1].von + 1.4 : NIE} fluss={s[3].von - 1} dauer={2} dicke={74} teil={54} tempo={260} />
      <Band t={t} p={[[380, 640], [560, 640], [560, 520]]} ware="erz" rate={40} ab={s[0].von + 1.2} dicke={74} teil={54} />
      <ellipse cx={300} cy={640} rx={210} ry={120} fill="#D9B79A" stroke="#8E877A" strokeWidth={6} />{[[-120, -30], [0, 30], [110, -20]].map(([a, b]) => <Ding key={a} art="erz" x={300 + a} y={640 + b} g={80} />)}
      <ellipse cx={1620} cy={640} rx={210} ry={120} fill="#B9B2A4" stroke="#8E877A" strokeWidth={6} />{[[-120, -30], [0, 30], [110, -20]].map(([a, b]) => <Ding key={a} art="kohle" x={1620 + a} y={640 + b} g={80} />)}
      <Maschine t={t} x={580} y={430} b={300} h={210} art="giesserei" name="Gießerei" ware="stahl" ab={s[0].von + 1.1} />
      <Text x={300} y={830} gr={74}>Eisen</Text><Text x={1620} y={830} gr={74}>Kohle</Text>
      <Schild t={t} x={1180} y={290} text={t < s[3].von ? 'Länge egal, 0 MW' : 'braucht nur etwas Zeit'} ab={s[2].von} gr={70} farbe={F.gruen} />
    </g>
  );
};

const band = (t: number, s: Satz[]) => {
  const zwei = t > s[4].von;
  const eins = !zwei && t > s[3].von;
  if (zwei) return (
    <g>
      <Grund />
      <Text x={960} y={215} gr={84}>Lösung 2: getrennt, alles Mk.1</Text>
      {[0, 1].map((i) => {
        const y = 440 + i * 380;
        const ab = s[4].von + 0.8 + i * 0.8;
        return (
          <g key={i}>
            <Band t={t} p={[[420, y - 80], [1020, y - 80]]} ware="erz" rate={45} ab={ab + 0.5} dicke={64} teil={46} />
            <Band t={t} p={[[420, y + 80], [1020, y + 80]]} ware="kohle" rate={45} ab={ab + 0.7} dicke={64} teil={46} />
            <Band t={t} p={[[1280, y], [1760, y]]} ware="stahl" rate={45} ab={ab + 1.2} dicke={64} teil={46} />
            <Maschine t={t} x={330} y={y - 80} b={190} h={140} art="miner" name="Miner Mk.1" ware="erz" ab={ab} laeuft={ab} />
            <Maschine t={t} x={330} y={y + 80} b={190} h={140} art="miner" name="Miner Mk.1" ware="kohle" ab={ab + 0.2} laeuft={ab} />
            <Maschine t={t} x={1150} y={y} b={330} h={270} art="giesserei" name="Gießerei" ware="stahl" ab={ab + 0.4} laeuft={ab + 1} />
            <Schild t={t} x={720} y={y - 5} text="nur 45 nötig" ab={s[5].von + 0.6 + i * 0.3} gr={50} farbe={F.gruen} />
          </g>
        );
      })}
    </g>
  );
  return (
    <g>
      <Grund />
      <Band t={t} p={[[-40, 540], [eins ? 1020 : 1960, 540]]} ware="erz" rate={eins ? 90 : 60} voll={eins ? 120 : 60} fluss={-20} tempo={eins ? 260 : 130} dicke={110} teil={80} farbe={eins ? MK2 : t > s[1].von ? F.rot : F.band} />
      {eins ? (
        <g>
          <Band t={t} p={[[1020, 540], [1020, 330], [1400, 330]]} ware="erz" rate={45} ab={s[3].von + 2.6} dicke={84} teil={62} /><Band t={t} p={[[1020, 540], [1020, 790], [1400, 790]]} ware="erz" rate={45} ab={s[3].von + 2.6} dicke={84} teil={62} />
          <g transform="translate(1020 540) scale(1.7)"><Knoten t={t} x={0} y={0} art="split" ab={s[3].von + 2.4} /></g>
          {[330, 790].map((y, i) => <Maschine key={y} t={t} x={1580} y={y} b={360} h={270} art="giesserei" name="Gießerei" ware="erz" ab={s[3].von + 3 + i * 0.3} laeuft={s[3].von + 4} />)}
          <Schild t={t} x={470} y={390} text="Mk.2: bis 120" ab={s[3].von + 1} gr={84} farbe={F.blau} />
          <Text x={470} y={760} gr={84}>Lösung 1</Text>
        </g>
      ) : t < s[2].von ? (
        <g>
          <Schild t={t} x={620} y={350} text="90 Erz" ab={s[1].von + 0.4} gr={110} /><Text x={960} y={385} gr={130} farbe={F.rot} an={weg(t, s[1].von + 1.6, s[1].von + 2)}>&gt;</Text><Schild t={t} x={1320} y={350} text="Mk.1: 60" ab={s[1].von + 2.2} gr={110} farbe={F.rot} />
          <Kreuz x={960} y={540} g={110} an={plopp(t, s[1].von + 3)} />
        </g>
      ) : <Text x={960} y={330} gr={150} an={plopp(t, s[2].von)}>2 Lösungen</Text>}
    </g>
  );
};

const giesserei = (t: number, s: Satz[]) => {
  if (t > s[4].von) return (
    <Szene t={t} p={{...FERTIG, sammel: NIE, ende: NIE, lager: NIE}} fahrt={[{...GANZ, x: 700, y: 640, z: 0.9}, {t: s[4].von + 1.4, x: 700, y: 820, z: 1.7}]}>
      <circle cx={680} cy={850} r={105} fill="none" stroke={F.rot} strokeWidth={12} opacity={weg(t, s[4].von + 1.4, s[4].von + 1.8)} />
      <Schild t={t} x={690} y={700} text="Förderlift: oben drüber" ab={s[4].von + 2} gr={40} farbe={F.rot} />
    </Szene>
  );
  const misch = t > s[3].von;
  const steht = s[3].von + 2.2;
  return (
    <g>
      <Grund />
      <Band t={t} p={[[-40, 420], [900, 420]]} ware="erz" rate={45} ab={s[1].von - 0.3} dicke={100} teil={74} stopp={misch ? steht : NIE} farbe={misch && t > steht ? F.rot : F.band} />
      <Band t={t} p={[[-40, 740], [900, 740]]} ware="kohle" rate={45} ab={s[1].von + 1} dicke={100} teil={74} stopp={misch ? steht : NIE} />
      {misch ? [0, 1, 2].map((i) => <Ding key={i} art="kohle" x={Math.min(100 + i * 90 + (Math.min(t, steht) - s[3].von) * 230, 760 - (2 - i) * 95)} y={420} g={78} />) : null}
      <Band t={t} p={[[1380, 580], [1960, 580]]} ware="stahl" rate={45} ab={s[1].von + 1.5} dicke={100} teil={74} stopp={misch ? steht : NIE} />
      <Maschine t={t} x={1120} y={580} b={600} h={500} art="giesserei" name="Gießerei" ware="stahl" ab={s[0].von + 0.9} laeuft={misch && t > steht ? NIE : s[1].von + 1.5} />
      <Schild t={t} x={400} y={310} text={misch ? 'Kohle im Erz!' : 'Eingang 1: Erz'} ab={s[1].von + 1.4} gr={66} farbe={misch ? F.rot : F.tinte} />
      <Schild t={t} x={400} y={860} text="Eingang 2: Kohle" ab={s[1].von + 2.3} bis={s[3].von} gr={66} />
      {t > s[2].von && !misch ? <path d="M60 580H760" stroke={F.gruen} strokeWidth={16} strokeDasharray="44 28" opacity={weg(t, s[2].von + 0.4, s[2].von + 0.8)} /> : null}
      <Kreuz x={1120} y={600} g={130} an={misch ? plopp(t, steht + 0.4) : 0} />
    </g>
  );
};

const teilen = (t: number, s: Satz[]) => {
  const um = s[6].von + 1.5;
  const p = {...FERTIG, sammel: s[0].von + 1.4, ende: s[2].von + 0.4, ausgleich: um};
  return (
    <Szene t={t} p={{...p, lager: s[2].von + 1}} fahrt={[{t: 0, x: 1000, y: 650, z: 0.9}, {t: s[2].von + 1, x: 1500, y: 650, z: 1.15}]}>
      <Schild t={t} x={1310} y={570} text="90" ab={s[1].von + 1} gr={56} farbe={F.blau} />
      <Schild t={t} x={1310} y={735} text="Mk.2" ab={s[1].von + 1.8} gr={46} farbe={F.blau} />
      {t > s[3].von + 1.5 && t < um + 1.5 ? <g><Schild t={t} x={1525} y={530} text="45" ab={s[3].von + 1.5} gr={60} /><Schild t={t} x={1525} y={770} text="45" ab={s[3].von + 1.5} gr={60} /></g> : null}
      {t > um + 1.5 ? <g><Schild t={t} x={1535} y={540} text="60" ab={um + 1.5} gr={76} farbe={F.gruen} /><Schild t={t} x={1535} y={760} text="30" ab={um + 1.7} gr={76} farbe={F.gruen} /></g> : null}
      <Schild t={t} x={1680} y={1030} text="braucht nur 30: Band voll" ab={s[5].von + 1} bis={um + 1.5} gr={44} farbe={F.rot} />
      <Haken x={1850} y={650} g={60} an={plopp(t, s[7].von + 1.5)} />
    </Szene>
  );
};

const strom = (t: number, s: Satz[]) => (
  <g>
    <Grund />
    {t < s[3].von ? (
      <Liste t={t} x={960} y={570} b={1300} gr={78} titel="Stromverbrauch" ab={s[0].von + 1} zeilen={[
        {ab: s[1].von, text: t < s[2].von ? 'Gießerei' : '2 × Gießerei', wert: t < s[2].von ? '16 MW' : '32 MW'}, {ab: s[1].von + 1.8, text: t < s[2].von ? 'Konstruktor' : '2 × Konstruktor', wert: t < s[2].von ? '4 MW' : '8 MW'}, {ab: s[1].von + 3, text: t < s[2].von ? 'Miner Mk.1' : '4 × Miner Mk.1', wert: t < s[2].von ? '5 MW' : '20 MW'}, {ab: s[2].bis - 1.3, text: 'Zusammen', wert: '60 MW', farbe: F.blau},
      ]} />
    ) : (
      <g>
        <Maschine t={t} x={480} y={580} b={420} h={500} art="generator" name="Generator" ware="kohle" ab={s[3].von - 0.1} laeuft={s[3].von} />
        <g transform="translate(860 420)"><rect width={860} height={150} rx={26} fill={F.hell} stroke={F.tinte} strokeWidth={7} /><rect x={8} y={8} width={844 * 0.8 * weg(t, s[3].von + 1, s[3].von + 2)} height={134} rx={20} fill={F.blau} /><Text x={40} y={100} gr={70} anker="start" farbe={F.hell} an={weg(t, s[3].von + 1.6, s[3].von + 2)}>60 MW gebraucht</Text></g>
        <Text x={1720} y={390} gr={78} anker="end" farbe={F.rot}>75 MW</Text>
        <Text x={1290} y={740} gr={100} an={weg(t, s[3].von + 2.6, s[3].von + 3)}>1 Generator reicht!</Text>
      </g>
    )}
  </g>
);

const lager = (t: number, s: Satz[]) => {
  const minuten = weg(t, s[3].von, s[3].bis, 0, 13.4, (n) => n);
  return (
    <g>
      <Grund />
      {[0, 1].map((i) => {
        const menge = Math.min(200, Math.floor(minuten * (i ? 20 : 15)));
        return (
          <g key={i} transform={`translate(${560 + i * 800} 0)`}>
            <Maschine t={t} x={0} y={440} b={520} h={420} art="lager" name="Lager" ab={s[0].von + 0.9 + i * 0.2} />
            {t > s[0].von + 1.3 ? (i ? <Rohr x={0} y={500} g={190} /> : <Traeger x={0} y={500} g={180} />) : null}
            <Text x={0} y={750} gr={78} an={weg(t, s[0].von + 1.4, s[0].von + 1.8)}>{i ? 'Stahlrohre' : 'Stahlträger'}</Text>
            <g opacity={weg(t, s[2].von + 0.6, s[2].von + 1)}><rect x={-300} y={800} width={600} height={100} rx={24} fill={F.hell} stroke={F.tinte} strokeWidth={6} /><rect x={-293} y={807} width={586 * (menge / 200)} height={86} rx={18} fill={menge === 200 ? F.gruen : F.gelb} /><Text x={0} y={872} gr={62}>{`${menge} von 200`}</Text></g>
          </g>
        );
      })}
      {t > s[3].von ? <g><circle cx={960} cy={440} r={115} fill={F.hell} stroke={F.tinte} strokeWidth={8} /><Text x={960} y={462} gr={78} farbe={F.rot}>{Math.floor(minuten)}</Text><Text x={960} y={515} gr={36} dick={600}>Minuten</Text></g> : null}
      {t > s[2].von ? <Text x={960} y={1010} gr={56} dick={600} an={weg(t, s[2].von + 0.4, s[2].von + 0.8)}>Ziel: Logistik Mk.3</Text> : null}
    </g>
  );
};

const nutzen = (t: number, s: Satz[]) => (
  <g>
    <Grund />
    {([
      {ab: s[1].von, a: 'traeger', b: 'beton', text: 'Stahlbetonträger'}, {ab: s[2].von, a: 'rohr', b: 'draht', text: 'Stator'}, {ab: s[3].von, a: 'traeger', b: 'platte', text: 'Förderband Mk.3'},
    ] as const).map((k, i) => (
      <Tafel key={k.text} x={350 + i * 610} y={550} b={560} h={560} an={plopp(t, k.ab)}>
        {k.a === 'rohr' ? <Rohr x={i === 2 ? 0 : -130} y={-90} g={170} /> : <Traeger x={i === 2 ? 0 : -130} y={-90} g={160} />}
        {i < 2 ? <g><Text x={0} y={-60} gr={90}>+</Text><Ding art={k.b} x={130} y={-90} g={150} /></g> : null}
        <Pfeil x1={0} y1={40} x2={0} y2={120} an={weg(t, k.ab + 1, k.ab + 1.4)} />
        <Text x={0} y={205} gr={62} an={weg(t, k.ab + 1.4, k.ab + 1.8)}>{k.text}</Text>
        {i > 0 ? <Text x={0} y={256} gr={42} dick={600} farbe={F.rot} an={weg(t, k.ab + 2.6, k.ab + 3)}>{i === 1 ? 'für Motoren' : '270 pro Minute'}</Text> : null}
      </Tafel>
    ))}
    {t < s[1].von ? <Ding art="stahl" x={960} y={560} g={330} /> : null}
    <Text x={960} y={960} gr={80} an={weg(t, s[4].von + 0.4, s[4].von + 0.8)}>Stahl kannst du nie genug haben</Text>
  </g>
);

const rezept = (t: number, s: Satz[]) => (
  <g>
    <Grund />
    {t < s[1].von + 0.2 ? (
      <g transform={`translate(960 560) rotate(${Math.sin(t * 3) * 3}) scale(${plopp(t, s[0].von + 1)})`}><rect x={-250} y={-300} width={500} height={600} rx={36} fill="#8A9197" stroke={F.tinte} strokeWidth={12} /><circle cy={-70} r={175} fill={F.hell} stroke={F.tinte} strokeWidth={9} /><circle cy={-70} r={45} fill={F.tinte} /><rect x={-170} y={165} width={340} height={85} rx={14} fill={F.gelb} stroke={F.tinte} strokeWidth={7} /><path d="M110 40L30 -50" stroke={F.rot} strokeWidth={22} strokeLinecap="round" /></g>
    ) : t < s[3].von ? (
      <g>
        <Band t={t} p={[[-40, 430], [780, 430]]} ware="barren" rate={40} ab={s[1].von} dicke={90} teil={66} /><Band t={t} p={[[-40, 710], [780, 710]]} ware="kohle" rate={40} ab={s[1].von} dicke={90} teil={66} /><Band t={t} p={[[1200, 570], [1960, 570]]} ware="stahl" rate={60} ab={s[2].von} dicke={90} teil={66} />
        <Maschine t={t} x={960} y={570} b={540} h={430} art="giesserei" name="Gießerei" ware="stahl" laeuft={s[1].von} />
        <Schild t={t} x={360} y={310} text="40 Eisenbarren" ab={s[2].von} gr={66} /><Schild t={t} x={360} y={830} text="40 Kohle" ab={s[2].von + 1} gr={66} /><Schild t={t} x={1560} y={440} text="60 Stahl" ab={s[2].von + 2.2} gr={84} farbe={F.rot} />
      </g>
    ) : (
      <g>
        <Text x={960} y={260} gr={80}>Aus 90 Erz und 90 Kohle</Text>
        {[{y: 420, n: 90, w: 'Normal', f: F.grau}, {y: 640, n: 135, w: 'Alternativrezept', f: F.gruen}].map((b, i) => (
          <g key={b.w}><Text x={260} y={b.y - 22} gr={56} dick={600} anker="start">{b.w}</Text><rect x={260} y={b.y} width={1400 * (b.n / 135) * weg(t, s[3].von + 0.6 + i, s[3].von + 1.6 + i)} height={120} rx={20} fill={b.f} stroke={F.tinte} strokeWidth={6} /><Text x={300} y={b.y + 85} gr={78} farbe={F.hell} anker="start" an={weg(t, s[3].von + 1 + i, s[3].von + 1.4 + i)}>{`${b.n} Stahl`}</Text></g>
        ))}
        <Text x={960} y={920} gr={66} dick={600} an={weg(t, s[4].von, s[4].von + 0.4)}>Dafür: Schmelzöfen vor die Gießerei</Text>
      </g>
    )}
  </g>
);

const bilder: Bilder = {
  intro: (t, s) => (
    <g>
      <Szene t={t} p={{erz: 0.2, kohle: 0.5, guss: 1, zu: 1.4, sammel: 2, ende: 2.4, lager: 2.8}} fahrt={[{...GANZ, x: 500, z: 1}, {...GANZ, t: 3.4}]} />
      {t > s[1].von + 0.2 ? (
        <Tafel x={960} y={545} b={1180} h={440} an={plopp(t, s[1].von + 0.3)}>
          {t < s[2].von ? <g><Text x={0} y={-10} gr={120}>Deine erste</Text><Text x={0} y={140} gr={150} farbe={F.rot}>Stahlfabrik</Text></g> : <g><Text x={0} y={10} gr={170} farbe={F.rot}>90 Stahl / min</Text><Text x={0} y={140} gr={70} dick={600}>{t < s[3].von ? 'Träger und Rohre' : 'geht genau auf'}</Text></g>}
        </Tafel>
      ) : null}
    </g>
  ),
  ziel, rohstoff, platz, band, giesserei, teilen, strom, lager, nutzen, rezept,
  ende: (t, s) => (
    <g>
      <Szene t={t} p={FERTIG} fahrt={[GANZ, {...GANZ, t: s[4].von + 1, z: 0.9}]} />
      <Liste t={t} x={960} y={545} b={1250} gr={66} haken titel="Deine Stahlfabrik" ab={s[0].von + 0.9} zeilen={[
        {ab: s[1].von, text: '90 Erz + 90 Kohle = 90 Stahl'}, {ab: s[1].von + 2, text: '2 Gießereien'}, {ab: s[2].von, text: '15 Träger und 20 Rohre pro Minute'}, {ab: s[3].von, text: 'Volle Bänder: Mk.2'}, {ab: s[3].von + 1.5, text: 'Erz und Kohle getrennt'},
      ]} />
    </g>
  ),
};

export const Stahlfabrik = () => <LangRahmen name="stahlfabrik" szenen={stahlSzenen} bilder={bilder} />;
