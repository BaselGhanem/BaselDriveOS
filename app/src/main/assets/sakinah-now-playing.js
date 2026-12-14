(function () {
  'use strict';
  if (location.protocol !== 'https:' || location.host !== 'baselghanem.github.io' ||
      !/^\/Quran\/(?:index\.html)?$/.test(location.pathname)) return '';
  var audio = document.getElementById('audio');
  var box = document.getElementById('ayah-box');
  var verse = document.getElementById('ayah-text');
  var ref = document.getElementById('ayah-ref');
  var v = window.SakinahVerses;
  if (!audio || !box || !verse || !ref || !v || typeof v.getTrack !== 'function' ||
      audio.paused || audio.ended || audio.seeking || audio.error || audio.readyState < 3 ||
      !box.classList.contains('spotlight') || !verse.classList.contains('actual-ayah') ||
      !ref.textContent.trim()) return '';
  var source = /^https:\/\/cdn\.mp3quran\.net\/audio\/nasser-qatami\/r1\/(\d{3})\.mp3$/.exec(audio.currentSrc || audio.src || '');
  var surah = source ? Number(source[1]) : 0;
  if (surah < 1 || surah > 114) return '';
  var state = window.__baselDriveSakinahTiming;
  if (!state || state.surah !== surah || (!state.rows && state.retryAt && Date.now() >= state.retryAt)) {
    state = {surah:surah,rows:null,retryAt:0};
    window.__baselDriveSakinahTiming = state;
    // This is the same validated promise that the Sakinah player already populated.
    var owner = state;
    v.getTrack(surah).then(function (rows) { owner.rows = rows; },
      function () { owner.retryAt = Date.now() + 10000; });
  }
  var position = audio.currentTime * 1000, speed = Number(audio.playbackRate);
  var row = state.rows ? v.atTime(state.rows, position) : null;
  if (!row || !Number.isFinite(position) || !Number.isFinite(row.start) ||
      !Number.isFinite(row.end) || row.start<0 || row.end<=row.start || position<row.start ||
      position>=row.end || !(speed>0 && speed<=4) || typeof row.text!=='string') return '';
  var text = row.text.trim();
  if (!text || text.length>2000 || !/[\u0621-\u064A]/.test(text)) return '';
  return JSON.stringify({key:surah+':'+row.ayah, text:text,
    elapsed:Math.round(position-row.start), duration:Math.round(row.end-row.start), rate:speed});
})()
