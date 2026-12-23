import { defineConfig } from 'vite';

// Fassung für den privaten Link: ein Skript, lesbar (nicht minifiziert).
export default defineConfig({
  base: './',
  build: {
    outDir: 'dist-artifact',
    minify: false,
    rolldownOptions: { output: { format: 'iife', entryFileNames: 'spiel.js' } },
  },
  plugins: [{ name: 'klassisches-skript', transformIndexHtml: (html) => html.replace('type="module" crossorigin', 'defer') }],
});
