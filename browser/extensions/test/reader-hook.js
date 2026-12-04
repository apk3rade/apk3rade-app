setTimeout(function(){
  var r = {button: !!document.getElementById('cgx-reader-btn')};
  r.err = window.__err || null;
  var b = document.getElementById('cgx-reader-btn');
  if (b) {
    b.click();
    var ov = document.getElementById('cgx-reader');
    r.opened = !!ov;
    if (ov) {
      var h = ov.querySelector('h1'); r.title = h ? h.textContent : null;
      var w = ov.querySelector('.w'); r.chars = w.textContent.length; r.paras = w.querySelectorAll('p').length; r.imgs = w.querySelectorAll('img').length;
      r.links = w.querySelectorAll('a').length; r.scripts = w.querySelectorAll('script,style,nav,form,iframe').length;
      r.sample = w.textContent.replace(/\s+/g,' ').trim().slice(0,160);
      var p0 = document.getElementById('cgx-r-plus'); var fs0 = parseInt(w.style.fontSize); p0.click(); r.fontGrew = parseInt(w.style.fontSize) > fs0;
      document.getElementById('cgx-r-theme').click(); r.bg = ov.style.background;
      document.getElementById('cgx-r-close').click(); r.closed = !document.getElementById('cgx-reader');
    }
  }
  r.pageChars = document.body.textContent.length;
  var pre = document.createElement('pre'); pre.id = '__result'; pre.textContent = JSON.stringify(r); document.body.appendChild(pre);
}, 300);
