// Übersichtstafel der Blockmodelle: node tools/tafel.js ziel.png '{"modelle":["leerenwerk:block/brecher/an_1"],"spalten":6,"zelle":260}'
// Mehrere Aufträge hintereinander: ziel1.png json1 ziel2.png json2 ... Ein Eintrag kann auch eine Liste "modell@x,y,z" sein (Blöcke nebeneinander).
// Braucht playwright und three, zu finden über NODE_PATH oder TAFEL_MODULE=/pfad/node_modules
const http=require('http'),fs=require('fs'),path=require('path'),nm=process.env.TAFEL_MODULE||'/tmp/r/node_modules';
const{chromium}=require((()=>{try{return require.resolve('playwright')}catch{return nm+'/playwright'}})());
const wurzel=path.join(__dirname,'../src/generated/resources/assets/leerenwerk');
const sv=http.createServer((q,r)=>{const u=decodeURIComponent(q.url.split('?')[0]),p=u.startsWith('/nm/')?nm+u.slice(3):u.startsWith('/assets/')?wurzel+u.slice(7):__dirname+'/tafel.html';
 if(!fs.existsSync(p)){r.writeHead(404);return r.end()}r.setHeader('content-type',p.endsWith('.js')?'text/javascript':p.endsWith('.html')?'text/html':p.endsWith('.png')?'image/png':'application/json');r.end(fs.readFileSync(p))}).listen(0);
(async()=>{const b=await chromium.launch(),a=process.argv.slice(2);for(let i=0;i<a.length;i+=2){const q=JSON.parse(a[i+1]),p=await b.newPage({viewport:{width:q.spalten*q.zelle,height:Math.ceil(q.modelle.length/q.spalten)*q.zelle}});
 p.on('console',m=>m.type()=='error'&&console.log(m.text()));p.on('pageerror',e=>console.log(e.message));await p.goto(`http://localhost:${sv.address().port}/#`+encodeURIComponent(a[i+1]));
 await p.waitForFunction(()=>document.title,null,{timeout:90000});await p.screenshot({path:a[i]});await p.close();console.log(a[i])}await b.close();sv.close()})().catch(e=>{console.log(e.message);process.exit(1)});
