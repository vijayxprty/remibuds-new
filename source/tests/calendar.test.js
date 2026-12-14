import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {execFileSync} from 'node:child_process';
import {stepDay, adjacentMonth, monthGrid} from '../web/calendar.js';

test('Daily controls cross month and year boundaries in both directions',()=>{
  for (const [before,after] of [
    ['2026-12-31','2027-01-01'],['2027-02-28','2027-03-01'],
    ['2028-02-28','2028-02-29'],['2028-02-29','2028-03-01'],
    ['2000-02-28','2000-02-29'],['2100-02-28','2100-03-01']
  ]) {
    assert.equal(stepDay(before,1),after);
    assert.equal(stepDay(after,-1),before);
  }
});

test('Month arrows cannot skip a short month when the selection is on the 31st',()=>{
  assert.equal(adjacentMonth('2026-01-31',1),'2026-02-01');
  assert.equal(adjacentMonth('2028-03-31',-1),'2028-02-01');
  assert.equal(adjacentMonth('2026-01-31',-1),'2025-12-01');
  assert.equal(adjacentMonth('2026-12-31',1),'2027-01-01');
  assert.equal(adjacentMonth('2028-02-29',-12),'2027-02-01');
});

test('The Sunday-first grid includes four, five and six week months and all leap days',()=>{
  for (const [key,offset,length,rows] of [
    ['2026-02-14',0,28,4],['2028-02-29',2,29,5],['2027-05-31',6,31,6],
    ['2000-02-01',2,29,5],['2100-02-01',1,28,5]
  ]){
    const grid=monthGrid(key);
    assert.equal(grid.offset,offset);
    assert.equal(grid.first,key.slice(0,8)+'01');
    assert.equal(grid.days.length,length);
    assert.equal(Math.ceil((grid.offset+grid.days.length)/7),rows);
    grid.days.forEach((d,i)=>assert.equal(d,stepDay(grid.first,i)));
  }
});

test('Bounded fields include partially available months and block jumps outside them',()=>{
  const range=['2026-11-30','2027-01-02'];
  assert.equal(adjacentMonth('2026-12-01',-1,...range),'2026-11-01');
  assert.equal(adjacentMonth('2026-12-31',1,...range),'2027-01-01');
  assert.equal(adjacentMonth('2026-11-30',-1,...range),null);
  assert.equal(adjacentMonth('2027-01-01',1,...range),null);
  assert.equal(adjacentMonth('2027-01-01',-12,...range),null);
});

test('Day and month navigation never overflows four-digit years',()=>{
  assert.equal(stepDay('0001-01-01',-1),'0001-01-01');
  assert.equal(stepDay('9999-12-31',1),'9999-12-31');
  assert.equal(adjacentMonth('0001-01-01',-1),null);
  assert.equal(adjacentMonth('9999-12-31',1),null);
  assert.equal(monthGrid('9999-12-31').days.at(-1),'9999-12-31');
});

test('Date arrows and day numbers are stable in UTC+14, UTC−11 and across DST changes',()=>{
  const url=new URL('../web/calendar.js',import.meta.url).href;
  const script=`import {stepDay, monthGrid} from '${url}';
    console.log(JSON.stringify([stepDay('2026-03-08',1),stepDay('2026-11-01',1),
      stepDay('2026-03-09',-1),monthGrid('2027-05-31').offset]));`;
  for(const TZ of ['Pacific/Kiritimati','Pacific/Pago_Pago','Asia/Kolkata','America/New_York']){
    const actual=execFileSync(process.execPath,['--input-type=module','-e',script],{env:{...process.env,TZ},encoding:'utf8'});
    assert.deepEqual(JSON.parse(actual),['2026-03-09','2026-11-02','2026-03-08',6],TZ);
  }
});

test('Both parts of the calendar are available offline',()=>{
  const sw=readFileSync(new URL('../web/sw.js',import.meta.url),'utf8');
  for (const name of ['calendar.js','calendar.css'])assert.ok(sw.includes("'./"+name+"'"));
});
