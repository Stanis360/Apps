import { defineConfig } from 'vite';

// Fassung für den privaten Link: Phaser kommt vom CDN, unser Code bleibt lesbar (nicht minifiziert).
export default defineConfig({
  base: './',
  build: {
    outDir: 'dist-artifact',
    minify: false,
    rolldownOptions: {
      external: ['phaser'],
      output: { format: 'iife', globals: { phaser: 'Phaser' }, entryFileNames: 'spiel.js' },
    },
  },
  plugins: [
    {
      name: 'phaser-cdn',
      transformIndexHtml(html) {
        return html
          .replace('type="module" crossorigin', 'defer')
          .replace('<script', '<script src="https://cdn.jsdelivr.net/npm/phaser@4.3.0/dist/phaser.min.js"></script>\n  <script');
      },
    },
  ],
});
