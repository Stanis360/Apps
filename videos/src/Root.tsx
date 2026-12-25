import {Composition, Still} from 'remotion';
import {FPS} from './basis';
import {Kohle, kohleSzenen} from './Kohle';
import {langDauer} from './Lang';
import {Reel, reelDauer} from './Reel';
import {Tipps, tippsDauer} from './Tipps';
import {ADVENT, ADVENTSBILDER} from './advent/liste';
import {VORSCHAUBILDER} from './Vorschaubilder';
import {TITELBILDER} from './woche1/Titelbilder';
import {WOCHE1} from './woche1/liste';
import {WOCHE2, WOCHE2BILDER} from './woche2/liste';
import {Stahlfabrik, stahlSzenen} from './Stahlfabrik';
import {Start, startSzenen} from './Start';
import {Oelfabrik, oelfabrikSzenen} from './Oelfabrik';
import {Wuerfelweg, wuerfelSzenen} from './Wuerfelweg';
import {VorschauReel, VorschauTipps} from './Vorschau';

export const Root = () => (
  <>
    <Composition id="Reel" component={Reel} width={1080} height={1920} fps={FPS} durationInFrames={Math.ceil(reelDauer * FPS)} />
    <Composition id="Tipps" component={Tipps} width={1920} height={1080} fps={FPS} durationInFrames={Math.ceil(tippsDauer * FPS)} />
    <Composition id="Kohle" component={Kohle} width={1920} height={1080} fps={FPS} durationInFrames={Math.ceil(langDauer(kohleSzenen) * FPS)} />
    <Composition id="Stahlfabrik" component={Stahlfabrik} width={1920} height={1080} fps={FPS} durationInFrames={Math.ceil(langDauer(stahlSzenen) * FPS)} />
    <Composition id="Start" component={Start} width={1920} height={1080} fps={FPS} durationInFrames={Math.ceil(langDauer(startSzenen) * FPS)} />
    <Composition id="Wuerfelweg" component={Wuerfelweg} width={1920} height={1080} fps={FPS} durationInFrames={Math.ceil(langDauer(wuerfelSzenen) * FPS)} />
    <Composition id="Oelfabrik" component={Oelfabrik} width={1920} height={1080} fps={FPS} durationInFrames={Math.ceil(langDauer(oelfabrikSzenen) * FPS)} />
    {[...ADVENT, ...WOCHE1, ...WOCHE2].map((r) => <Composition key={r.id} id={r.id} component={r.bild} width={1080} height={1920} fps={FPS} durationInFrames={Math.ceil(r.dauer * FPS)} />)}
    {VORSCHAUBILDER.map((b) => <Still key={b.id} id={b.id} component={b.bild} width={1920} height={1080} />)}
    {[...ADVENTSBILDER, ...TITELBILDER, ...WOCHE2BILDER].map((b) => <Still key={b.id} id={b.id} component={b.bild} width={1080} height={1920} />)}
    <Still id="VorschauTipps" component={VorschauTipps} width={1920} height={1080} />
    <Still id="VorschauReel" component={VorschauReel} width={1080} height={1920} />
  </>
);
