const test=require('node:test');
const assert=require('node:assert/strict');
const {windowAt,compose}=require('./edition');
const item={approved:true,url:'https://example.org/story',publisher:'Sample',headline:'Concert',publishedMs:99,tone:'ordinary',reviewedThought:'Listen.',topic:'culture'};
const pool={items:[item],context:'ordinary'};
test('half-hour zone and date rollover',()=>{
  assert.deepEqual(windowAt(new Date('2026-03-10T18:30Z'),'Asia/Kolkata'),{key:'2026-03-11-midnight',age:0});
});
test('repeated DST hour remains in one edition',()=>{
  const key=h=>windowAt(new Date('2026-11-01T0'+h+':30Z'),'America/New_York').key;
  assert.equal(key(5),key(6));
});
test('area sensitivity overrides ordinary story',()=>{
  assert.equal(compose(pool,{},100).thought,'Listen.');
  assert.equal(compose({...pool,context:'sensitive'},{},100).gentle,true);
  assert.equal(compose({...pool,items:[{...item,tone:'sensitive'}]}, {},100).gentle,true);
});
test('block unknown context, stale or unreviewed input',()=>{
  assert.equal(compose({...pool,context:'unknown'}, {},100),null);
  assert.equal(compose(pool,{},90000000),null);
  assert.equal(compose({...pool,items:[{...item,approved:false}]},{},100),null);
});
