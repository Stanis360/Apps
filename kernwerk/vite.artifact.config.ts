import { defineConfig } from 'vite';

// Fassung für den privaten Link: ein Skript, lesbar (nicht minifiziert).
export default defineConfig({
  base: './',
  build: {
    outDir: 'dist-artifact',
    minify: false,
    // Texturen stecken im Skript: Vom Dateisystem und im Artifact dürfen keine fremden Bilder in WebGL.
    assetsInlineLimit: 1e8,
    rolldownOptions: { output: { format: 'iife', entryFileNames: 'spiel.js' } },
  },
  plugins: [{ name: 'klassisches-skript', transformIndexHtml: (html) => html.replace('type="module" crossorigin', 'defer') }],
});
