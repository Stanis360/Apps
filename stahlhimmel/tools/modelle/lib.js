import * as T from 'three';
export {T};
let seed=7;export const rnd=()=>{seed=(seed*16807)%2147483647;return seed/2147483647};export const reseed=s=>seed=s;
const hex=c=>[1,3,5].map(i=>parseInt(c.slice(i,i+2),16));
// ---- Texturen 16x16
const defs={};const names=[];
const tile=(n,f)=>{defs[n]=f;names.push(n)};
const noise=(cols)=>()=>cols[Math.floor(rnd()*cols.length)];
tile('grass',noise(['#6fc04a','#63b340','#79ca55','#5aa83a','#6fc04a']));
tile('dirt',noise(['#8a5f3f','#7b5236','#966a48','#6c472e','#8a5f3f']));
tile('grassside',(x,y)=>y<3+((x*7+3)%3)?['#6fc04a','#63b340','#5aa83a'][(x*5+y)%3]:noise(['#8a5f3f','#7b5236','#966a48','#6c472e'])());
tile('stone',(x,y)=>noise(['#8d9296','#83888c','#979ca0','#8d9296','#7a7f84'])());
tile('cobble',(x,y)=>((x+(y>>2)*3)%6==0||y%4==0)?'#5f6468':noise(['#8b9094','#9a9fa3','#7d8286'])());
tile('planks',(x,y)=>y%4==3?'#8d6a3c':((x+(y>>2)*5)%16==0?'#8d6a3c':noise(['#c39a5e','#b98f54','#cba468'])()));
tile('log',(x,y)=>x%4==0?'#4d3822':noise(['#6d5234','#785b3b','#614829'])());
tile('logtop',(x,y)=>{const r=Math.max(Math.abs(x-7.5),Math.abs(y-7.5));return r>7?'#5b4329':(Math.floor(r)%2?'#b89158':'#a47e48')});
tile('leaves',noise(['#3f8f3a','#357d32','#4aa043','#2c6b2b','#56ad4b']));
tile('pink',noise(['#f2a3c0','#e98bb0','#f8b8cf','#dd7aa2']));
const panel=(a,b,c,d)=>(x,y)=>x==0||y==0?b:x==15||y==15?c:((x==2||x==13)&&(y==2||y==13))?d:a;
tile('white',panel('#e6ebee','#ffffff','#b2bcc2','#9aa5ac'));
tile('steel',panel('#6f7d86','#8a99a2','#4c5860','#3f4a51'));
tile('dark',panel('#34424b','#46565f','#212b32','#5d6f79'));
tile('copper',panel('#d9804f','#f0a070','#a85a32','#8c4a28'));
tile('gold',panel('#f4c63c','#ffe384','#c08f1c','#a87a12'));
tile('red',panel('#e8483d','#ff7a6b','#a92c24','#8d211b'));
tile('floor',(x,y)=>x%8==0||y%8==0?'#b9c5ca':((x>>3)+(y>>3))%2?'#dbe3e6':'#d2dbdf');
tile('grid',(x,y)=>x%4==0||y%4==0?'#4f5d66':'#26323a');
tile('sand',noise(['#ecdca0','#e4d294','#f2e4ae']));
tile('uran',noise(['#35453f','#3e5049','#2d3b36','#485b53','#35453f']));
tile('uranhell',noise(['#b6ff6a','#98f04e','#ccff94','#84dd3e']));
tile('chest',(x,y)=>x==0||x==15||y==0||y==15||y==5?'#5c3f1e':(y>4&&y<9&&x>6&&x<9?'#e8e8e8':noise(['#b5823c','#a87733'])()));

tile('hull',(x,y)=>x==0||y==0?'#ffffff':x==15||y==15?'#a9b4bd':(y==8?'#c9d2d8':'#e3e8ec'));
tile('hulld',(x,y)=>x==0||y==0?'#5b6b7d':x==15||y==15?'#27323e':((x==3||x==12)&&(y==3||y==12))?'#7d8ea0':'#3f4c5b');
tile('orange',panel('#f0803a','#ffae74','#b4561d','#8f4316'));
tile('solar',(x,y)=>x%8==0||y%8==0?'#c5d3e6':((x+y)%8<2?'#4a7be0':'#2450b4'));
tile('riss',(x,y)=>((x*3+y*2)%17<2||(x-y+20)%13==0)?'#1c232b':noise(['#8b97a1','#9aa6b0','#7c8892'])());
tile('snow',noise(['#ffffff','#f2f8fc','#e8f2f9','#fafdff']));
tile('snowside',(x,y)=>y<5+((x*5+2)%3)?'#f6fbff':noise(['#8a7060','#7b6253','#96796a'])());
tile('ice',(x,y)=>((x+y)%11==0||(x-y+32)%15==0)?'#e6f8ff':noise(['#8fd0f2','#9ad7f5','#84c7ec'])());
tile('icedeep',(x,y)=>((x+y)%9==0)?'#a8dcf5':noise(['#5aa5d6','#4f98cb','#66b0de'])());
tile('slush',noise(['#8a7a5e','#9b8d70','#b9b39d','#7a6a4e','#dfe6e6']));
tile('fir',noise(['#2f6b52','#285e48','#3a7a5e','#23543f']));
tile('brick',(x,y)=>y%4==3||(x+(y>>2)*4)%8==0?'#4b3a3c':noise(['#8f4a40','#9c5347','#824138'])());
tile('concrete',noise(['#b9b6ac','#b2afa5','#c1beb4','#aba89e']));
tile('hazard',(x,y)=>((x+y)>>2)%2?'#ffc928':'#26282c');
tile('rust',(x,y)=>x==0||y==0?'#b5714a':noise(['#8d5236','#9b5d3e','#7f4930','#a86a49','#6f7a80'])());
tile('teal',panel('#2fa39a','#66cfc6','#1d716b','#145550'));
tile('yellow',panel('#ffc928','#ffe58a','#c9930f','#8f6907'));
tile('vent',(x,y)=>x==0||x==15||y==0||y==15?'#56626b':y%4<2?'#1f282e':'#7b8991');
tile('moss',(x,y)=>rnd()<.45?'#5f9a45':noise(['#b2afa5','#a5a298'])());
tile('belt',(x,y)=>y==0||y==15?'#7e8a92':(x+Math.abs(y-7.5))%8<2?'#59656d':'#2b3338');
tile('warm',(x,y)=>x%5==0||y%5==0?'#5a3325':noise(['#ff9a3c','#ffb14e','#ff8526'])());
tile('haus',(x,y)=>x==0||y==0?'#6f6a96':x==15||y==15?'#2b2745':((x==2||x==13)&&(y==2||y==13))?'#d9b25a':'#47416b');
tile('hell',(x,y)=>x==0||y==0?'#fffaf0':x==15||y==15?'#c2b49a':((x==2||x==13)&&(y==2||y==13))?'#d9b25a':'#efe5d2');
tile('messing',(x,y)=>x==0||y==0?'#ffe9a8':x==15||y==15?'#a37a24':((x==3||x==12)&&(y==3||y==12))?'#8a641a':'#e0b44c');
tile('erz_e',(x,y)=>((x*5+y*3)%13<3&&(x+y)%3!=0)?'#e2a57e':noise(['#8d9296','#83888c','#979ca0'])());
tile('erz_g',(x,y)=>((x*3+y*7)%13<3)?'#ffd84a':noise(['#8d9296','#83888c','#979ca0'])());
tile('erz_d',(x,y)=>((x*7+y*4)%13<3)?'#5ff0e6':noise(['#8d9296','#83888c','#979ca0'])());
tile('dia',(x,y)=>x==0||y==0?'#c8fffb':x==15||y==15?'#28a8a2':(x+y)%7==0?'#a6fbf4':'#5fe6dd');
tile('plain',()=>'#ffffff');
tile('metall',(x,y)=>x==0||y==0?'#ffffff':x==15||y==15?'#d4d4d8':noise(['#f4f4f6','#ececf0','#fafafc'])());
tile('glas',(x,y)=>x==0||y==0||x==15||y==15?'#eaf8ff':(x-y==-3||x-y==-4&&x<9||x-y==6&&x>8)?'#ffffff':'#00000000');
const N=8,S=16,cv=document.createElement('canvas');cv.width=cv.height=N*S;const cx=cv.getContext('2d');
names.forEach((n,i)=>{for(let y=0;y<S;y++)for(let x=0;x<S;x++){cx.fillStyle=defs[n](x,y);cx.fillRect((i%N)*S+x,(i>>3)*S+y,1,1)}});
const atlas=new T.CanvasTexture(cv);atlas.magFilter=T.NearestFilter;atlas.minFilter=T.NearestFilter;atlas.generateMipmaps=false;atlas.colorSpace=T.SRGBColorSpace;
const uvOf=n=>{const i=names.indexOf(n);if(i<0)throw n;const e=.02/N;return[(i%N)/N+e,1-((i>>3)+1)/N+e,1/N-2*e]};
const faces={grass:['grassside','grass','dirt'],log:['log','logtop','logtop'],snow:['snowside','snow','dirt']};
const F=[[[1,0,0],[0,0,-1],[0,1,0],0],[[-1,0,0],[0,0,1],[0,1,0],0],[[0,1,0],[1,0,0],[0,0,-1],1],[[0,-1,0],[1,0,0],[0,0,1],2],[[0,0,1],[1,0,0],[0,1,0],0],[[0,0,-1],[-1,0,0],[0,1,0],0]];
export class Welt{
 constructor(sky){this.m=new Map();this.s=new T.Scene();this.s.background=new T.Color(sky);this.P=[];this.Nn=[];this.U=[];this.C=[];this.I=[]}
 set(x,y,z,t){this.m.set(x+','+y+','+z,t)} get(x,y,z){return this.m.get(x+','+y+','+z)} del(x,y,z){this.m.delete(x+','+y+','+z)}
 fill(x0,y0,z0,x1,y1,z1,t){for(let x=x0;x<=x1;x++)for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)this.set(x,y,z,t)}
 top(x,z){for(let y=60;y>-40;y--)if(this.get(x,y,z))return y;return null}
 quad(c,n,u,v,hu,hv,t,ao,col=[1,1,1]){const b=this.P.length/3,[U,V,W]=uvOf(t);
  [[-1,-1],[1,-1],[1,1],[-1,1]].forEach(([a,d],i)=>{for(let k=0;k<3;k++)this.P.push(c[k]+u[k]*a*hu+v[k]*d*hv);this.Nn.push(...n);this.U.push(U+(a+1)/2*W,V+(d+1)/2*W);const s=ao[i];this.C.push(col[0]*s,col[1]*s,col[2]*s)});
  if(ao[0]+ao[2]>=ao[1]+ao[3])this.I.push(b,b+1,b+2,b,b+2,b+3);else this.I.push(b+1,b+2,b+3,b+1,b+3,b)}
 box(x,y,z,w,h,d,t,col){ // Ecke unten + Größe
  const h2=[w/2,h/2,d/2],c=[x+h2[0],y+h2[1],z+h2[2]],cc=col?new T.Color(col).toArray():undefined,ft=faces[t]||[t,t,t];
  for(const[n,u,v,k]of F){const f=a=>Math.abs(a[0])*h2[0]+Math.abs(a[1])*h2[1]+Math.abs(a[2])*h2[2];this.quad(c.map((q,i)=>q+n[i]*h2[i]),n,u,v,f(u),f(v),ft[k],[1,1,1,1],cc)}}
 build(){for(const[k,t]of this.m){const p=k.split(',').map(Number),ft=faces[t]||[t,t,t];
   for(const[n,u,v,i]of F){if(this.get(p[0]+n[0],p[1]+n[1],p[2]+n[2]))continue;
    const ao=[[-1,-1],[1,-1],[1,1],[-1,1]].map(([a,b])=>{const g=(i,j)=>this.get(...p.map((q,k)=>q+n[k]+u[k]*i+v[k]*j))?1:0;const s1=g(a,0),s2=g(0,b),c=g(a,b);return[1,.8,.64,.5][s1&&s2?3:s1+s2+c]});
    this.quad(p.map((q,k)=>q+.5+n[k]*.5),n,u,v,.5,.5,ft[i],ao)}}
  const g=new T.BufferGeometry();g.setAttribute('position',new T.Float32BufferAttribute(this.P,3));g.setAttribute('normal',new T.Float32BufferAttribute(this.Nn,3));g.setAttribute('uv',new T.Float32BufferAttribute(this.U,2));g.setAttribute('color',new T.Float32BufferAttribute(this.C,3));g.setIndex(this.I);
  const me=new T.Mesh(g,new T.MeshStandardMaterial({map:atlas,vertexColors:true,roughness:.85}));me.castShadow=me.receiveShadow=true;this.s.add(me)}
 glow(x,y,z,w,h,d,c,k=1){const m=new T.Mesh(new T.BoxGeometry(w,h,d),new T.MeshBasicMaterial({color:new T.Color(c).multiplyScalar(k)}));m.position.set(x+w/2,y+h/2,z+d/2);this.s.add(m);return m}
 glass(x,y,z,w,h,d,c='#dff6ff',o=.16){const m=new T.Mesh(new T.BoxGeometry(w,h,d),new T.MeshStandardMaterial({color:c,transparent:true,opacity:o,roughness:.05,metalness:.1,depthWrite:false,side:T.DoubleSide}));m.position.set(x+w/2,y+h/2,z+d/2);m.renderOrder=3;this.s.add(m);
  const e=new T.LineSegments(new T.EdgesGeometry(m.geometry),new T.LineBasicMaterial({color:'#ffffff',transparent:true,opacity:.7}));e.position.copy(m.position);e.renderOrder=4;this.s.add(e);
  // Glanzstreifen
  const st=new T.Mesh(new T.PlaneGeometry(w*.1,h*.8),new T.MeshBasicMaterial({color:'#fff',transparent:true,opacity:.28,depthWrite:false}));st.position.set(x+w*.2,y+h/2,z+d+.01);st.renderOrder=5;this.s.add(st)}
 halo(x,y,z,r,c,o=.5){const s=new T.Sprite(new T.SpriteMaterial({map:haloTex,color:c,transparent:true,opacity:o,depthWrite:false,blending:T.AdditiveBlending}));s.position.set(x,y,z);s.scale.set(r*2,r*2,1);s.renderOrder=2;this.s.add(s)}
 licht(x,y,z,c,i,d){const l=new T.PointLight(c,i,d,1.6);l.position.set(x,y,z);this.s.add(l)}
 atom(x,y,z,p,r,{ring='#ffffff',glow='#ffd9a0',ringe,gl=.45}={}){const n=Math.min(260,Math.round(p*2.3))||1,cnt=p==1?1:n,pts=[];const q=Math.ceil(Math.cbrt(cnt))+2;
  for(let i=-q;i<=q;i++)for(let j=-q;j<=q;j++)for(let k=-q;k<=q;k++){const ox=(j+k)%2?.5:0;pts.push([i+ox,j*.9,k*.9])}
  pts.sort((a,b)=>Math.hypot(...a)-Math.hypot(...b));const use=pts.slice(0,cnt),R=Math.max(.6,Math.hypot(...use[cnt-1])+.5),nr=r*(p==1?.27:p<11?.4:.52),s=nr/R;
  const G=new T.Group();G.position.set(x,y,z);
  use.forEach(a=>{const pr=p==1||rnd()<.45,m=new T.Mesh(cube,pr?matP:matN);m.position.set(a[0]*s,a[1]*s,a[2]*s);m.scale.setScalar(s*.92);m.rotation.set(rnd()*.5,rnd()*.5,rnd()*.5);m.castShadow=true;G.add(m)});
  const sh=ringe||(p<3?1:p<11?2:p<37?3:p<87?4:5),e=[2,8,18,32,32];let left=p;
  for(let i=0;i<sh;i++){const rr=nr+ (r-nr)*((i+1)/sh),o=new T.Group();o.rotation.set(1.25+i*.55,i*.9-.35,i*.5);const t=new T.Mesh(new T.TorusGeometry(rr,Math.max(.022,r*.016),6,90),new T.MeshBasicMaterial({color:ring,transparent:true,opacity:.95}));o.add(t);
   const c=Math.min(left,e[i],10);left-=e[i];for(let k=0;k<c;k++){const a=k/c*6.283+i;const m=new T.Mesh(cube,matE);m.scale.setScalar(Math.max(.07,r*.1));m.position.set(Math.cos(a)*rr,Math.sin(a)*rr,0);o.add(m)}G.add(o)}
  this.s.add(G);this.halo(x,y,z,r*1.35,glow,gl);return G}
 baum(x,y,z,h=5,l='leaves'){for(let i=0;i<h;i++)this.set(x,y+i,z,'log');for(let j=h-3;j<=h;j++){const r=j<h-1?2:1;for(let a=-r;a<=r;a++)for(let b=-r;b<=r;b++){if(Math.abs(a)==r&&Math.abs(b)==r&&(rnd()<.6||j>=h-1&&rnd()<.5))continue;if(!this.get(x+a,y+j,z+b))this.set(x+a,y+j,z+b,l)}}}
 insel(cx,cz,r,depth,y=0,sd=1){for(let x=-r-2;x<=r+2;x++)for(let z=-r-2;z<=r+2;z++){const a=Math.atan2(z,x),rr=r*(1+.1*Math.sin(a*3+sd)+.07*Math.sin(a*5+sd*2)),d=Math.hypot(x,z)/rr;if(d>1)continue;
   const dd=Math.max(1,Math.round(depth*Math.pow(1-d*d,.8)+rnd()*2.4));for(let k=0;k<=dd;k++)this.set(cx+x,y-k,cz+z,k==0?'grass':k<3?'dirt':rnd()<.12?'cobble':'stone')}}
 spieler(x,y,z,ry=0){const w=new Welt('#000');w.box(-.25,0,-.12,.24,.75,.24,'plain','#31465a');w.box(.01,0,-.12,.24,.75,.24,'plain','#2b3e50');w.box(-.26,.55,-.14,.52,.9,.28,'plain','#f7f9fa');w.box(-.06,.7,.141,.12,.72,.01,'plain','#4aa3c9');w.box(-.5,.75,-.12,.23,.7,.24,'plain','#eef2f4');w.box(.27,.75,-.12,.23,.7,.24,'plain','#eef2f4');w.box(-.5,.62,-.12,.23,.14,.24,'plain','#e0ac83');w.box(.27,.62,-.12,.23,.14,.24,'plain','#e0ac83');w.box(-.25,1.46,-.25,.5,.5,.5,'plain','#e8b48c');w.box(-.27,1.76,-.27,.54,.24,.54,'plain','#5a3a22');w.box(-.27,1.5,-.27,.54,.4,.2,'plain','#5a3a22');w.box(-.2,1.64,.25,.16,.1,.03,'plain','#20465c');w.box(.04,1.64,.25,.16,.1,.03,'plain','#20465c');w.build();const g=w.s.children[0];g.position.set(x,y,z);g.rotation.y=ry;this.s.add(g)}
 wolken(L){for(const[x,y,z,w,d]of L){for(const[a,b,ww,dd,h]of[[0,0,w,d,1],[w*.2,-d*.3,w*.5,d*1.5,1.6],[-w*.2,d*.2,w*.4,d*.5,.8]]){const m=new T.Mesh(new T.BoxGeometry(ww,h,dd),new T.MeshBasicMaterial({color:'#fff',transparent:true,opacity:.42,depthWrite:false}));m.position.set(x+a,y,z+b);m.renderOrder=-1;this.s.add(m)}}}
 rohr(pts,c='#7fe3ff',r=.16){for(let i=1;i<pts.length;i++){const a=pts[i-1],b=pts[i],lo=a.map((v,k)=>Math.min(v,b[k])-r),sz=a.map((v,k)=>Math.abs(v-b[k])+2*r);this.box(...lo,...sz,'steel');const L=Math.max(...sz),ax=sz.indexOf(L);for(let t=.6;t<L-.3;t+=1.1){const p=[...a].map((v,k)=>lo[k]+sz[k]/2);p[ax]=lo[ax]+t;const s=r*2+.06;this.glow(p[0]-s/2,p[1]-s/2,p[2]-s/2,ax==0?.28:s,ax==1?.28:s,ax==2?.28:s,c)}}}
 // Glaskammer mit Sockel
 kammer(x,y,z,g,p,{c='#7fe3ff',rahmen='white',opt={}}={}){const h=g;this.box(x-.3,y,z-.3,g+.6,.6,g+.6,rahmen);this.glow(x-.32,y+.22,z-.32,g+.64,.16,g+.64,c);this.box(x-.15,y+.6,z-.15,g+.3,.2,g+.3,'dark');this.glass(x,y+.8,z,g,h,g);this.box(x-.15,y+.8+h,z-.15,g+.3,.25,g+.3,'dark');this.box(x-.3,y+1.05+h,z-.3,g+.6,.35,g+.6,rahmen);
  for(const[a,b]of[[0,0],[1,0],[0,1],[1,1]])this.box(x-.12+a*(g-.0),y+.8,z-.12+b*(g-.0),.24,h,.24,'steel');
  this.atom(x+g/2,y+.8+h/2,z+g/2,p,g*.46,{ring:'#ffffff',...opt});this.licht(x+g/2,y+.8+h/2,z+g/2,opt.glow||c,g*5,g*4)}
}
const cube=new T.BoxGeometry(1,1,1),matP=new T.MeshStandardMaterial({color:'#f0392e',emissive:'#d11f16',emissiveIntensity:.55,roughness:.5}),matN=new T.MeshStandardMaterial({color:'#f4f1e6',emissive:'#a9a493',emissiveIntensity:.45,roughness:.5}),matE=new T.MeshBasicMaterial({color:'#1fa8ff'});
export const kacheln=()=>Object.fromEntries(names.map((n,i)=>{const d=cx.getImageData((i%N)*S,(i>>3)*S,S,S).data;return[n,[...d]]}));
const hc=document.createElement('canvas');hc.width=hc.height=128;{const c=hc.getContext('2d'),g=c.createRadialGradient(64,64,0,64,64,64);g.addColorStop(0,'rgba(255,255,255,1)');g.addColorStop(.35,'rgba(255,255,255,.4)');g.addColorStop(1,'rgba(255,255,255,0)');c.fillStyle=g;c.fillRect(0,0,128,128)}
const haloTex=new T.CanvasTexture(hc);
let R;
export function shot(w,cam,look,{W=1600,H=1200,fov=32,sun=[14,26,18],si=2.6,hi=1.5,ext=30,hs='#ffffff',hg='#9fb4c4',sc='#fff3dc'}={}){
 w.build();if(!R){R=new T.WebGLRenderer({antialias:true,preserveDrawingBuffer:true});R.shadowMap.enabled=true;R.shadowMap.type=T.PCFSoftShadowMap;document.body.append(R.domElement)}
 R.setPixelRatio(1);R.setSize(W,H);w.s.add(new T.HemisphereLight(hs,hg,hi));const d=new T.DirectionalLight(sc,si);d.position.set(look[0]+sun[0]*2,look[1]+sun[1]*2,look[2]+sun[2]*2);d.target.position.set(...look);d.castShadow=true;d.shadow.mapSize.set(4096,4096);Object.assign(d.shadow.camera,{left:-ext,right:ext,top:ext,bottom:-ext,near:1,far:200});d.shadow.bias=-.0006;d.shadow.normalBias=.03;w.s.add(d,d.target);
 if(w.himmel)w.s.background=w.himmel(W,H);const c=new T.PerspectiveCamera(fov,W/H,.1,500);c.position.set(...cam);c.lookAt(...look);R.render(w.s,c);return R.domElement.toDataURL('image/jpeg',.9)}
