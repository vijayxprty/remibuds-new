import test from 'node:test';
import assert from 'node:assert/strict';
import {webcrypto} from 'node:crypto';
import {readFileSync} from 'node:fs';
import {fresh,validateBackup} from '../web/core.js';
import {previewPlant,gardenProgress,collectSun} from '../web/garden.js';
import {waterTotal,addWater} from '../web/hydration.js';
globalThis.crypto??=webcrypto;

const day='2026-12-14',next='2026-12-15';
test('a partial garden round restores after backup and cannot double count a tap',()=>{
 const s=fresh();
 assert.equal(collectSun(s,1,day),true);
 assert.equal(collectSun(s,1,day),false);
 assert.equal(collectSun(s,3,day),false);
 const restored=validateBackup(JSON.parse(JSON.stringify(s)));
 assert.equal(gardenProgress(restored,day),2);
 collectSun(restored,0,day);
 assert.equal(gardenProgress(restored,day),3);
 assert.equal(restored.garden.visits,undefined);
 collectSun(restored,2,day);
 assert.equal(gardenProgress(restored,day),7);
 assert.equal(restored.garden.visits,1);
});
test('replays, rollover and older garden visits do not affect water or recorded routines',()=>{
 const s=fresh();
 addWater(s,250);
 s.garden={sunDate:day,visits:6};
 const prior=JSON.stringify([s.hydration,s.logs]);
 assert.equal(gardenProgress(s,day),7);
 for(const i of [0,1,2])assert.equal(collectSun(s,i,day),false);
 assert.equal(gardenProgress(s,next),0);
 for(const i of [2,1,0,2,1,0])collectSun(s,i,next);
 assert.equal(s.garden.visits,7);
 assert.equal(waterTotal(s),250);
 assert.equal(JSON.stringify([s.hydration,s.logs]),prior);
});
test('the garden preview follows half and full milestones for a custom target',()=>{
 assert.deepEqual([0,749,750,1499,1500,2250].map(n=>previewPlant(n,1500)),
  ['sprout','sprout','leaves','leaves','bloom','bloom']);
});
test('all day and night garden stages are available offline, even without WebGL',()=>{
 const read=f=>readFileSync(new URL('../web/'+f,import.meta.url));
 const sw=read('sw.js').toString();
 for(const mode of ['day','night'])for(const stage of ['','-leaves','-bloom']){
   const file='art/island-'+mode+stage+'.png';
   assert.equal(read(file).subarray(1,4).toString(),'PNG');
   assert.ok(sw.includes("'./"+file+"'"));
 }
 for(const file of ['vendor/three.module.js','garden3d.js','garden.js','garden.css']){
   assert.ok(read(file).length>0);
   assert.ok(sw.includes("'./"+file+"'"));
 }
});
