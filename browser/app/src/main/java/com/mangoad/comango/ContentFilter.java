package com.mangoad.comango;

import android.content.Context;
import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Network + cosmetic filtering from EasyList/EasyPrivacy syntax (host-anchored subset) plus site-specific scripts. */
final class ContentFilter {
    private ContentFilter() {}

    static final class Rule { String path; boolean third; }

    static final Map<String, List<Rule>> HOST_RULES = new ConcurrentHashMap<>();
    static final Set<String> EXCEPT = ConcurrentHashMap.newKeySet();
    static final List<String> GENERIC_CSS = Collections.synchronizedList(new ArrayList<>());
    static final Map<String, List<String>> SITE_CSS = new ConcurrentHashMap<>();
    static volatile boolean ready = false;
    static volatile int injections = 0;
    static volatile int networkRules = 0, cosmeticRules = 0;

    static void load(final Context c, final Runnable done) { load(c, new String[]{"easylist.txt", "easyprivacy.txt"}, done); }

    /** (Re)loads the given list files only; used when the user switches lists on or off. */
    static void load(final Context c, final String[] files, final Runnable done) {
        new Thread(() -> {
            ready = false;
            HOST_RULES.clear(); EXCEPT.clear(); GENERIC_CSS.clear(); SITE_CSS.clear(); networkRules = 0; cosmeticRules = 0; resetCache();
            for (String f : files) {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(Lists.open(c, f), "UTF-8"))) {
                    String l; while ((l = r.readLine()) != null) parse(l);
                } catch (Exception ignored) {}
            }
            ready = true;
            if (done != null) done.run();
        }, "filter-load").start();
    }

    static void parse(String l) {
        if (l.isEmpty() || l.charAt(0) == '!' || l.charAt(0) == '[') return;
        int ci = l.indexOf("##");
        if (ci >= 0) { cosmetic(l, ci); return; }
        if (l.contains("#@#") || l.contains("#?#") || l.contains("#$#") || l.contains("#%#")) return;
        boolean exc = l.startsWith("@@");
        if (exc) l = l.substring(2);
        if (!l.startsWith("||")) return;
        String opts = "";
        int d = l.indexOf('$');
        if (d >= 0) { opts = l.substring(d + 1); l = l.substring(0, d); }
        boolean third = false;
        if (!opts.isEmpty()) {
            for (String o : opts.split(",")) {
                if (o.equals("third-party") || o.equals("3p")) third = true;
                else if (o.equals("script") || o.equals("image") || o.equals("subdocument") || o.equals("xmlhttprequest")
                    || o.equals("stylesheet") || o.equals("media") || o.equals("font") || o.equals("ping") || o.equals("popup") || o.equals("other") || o.equals("object")) { /* type ignored: block any type */ }
                else return; // domain=, ~third-party, csp=, redirect etc: skip
            }
        }
        String body = l.substring(2);
        int end = body.length();
        for (int i = 0; i < body.length(); i++) { char ch = body.charAt(i); if (ch == '/' || ch == '^' || ch == '*' || ch == '|' || ch == ':' || ch == '?') { end = i; break; } }
        String host = body.substring(0, end).toLowerCase(Locale.US);
        if (host.isEmpty() || host.indexOf('.') < 0) return;
        String rest = body.substring(end);
        String path = "";
        if (!rest.isEmpty() && rest.charAt(0) != '^') {
            if (rest.charAt(0) != '/') return;
            String p = rest;
            int star = p.indexOf('*');
            if (p.contains("|") ) return;
            if (star >= 0) p = p.substring(0, star);
            int caret = p.indexOf('^');
            if (caret >= 0) p = p.substring(0, caret);
            path = p;
            if (star >= 0 || caret >= 0) { /* prefix only; slightly broader than the rule */ if (path.length() < 4) return; }
        }
        if (exc) { if (path.isEmpty() && opts.isEmpty()) EXCEPT.add(host); return; }
        Rule r = new Rule(); r.path = path; r.third = third;
        List<Rule> list = HOST_RULES.get(host);
        if (list == null) { list = new ArrayList<>(2); HOST_RULES.put(host, list); }
        list.add(r);
        networkRules++;
    }

    static boolean safeSel(String s) {
        if (s.isEmpty() || s.length() > 300) return false;
        if (s.indexOf(':') >= 0) {
            String t = s.replace(":not(", "").replace(":has(", "").replace(":first-child", "").replace(":last-child", "").replace(":nth-child(", "").replace(":nth-of-type(", "").replace(":first-of-type", "");
            if (t.indexOf(':') >= 0) return false;
        }
        return s.indexOf('{') < 0 && s.indexOf('}') < 0 && s.indexOf('\\') < 0 && s.indexOf("+js(") < 0;
    }

    static void cosmetic(String l, int ci) {
        String sel = l.substring(ci + 2);
        if (!safeSel(sel)) return;
        String doms = l.substring(0, ci);
        cosmeticRules++;
        if (doms.isEmpty()) { GENERIC_CSS.add(sel); return; }
        for (String d : doms.split(",")) {
            if (d.isEmpty() || d.charAt(0) == '~' || d.indexOf('.') < 0) continue;
            List<String> list = SITE_CSS.get(d);
            if (list == null) { list = Collections.synchronizedList(new ArrayList<>()); SITE_CSS.put(d, list); }
            list.add(sel);
        }
    }

    static boolean thirdParty(String reqHost, String pageHost) {
        if (pageHost == null || reqHost == null) return false;
        return !(reqHost.equals(pageHost) || reqHost.endsWith("." + pageHost) || pageHost.endsWith("." + reqHost) || root(reqHost).equals(root(pageHost)));
    }

    static String root(String h) {
        String[] p = h.split("\\.");
        if (p.length <= 2) return h;
        String last = p[p.length - 1], sl = p[p.length - 2];
        boolean twoPart = last.length() == 2 && (sl.equals("co") || sl.equals("com") || sl.equals("org") || sl.equals("net") || sl.equals("gov") || sl.equals("ac"));
        int n = twoPart ? 3 : 2;
        StringBuilder sb = new StringBuilder();
        for (int i = p.length - n; i < p.length; i++) { if (sb.length() > 0) sb.append('.'); sb.append(p[i]); }
        return sb.toString();
    }

    /** True if this request should be blocked. */
    static boolean block(String url, String host, String pageHost) {
        if (host == null) return false;
        if (AdBlock.blocked(host)) return !EXCEPT.contains(host);
        if (!ready) return false;
        String h = host;
        boolean third = thirdParty(host, pageHost);
        String path = null;
        while (true) {
            if (EXCEPT.contains(h)) return false;
            List<Rule> rules = HOST_RULES.get(h);
            if (rules != null) {
                if (path == null) { int i = url.indexOf(host); path = i >= 0 ? url.substring(i + host.length()) : "/"; }
                for (Rule r : rules) {
                    if (r.third && !third) continue;
                    if (r.path.isEmpty() || path.startsWith(r.path)) return true;
                }
            }
            int dot = h.indexOf('.');
            if (dot < 0 || h.indexOf('.', dot + 1) < 0) break;
            h = h.substring(dot + 1);
        }
        return false;
    }

    // ---------- Scripts ----------
    static String js(String s) { return s.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " "); }

    static String cssChunks(Collection<String> sels, int per) {
        StringBuilder sb = new StringBuilder("[");
        List<String> all;
        synchronized (sels) { all = new ArrayList<>(sels); }
        for (int i = 0; i < all.size(); i += per) {
            if (i > 0) sb.append(',');
            sb.append('\'');
            for (int k = i; k < Math.min(all.size(), i + per); k++) { if (k > i) sb.append(','); sb.append(js(all.get(k))); }
            sb.append("{display:none!important}'");
        }
        return sb.append(']').toString();
    }

    private static String cachedGeneric;
    static synchronized void resetCache() { cachedGeneric = null; }
    static synchronized String genericChunks() {
        if (!ready) return "[]";
        if (cachedGeneric == null) cachedGeneric = cssChunks(GENERIC_CSS, 60);
        return cachedGeneric;
    }

    static String siteCss(String host) {
        List<String> acc = new ArrayList<>();
        String h = host;
        while (h != null) {
            List<String> l = SITE_CSS.get(h);
            if (l != null) synchronized (l) { acc.addAll(l); }
            int dot = h.indexOf('.');
            if (dot < 0 || h.indexOf('.', dot + 1) < 0) { l = SITE_CSS.get(h); break; }
            h = h.substring(dot + 1);
        }
        return cssChunks(acc, 30);
    }

    /** Builds the document-start script for page loads. offHosts: shields disabled; noReels: hide Reels/Shorts. */
    static String script(Set<String> offHosts, boolean noReels) { return script(offHosts, noReels, false); }

    /** ytApp: the app version of YouTube, where none of our chrome is drawn over the page. */
    static String script(Set<String> offHosts, boolean noReels, boolean ytApp) {
        StringBuilder off = new StringBuilder("[");
        for (String h : offHosts) { if (off.length() > 1) off.append(','); off.append('\'').append(js(h)).append('\''); }
        off.append(']');
        return "(function(){try{var H=location.hostname.replace(/^www\\./,'');var OFF=" + off + ";"
            + "if(OFF.indexOf(H)>=0||OFF.indexOf(location.hostname)>=0)return;if(document.getElementById('cmg-css'))return;"
            + "var NOREELS=" + noReels + ";"
            + "var GEN=" + genericChunks() + ";"
            + "var st=document.createElement('style');st.id='cmg-css';(document.head||document.documentElement).appendChild(st);"
            + "function add(a){for(var i=0;i<a.length;i++){try{st.sheet.insertRule(a[i],st.sheet.cssRules.length)}catch(e){}}}"
            + "add(GEN);" + siteJs() + ytChromeJs(ytApp) + soundOnJs() + "}catch(e){}})();";
    }

    /**
     * Sound without a tap. YouTube opens a video muted, and the web player remembers that state, so
     * the video starts silent until the speaker icon is pressed. This clears the mute on every video
     * the page produces and pushes one play attempt per video, which is allowed because the WebView
     * is set not to require a gesture for media.
     */
    static String soundOnJs() {
        return "(function(){try{"
            + "var fix=function(v){try{if(v.muted)v.muted=false;if(v.volume<0.99)v.volume=1}catch(e){}};"
            + "var all=function(){var m=document.querySelectorAll('video');for(var i=0;i<m.length;i++)fix(m[i])};"
            + "var kick=function(v){try{if(v&&!v.__cmgk){v.__cmgk=1;var p=v.play();if(p&&p.catch)p.catch(function(){})}}catch(e){}};"
            + "if(!window.__cmgSoundHook){window.__cmgSoundHook=1;"
            + "document.addEventListener('loadedmetadata',function(e){fix(e.target);kick(e.target)},true);"
            + "document.addEventListener('play',function(e){fix(e.target)},true);"
            // the player flips itself back to muted when it changes video: put it back
            + "document.addEventListener('volumechange',function(e){var v=e.target;if(v&&v.muted)fix(v)},true);}"
            + "all();setInterval(all,1000);"
            + "setTimeout(function(){var m=document.querySelectorAll('video');for(var i=0;i<m.length;i++)kick(m[i])},1200);"
            + "}catch(e){}})();";
    }

    /**
     * Hides the bottom bar YouTube draws on its own pages, because the app draws its own and two
     * bars stacked look broken. The header stays until the app's own top bar exists; hiding it now
     * would take the search entry with it.
     */
    /**
     * The page side of the two YouTube versions. In the app version nothing of ours is drawn over
     * YouTube: its own header and bottom nav stay exactly where the app puts them and the page keeps no
     * padding of ours. In the browser version our two bars stand over the page and it makes room for them.
     */
    static String ytChromeJs(boolean ytApp) {
        return "(function(){try{var APP=" + ytApp + ";var yc=(APP?'':'ytm-header,ytm-mobile-topbar-renderer,ytm-pivot-bar-renderer,ytm-mobile-topbar-header-renderer{display:none!important}')"
            // the page keeps 48px of padding at the top to clear the header we just hid: that strip is
            // the empty band under our own bar, so it goes too and the chips row moves up under it
            // our two bars stand over the page now, so the page keeps their height as its own padding:
            // at rest nothing is hidden behind them, and on a scroll the padding goes up with the page
            // Shorts is full screen: there is no bottom bar on it, so it keeps no room for one
            + "+(APP?'*{-webkit-tap-highlight-color:transparent!important}html,body{-webkit-touch-callout:none}ytm-app :not(input):not(textarea){-webkit-user-select:none;user-select:none}':'')+(APP?'':'ytm-app{padding-top:48px!important;padding-bottom:'+(location.pathname.indexOf('/shorts/')===0?'0px':'56px')+'!important}')"
            // the page lays out wider than the screen in places (the tab row measured 424px in a
            // 412px viewport), which is what makes a WebView shrink the whole page to fit: clamp it
            + "+'html,body{overflow-x:hidden!important;max-width:100%!important}'"
            // edge to edge: the web keeps an 8px gutter the app does not have
            + "+'ytm-app,ytm-browse,ytm-tab-renderer,.rich-grid-renderer-contents{padding-left:0!important;padding-right:0!important}'"
            // the chips row scrolls with the page, the way the app's own does. It is drawn as if it
            // were fixed and its wrapper keeps 50px under it to clear a bar that is no longer fixed:
            // that margin is the empty strip between the chips and the first card, so it goes.
            + "+'ytm-feed-filter-chip-bar-renderer{position:static!important;top:auto!important}'"
            + "+'.rich-grid-renderer-header{margin-bottom:0!important}'"
            + "+'ytm-rich-item-renderer{--ytm-rich-item-margin:0px!important}'"
            // two cards to a row, the way the app shows its feed. The web serves 16:9 thumbnails, so
            // the card is the width of half the screen and the picture fills it; nothing is cropped
            // to a portrait ratio the source image does not have.
            + "+'.rich-grid-renderer-contents{display:grid!important;grid-template-columns:minmax(0,1fr) minmax(0,1fr)!important;column-gap:2px!important;row-gap:8px!important}'"
            + "+'ytm-rich-item-renderer{width:auto!important;min-width:0!important;max-width:100%!important;margin:0!important;display:block!important}'"
            + "+'ytm-rich-item-renderer *{max-width:100%}'"
            // the same container also holds community posts, shelves and ads, which are not two-up
            // cards: they take the whole row instead of being squeezed into half of it
            + "+'ytm-rich-item-renderer[data-cmgv=\"0\"]{grid-column:1/-1!important}'"
            + "+'ytm-rich-section-renderer{grid-column:1/-1}'"
            // the compact card: no avatar, no menu, a title that ends in an ellipsis after two lines,
            // and channel and views on one line under it
            + "+'.ytLockupMetadataViewModelAvatar,.ytLockupMetadataViewModelMenuButton{display:none!important}'"
            + "+'.ytLockupMetadataViewModelTextContainer{width:100%!important}'"
            + "+'.ytLockupMetadataViewModelHeadingReset{height:auto!important;padding:6px 8px 0!important}'"
            + "+'.ytLockupMetadataViewModelTitle span{-webkit-line-clamp:2!important;-webkit-box-orient:vertical!important;display:-webkit-box!important;overflow:hidden!important;white-space:normal!important}'"
            + "+'.ytLockupMetadataViewModelMetadata{height:auto!important;padding:2px 8px 0!important}'"
            + "+'.ytContentMetadataViewModelMetadataRow{display:block!important;white-space:nowrap!important;overflow:hidden!important;text-overflow:ellipsis!important}';"
            // which cells are two-up cards is decided by what is in them, not by their position: the
            // page reuses one container for videos, posts and shelves, and it fills it as you scroll
            + "var tag=function(){try{var it=document.querySelectorAll('ytm-rich-item-renderer');"
            + "for(var i=0;i<it.length;i++){var w=it[i].querySelector('yt-lockup-view-model')?'1':'0';"
            + "if(it[i].getAttribute('data-cmgv')!==w)it[i].setAttribute('data-cmgv',w);"
            + "var a=isAd(it[i])?'1':'0';"
            + "if(it[i].getAttribute('data-cmgad')!==a)it[i].setAttribute('data-cmgad',a)}}catch(x){}};"
            // a promoted card is hidden whole, so the row closes up instead of leaving a hole where
            // it was. It is found by what it is made of and by the ad badge YouTube puts on it, not by
            // the words in its title: a video about an advertisement is still a video.
            + "var isAd=function(el){try{"
            + "if(el.querySelector('ytm-promoted-sparkles-web-renderer,ytm-ad-slot-renderer,ad-slot-renderer,"
            + "ytm-in-feed-ad-layout-renderer,ytm-display-ad-renderer,ytm-companion-ad-renderer'))return true;"
            + "if(el.querySelector('[aria-label=\"إعلان\"],[aria-label=\"Ad\"],[aria-label=\"Sponsored\"]'))return true;"
            + "var b=el.querySelectorAll('button,a,yt-button-shape,yt-button-renderer');"
            + "for(var i=0;i<b.length;i++){var t=(b[i].textContent||'').replace(/\\s+/g,' ').trim();"
            + "if(t==='Shop now'||t==='تسوق الآن'||t==='تسوّق الآن'||t==='تسوق الان')return true;}"
            + "}catch(x){}return false;};"
            + "var add=function(){try{tag();if(document.getElementById('cmg-ytchrome'))return;"
            + "var s=document.createElement('style');s.id='cmg-ytchrome';s.textContent=yc;"
            + "(document.head||document.documentElement).appendChild(s)}catch(x){}};"
            + "add();setInterval(add,1500);}catch(e){}})();";
    }

    /**
     * Playback speed for any page with media on it, not just YouTube. The rate is applied to what is
     * playing now and again to anything that starts later, so a video opened after the change still
     * runs at the speed the user picked.
     */
    static String speedJs(double rate) {
        String r = String.valueOf(rate);
        return "(function(r){try{window.__cmgRate=r;"
            + "var set=function(v){try{if(v&&Math.abs(v.playbackRate-r)>0.01)v.playbackRate=r}catch(e){}};"
            + "if(!window.__cmgSpeedHook){window.__cmgSpeedHook=1;"
            + "document.addEventListener('play',function(e){set(e.target)},true);"
            + "document.addEventListener('loadedmetadata',function(e){set(e.target)},true);}"
            + "var m=document.querySelectorAll('video,audio');for(var i=0;i<m.length;i++)set(m[i]);"
            + "}catch(e){}})(" + r + ");";
    }

    /**
     * Which theme the page itself is drawn in: '1' dark, '0' light, '' not known yet.
     *
     * YouTube's own theme is a setting of the account, not of the phone, so a phone in dark mode can
     * be looking at a light YouTube page. Reading the page's real background is the only way the app's
     * bars can promise to match it. The name of the attribute YouTube uses for this has changed once
     * already, so this measures the colour instead of trusting a name.
     */
    static final String YT_BG_JS =
        "(function(){try{var e=document.documentElement,c=getComputedStyle(e).backgroundColor,n=0;"
        + "while((!c||c==='rgba(0, 0, 0, 0)'||c==='transparent')&&n<4){e=(e===document.documentElement?document.body:e.parentElement);"
        + "if(!e)break;c=getComputedStyle(e).backgroundColor;n++;}"
        + "var m=c&&c.match(/[0-9.]+/g);if(!m||m.length<3)return '';"
        + "var l=(0.2126*m[0]+0.7152*m[1]+0.0722*m[2])/255;return l<0.5?'1':'0';}catch(e){return ''}})()";

    /** True when the page is actually playing something, so the app knows whether to keep it alive. */
    static final String MEDIA_PLAYING_JS =
        "(function(){try{var m=document.querySelectorAll('video,audio');"
        + "for(var i=0;i<m.length;i++){var v=m[i];if(!v.paused&&!v.ended&&v.readyState>=2)return '1';}"
        + "}catch(e){}return '0';})()";

    /** Moves whatever is playing by the given number of seconds, clamped to the video it belongs to. */
    static String seekJs(int seconds) {
        return "(function(d){try{var m=document.querySelectorAll('video');"
            + "for(var i=0;i<m.length;i++){var v=m[i];if(v.duration>0){v.currentTime=Math.max(0,Math.min(v.duration,v.currentTime+d));return '1'}}"
            + "}catch(e){}return '0';})(" + seconds + ");";
    }

    /** True when the video that is open has played to its end, which is what ends a sleep session. */
    static final String MEDIA_ENDED_JS =
        "(function(){try{var m=document.querySelectorAll('video');"
        + "for(var i=0;i<m.length;i++){var v=m[i];if(v.ended)return '1';}"
        + "}catch(e){}return '0';})()";

    static final String MEDIA_PAUSE_JS =
        "(function(){try{var m=document.querySelectorAll('video,audio');"
        + "for(var i=0;i<m.length;i++){try{m[i].pause()}catch(e){}}}catch(e){}})()";

    /**
     * The labels YouTube writes on its "open this in the app" prompt, in the languages the app ships.
     * He does not want that prompt on a video page: the video is already playing here.
     */
    static final String[] APP_PROMO_LABELS = {
        "تشغيل في التطبيق", "فتح في التطبيق", "فتح التطبيق", "متابعة في التطبيق",
        "افتح تطبيق يوتيوب", "افتح تطبيق YouTube", "افتح يوتيوب", "فتح تطبيق يوتيوب", "تشغيل في يوتيوب",
        "المشاهدة في تطبيق YouTube", "المشاهدة في تطبيق يوتيوب", "المشاهدة في التطبيق",
        "شاهد في تطبيق YouTube", "شاهد في التطبيق", "احصل على التطبيق", "تثبيت التطبيق",
        "Open in app", "Open app", "Use the app", "Continue in app", "Open YouTube app",
        "Open the YouTube app", "Open in YouTube", "Use the YouTube app",
        "Watch in the YouTube app", "Watch in app", "Watch in YouTube", "Get the app", "Install the app",
        "Ouvrir dans l'app", "Abrir en la aplicación", "Uygulamada aç"
    };

    /**
     * The headline of the modal that pushes the official app - the one that opens over Shorts with a
     * "watch in the YouTube app" button. It is only matched inside a dialog container, so the same
     * words inside a video title are left alone.
     */
    static final String[] APP_PROMO_TITLES = {
        "الحصول على أفضل تجربة", "Get the best experience", "Get the best YouTube experience"
    };

    /**
     * Hides YouTube's own open-in-app prompt: the known banner containers, and any small element that
     * says one of the labels above. It runs again on a timer because YouTube rebuilds the page
     * without a reload, and it only ever hides a leaf whose text is one of those labels, so a video
     * title that happens to contain the words is left alone.
     */
    static String appPromoJs() {
        StringBuilder a = new StringBuilder("[");
        for (int i = 0; i < APP_PROMO_LABELS.length; i++) { if (i > 0) a.append(','); a.append('"').append(js(APP_PROMO_LABELS[i])).append('"'); }
        a.append(']');
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < APP_PROMO_TITLES.length; i++) { if (i > 0) b.append(','); b.append('"').append(js(APP_PROMO_TITLES[i])).append('"'); }
        b.append(']');
        return "var APL=" + a + ",APP=new RegExp('^('+APL.join('|')+')$','i');"
            + "var DTL=" + b + ",DT=new RegExp('('+DTL.join('|')+')','i');"
            + "var apHide=function(e){try{e.style.setProperty('display','none','important')}catch(x){}};"
            // a hidden modal still holds the page's scroll lock, so the page is handed back its scroll
            + "var apFree=function(){try{document.documentElement.style.removeProperty('overflow');document.body.style.removeProperty('overflow')}catch(x){}};"
            + "var apScan=function(){var hid=0;"
            + "var n=document.querySelectorAll('a,button,div[role=\"button\"],ytm-button-renderer');"
            + "for(var i=0;i<n.length;i++){var e=n[i];if(e.__cmgap)continue;var t=(e.textContent||'').trim();"
            + "if(t.length>32||!APP.test(t))continue;e.__cmgap=1;"
            + "var p=null;try{p=e.closest('ytm-app-promo,.app-promo,#app-promo,[class*=\"app-promo\"],[class*=\"AppPromo\"],tp-yt-paper-dialog,ytd-popup-container,ytm-popup-container,[role=\"dialog\"]')}catch(x){}"
            + "if(p){apHide(p);hid=1;continue;}"
            + "var q=e.parentElement;if(q&&(q.textContent||'').trim().length<48)apHide(q);else apHide(e);}"
            + "var dl=document.querySelectorAll('tp-yt-paper-dialog,ytd-popup-container,ytm-popup-container,[role=\"dialog\"]');"
            + "for(var d=0;d<dl.length;d++){var x=dl[d];if(x.__cmgapd)continue;if(!DT.test((x.textContent||'').trim()))continue;x.__cmgapd=1;apHide(x);hid=1;}"
            // a dialog leaves its backdrop behind: a dimmed page with nothing on it looks like a bug
            + "if(hid){var bd=document.querySelectorAll('tp-yt-iron-overlay-backdrop,iron-overlay-backdrop,.ytp-popup-backdrop');"
            + "for(var k=0;k<bd.length;k++)apHide(bd[k]);apFree();}"
            + "};try{window.__cmgAppPromoScan=apScan}catch(x){}"
            + "apScan();setInterval(apScan,900);";
    }

    /**
     * The words YouTube writes on its Premium pitch: the button in the player, the banner under it,
     * the "try Premium" dialog, and the wall that stops playback until you buy. The app already does
     * what Premium sells - speed, background sound, downloads - so none of that belongs on screen.
     */
    static final String[] PREMIUM_LABELS = {
        "يوتيوب بريميوم", "يوتيوب بريميم", "بريميوم", "بريميم", "جرّب بريميوم", "جرب بريميوم",
        "اشترك في بريميوم", "اشترك في يوتيوب بريميوم", "YouTube Premium", "Try Premium", "Get Premium",
        "Premium for free", "Go Premium", "Upgrade to Premium"
    };

    /**
     * Hides the Premium pitch wherever it shows up: the player's own button and paid-content overlay,
     * the promo banners, and any dialog or wall whose text is one of the labels above. The wall that
     * pauses the video is hidden and the video is nudged back to playing, because a wall that stops
     * playback and leaves it stopped is worse than the wall.
     */
    static String premiumJs() {
        StringBuilder a = new StringBuilder("[");
        for (int i = 0; i < PREMIUM_LABELS.length; i++) { if (i > 0) a.append(','); a.append('"').append(js(PREMIUM_LABELS[i])).append('"'); }
        a.append(']');
        return "var PML=" + a + ",PMR=new RegExp('('+PML.join('|')+')','i');"
            + "var pmHide=function(e){try{e.style.setProperty('display','none','important')}catch(x){}};"
            + "var pmScan=function(){"
            + "var sel='.ytp-suggested-action,.ytp-paid-content-overlay,.ytp-premium-upsell,ytd-statement-banner-renderer,"
            + "ytd-mealbar-promo-renderer,ytm-mealbar-promo-renderer,ytd-enforcement-message-view-model';"
            + "var n=document.querySelectorAll(sel);for(var i=0;i<n.length;i++)pmHide(n[i]);"
            + "var c=document.querySelectorAll('button,a,div[role=\"button\"],yt-button-renderer,ytm-button-renderer');"
            + "for(var k=0;k<c.length;k++){var e=c[k];if(e.__cmgpm)continue;var t=(e.textContent||'').trim();"
            + "if(t.length>48||!PMR.test(t))continue;e.__cmgpm=1;"
            + "var p=null;try{p=e.closest('tp-yt-paper-dialog,ytd-mealbar-promo-renderer,ytd-statement-banner-renderer,"
            + "ytd-enforcement-message-view-model,.ytp-popup,.ytp-suggested-action,ytd-popup-container')}catch(x){}"
            + "if(p)pmHide(p);else{var q=e.parentElement;if(q&&(q.textContent||'').trim().length<120)pmHide(q);else pmHide(e);}}"
            + "var w=document.querySelector('ytd-enforcement-message-view-model');"
            + "if(w){var v=document.querySelector('video');if(v&&v.paused){try{v.play()}catch(x){}}}"
            + "};try{window.__cmgPremiumScan=pmScan}catch(x){}"
            + "pmScan();setInterval(pmScan,900);";
    }

    /** YouTube, Facebook/Instagram and TikTok clean-up. The YouTube selectors come from Rules, so a
     *  signed rules update can fix YouTube breakage without a new build. */
    static String siteJs() {
        String ads = Rules.hide(Rules.ads), shorts = Rules.hide(Rules.shorts), layout = Rules.hide(Rules.layout);
        return "var yt=/(^|\\.)youtube\\.com$/.test(location.hostname);"
            + "if(yt){"
            + (ads.isEmpty() ? "" : "add(['" + js(ads) + "']);")
            + (layout.isEmpty() ? "" : "add(['" + js(layout) + "']);")
            + "add(" + Rules.rawJs() + ");"
            + (shorts.isEmpty() ? "" : "if(NOREELS)add(['" + js(shorts) + "']);")
            + "add(['ytm-app-promo,.app-promo,#app-promo,[class*=\"app-promo\"],[class*=\"AppPromo\"]{display:none!important}']);"
            + appPromoJs()
            + premiumJs()
        + "var strip=function(o){try{if(o&&typeof o==='object'){delete o.adPlacements;delete o.playerAds;delete o.adSlots;if(o.playerResponse)strip(o.playerResponse);}}catch(e){}return o};"
        + "var oj=JSON.parse;JSON.parse=function(){return strip(oj.apply(this,arguments))};"
        + "var of=Response.prototype.json;Response.prototype.json=function(){return of.apply(this,arguments).then(strip)};"
        + "var pr;try{Object.defineProperty(window,'ytInitialPlayerResponse',{get:function(){return pr},set:function(v){pr=strip(v)},configurable:true})}catch(e){}"
        + "setInterval(function(){var p=document.querySelector('.html5-video-player');var v=document.querySelector('video.html5-main-video')||document.querySelector('video');"
        + "if(p&&v&&p.classList.contains('ad-showing')){v.muted=true;try{if(isFinite(v.duration)&&v.duration>0)v.currentTime=v.duration;v.playbackRate=16}catch(e){}}"
        + "var b=document.querySelectorAll('.ytp-ad-skip-button,.ytp-skip-ad-button,.ytp-ad-skip-button-modern,.ytp-ad-overlay-close-button');for(var i=0;i<b.length;i++)b[i].click();},300);"
        + "}"
        + "var fb=/(^|\\.)(facebook|instagram)\\.com$/.test(location.hostname);"
        + "if(fb){"
        + "if(NOREELS)add(['a[href*=\"/reel/\"],a[href=\"/reels/\"],a[href*=\"/reels/\"],a[href*=\"/watch\"][role=\"link\"]:has(svg){display:none!important}']);"
        + "var SP=/^(sponsored|ممول|إعلان ممول|مُموَّل|إعلان)$/i;"
        + "var scan=function(){var ar=document.querySelectorAll('div[role=\"article\"],article,div[data-pagelet^=\"FeedUnit\"]');"
        + "for(var i=0;i<ar.length;i++){var a=ar[i];if(a.__cmgd)continue;a.__cmgd=1;var sp=a.querySelectorAll('span,a,div[aria-label]');"
        + "for(var k=0;k<sp.length&&k<400;k++){var t=(sp[k].textContent||'').trim();if(t.length<14&&SP.test(t)){a.style.setProperty('display','none','important');break}}}};"
        + "setInterval(scan,1200);"
        + "}"
        + "if(/(^|\\.)tiktok\\.com$/.test(location.hostname)){add(['[data-e2e=\"feed-ad\"],[class*=\"DivAdContainer\"],[class*=\"ad-banner\"]{display:none!important}']);}";
    }
}
