(function () {
  'use strict';
  if (location.protocol !== 'https:' ||
      location.host !== 'baselghanem.github.io' ||
      !/^\/Quran\/(?:index\.html)?$/.test(location.pathname)) return '';
  var audio = document.getElementById('audio');
  var box = document.getElementById('ayah-box');
  var verse = document.getElementById('ayah-text');
  var ref = document.getElementById('ayah-ref');
  if (!audio || !box || !verse || !ref || audio.paused || audio.ended ||
      audio.seeking || audio.error || audio.readyState < 3 ||
      !box.classList.contains('spotlight') || !verse.classList.contains('actual-ayah') ||
      !ref.textContent.trim()) return '';
  var ticker = document.getElementById('ticker-window');
  var line = document.getElementById('ticker-line');
  var shown = ticker && !ticker.hidden && line ? line : verse;
  var text = shown.textContent.trim();
  if (!text || text.length > 2000 || !/[\u0621-\u064A]/.test(text)) return '';
  return text;
})()
