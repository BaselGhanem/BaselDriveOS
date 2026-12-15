const assert=require('node:assert/strict');
const fs=require('node:fs'), vm=require('node:vm');
const script=fs.readFileSync('app/src/main/assets/sakinah-now-playing.js','utf8');
const first='ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ';
const long='ٱلَّذِى خَلَقَ ٱلْمَوْتَ وَٱلْحَيَوٰةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا وَهُوَ ٱلْعَزِيزُ ٱلْغَفُورُ';
function fixture(){
 const audio={paused:false,ended:false,seeking:false,error:null,readyState:4,currentTime:1.25,playbackRate:1,currentSrc:'https://cdn.mp3quran.net/audio/nasser-qatami/r1/001.mp3'};
 const elems={audio,'ayah-box':{classList:{contains:()=>true}},'ayah-text':{classList:{contains:()=>true},textContent:'older or clipped text'},'ayah-ref':{textContent:'الآية'}};
 let events=0;
 const rows={1:[{ayah:1,text:first,start:1000,end:3000},{ayah:2,text:long,start:3000,end:7200}],2:[{ayah:1,text:long,start:0,end:6000}]};
 const browser={SakinahVerses:{getTrack(n){events++;return Promise.resolve(rows[n]);},atTime(rows,ms){return rows.find(r=>r.start<=ms&&ms<r.end);}}};
 const ctxt={window:browser,location:new URL('https://baselghanem.github.io/Quran/'),document:{getElementById:id=>elems[id]}};
 const run=()=>vm.runInNewContext(script,ctxt);
 return {run,audio,ctxt,elems,events:()=>events};
}
(async()=>{
 const f=fixture();
 assert.equal(JSON.parse(f.run()).playing,true);
 await Promise.resolve();
 assert.deepEqual(JSON.parse(f.run()),{playing:true,key:'1:1',text:first,elapsed:250,duration:2000,rate:1});
 f.audio.currentTime=2.75;assert.equal(JSON.parse(f.run()).elapsed,1750);assert.equal(f.events(),1);
 f.audio.currentTime=3.2;assert.deepEqual(JSON.parse(f.run()),{playing:true,key:'1:2',text:long,elapsed:200,duration:4200,rate:1});
 f.audio.currentTime=4.75;f.audio.playbackRate=1.5;assert.equal(JSON.parse(f.run()).rate,1.5);
 f.audio.paused=true;assert.equal(f.run(),'');f.audio.paused=false;
 f.audio.seeking=true;assert.deepEqual(JSON.parse(f.run()),{playing:true});f.audio.seeking=false;
 f.audio.readyState=2;assert.deepEqual(JSON.parse(f.run()),{playing:true});f.audio.readyState=4;
 f.audio.currentTime=7.25;assert.deepEqual(JSON.parse(f.run()),{playing:true});
 f.audio.currentSrc=f.audio.currentSrc.replace('001','002');f.audio.currentTime=0.75;
 assert.deepEqual(JSON.parse(f.run()),{playing:true});await Promise.resolve();assert.equal(JSON.parse(f.run()).key,'2:1');
 f.audio.currentSrc='https://other.example/002.mp3';assert.deepEqual(JSON.parse(f.run()),{playing:true});
 f.audio.currentSrc='https://cdn.mp3quran.net/audio/nasser-qatami/r1/002.mp3';
 f.ctxt.location=new URL('https://baselghanem.github.io/Quran/tv/');assert.equal(f.run(),'');
 f.ctxt.location=new URL('https://bad.example/Quran/');assert.equal(f.run(),'');
 console.log('Sakinah clock tests passed: time windows, intact text, pause, seek, buffering, chapter switches, and origin restrictions.');
})().catch(e=>{console.error(e);process.exitCode=1});
