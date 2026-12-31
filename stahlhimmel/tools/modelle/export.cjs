// Rechnet die Maschinen aus game.js in Spielmodelle um. Aufruf: node tools/modelle/export.cjs (braucht npm i three@0.170 in diesem Ordner)
const {chromium}=require('/opt/node-tools/node_modules/playwright');const http=require('http'),fs=require('fs'),path=require('path');process.chdir(__dirname);
const A='../../src/main/resources/assets/stahlhimmel/';const mk=f=>(fs.mkdirSync(path.dirname(f),{recursive:true}),f);
const srv=http.createServer((q,r)=>{const u=q.url.split('?')[0];if(u=='/')return r.setHeader('content-type','text/html'),r.end('<script type="importmap">{"imports":{"three":"/node_modules/three/build/three.module.js"}}</script><body><script type="module">const l=await import("/lib.js");await import("/game.js");window.kacheln=l.kacheln;window.ok=1</script>');
 try{const b=fs.readFileSync('.'+u);r.setHeader('content-type','text/javascript');r.end(b)}catch{r.statusCode=404;r.end()}}).listen(8124);
const rund=v=>Math.round(v*1e4)/1e4;
const tausche=n=>n.replace('haus','frame_dark').replace(/^hell$/,'frame_light').replace('messing','frame_brass');
const tex=n=>['frame_dark','frame_light','frame_brass'].includes(tausche(n))?'stahlhimmel:block/'+tausche(n):'stahlhimmel:block/m/'+n;
function schreibObj(name,L,mtl){let obj='mtllib stahlhimmel:models/block/machines.mtl\n',i=1;const V=[];
 L.forEach(q=>{const n=`${q.t}_${q.c.slice(1)}_${q.g}`;mtl[n]=q;V.push([n,q.P])});V.sort((a,b)=>a[0]<b[0]?-1:a[0]>b[0]?1:0);let akt='';
 obj+='vt 0 0\nvt 1 0\nvt 1 1\nvt 0 1\n';for(const[n,P]of V){const u=P[1].map((x,k)=>x-P[0][k]),w=P[3].map((x,k)=>x-P[0][k]),N=[u[1]*w[2]-u[2]*w[1],u[2]*w[0]-u[0]*w[2],u[0]*w[1]-u[1]*w[0]],l=Math.hypot(...N)||1;P.forEach(v=>obj+=`v ${v.map(rund).join(' ')}\n`);obj+=`vn ${N.map(x=>rund(x/l)).join(' ')}\n`;if(n!=akt)obj+=`usemtl ${akt=n}\n`;const j=(i-1)/4+1;obj+=`f ${[0,1,2,3].map(k=>`${i+k}/${k+1}/${j}`).join(' ')}\n`;i+=4}
 fs.writeFileSync(mk(A+`models/block/${name}.obj`),obj)}
(async()=>{const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader']});const p=await b.newPage();p.on('console',m=>m.type()=='error'&&console.log(m.text()));p.on('pageerror',e=>console.log('ERR',e));await p.goto('http://localhost:8124/');await p.waitForFunction('window.ok',{timeout:20000});
 const o=await p.evaluate('exportiere()');const benutzt=new Set();let mtl={},n=0;const shapes={};
 for(const[id,m]of Object.entries(o)){
  // klein: in einen Block; vorne ist im Spiel Norden, darum halb gedreht. groß: Breite 1, Mitte bei 0
  const s=m.klein?1/3.4:1/m.breite,top=m.klein?Math.max(3.12,...m.fest.flatMap(q=>q[3].map(v=>v[1]))):0,sy=m.klein?Math.min(s,1/top):s;
  const f=v=>m.klein?[.5-v[0]*s,v[1]*sy,.5-v[2]*s]:[-v[0]*s,v[1]*sy,-v[2]*s];
  const quad=([t,c,g,P])=>{benutzt.add(t);return{t,c,g,P:P.map(f)}};
  // Fürs Inventar kommt alles in eine Datei, auch was sich im Spiel bewegt; große Geräte schrumpfen auf einen Block.
  const alles=[...m.fest,...m.teile.filter(t=>t.mode!='flash').flatMap(t=>t.q)].map(quad);
  let G=alles;if(!m.klein){let lo=[9,9,9],hi=[-9,-9,-9];alles.forEach(q=>q.P.forEach(v=>v.forEach((x,k)=>{lo[k]=Math.min(lo[k],x);hi[k]=Math.max(hi[k],x)})));const g=1/Math.max(...hi.map((x,k)=>x-lo[k]));G=alles.map(q=>({...q,P:q.P.map(v=>v.map((x,k)=>.5+(x-(lo[k]+hi[k])/2)*g))}))}
  schreibObj(`item_${id}`,G,mtl);
  if(m.klein)schreibObj(id,m.fest.map(quad),mtl);
  const pack=L=>{const g={};L.map(quad).forEach(q=>{(g[`${tex(q.t)}|${q.c}|${q.g}`]??=[]).push(...q.P.flat().map(v=>Math.round(v*2000)))});return g};
  const punkt=v=>v&&[...f(v).map(rund),rund(v[3]*s)];
  const teile=m.teile.map(t=>{const{q,name,...r}=t;n+=q.length;return{name,...r,pivot:f(t.pivot).map(rund),axis:[-t.axis[0],t.axis[1],-t.axis[2]],amount:(t.amount||0)*s,quads:pack(q)}});
  if(!m.klein){n+=m.fest.length;teile.unshift({name:'body',mode:'static',pivot:[0,0,0],axis:[0,1,0],speed:0,amount:0,quads:pack(m.fest)})}
  shapes[id]={height:m.klein?1:rund(m.hoehe/m.breite),in:punkt(m.ein),out:punkt(m.aus),belt:m.band&&[rund(m.band[0]*s),rund(m.band[1]*s),rund(m.band[2]*s)],parts:teile};
  console.log(id,'fest',m.fest.length,'bewegt',m.teile.map(t=>t.q.length).join('+'))}
 fs.writeFileSync(mk(A+'shapes.json'),JSON.stringify(shapes));
 let M='';for(const[k,q]of Object.entries(mtl)){const c=[1,3,5].map(i=>rund(parseInt(q.c.slice(i,i+2),16)/255)).join(' ');M+=`newmtl ${k}\nKd ${c}\n${q.g?'Ka 1 1 1\n':''}map_Kd ${tex(q.t)}\n\n`}fs.writeFileSync(A+'models/block/machines.mtl',M);
 const k=await p.evaluate('kacheln()');const roh={};for(const t of benutzt)if(tex(t).includes('/m/'))roh[t]=k[t];fs.writeFileSync('kacheln.json',JSON.stringify(roh));
 console.log(Object.keys(roh).join(' '),'Flächen gesamt',n);await b.close();srv.close()})();
