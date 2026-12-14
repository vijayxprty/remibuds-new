import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync, readdirSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
import {navigation} from '../web/starlight.js';
import {icon} from '../web/icons.js';

test('Starlight exposes four uniquely identified tabs with one current page',()=>{
  for(const screen of ['Today','History','Routines','Settings']){
    const rendered=navigation(screen,true,icon);
    assert.equal((rendered.match(/data-page="/g)||[]).length,4);
    assert.equal((rendered.match(/aria-current="page"/g)||[]).length,1);
    assert.ok(rendered.includes('data-page="'+screen+'" class="selected" aria-current="page"'));
    assert.equal((rendered.match(/class="glints"/g)||[]).length,1);
    assert.ok(rendered.includes('>More</span>'));
    assert.ok(!rendered.includes('>Settings</span>'));
    assert.equal(rendered.includes('id="add"'),screen==='Today');
  }
});
test('Floating Add avoids duplicating the empty-state action',()=>{
  assert.equal(navigation('Today',false,icon).includes('day-fab'),false);
  const html=navigation('Today',true,icon);
  assert.equal((html.match(/class="day-fab"/g)||[]).length,1);
  assert.match(html,/aria-label="Add routine or to-do"/);
  assert.match(html,/<svg /);
});
test('All local assets reach the Android WebView byte for byte',()=>{
  const files=base=>readdirSync(base,{recursive:true,withFileTypes:true}).filter(x=>x.isFile()&&!x.name.startsWith('.')).map(x=>(x.parentPath||x.path).slice(base.length)+'/'+x.name).sort();
  const web=fileURLToPath(new URL('../web',import.meta.url));
  const packed=fileURLToPath(new URL('../android/app/src/main/assets/web',import.meta.url));
  const inputs=files(web);
  assert.deepEqual(files(packed),inputs);
  for(const rel of inputs)assert.ok(readFileSync(web+rel).equals(readFileSync(packed+rel)),rel);
  for(const required of ['/art/garden-day.svg','/art/garden-night.svg','/fonts/notosans.ttf','/art/buddy/hello.png'])assert.ok(inputs.includes(required));
});
