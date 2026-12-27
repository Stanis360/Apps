// node bild.js <Ordner mit JSON> <Ordner mit node_modules/three> <Breite>x<Höhe> <Ziel.png>=<Modell>?<Parameter> ...
// Parameter: az, el (Blickwinkel), cut (Dach ab Höhe weg), cz (Vorderwand weg), von/nach (Kamera), nacht=1, dpr
const{chromium}=require('playwright'),http=require('http'),fs=require('fs'),path=require('path');
const[,,models,three,size,...jobs]=process.argv,[w,h]=size.split('x').map(Number);
const server=http.createServer((q,r)=>{const u=decodeURIComponent(q.url.split('?')[0]),f=u.startsWith('/modell/')?path.join(models,path.basename(u)):u.startsWith('/node_modules/three/')?path.join(three,path.normalize(u)):path.join(__dirname,'ansicht.html');if(!fs.existsSync(f)){r.writeHead(404);return r.end()}r.setHeader('content-type',f.endsWith('.js')?'text/javascript':f.endsWith('.json')?'application/json':'text/html; charset=utf-8');r.end(fs.readFileSync(f))}).listen(0);
(async()=>{const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader']});
 for(const job of jobs){const[,out,m,args]=job.match(/^(.+?)=(\w+)\??(.*)$/),p=await b.newPage({viewport:{width:w,height:h}});p.on('pageerror',e=>console.log(m,e.message));p.on('console',e=>e.type()=='error'&&console.log(m,e.text().slice(0,400)));
  await p.goto(`http://localhost:${server.address().port}/?m=${m}&${args}`);await p.waitForFunction(()=>document.title=='ok',null,{timeout:120000});await p.screenshot(out.endsWith('.png')?{path:out}:{path:out,type:'jpeg',quality:90});await p.close()}
 await b.close();server.close()})().catch(e=>{console.log(e.message);process.exit(1)});
