// Reader mode. Runs in the page, top frame only. Shows a small button only when the page looks like an article.
var BAD = 'script,style,noscript,nav,aside,footer,header,form,iframe,button,input,select,textarea,svg,canvas,video,audio,object,embed,[role=navigation],[role=banner],[role=complementary],[aria-hidden=true],.ad,.ads,.advert,.advertisement,.share,.social,.related,.comments,.comment,.newsletter,.sidebar,.promo,.popup,.modal';
var KEEP = {P:1,H1:1,H2:1,H3:1,H4:1,UL:1,OL:1,LI:1,BLOCKQUOTE:1,PRE:1,FIGURE:1,FIGCAPTION:1,IMG:1,A:1,STRONG:1,B:1,EM:1,I:1,CODE:1,BR:1,SPAN:1,SMALL:1,TABLE:1,THEAD:1,TBODY:1,TR:1,TD:1,TH:1,SUB:1,SUP:1,MARK:1,U:1,DIV:1,SECTION:1,ARTICLE:1,MAIN:1,PICTURE:1,SOURCE:0};

function textLen(n) { return (n.textContent || '').replace(/\s+/g, ' ').trim().length; }
function linkDensity(n) { var t = textLen(n) || 1, l = 0, a = n.querySelectorAll('a'); for (var i = 0; i < a.length; i++) l += textLen(a[i]); return l / t; }
function visible(n) { try { var s = getComputedStyle(n); return s.display !== 'none' && s.visibility !== 'hidden'; } catch (e) { return true; } }

function findArticle() {
  var cands = document.querySelectorAll('article,main,[role=main],div,section');
  var best = null, bestScore = 0;
  for (var i = 0; i < cands.length && i < 3000; i++) {
    var c = cands[i];
    if (c.matches(BAD) || !visible(c)) continue;
    var ps = c.querySelectorAll(':scope > p, :scope > div > p, :scope > section > p, :scope > article > p'), score = 0, n = 0;
    for (var k = 0; k < ps.length; k++) { var L = textLen(ps[k]); if (L >= 60) { score += Math.min(L, 400); n++; } }
    if (n < 3) continue;
    score *= (1 - Math.min(0.9, linkDensity(c)));
    if (/^(ARTICLE|MAIN)$/.test(c.tagName)) score *= 1.3;
    if (score > bestScore) { bestScore = score; best = c; }
  }
  if (bestScore < 600) return null;
  function pText(n) { var ps = n.querySelectorAll('p'), t = 0; for (var q = 0; q < ps.length; q++) { var L = textLen(ps[q]); if (L >= 60) t += L; } return t; }
  for (var up = 0; up < 5; up++) {
    var par = best.parentElement;
    if (!par || par === document.body || par === document.documentElement || par.matches(BAD)) break;
    if (pText(par) >= pText(best) * 1.15 && linkDensity(par) < 0.5) best = par; else break;
  }
  return best;
}

function clean(src) {
  var out = document.createElement('div');
  (function walk(from, to) {
    for (var n = from.firstChild; n; n = n.nextSibling) {
      if (n.nodeType === 3) { to.appendChild(document.createTextNode(n.nodeValue)); continue; }
      if (n.nodeType !== 1) continue;
      if (n.matches(BAD)) continue;
      var tag = n.tagName;
      if (tag === 'IMG') {
        var s = n.currentSrc || n.src || n.getAttribute('data-src'); if (!s || /^data:/.test(s) || (n.naturalWidth && n.naturalWidth < 80)) continue;
        var im = document.createElement('img'); im.src = s; im.alt = n.alt || ''; im.loading = 'lazy'; to.appendChild(im); continue;
      }
      if (!KEEP[tag]) { walk(n, to); continue; }
      if ((tag === 'DIV' || tag === 'SECTION' || tag === 'ARTICLE' || tag === 'MAIN' || tag === 'SPAN') ) {
        if (tag !== 'SPAN' && linkDensity(n) > 0.6 && textLen(n) < 300) continue;
        walk(n, to); continue;
      }
      var e = document.createElement(tag.toLowerCase());
      if (tag === 'A') { var h = n.href; if (/^https?:/.test(h)) { e.href = h; e.rel = 'noopener'; } }
      walk(n, e);
      if (e.textContent.trim() === '' && !e.querySelector('img')) continue;
      to.appendChild(e);
    }
  })(src, out);
  return out;
}

function getTitle(art) {
  var h = (art.querySelector('h1') || document.querySelector('h1'));
  var t = h && textLen(h) > 3 ? h.textContent.trim() : '';
  if (!t) { var m = document.querySelector('meta[property="og:title"]'); t = m ? m.content : document.title; }
  return t.replace(/\s+/g, ' ').trim();
}

var THEMES = {
  light: {bg: '#ffffff', fg: '#1d1b19', mu: '#6a625b', ac: '#c4501f'},
  sepia: {bg: '#f4ecd8', fg: '#3b2f23', mu: '#7a6a58', ac: '#b4531a'},
  dark: {bg: '#0b0b0d', fg: '#ece6df', mu: '#a59d95', ac: '#ffa23c'}
};
function themeName() {
  var t = null; try { t = localStorage.getItem('cgx-reader-theme'); } catch (e) {}
  t = t || cgx.settings.theme || 'auto';
  if (t === 'auto') t = (window.matchMedia && matchMedia('(prefers-color-scheme: dark)').matches) ? 'dark' : 'light';
  return THEMES[t] ? t : 'light';
}

var art = findArticle();
if (art) {
  var btn = document.createElement('button');
  btn.id = 'cgx-reader-btn'; btn.type = 'button'; btn.textContent = 'وضع القراءة'; btn.setAttribute('aria-label', 'وضع القراءة');
  btn.style.cssText = 'position:fixed;left:14px;bottom:18px;z-index:2147483646;padding:10px 16px;border:0;border-radius:22px;background:linear-gradient(135deg,#ffb347,#e1622b);color:#fff;font:600 14px sans-serif;box-shadow:0 4px 14px rgba(0,0,0,.35);';
  document.documentElement.appendChild(btn);
  btn.addEventListener('click', function () { openReader(art); });
}

function openReader(art) {
  if (document.getElementById('cgx-reader')) return;
  var title = getTitle(art), body = clean(art);
  var h1 = body.querySelector('h1'); if (h1 && h1.textContent.trim() === title) h1.remove();
  var size = 20; try { size = parseInt(localStorage.getItem('cgx-reader-size') || cgx.settings.size || '20', 10) || 20; } catch (e) {}
  var tn = themeName();
  var ov = document.createElement('div'); ov.id = 'cgx-reader';
  var prevOverflow = document.documentElement.style.overflow;
  document.documentElement.style.overflow = 'hidden';
  var st = document.createElement('style');
  st.textContent = '#cgx-reader{position:fixed;inset:0;z-index:2147483647;overflow:auto;overflow-x:hidden;-webkit-overflow-scrolling:touch}#cgx-reader *{box-sizing:border-box;max-width:100%}#cgx-reader .w{max-width:680px;margin:0 auto;padding:68px 20px 80px}#cgx-reader h1{font:700 1.7em/1.35 sans-serif;margin:0 0 .4em}#cgx-reader h2,#cgx-reader h3,#cgx-reader h4{font-family:sans-serif;line-height:1.4;margin:1.4em 0 .5em}#cgx-reader p,#cgx-reader li{line-height:1.9;margin:0 0 1em}#cgx-reader img{display:block;height:auto;margin:1em auto;border-radius:10px}#cgx-reader a{text-decoration:underline}#cgx-reader blockquote{margin:1em 0;padding:.2em 1em;border-inline-start:4px solid currentColor;opacity:.85}#cgx-reader pre{overflow:auto;padding:12px;border-radius:8px;background:rgba(127,127,127,.15);direction:ltr}#cgx-reader table{display:block;overflow:auto}#cgx-reader .bar{position:fixed;top:0;left:0;right:0;display:flex;gap:8px;align-items:center;padding:10px 12px;z-index:2;font:14px sans-serif}#cgx-reader .bar button{border:0;border-radius:18px;padding:8px 14px;font:600 14px sans-serif;min-height:36px}#cgx-reader .sp{flex:1}';
  ov.appendChild(st);
  var bar = document.createElement('div'); bar.className = 'bar';
  function mk(t, id, fn) { var b = document.createElement('button'); b.type = 'button'; b.textContent = t; b.id = id; b.addEventListener('click', fn); bar.appendChild(b); return b; }
  var wrap = document.createElement('div'); wrap.className = 'w'; wrap.dir = 'auto';
  var h = document.createElement('h1'); h.textContent = title; h.dir = 'auto';
  var meta = document.createElement('div'); meta.style.cssText = 'font:13px sans-serif;margin-bottom:1.4em;opacity:.75'; meta.textContent = location.hostname.replace(/^www\./, '');
  wrap.appendChild(h); wrap.appendChild(meta); wrap.appendChild(body);
  body.dir = 'auto';
  function apply() {
    var t = THEMES[tn];
    ov.style.background = t.bg; ov.style.color = t.fg;
    bar.style.background = t.bg; bar.style.borderBottom = '1px solid ' + t.mu + '55';
    wrap.style.fontSize = size + 'px';
    var bs = bar.querySelectorAll('button'); for (var i = 0; i < bs.length; i++) { bs[i].style.background = t.mu + '33'; bs[i].style.color = t.fg; }
    var as = wrap.querySelectorAll('a'); for (var j = 0; j < as.length; j++) as[j].style.color = t.ac;
    wrap.style.fontFamily = 'Georgia,"Noto Naskh Arabic","Noto Serif",serif';
  }
  mk('إغلاق', 'cgx-r-close', function () { ov.remove(); document.documentElement.style.overflow = prevOverflow; });
  var sp = document.createElement('div'); sp.className = 'sp'; bar.appendChild(sp);
  mk('A-', 'cgx-r-minus', function () { size = Math.max(14, size - 2); try { localStorage.setItem('cgx-reader-size', size); } catch (e) {} apply(); });
  mk('A+', 'cgx-r-plus', function () { size = Math.min(34, size + 2); try { localStorage.setItem('cgx-reader-size', size); } catch (e) {} apply(); });
  mk('المظهر', 'cgx-r-theme', function () { var o = ['light', 'sepia', 'dark']; tn = o[(o.indexOf(tn) + 1) % 3]; try { localStorage.setItem('cgx-reader-theme', tn); } catch (e) {} apply(); });
  ov.appendChild(bar); ov.appendChild(wrap);
  document.documentElement.appendChild(ov);
  apply();
}
