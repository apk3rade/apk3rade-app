setTimeout(function(){
  var r = {err: window.__err || null};
  var cs = function(id){ return getComputedStyle(document.getElementById(id)).display; };
  r.shortsHidden = cs('shorts') === 'none'; r.listKept = cs('keep') !== 'none';
  var box = document.getElementById('cgx-yt-speed');
  r.boxCreated = !!box; r.boxVisibleOnNonWatch = box ? box.className === 'on' : null;   // file:// path is not /watch, so it must stay hidden
  var v = document.getElementById('vid');
  box.querySelector('[data-rate="1.5"]').click(); r.rate15 = v.playbackRate;
  box.querySelector('[data-rate="2"]').click(); r.rate2 = v.playbackRate;
  document.getElementById('pl').classList.add('ad-showing');
  v.playbackRate = 1; box.querySelector('[data-rate="1.25"]').click(); r.rateDuringAd = v.playbackRate; // must not change during an ad
  setTimeout(function(){
    r.skipClicked = window.__skipped || 0; r.mutedInAd = v.muted;
    var pre = document.createElement('pre'); pre.id = '__result'; pre.textContent = JSON.stringify(r); document.body.appendChild(pre);
  }, 700);
}, 600);
