import {useCurrentFrame} from 'remotion';
import {F, FPS, SCHRIFT, type Szene} from './basis';

/** Bricht so um, dass die Zeilen möglichst gleich lang sind und gern an Satzzeichen enden. */
const umbruch = (text: string, max: number) => {
  const w = text.split(' ');
  const best: {k: number; ab: number}[] = [{k: 0, ab: 0}];
  for (let i = 1; i <= w.length; i++) {
    best[i] = {k: Infinity, ab: i - 1};
    for (let j = 0; j < i; j++) {
      const l = w.slice(j, i).join(' ').length;
      if (l > max && i - j > 1) continue;
      const k = best[j].k + 0.25 + ((max - l) / max) ** 2 - (/[.:!?,]$/.test(w[i - 1]) ? 0.2 : 0);
      if (k < best[i].k) best[i] = {k, ab: j};
    }
  }
  const zeilen: string[] = [];
  for (let i = w.length; i > 0; i = best[i].ab) zeilen.unshift(w.slice(best[i].ab, i).join(' '));
  return zeilen;
};

/** Teilt Sätze in kurze Häppchen und verteilt die Zeit nach Zeichenzahl. */
const haeppchen = (szenen: Szene[], max: number) =>
  szenen.flatMap((z) => z.saetze).flatMap((s) => {
    const teile = umbruch(s.text, max);
    const gesamt = teile.reduce((n, x) => n + x.length, 0);
    let von = s.von;
    return teile.map((text) => {
      const bis = von + ((s.bis - s.von) * text.length) / gesamt;
      const h = {text, von, bis};
      von = bis;
      return h;
    });
  });

export const Untertitel = ({szenen, max, y, gr}: {szenen: Szene[]; max: number; y: number; gr: number}) => {
  const t = useCurrentFrame() / FPS;
  const h = haeppchen(szenen, max).find((x, i, alle) => t >= x.von - 0.04 && t < Math.min(x.bis + 0.3, (alle[i + 1]?.von ?? 1e9) - 0.04));
  if (!h) return null;
  return (
    <div style={{position: 'absolute', left: 0, right: 0, top: y, textAlign: 'center', fontFamily: SCHRIFT, fontWeight: 800, fontSize: gr}}>
      <span style={{background: F.tinte, color: F.hell, padding: `${gr * 0.18}px ${gr * 0.45}px ${gr * 0.24}px`, borderRadius: gr * 0.3, letterSpacing: '-0.01em'}}>{h.text}</span>
    </div>
  );
};
