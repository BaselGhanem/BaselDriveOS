const assert=require('node:assert/strict');
const fs=require('node:fs'), vm=require('node:vm');
const script=fs.readFileSync('app/src/main/assets/sakinah-now-playing.js','utf8');
const tile='ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ';
function shown(c={}) {
 const elems={
  audio:{paused:false,ended:false,seeking:false,error:null,readyState:4,...c.audio},
  'ayah-box':{classList:{contains:k=>k==='spotlight'&&!c.noTiming}},
  'ayah-text':{classList:{contains:k=>k==='actual-ayah'&&!c.noTiming},textContent:c.text??tile},
  'ayah-ref':{textContent:c.ref??'الآية ٢'},
  'ticker-window':{hidden:!c.ticker},'ticker-line':{textContent:c.ticker??''}
 };
 return vm.runInNewContext(script,{
  location:new URL(c.url??'https://baselghanem.github.io/Quran/'),
  document:{getElementById:id=>elems[id]}
 });
}
assert.equal(shown(),tile);
assert.equal(shown({ticker:tile+' ۝'}),tile+' ۝');
assert.equal(shown({audio:{paused:true}}),'');
assert.equal(shown({audio:{readyState:2}}),'');
assert.equal(shown({audio:{ended:true}}),'');
assert.equal(shown({audio:{seeking:true}}),'');
assert.equal(shown({noTiming:true}),'');
assert.equal(shown({ref:''}),'');
assert.equal(shown({url:'https://other.example/Quran/'}),'');
assert.equal(shown({url:'https://baselghanem.github.io/Quran/tv/'}),'');
assert.equal(shown({text:'0123'}),'');
console.log('11 Sakinah playback-state cases passed');
