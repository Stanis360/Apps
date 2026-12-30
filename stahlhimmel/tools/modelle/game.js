// Die Maschinen, wie sie im Spiel stehen. Jede besteht aus einem festen Teil und bewegten Teilen (part).
import {T,Welt,rnd,reseed,PI,sub,tank,block,barren,chip,zyl,kl,walze,brocken,fluss,geh,trichter} from './teile.js';
const names=[];
// ---- Aufzeichnen: jede Fläche von Welt.box merkt sich ihre Textur
const oq=Welt.prototype.quad,ob=Welt.prototype.build;
Welt.prototype.quad=function(c,n,u,v,hu,hv,t,ao,col=[1,1,1]){(this.Q??=[]).push({t,n,col,p:[[-1,-1],[1,-1],[1,1],[-1,1]].map(([a,d])=>c.map((q,k)=>q+u[k]*a*hu+v[k]*d*hv)),w:hu*2,h:hv*2});return oq.call(this,c,n,u,v,hu,hv,t,ao,col)};
Welt.prototype.build=function(){const n=this.s.children.length;ob.call(this);const m=this.s.children[n];if(m)m.userData.q=this.Q||[]};
Welt.prototype.glass=function(x,y,z,w,h,d){const o=.004;this.box(x-o,y,z-o,w+2*o,h,d+2*o,'glas')};
Welt.prototype.halo=()=>{};Welt.prototype.licht=()=>{};

const M={};
// Ein Teil: name, wie es sich bewegt, um welchen Punkt, und was es zeigt
const part=(name,o,f)=>({name,...o,f});
const klein=(id,fest,teile=[],o={})=>M[id]={klein:true,fest,teile,...o};
const gross=(id,fest,teile=[],o={})=>M[id]={klein:false,fest,teile,...o};
const spin=(name,pivot,axis,speed,f)=>part(name,{mode:'spin',pivot,axis,speed},f);
const hub=(name,axis,amount,speed,f)=>part(name,{mode:'swing',pivot:[0,0,0],axis,amount,speed},f);
const an=(name,f)=>part(name,{mode:'lit',pivot:[0,0,0],axis:[0,1,0],speed:0},f);
// Fünf Klötze, die aus zufälligen Punkten kommen: Funken als kurze gerade Stücke
const funken=(q,p,z,n,c='#fff6a0')=>{let a=p;for(let i=1;i<=n;i++){const k=i/n,b=p.map((v,m)=>v+(z[m]-v)*k+(i==n?0:(rnd()-.5)*.35));const L=Math.hypot(...b.map((v,m)=>v-a[m]));const m=new T.Mesh(new T.BoxGeometry(.09,.09,L+.06),new T.MeshBasicMaterial({color:c}));m.position.set(...a.map((v,m)=>(v+b[m])/2));q.s.add(m);m.lookAt(...b);a=b}};

klein('crusher',q=>{geh(q,'#ffb14e',{oben:false});trichter(q)},[
 spin('left',[-.58,1.5,0],[0,0,1],-3,q=>walze(q,-.58,1.5,0,.5,2.1,8)),spin('right',[.58,1.5,0],[0,0,1],3,q=>walze(q,.58,1.5,0,.5,2.1,8))],{ein:[0,3.35,0,.3],aus:[0,.75,.7,.22]});
klein('washer',q=>{geh(q,'#59c6ff');fluss(q,-1.1,.5,-1.15,2.2,.75,2.25,'#3fa9f0')},[
 spin('drum',[0,1.45,0],[0,0,1],4,q=>{zyl(q,0,1.45,0,.82,2.1,'#cfd8de');for(let i=0;i<12;i++){const a=i/12*2*PI;kl(q,Math.cos(a)*.84,1.45+Math.sin(a)*.84,0,.12,.12,2.12,'#8a99a2',a)}zyl(q,0,1.45,1.06,.55,.06,'#245a86');zyl(q,0,1.45,1.1,.16,.12,'#e0b44c');for(let i=0;i<4;i++){const a=i/4*2*PI;kl(q,Math.cos(a)*.35,1.45+Math.sin(a)*.35,1.1,.4,.08,.05,'#cfd8de',a)}}),
 an('foam',q=>{for(let i=0;i<16;i++)q.glow(-1+rnd()*2,1.22+rnd()*.25,.75+rnd()*.35,.14,.14,.14,'#e8f8ff')})],{ein:[0,1.45,1.25,.26]});
klein('centrifuge',q=>{geh(q,'#ff8fd0');zyl(q,0,.75,0,.7,.5,'#6f7d86','y')},[
 spin('rotor',[0,0,0],[0,1,0],16,q=>{zyl(q,0,1.5,0,.16,1.6,'#e0b44c','y');zyl(q,0,1.9,0,.5,.18,'#6f7d86','y');for(let i=0;i<6;i++){const a=i/6*2*PI+.3,g=sub(q,Math.cos(a)*.72,1.5,Math.sin(a)*.72,-a,v=>{v.box(-.16,-.45,-.16,.32,.75,.32,'hell');v.glow(-.17,-.2,-.17,.34,.3,.34,['#ffb14e','#59c6ff','#ff8fd0'][i%3]);v.box(-.2,.3,-.2,.4,.14,.4,'messing')});g.rotation.z=.5}})],{ein:[0,2.35,0,.22]});
klein('furnace',q=>{geh(q,'#ff7a2a');q.box(-1.15,.5,-1.2,2.3,2.1,2.1,'brick');q.box(-.8,.75,.9,1.6,1.4,.08,'dark');for(let i=-1;i<2;i++)q.box(i*.42-.05,.85,1.03,.1,1.15,.06,'dark');q.box(.1,3,-1.1,.9,.45,.9,'brick');q.box(0,3.4,-1.2,1.1,.2,1.1,'messing')},[
 an('fire',q=>{q.glow(-.66,.88,.94,1.32,1.05,.06,'#ff8a1f');q.glow(-.5,.88,.98,1,.6,.04,'#ffc23a');q.glow(-.3,.88,1,.6,.3,.04,'#fff2b0')})],{ein:[0,1.4,1.25,.3],aus:[-.6,3.15,.5,.3]});
const spaene=q=>{for(let i=0;i<14;i++)kl(q,(i%2?.52:-.52)+(rnd()-.5)*.4,1.1-rnd()*.13,.1+(rnd()-.5)*.7,.14,.14,.14,'#5f6b78',rnd(),rnd())};
klein('magnet',q=>{geh(q,'#ff5a4d');q.box(-1.6,.5,-.45,3.2,.35,1.2,'belt')},[
 hub('magnet',[0,1,0],-.16,.12,q=>{q.box(-.75,1.95,-.3,1.5,.5,.8,'red');q.box(-.75,1.35,-.3,.45,.65,.8,'red');q.box(.3,1.35,-.3,.45,.65,.8,'red');q.box(-.76,1.2,-.31,.47,.25,.82,'white');q.box(.29,1.2,-.31,.47,.25,.82,'white')}),an('chips',spaene)],{ein:[0,1.02,.35,.3]});
klein('acid_bath',q=>{geh(q,'#a6f04e');fluss(q,-1.05,.55,-1.1,2.1,1.35,2.1,'#8ade2e');q.glass(-1.12,.5,-1.15,2.24,1.9,2.24);q.box(-.2,3,-.2,.4,.3,.4,'steel')},[
 hub('bubbles',[0,1,0],.3,.1,q=>{for(let i=0;i<16;i++){const s=.08+rnd()*.12;q.glow(-.9+rnd()*1.8,.6+rnd()*1.1,1,s,s,s,'#eaffb0')}})],{ein:[0,1.3,1.15,.34]});
klein('electrolyzer',q=>{geh(q,'#59c6ff');fluss(q,-1.05,.55,-1.1,2.1,1.1,2.1,'#2b8fe0');for(let i=0;i<5;i++)q.box(-.95+i*.42,.8,-.6,.14,1.35,1.75,i%2?'copper':'steel');q.box(-1.15,2.1,-.55,2.3,.14,.2,'messing');q.box(-1.15,2.1,.35,2.3,.14,.2,'messing');q.box(-.9,3,-.5,.5,.25,.5,'copper');q.box(.4,3,-.5,.5,.25,.5,'steel');q.glow(-.85,3.25,-.45,.4,.1,.4,'#ff6a4d');q.glow(.45,3.25,-.45,.4,.1,.4,'#59c6ff')},[
 part('spark',{mode:'flash',pivot:[0,0,0],axis:[0,1,0],speed:1},q=>{for(let i=0;i<4;i++)funken(q,[-.88+i*.42,2.25,.7],[-.46+i*.42,2.25,.7],3)})],{ein:[0,1.3,1.3,.3]});
klein('roller',q=>{geh(q,'#ffd23f');q.box(-1.2,.5,-.9,2.4,.25,2.2,'steel');for(const s of[-1.02,.92])q.box(s,.6,-.1,.12,1.8,.6,'messing');q.box(-.8,.95,1.1,1.6,.25,.45,'steel')},[
 spin('low',[0,1.05,.2],[1,0,0],4,q=>{zyl(q,0,1.05,.2,.38,1.9,'#cfd8de','x',12);for(let i=0;i<4;i++)kl(q,-.6+i*.4,1.05,.2,.1,.8,.1,'#8a99a2')}),spin('high',[0,1.95,.2],[1,0,0],-4,q=>{zyl(q,0,1.95,.2,.38,1.9,'#cfd8de','x',12);for(let i=0;i<4;i++)kl(q,-.6+i*.4,1.95,.2,.1,.8,.1,'#8a99a2')})],{aus:[0,1.35,1.2,.34]});
klein('wire_drawer',q=>{geh(q,'#ff9a5a');q.box(-.4,.5,1.1,1,.5,.5,'steel');q.box(.1,.95,.72,.07,.07,.5,'plain','#ffab78')},[
 spin('spool',[0,1.55,0],[1,0,0],5,q=>{zyl(q,-.1,1.55,0,.72,1.5,'#e07b42','x',14);for(let i=0;i<5;i++)zyl(q,-.65+i*.28,1.55,0,.77,.09,'#ffab78','x',14);for(const x of[-.95,.75]){zyl(q,x,1.55,0,.98,.14,'#efe5d2','x',14);for(let i=0;i<4;i++){const a=i/4*2*PI;kl(q,x,1.55+Math.sin(a)*.7,Math.cos(a)*.7,.18,.2,.2,'#e0b44c')}}zyl(q,0,1.55,0,.14,2.3,'#e0b44c','x')})]);
klein('assembler',q=>{geh(q,'#4fe0b4');q.box(-1.1,.5,-1.1,2.2,.45,2.2,'steel');q.box(-.7,.95,-.4,1.5,.08,1.3,'grid')},[
 hub('arm',[1,0,0],.45,.14,q=>{q.box(-.15,1.35,.05,.3,1.2,.3,'messing');q.box(-.22,1.2,-.02,.44,.2,.44,'dark')}),part('spark',{mode:'flash',pivot:[0,0,0],axis:[0,1,0],speed:1},q=>q.glow(-.08,1.08,.12,.16,.16,.16,'#fff6d0'))],{aus:[0,1.1,.35,.42]});
klein('well',q=>{q.box(-1.6,0,-1.6,3.2,.5,3.2,'haus');for(const[a,b,c,d]of[[-1.3,-1.3,2.6,.5],[-1.3,.8,2.6,.5],[-1.3,-.8,.5,1.6],[.8,-.8,.5,1.6]])q.box(a,.5,b,c,1,d,'cobble');fluss(q,-.8,.5,-.8,1.6,.75,1.6,'#3fa9f0');for(const x of[-1.4,1.1])q.box(x,.5,-.15,.3,2.4,.3,'hell');q.box(-1.7,2.9,-.9,3.4,.3,1.8,'messing');q.box(-1.3,3.15,-.5,2.6,.25,1,'haus')},[
 spin('winch',[0,2.4,0],[1,0,0],3,q=>{zyl(q,0,2.4,0,.18,2.2,'#e0b44c','x',8);kl(q,1.35,2.4,0,.1,.7,.12,'#8a99a2')}),hub('bucket',[0,1,0],-.35,.06,q=>{q.box(-.28,1.4,-.28,.56,.5,.56,'steel');q.box(-.03,1.9,-.03,.06,.5,.06,'dark')})]);

// ---- Große Maschinen. ziel: Breite 1 nach dem Umrechnen, breite = Breite in der Zeichnung
gross('grand_crusher',q=>{q.box(-3.5,0,-3,.5,3,6,'haus');q.box(3,0,-3,.5,3,6,'haus');for(const x of[-3.55,2.95])q.box(x,2.6,-3.05,.6,.4,6.1,'messing');for(let i=0;i<3;i++){const r=2.9+i*.3,y=4.6+i*.45;q.box(-r,y,-r,2*r,.45,.3,'messing');q.box(-r,y,r-.3,2*r,.45,.3,'messing');q.box(-r,y,-r,.3,.45,2*r,'messing');q.box(r-.3,y,-r,.3,.45,2*r,'messing')}for(const[a,b]of[[-3,-3],[2.6,-3],[-3,2.6],[2.6,2.6]])q.box(a,3,b,.4,1.7,.4,'hell')},[
 spin('left',[-1.7,2.4,0],[0,0,1],-2,q=>walze(q,-1.7,2.4,0,1.5,5.2,9,'#8a99a2','#e0b44c',4)),spin('right',[1.7,2.4,0],[0,0,1],2,q=>walze(q,1.7,2.4,0,1.5,5.2,9,'#8a99a2','#e0b44c',4))],{breite:7,hoehe:6.2,ein:[0,5,0,1.1],aus:[0,.5,1.4,.7]});
gross('arc_furnace',q=>{for(let i=0;i<4;i++)zyl(q,0,.3+i*.55,0,2.3+i*.17,.56,i%3==0?'#e0b44c':'#47416b','y',14)},[
 an('melt',q=>{zyl(q,0,2.2,0,2.45,.12,'#ff9a2a','y',14,1);zyl(q,0,2.25,0,1.7,.12,'#ffe17a','y',10,1)}),
 hub('rods',[0,1,0],-.35,.08,q=>{for(let i=0;i<3;i++){const a=i/3*2*PI+.5,x=Math.cos(a)*1.2,z=Math.sin(a)*1.2;zyl(q,x,5.2,z,.36,3.6,'#4c5860','y',8);zyl(q,x,3.5,z,.38,.5,'#ff9a3c','y',8,.8);zyl(q,x,6.2,z,.52,.5,'#e0b44c','y',8)}}),
 part('spark',{mode:'flash',pivot:[0,0,0],axis:[0,1,0],speed:1},q=>{for(let i=0;i<3;i++){const a=i/3*2*PI+.5,x=Math.cos(a)*1.2,z=Math.sin(a)*1.2;funken(q,[x,3.2,z],[x*.4,2.3,z*.4],5,'#f4fbff');funken(q,[x,3.2,z],[x*1.5,2.3,z*1.5],5,'#bfe6ff')}})],{breite:5.8,hoehe:7,ein:[0,3.6,0,.8]});
gross('acid_plant',q=>{[[-2.8,'#8ade2e',5.4],[-.75,'#ffd23f',4.4],[1.3,'#ff6aa8',5.4]].forEach(([x,c,h])=>tank(q,x,0,-.75,1.5,h,c,'messing'));q.rohr([[-2.05,5.6,0],[-2.05,6.1,0],[2.05,6.1,0],[2.05,5.6,0]],'#a6f04e');q.rohr([[-2.05,.3,.8],[-2.05,.3,1.9],[2.05,.3,1.9],[2.05,.3,.8]],'#ffd23f')},[
 hub('bubbles',[0,1,0],.8,.06,q=>{for(let i=0;i<30;i++){const s=.1+rnd()*.14,x=[-2.05,0,2.05][i%3];q.glow(x-.6+rnd()*1.1,.8+rnd()*1.6,.62,s,s,s,'#ffffff')}})],{breite:6.2,hoehe:6.3,ein:[-2.05,4.6,0,.8]});
gross('electrolysis_hall',q=>{for(let r=0;r<3;r++){const z=-2.7+r*1.9;fluss(q,-2.9,0,z,5.8,1.2,1.3,'#2b8fe0');q.glass(-3,0,z-.05,6,1.5,1.4);for(let i=0;i<8;i++)q.box(-2.6+i*.72,.3,z+.12,.16,1.7,1.05,i%2?'copper':'steel');q.box(-3,2,z+.5,6,.16,.2,'messing')}q.box(-3.3,5,-.5,6.6,.4,.8,'yellow');for(const x of[-3.3,2.9])q.box(x,0,-.3,.4,5,.4,'hell')},[
 hub('crane',[1,0,0],2.2,.03,q=>{q.box(-.06,3.4,-.16,.12,1.7,.12,'dark');q.box(-.55,3.1,-.65,1.1,.3,1.1,'dark');q.box(-.45,1.9,-.17,.9,1.3,.14,'copper')}),
 part('spark',{mode:'flash',pivot:[0,0,0],axis:[0,1,0],speed:1},q=>{for(let i=0;i<7;i++)funken(q,[-2.5+i*.72,2.2,1.7],[-1.8+i*.72,2.2,1.7],3)})],{breite:6.8,hoehe:5.6,aus:[0,2.2,-.1,.6]});
const straße=(farben,kopf)=>[q=>{q.box(-5,0,-1,10,.6,2,'belt');for(const z of[-1.1,.96])q.box(-5,.6,z,10,.16,.14,'yellow');[-3.2,0,3.2].forEach((x,i)=>{for(const s of[-.95,.7]){q.box(x+s,0,-1.2,.25,4,.25,'steel');q.box(x+s,0,.95,.25,4,.25,'steel')}q.box(x-1.1,3.6,-1.3,2.2,.8,2.6,'haus');q.box(x-1.15,3.5,-1.35,2.3,.2,2.7,'messing');q.glow(x-.7,3.85,1.31,1.4,.32,.05,farben[i])})},
 [-3.2,0,3.2].map((x,i)=>hub('stamp'+i,[0,1,0],-.55,.12+i*.017,q=>kopf(q,x,farben[i])))];
{const[f,t]=straße(['#ffc94a','#59c6ff','#ff8fd0'],(q,x,c)=>{zyl(q,x,2.9,0,.28,1.4,'#cfd8de','y',10);q.box(x-.6,1.7,-.6,1.2,.4,1.2,'steel');q.glow(x-.45,1.62,-.45,.9,.1,.9,c)});gross('processor_factory',f,t,{breite:10.2,hoehe:4.6,band:[4.6,.95,.8]})}
{const[f,t]=straße(['#4fe0b4','#a6f04e','#4fe0b4'],(q,x,c)=>{q.box(x-.12,1.5,-.12,.24,2.1,.24,'messing');q.box(x-.75,2.1,-.12,1.5,.2,.24,'messing');for(const s of[-.7,.5])q.box(x+s,1.4,-.1,.2,.8,.2,'steel');q.glow(x-.1,1.3,-.1,.2,.2,.2,c)});gross('circuit_factory',f,t,{breite:10.2,hoehe:4.6,band:[4.6,.95,.8]})}
gross('plate_works',q=>{q.box(-5,0,-1,10,.6,2,'belt');[-3.2,0,3.2].forEach(x=>{for(const z of[-1.6,1.2]){q.box(x-.8,0,z,1.6,3.6,.4,'haus');q.box(x-.85,3.5,z-.05,1.7,.4,.5,'messing')}})},[-3.2,0,3.2].flatMap((x,i)=>[
 spin('low'+i,[x,.75,0],[0,0,1],-4,q=>{zyl(q,x,.75,0,.55,2.3,'#cfd8de','z',12);for(let k=0;k<3;k++)kl(q,x,.75,-.7+k*.7,1.16,.14,.14,'#8a99a2')}),spin('high'+i,[x,2.2,0],[0,0,1],4,q=>{zyl(q,x,2.2,0,.75,2.3,'#cfd8de','z',12);for(let k=0;k<3;k++)kl(q,x,2.2,-.7+k*.7,1.56,.14,.14,'#8a99a2')})]),{breite:10.2,hoehe:4.2,band:[4.6,1.45,.8]});

gross('drill',q=>{for(let i=0;i<9;i++){const r=2.6-i*.24;for(const[a,b]of[[-1,-1],[1,-1],[-1,1],[1,1]])q.box(a*r-.22,i*.9,b*r-.22,.44,.94,.44,i%3==2?'messing':'hell');if(i%2==0){q.box(-r,i*.9,-r-.1,2*r,.22,.22,'haus');q.box(-r,i*.9,r-.1,2*r,.22,.22,'haus');q.box(-r-.1,i*.9,-r,.22,.22,2*r,'haus');q.box(r-.1,i*.9,-r,.22,.22,2*r,'haus')}}q.box(-1,8,-1,2,.6,2,'messing');q.box(-1.3,0,-1.3,2.6,.8,2.6,'cobble')},[
 part('bit',{mode:'drill',pivot:[0,0,0],axis:[0,1,0],speed:14,amount:.5},q=>{zyl(q,0,5.2,0,.22,6.4,'#8a99a2','y',8);for(let i=0;i<6;i++)kl(q,0,2.6-i*.26,0,1.9-i*.26,.22,1.9-i*.26,i%2?'#e0b44c':'#cfd8de',0,i*.5)})],{breite:5.8,hoehe:8.6,ein:[0,.95,1.6,.9],aus:[1.9,.4,1.9,.8]});
gross('scrapyard',q=>{q.box(-3,0,-3,6,.3,6,'dark');for(const[a,b,c,d]of[[-3.1,-3.1,6.2,.3],[-3.1,2.8,6.2,.3],[-3.1,-3,.3,6],[2.8,-3,.3,6]])q.box(a,0,b,c,.8,d,'haus');reseed(11);for(let i=0;i<30;i++){const a=rnd()*6.3,r=rnd()*2;kl(q,Math.cos(a)*r,.4+(2-r)*rnd()*.9,Math.sin(a)*r,.3+rnd()*.8,.3+rnd()*.4,.3+rnd()*.7,['#a86a49','#6f7a80','#e07b42','#8a99a2','#e0b44c','#47416b'][i%6],rnd()*3,rnd()*3)}q.box(2.4,0,-2.9,.7,6.6,.7,'yellow');q.box(-2.6,6.2,-2.8,5.8,.6,.5,'yellow');q.box(-.3,5.9,-2.8,.6,.3,3.1,'yellow')},[
 hub('crane',[0,1,0],-1.3,.05,q=>{q.box(-.06,4.2,-.06,.12,1.7,.12,'dark');zyl(q,0,4.1,0,1,.45,'#e8483d','y',12);reseed(12);for(let i=0;i<7;i++)kl(q,-.7+rnd()*1.4,3.7-rnd()*.3,-.7+rnd()*1.4,.3+rnd()*.5,.3,.3+rnd()*.3,['#6f7a80','#8a99a2','#a86a49'][i%3],rnd()*3,rnd()*3)})],{breite:6.4,hoehe:6.8,aus:[1.9,1,1.9,.8]});
gross('brine_basin',q=>{['#3fa9f0','#4fd0d8','#9ae6c8','#ffe9b0'].forEach((c,i)=>{const x=-5+i*2.6,y=3-i*.8;q.box(x,0,-2.7,2.5,y,5.4,'haus');q.box(x-.05,y,-2.75,2.6,.35,.3,'hell');q.box(x-.05,y,2.45,2.6,.35,.3,'hell');q.box(x-.05,y,-2.5,.25,.35,5,'messing');q.box(x+2.3,y,-2.5,.25,.35,5,'messing');fluss(q,x+.2,y,-2.45,2.1,.24,4.9,c);if(i<3)fluss(q,x+2.5,y-.65,-.3,.12,.85,1,c)});reseed(13);for(let i=0;i<14;i++)kl(q,3.2+rnd()*1.6,.95,-2+rnd()*4.2,.25,.25,.25,['#fff','#ffc94a','#e28a5a','#cfe0f4'][i%4],rnd(),rnd())},[
 hub('steam',[0,1,0],.9,.03,q=>{reseed(14);for(let i=0;i<10;i++)kl(q,-1.5+rnd()*6,2.6+rnd()*1.2,-2+rnd()*4,.3,.3,.3,'#ffffff',rnd(),rnd(),1)})],{breite:10.4,hoehe:4.4,aus:[4,1.4,0,1]});
gross('steam_turbine',q=>{zyl(q,-2.6,2.4,0,1.9,4.6,'#e0b44c','x',16);for(const x of[-4.6,-2.6,-.6])zyl(q,x,2.4,0,2.02,.3,'#47416b','x',16);q.box(-4.6,0,-1.4,4,1,2.8,'brick');q.box(-4.6,4,-1.2,1.2,1.8,1.2,'brick');q.box(-4.7,5.6,-1.3,1.4,.4,1.4,'messing');q.rohr([[-1.6,4.2,0],[-1.6,5.2,0],[2.6,5.2,0],[2.6,3.8,0]],'#ffffff');q.box(.8,0,-1.7,4.4,1,3.4,'haus');zyl(q,2.9,2.4,0,1.5,1.6,'#efe5d2','x',16)},[
 an('fire',q=>q.glow(-3.4,.2,1.41,1.6,.6,.05,'#ff9a2a')),spin('wheel',[0,2.4,0],[1,0,0],12,q=>{for(let i=0;i<8;i++){const a=i/8*6.283;const m=kl(q,3.9,2.4+Math.sin(a)*.85,Math.cos(a)*.85,.16,1.2,.34,'#cfd8de');m.rotation.set(-a+PI/2,0,0)}zyl(q,3.95,2.4,0,.35,.34,'#e0b44c','x')})],{breite:10,hoehe:6});
gross('gas_engine',q=>{tank(q,-5,0,-1.3,2.6,5,'#c9e86a','messing');q.rohr([[-2.4,1,0],[-.6,1,0]],'#c9e86a');q.box(-.8,0,-1.5,6,1.6,3.4,'haus');for(let i=0;i<4;i++){const x=-.3+i*1.4;q.box(x,1.6,-1,1.1,1.5,2.4,'hell');q.box(x-.05,1.6,1.35,1.2,.25,.2,'messing');q.glow(x+.3,2.1,1.42,.5,.5,.04,i%2?'#ffb14e':'#ff7a2a')}q.rohr([[1.6,1.6,-1.7],[1.6,5.4,-1.7]],'#8a99a2',.3)},[...[0,1,2,3].map(i=>part('piston'+i,{mode:'swing',pivot:[0,0,0],axis:[0,1,0],amount:.6,speed:.5,phase:i*1.6},q=>zyl(q,.25+i*1.4,3.4,.2,.38,1.3,'#cfd8de','y',10))),
 spin('fly',[0,1.5,.2],[1,0,0],14,q=>{zyl(q,5.4,1.5,.2,1.3,.4,'#e0b44c','x',14);for(let i=0;i<2;i++){kl(q,5.65,1.5,.2,.1,i?2.2:.25,i?.25:2.2,'#8a641a')}})],{breite:11.2,hoehe:5.6});
gross('heat_recovery',q=>{for(let i=0;i<13;i++)q.box(-5+i*.8,.3,-1.5,.28,3,3,i%2?'copper':'steel');q.box(-5.2,3,-1.7,10.4,.5,3.4,'haus');q.box(-5.3,3.4,-1.8,10.6,.25,3.6,'messing');q.box(-5.2,0,-1.7,10.4,.4,3.4,'haus')},[
 an('glow',q=>{for(let i=0;i<6;i++)q.glow(-4.6+i*1.7,3.1,1.71,1,.26,.04,'#ff9a3c');for(let i=0;i<12;i++)q.glow(-4.7+i*.8,.45,-1.2,.44,2.4,2.4,i%2?'#ff7a2a':'#ffb14e')})],{breite:10.8,hoehe:3.7});
// Die Weltmaschine: Stern, zwei Ringe, acht Säulen. Die Säulen kommen einzeln, sobald ihr Kern steckt.
const ring=(w,R,n,d)=>{for(let i=0;i<n;i++){const a=i/n*2*PI,t=i%4==0?'messing':i%2?'hell':'haus',l=2*PI*R/n;const g=sub(w,Math.cos(a)*R,8,Math.sin(a)*R,-a,q=>{q.box(-d/2,-d/2,-l*.52,d,d,l*1.04,t);if(i%2==0)q.box(d/2,-d*.3,-l*.25,d*.55,d*.6,l*.5,'messing')})}};
const farben=['#ffb14e','#e07b42','#ffd23f','#59c6ff','#ff8fd0','#a6f04e','#b48cff','#4fe0b4'];
gross('world_machine',q=>{for(let i=0;i<3;i++){const r=5-i*.9;zyl(q,0,.4+i*.8,0,r,.8,i%2?'#efe5d2':'#544d80','y',20);zyl(q,0,.82+i*.8,0,r+.12,.14,'#e0b44c','y',20)}for(let i=0;i<8;i++){const a=i/8*2*PI+.4,x=Math.cos(a)*10,z=Math.sin(a)*10;q.box(x-.9,0,z-.9,1.8,.7,1.8,'haus')}},[
 ...farben.map((c,i)=>part('pillar'+i,{mode:'slot',slot:i,pivot:[0,0,0],axis:[0,1,0],speed:0},q=>{const a=i/8*2*PI+.4,x=Math.cos(a)*10,z=Math.sin(a)*10;q.box(x-.6,.7,z-.6,1.2,2.6,1.2,'hell');q.box(x-.8,3.3,z-.8,1.6,.4,1.6,'messing');q.glow(x-.55,3.8,z-.55,1.1,1.1,1.1,c);const m=kl(q,Math.cos(a)*7.2,.2,Math.sin(a)*7.2,.4,.3,4,c,0,-a+PI/2,1)})),
 part('ring0',{mode:'spin',pivot:[0,8,0],axis:[0,1,0],speed:1.2,tilt:78},q=>ring(q,6.4,28,1)),part('ring1',{mode:'spin',pivot:[0,8,0],axis:[0,1,0],speed:-2,tilt:-20},q=>ring(q,4.9,20,.8)),
 part('star',{mode:'star',pivot:[0,8,0],axis:[0,1,0],speed:2},q=>{reseed(95);for(let a=-3;a<=3;a++)for(let b=-3;b<=3;b++)for(let c=-3;c<=3;c++){const d=Math.hypot(a,b,c);if(d>3.3||d<2.5)continue;q.glow(a*.72-.34,8+b*.72-.34,c*.72-.34,.68,.68,.68,rnd()<.3?'#fff6d0':rnd()<.5?'#ffe17a':'#ffb84a')}})],{breite:22,hoehe:14.6});

// ---- Ausgabe: Flächen als [Textur, Farbe, leuchtet, vier Ecken, Breite, Höhe]
const hex=c=>'#'+c.getHexString();
function flaechen(f,seed){reseed(seed);const w=new Welt('#000');f(w);w.build();w.s.updateMatrixWorld(true);const out=[];
 w.s.traverse(m=>{if(!m.isMesh)return;const P=p=>new T.Vector3(...p).applyMatrix4(m.matrixWorld).toArray();
  if(m.userData.q){for(const q of m.userData.q)out.push([q.t,q.col.every(v=>v==1)?'#ffffff':hex(new T.Color(...q.col)),0,q.p.map(P),q.w,q.h]);return}
  const g=m.geometry,c=hex(m.material.color),e=m.material.isMeshBasicMaterial||m.material.emissiveIntensity>.3&&m.material.emissive.getHex()?1:0;
  if(m.material.transparent&&m.material.opacity<.45)return;
  const pos=g.attributes.position,I=[...g.index.array],v=i=>P([pos.getX(i),pos.getY(i),pos.getZ(i)]);
  if(g.type=='CylinderGeometry'){const{radiusTop:r,height:h,radialSegments:n}=g.parameters;const at=(i,y)=>P([Math.sin(i/n*2*PI)*r,y,Math.cos(i/n*2*PI)*r]);const l=2*PI*r/n;
   for(let i=0;i<n;i++)out.push(['metall',c,e,[at(i,-h/2),at(i+1,-h/2),at(i+1,h/2),at(i,h/2)],l,h]);
   for(const s of[1,-1])for(let i=0;i<n;i+=2){const L=[P([0,s*h/2,0]),at(i,s*h/2),at(i+1,s*h/2),at(i+2,s*h/2)];out.push(['metall',c,e,s>0?L:[L[0],L[3],L[2],L[1]],r,r])}return}
  if(g.type=='BoxGeometry'){const{width:a,height:b,depth:d}=g.parameters,S=[[d,b],[d,b],[a,d],[a,d],[a,b],[a,b]];for(let k=0;k<6;k++){const j=k*4;out.push([e?'plain':'metall',c,e,[v(j+2),v(j+3),v(j+1),v(j)],...S[k]])}}});
 return out}
window.exportiere=()=>{const o={};let s=20;for(const[id,m]of Object.entries(M)){o[id]={klein:m.klein,breite:m.breite,hoehe:m.hoehe,ein:m.ein,aus:m.aus,band:m.band,fest:flaechen(m.fest,++s),teile:m.teile.map(({f,...r})=>({...r,q:flaechen(f,++s)}))}}return o};
