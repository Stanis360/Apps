// Startet die Durchläufe im Browser nebeneinander. Vorher: npm run build
import { spawn } from 'node:child_process';

const run = (file) => new Promise((done) => spawn(process.execPath, [new URL(file, import.meta.url).pathname], { stdio: 'inherit' }).on('exit', (code) => done(code ?? 1)));
const codes = await Promise.all(['./smoke.mjs', './tauchen.mjs'].map(run));
process.exit(Math.max(...codes));
