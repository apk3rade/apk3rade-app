// YouTube Plus: playback speed buttons, hide Shorts, extra ad-skip layer. Best effort: YouTube changes its markup often.
var S = cgx.settings;
var SHORTS_CSS = 'ytm-reel-shelf-renderer,ytd-reel-shelf-renderer,ytd-rich-shelf-renderer[is-shorts],ytm-shorts-lockup-view-model,ytm-shorts-lockup-view-model-v2,a[href^="/shorts"],ytm-pivot-bar-item-renderer:has(.pivot-shorts),ytd-guide-entry-renderer:has(a[title="Shorts"]),ytd-mini-guide-entry-renderer[aria-label="Shorts"]{display:none!important}';
if (S.hideShorts) { var sc = document.createElement('style'); sc.textContent = SHORTS_CSS; (document.head || document.documentElement).appendChild(sc); }

var RATES = [1, 1.25, 1.5, 2];
var rate = 1; try { rate = parseFloat(localStorage.getItem('cgx-yt-rate')) || 1; } catch (e) {}
var box = null;
function isWatch() { return /^\/(watch|shorts\/)/.test(location.pathname); }
function video() { return document.querySelector('video.html5-main-video') || document.querySelector('video'); }
function adShowing() { var p = document.querySelector('.html5-video-player'); return !!(p && p.classList.contains('ad-showing')); }

function buildBox() {
  box = document.createElement('div'); box.id = 'cgx-yt-speed';
  RATES.forEach(function (r) {
    var b = document.createElement('button'); b.type = 'button'; b.textContent = r + 'x'; b.setAttribute('data-rate', r);
    b.addEventListener('click', function () { rate = r; try { localStorage.setItem('cgx-yt-rate', r); } catch (e) {} apply(); });
    box.appendChild(b);
  });
  document.documentElement.appendChild(box);
}
function apply() {
  var v = video();
  if (v && !adShowing() && v.playbackRate !== rate) { try { v.playbackRate = rate; } catch (e) {} }
  if (box) { var bs = box.querySelectorAll('button'); for (var i = 0; i < bs.length; i++) bs[i].className = (parseFloat(bs[i].getAttribute('data-rate')) === rate) ? 'sel' : ''; }
}

function tick() {
  if (S.speed) {
    if (!box) buildBox();
    box.className = isWatch() && video() ? 'on' : '';
    apply();
  }
  if (S.skipAds) {
    var b = document.querySelectorAll('.ytp-ad-skip-button,.ytp-skip-ad-button,.ytp-ad-skip-button-modern,.ytp-ad-overlay-close-button,.ytm-skip-ad-button');
    for (var i = 0; i < b.length; i++) { try { b[i].click(); } catch (e) {} }
    var v = video();
    if (v && adShowing()) { try { v.muted = true; if (isFinite(v.duration) && v.duration > 0) v.currentTime = v.duration; } catch (e) {} }
  }
}
tick();
setInterval(tick, 400);
