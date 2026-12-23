import {F, Raster, Text, plopp, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Knoten, Maschine, Schild} from '../teile';
import {Haken, Kreuz} from '../zeichen';
import zeiten from '../stahl-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const ZWEI = s.zwei[0].von;
const plopps = [s.fehler[1].von + 0.1, s.rezept[0].von + 1.9, s.rest[0].von + 0.8, ZWEI + 0.9, ZWEI + 1.2, ZWEI + 2.2, ZWEI + 2.4, s.ende[0].von + 1.4];
const ERZ = '#C98A6B';
const KOHLE = '#7D8890';

/** Geteilter Hintergrund: links Erz, rechts Kohle. naht verschiebt die Mitte. */
export const Haelften = ({naht = 540}: {naht?: number}) => (
  <g>
    <rect width={1080} height={1920} fill={KOHLE} />
    <path d={`M0 0H${naht + 70}L${naht - 70} 1920H0Z`} fill={ERZ} />
    <path d={`M${naht + 70} 0L${naht - 70} 1920`} stroke={F.hell} strokeWidth={14} />
  </g>
);
const Glut = ({x, y, t, r = 210}: {x: number; y: number; t: number; r?: number}) => (
  <g>{[1, 0.75, 0.5].map((k, i) => <circle key={k} cx={x} cy={y} r={r * k * (1 + 0.05 * Math.sin(t * 5 + i))} fill="#FFB347" opacity={0.2} />)}</g>
);

const Eine = ({t, stau}: {t: number; stau: boolean}) => (
  <g>
    <Glut x={540} y={800} t={t} r={330} />
    <Band t={t} p={[[-40, 520], [260, 520], [260, 800], [400, 800]]} ware="erz" rate={stau ? 60 : 45} ab={s.rezept[0].von - 0.2} fluss={s.rezept[0].von} stopp={stau ? s.rest[1].von + 0.5 : 1e9} teil={44} dicke={62} />
    <Band t={t} p={[[1120, 520], [820, 520], [820, 800], [680, 800]]} ware="kohle" rate={stau ? 60 : 45} ab={s.rezept[0].von + 1.2} fluss={s.rezept[0].von + 1.4} stopp={stau ? s.rest[1].von + 0.5 : 1e9} teil={44} dicke={62} />
    <Band t={t} p={[[540, 880], [540, 1300]]} ware="stahl" rate={45} ab={s.rezept[1].von} teil={52} dicke={66} />
    <Maschine t={t} x={540} y={800} b={330} h={230} art="giesserei" name="Gießerei" ware="stahl" ab={s.rezept[0].von + 1.9} laeuft={s.rezept[1].von} />
    <Schild t={t} x={200} y={430} text={stau ? '60 Erz' : '45 Erz'} ab={stau ? s.rest[0].von + 0.8 : s.rezept[1].von} gr={56} farbe={stau ? F.rot : F.tinte} />
    <Schild t={t} x={870} y={430} text={stau ? '60 Kohle' : '45 Kohle'} ab={stau ? s.rest[0].von + 1 : s.rezept[1].von + 0.4} gr={56} farbe={stau ? F.rot : F.tinte} />
    <Schild t={t} x={540} y={1090} text="45 Stahl" ab={s.rezept[1].von + 1.8} gr={62} farbe={F.blau} />
  </g>
);

export const Zwei = ({t, ab = ZWEI}: {t: number; ab?: number}) => {
  const f = ab + 2.5;
  return (
    <g>
      <Glut x={540} y={560} t={t} /><Glut x={540} y={930} t={t} />
      <Band t={t} p={[[170, 200], [170, 560]]} ware="erz" ab={ab} fluss={ab} />
      <Band t={t} p={[[910, 200], [910, 560]]} ware="kohle" ab={ab} fluss={ab} />
      <Band t={t} p={[[170, 560], [440, 560]]} ware="erz" rate={30} ab={ab + 2.2} />
      <Band t={t} p={[[170, 560], [170, 930], [440, 930]]} ware="erz" rate={30} ab={ab + 2.2} />
      <Band t={t} p={[[910, 560], [640, 560]]} ware="kohle" rate={30} ab={ab + 2.4} />
      <Band t={t} p={[[910, 560], [910, 930], [640, 930]]} ware="kohle" rate={30} ab={ab + 2.4} />
      <Band t={t} p={[[540, 1000], [540, 1290]]} ware="stahl" rate={30} ab={f + 0.6} teil={44} dicke={60} />
      {/* Brücke: das obere Stahlband läuft über das Erzband */}
      <path d="M540 640V745H60V1190H540" fill="none" stroke={F.hell} strokeWidth={74} strokeLinejoin="round" opacity={0.55 * weg(t, f + 0.6, f + 1)} />
      <Band t={t} p={[[540, 640], [540, 745], [60, 745], [60, 1190], [540, 1190]]} ware="stahl" rate={30} ab={f + 0.6} teil={44} dicke={60} tempo={260} />
      <Knoten t={t} x={170} y={560} art="split" ab={ab + 2.2} />
      <Knoten t={t} x={910} y={560} art="split" ab={ab + 2.4} />
      <Knoten t={t} x={540} y={1190} art="fusion" ab={f + 0.8} />
      <Maschine t={t} x={540} y={560} b={240} h={168} art="giesserei" name="Gießerei" ware="stahl" ab={ab + 0.9} laeuft={f} />
      <Maschine t={t} x={540} y={930} b={240} h={168} art="giesserei" name="Gießerei" ware="stahl" ab={ab + 1.2} laeuft={f} />
      <Schild t={t} x={325} y={475} text="30" ab={f + 0.2} gr={40} /><Schild t={t} x={755} y={475} text="30" ab={f + 0.2} gr={40} />
      <Schild t={t} x={325} y={1010} text="30" ab={f + 0.4} gr={40} /><Schild t={t} x={755} y={1010} text="30" ab={f + 0.4} gr={40} />
    </g>
  );
};

const Traeger = ({x, y, g}: {x: number; y: number; g: number}) => (
  <g transform={`translate(${x} ${y}) scale(${g})`} stroke={F.tinte} strokeWidth={6} strokeLinejoin="round">
    <path d="M-70 -60H10V-40H-18V40H10V60H-70V40H-42V-40H-70Z" fill="#6F8798" /><path d="M10 -60L80 -95V-75L52 -61V5L80 5V25L10 60V40L-18 40L-18 -40L10 -40Z" fill="#8FA5B4" />
  </g>
);
const Rohr = ({x, y, g}: {x: number; y: number; g: number}) => (
  <g transform={`translate(${x} ${y}) scale(${g}) rotate(-25)`} stroke={F.tinte} strokeWidth={6}>
    <path d="M-60 -35H70A18 35 0 0 1 70 35H-60Z" fill="#8FA5B4" /><ellipse cx={-60} rx={18} ry={35} fill="#6F8798" /><ellipse cx={-60} rx={9} ry={20} fill={F.tinte} />
  </g>
);

export const Stahl = () => (
  <ReelRahmen name="stahl" szenen={szenen} grund={KOHLE} plopps={plopps} untertitelY={1420}>
    {(t) => {
      const fehler = t < s.rezept[0].von - 0.2;
      const letzt = t > s.ende[1].von;
      const kopf = t < s.fehler[0].von ? '' : fehler ? (t < s.fehler[1].von ? 'Erst schmelzen?' : 'Rohes Erz!') : t < s.rest[0].von ? 'Erz trifft Kohle' : t < s.rest[1].von ? 'Es kommen je 60' : t < ZWEI ? 'Je 15 zu viel' : t < s.ende[0].von ? '2 Gießereien' : letzt ? '' : '60 pro Minute';
      return (
        <g>
          <Haelften naht={fehler ? 1500 - weg(t, s.fehler[1].von, s.fehler[1].von + 0.8) * 960 : 540} />
          <g opacity={0.25}><Raster x={540} y={960} b={1200} h={2000} farbe={F.hell} /></g>
          {fehler ? (
            <g>
              {t < s.fehler[0].von ? (
                <g>
                  <Text x={540} y={300} gr={125} farbe={F.hell}>Erster Stahl?</Text>
                  <Glut x={540} y={780} t={t} r={420} />
                  <Ding art="stahl" x={540} y={780 + Math.sin(t * 3) * 14} g={480} />
                  <Text x={540} y={1210} gr={84} farbe={F.tinte} an={weg(t, 1.2, 1.6)}>Vorsicht, Falle!</Text>
                </g>
              ) : (
                <g>
                  <Band t={t} p={[[-40, 800], [400, 800]]} ware="erz" fluss={0} teil={60} dicke={86} />
                  <Band t={t} p={[[680, 800], [1120, 800]]} ware="barren" fluss={0} teil={60} dicke={86} />
                  <Maschine t={t} x={540} y={800} b={400} h={280} art="ofen" name="Schmelzofen" ware="barren" ab={s.fehler[0].von} laeuft={0} />
                  <Kreuz x={540} y={800} g={210} an={plopp(t, s.fehler[1].von + 0.05)} />
                </g>
              )}
            </g>
          ) : t < ZWEI ? <Eine t={t} stau={t > s.rest[0].von} /> : letzt ? null : <g transform="translate(0 60)"><Zwei t={t} /></g>}
          {kopf ? (
            <g>
              <rect x={90} y={130} width={900} height={150} rx={30} fill={kopf === 'Je 15 zu viel' || kopf === 'Rohes Erz!' ? F.rot : F.tinte} stroke={F.hell} strokeWidth={7} />
              <Text x={540} y={235} gr={86} farbe={F.hell}>{kopf}</Text>
            </g>
          ) : null}
          {letzt ? (
            <g>
              <Glut x={540} y={620} t={t} r={420} />
              <Ding art="stahl" x={540} y={600} g={340} />
              <Text x={540} y={330} gr={120} farbe={F.hell}>60 Stahlbarren</Text>
              <g transform={`translate(0 ${(1 - plopp(t, s.ende[1].von + 0.5)) * 120})`} opacity={weg(t, s.ende[1].von + 0.5, s.ende[1].von + 0.7)}><Traeger x={290} y={1020} g={1.7} /><Text x={290} y={1240} gr={64} farbe={F.tinte}>Stahlträger</Text></g>
              <g transform={`translate(0 ${(1 - plopp(t, s.ende[1].von + 1.4)) * 120})`} opacity={weg(t, s.ende[1].von + 1.4, s.ende[1].von + 1.6)}><Rohr x={800} y={1020} g={1.7} /><Text x={800} y={1240} gr={64} farbe={F.tinte}>Stahlrohre</Text></g>
            </g>
          ) : null}
          {t > s.ende[0].von + 1.3 && !letzt ? <Haken x={930} y={205} g={52} an={plopp(t, s.ende[0].von + 1.4)} /> : null}
        </g>
      );
    }}
  </ReelRahmen>
);
