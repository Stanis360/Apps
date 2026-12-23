// Fasst dist/ zu einer einzigen HTML-Datei zusammen, für den privaten Link.
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';

const file = (p) => readFileSync(new URL(`../dist/${p.replace('./', '')}`, import.meta.url), 'utf8');
let html = file('index.html'), script = '';
html = html
  .replace(/<script type="module"[^>]*src="([^"]+)"[^>]*><\/script>/, (_, p) => ((script = file(p).replaceAll('</script', '<\\/script')), ''))
  .replace(/<link rel="stylesheet"[^>]*href="(\.\/assets[^"]+)"[^>]*>/, (_, p) => `<style>${file(p)}</style>`)
  .replace('</body>', () => `<script type="module">${script}</script>\n</body>`);
if (!script || html.includes('./assets')) throw new Error('Skript oder Stil nicht gefunden');
mkdirSync(new URL('../dist-artifact/', import.meta.url), { recursive: true });
writeFileSync(new URL('../dist-artifact/index.html', import.meta.url), html);
console.log(`dist-artifact/index.html: ${Math.round(html.length / 1024)} KB`);
