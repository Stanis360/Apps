import {weg} from './basis';
import {Band, Ding, Knoten, Maschine, Schild} from './teile';

/** Zeitpunkte, zu denen die Teile der Eisenplatten-Fabrik erscheinen. */
export type Plan = {miner: number; ofen: number; fusion: number; linie: number; teilen: number; schrauben: number; fabrikator: number; ausgang: number};
export const FERTIG: Plan = {miner: -60, ofen: -60, fusion: -60, linie: -60, teilen: -60, schrauben: -60, fabrikator: -60, ausgang: -60};

/** Fabrik für 5 verstärkte Eisenplatten pro Minute, Welt etwa 1080 x 1680. */
export const PlattenFabrik = ({t, p, zahlen = true}: {t: number; p: Plan; zahlen?: boolean}) => {
  const b = {t};
  const l = p.linie;
  const f = p.teilen; // ab hier laufen Barren durch die Linie
  const schild = (x: number, y: number, text: string, ab: number, bis?: number) => (zahlen ? <Schild t={t} x={x} y={y} text={text} ab={ab} bis={bis} /> : null);
  return (
    <g>
      {t > p.miner - 0.6 ? (
        <g opacity={weg(t, p.miner - 0.6, p.miner - 0.3)}>
          <path d="M385 120 C370 40 450 -10 540 0 C650 -15 720 50 700 125 C690 195 620 215 540 210 C450 215 395 190 385 120Z" fill="#D9B79A" stroke="#B98A6A" strokeWidth={5} />
          {[[410, 80], [670, 70], [660, 170], [420, 165], [540, 20]].map(([x, y]) => <Ding key={x} art="erz" x={x} y={y} g={38} />)}
        </g>
      ) : null}
      <Band {...b} p={[[540, 120], [540, 285]]} ware="erz" ab={p.miner + 0.5} />
      <Band {...b} p={[[540, 285], [320, 285], [320, 420]]} ware="erz" rate={30} ab={p.ofen + 0.3} />
      <Band {...b} p={[[540, 285], [760, 285], [760, 420]]} ware="erz" rate={30} ab={p.ofen + 0.3} />
      <Band {...b} p={[[760, 440], [760, 590], [320, 590]]} ware="barren" rate={30} ab={p.fusion} />
      <Band {...b} p={[[320, 440], [320, 590]]} ware="barren" rate={30} ab={p.fusion} />
      <Band {...b} p={[[320, 590], [190, 590], [190, 720]]} ware="barren" ab={p.fusion + 0.5} />

      <Band {...b} p={[[190, 720], [190, 860]]} ware="barren" rate={30} ab={l + 0.5} fluss={f} />
      <Band {...b} p={[[190, 720], [540, 720]]} ware="barren" rate={30} ab={l + 0.7} fluss={f} />
      <Band {...b} p={[[540, 720], [540, 860]]} ware="barren" rate={15} ab={l + 1.4} fluss={f + 1.8} />
      <Band {...b} p={[[540, 720], [890, 720], [890, 860]]} ware="barren" rate={15} ab={l + 2} fluss={f + 1.8} />

      <Band {...b} p={[[890, 900], [890, 1070]]} ware="stange" rate={15} ab={p.schrauben} />
      <Band {...b} p={[[890, 1070], [745, 1070], [745, 1180]]} ware="stange" rate={7.5} ab={p.schrauben + 0.4} />
      <Band {...b} p={[[890, 1070], [965, 1070], [965, 1180]]} ware="stange" rate={7.5} ab={p.schrauben + 0.4} />

      <Band {...b} p={[[190, 900], [190, 1080]]} ware="platte" rate={20} ab={p.fabrikator - 0.3} />
      <Band {...b} p={[[540, 900], [540, 1080], [190, 1080]]} ware="platte" rate={10} ab={p.fabrikator - 0.3} />
      <Band {...b} p={[[190, 1080], [190, 1340], [330, 1340], [330, 1450]]} ware="platte" rate={30} ab={p.fabrikator} />
      <Band {...b} p={[[965, 1200], [965, 1340], [745, 1340]]} ware="schraube" rate={30} ab={p.fabrikator + 0.6} />
      <Band {...b} p={[[745, 1200], [745, 1340]]} ware="schraube" rate={30} ab={p.fabrikator + 0.6} />
      <Band {...b} p={[[745, 1340], [510, 1340], [510, 1450]]} ware="schraube" ab={p.fabrikator + 0.9} />
      <Band {...b} p={[[420, 1480], [420, 1680], [760, 1680]]} ware="verstaerkt" rate={18} ab={p.ausgang} />

      <Maschine {...b} x={540} y={110} art="miner" name="Miner Mk.1" ware="erz" ab={p.miner} laeuft={p.miner + 0.5} b={220} />
      <Knoten {...b} x={540} y={285} art="split" ab={p.ofen + 0.15} />
      <Maschine {...b} x={320} y={430} art="ofen" name="Schmelzofen" ware="barren" ab={p.ofen} laeuft={p.ofen + 1.5} />
      <Maschine {...b} x={760} y={430} art="ofen" name="Schmelzofen" ware="barren" ab={p.ofen + 0.12} laeuft={p.ofen + 1.5} />
      <Knoten {...b} x={320} y={590} art="fusion" ab={p.fusion + 0.2} />
      <Knoten {...b} x={190} y={720} art="split" ab={l + 0.4} />
      <Knoten {...b} x={540} y={720} art="split" ab={l + 1.2} />
      <Maschine {...b} x={190} y={880} art="konstruktor" name="Konstruktor" ware="platte" ab={l} laeuft={f + 0.8} />
      <Maschine {...b} x={540} y={880} art="konstruktor" name="Konstruktor" ware="platte" ab={l + 0.8} laeuft={f + 2.6} takt={3.2} />
      <Maschine {...b} x={890} y={880} art="konstruktor" name="Konstruktor" ware="stange" ab={l + 1.6} laeuft={f + 4} />
      <Knoten {...b} x={890} y={1070} art="split" ab={p.schrauben + 0.2} />
      <Maschine {...b} x={745} y={1190} art="konstruktor" name="Konstruktor" ware="schraube" ab={p.schrauben + 0.3} laeuft={p.schrauben + 1.6} />
      <Maschine {...b} x={965} y={1190} art="konstruktor" name="Konstruktor" ware="schraube" ab={p.schrauben + 0.6} laeuft={p.schrauben + 1.6} />
      <Knoten {...b} x={190} y={1080} art="fusion" ab={p.fabrikator - 0.1} />
      <Knoten {...b} x={745} y={1340} art="fusion" ab={p.fabrikator + 0.8} />
      <Maschine {...b} x={420} y={1475} art="fabrikator" name="Fabrikator" ware="verstaerkt" ab={p.fabrikator} laeuft={p.ausgang - 0.3} b={330} h={160} takt={2} />
      <Maschine {...b} x={830} y={1660} art="lager" name="Lager" ware="verstaerkt" ab={p.ausgang} />

      {schild(680, 205, '60/min', p.miner + 1, l - 1.3)}
      {schild(235, 340, '30', p.ofen + 1, l - 1.3)}
      {schild(845, 340, '30', p.ofen + 1.1, l - 1.3)}
      {schild(190, 790, '30', f + 0.9)}
      {schild(540, 790, '15', f + 2.6)}
      {schild(890, 790, '15', f + 3.4)}
      {schild(130, 1220, '30 Platten', p.fabrikator + 0.4)}
      {schild(620, 1268, '60 Schrauben', p.fabrikator + 1.3)}
    </g>
  );
};
