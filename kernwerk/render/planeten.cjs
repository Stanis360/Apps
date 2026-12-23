const { chromium } = require('playwright'),fs=require('fs');
(async()=>{const b=await chromium.launch(),s=await b.newPage();await s.goto('http://localhost:5199/');
for(const id of ['eis','lava','wueste','salz']){const u=await s.evaluate(async id=>{const m=await import('/src/gelaende.ts');return m.kugel(id,1120,0).toDataURL('image/png')},id);fs.writeFileSync(`/tmp/planet_${id}.png`,Buffer.from(u.split(',')[1],'base64'))}await b.close()})();
