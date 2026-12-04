// Runs an extension's scripts inside a saved page with headless Chrome, using the same wrapper the app uses.
// usage: node harness.js <extDir> <fixture.html> <out.html> [hookJs]
const fs = require('fs'), cp = require('child_process'), path = require('path');
const [ext, fixture, out, hookFile] = process.argv.slice(2);
const man = JSON.parse(fs.readFileSync(path.join(ext, 'manifest.json'), 'utf8'));
const settings = {};
for (const s of man.settings || []) settings[s.key] = s.type === 'toggle' ? !!s.default : String(s.default);
let js = '';
for (const f of man.js || []) js += fs.readFileSync(path.join(ext, f), 'utf8') + '\n';
let css = '';
for (const f of man.css || []) css += fs.readFileSync(path.join(ext, f), 'utf8') + '\n';
const wrapper = 'var cgx=Object.freeze({id:' + JSON.stringify(man.id) + ',version:' + JSON.stringify(man.version) + ',host:location.hostname,settings:Object.freeze(' + JSON.stringify(settings) + ')});' +
  (css ? 'var st=document.createElement("style");st.textContent=' + JSON.stringify(css) + ';document.head.appendChild(st);' : '') +
  '(function(cgx){' + js + '\n})(cgx);';
let html = fs.readFileSync(fixture, 'utf8').replace(/<script\b[\s\S]*?<\/script>/gi, '');
const hook = hookFile ? fs.readFileSync(hookFile, 'utf8') : '';
html = html.replace(/<\/body>/i, '') + '<script>try{' + wrapper.replace(/<\/script/gi, '<\\/script') + '}catch(e){window.__err=String(e)}</script><script>' + hook + '</script></body>';
fs.writeFileSync(out, html);
const args = ['--headless=new', '--no-sandbox', '--disable-gpu', '--virtual-time-budget=4000', '--dump-dom', 'file://' + path.resolve(out)];
const r = cp.spawnSync('google-chrome', args, { encoding: 'utf8', maxBuffer: 80 * 1024 * 1024, timeout: 60000 });
const m = /<pre id="__result">([\s\S]*?)<\/pre>/.exec(r.stdout || '');
console.log(m ? m[1] : 'NO_RESULT ' + (r.stderr || '').slice(0, 300));
