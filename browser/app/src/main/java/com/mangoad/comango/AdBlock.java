package com.mangoad.comango;

import android.content.Context;
import java.io.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;

final class AdBlock {
    private static final Set<String> HOSTS = ConcurrentHashMap.newKeySet();
    private static final Set<String> BUILTIN = ConcurrentHashMap.newKeySet();
    static {
        String[] h = ("doubleclick.net googlesyndication.com googleadservices.com adservice.google.com "
            + "pagead2.googlesyndication.com googletagservices.com google-analytics.com googletagmanager.com "
            + "adnxs.com adsrvr.org advertising.com adform.net criteo.com criteo.net taboola.com outbrain.com "
            + "pubmatic.com rubiconproject.com openx.net casalemedia.com contextweb.com smartadserver.com "
            + "amazon-adsystem.com media.net adsterra.com popads.net popcash.net propellerads.com "
            + "exoclick.com juicyads.com trafficjunky.net clickadu.com hilltopads.net adcash.com "
            + "revcontent.com mgid.com zedo.com yieldmo.com moatads.com scorecardresearch.com quantserve.com "
            + "facebook.net connect.facebook.net adsafeprotected.com serving-sys.com 2mdn.net "
            + "mopub.com unityads.unity3d.com applovin.com ironsrc.com inmobi.com vungle.com chartboost.com "
            + "admob.com adcolony.com startapp.com smaato.net bidswitch.net sharethrough.com "
            + "ads.yahoo.com ads.twitter.com ads.linkedin.com analytics.yahoo.com hotjar.com "
            + "yandex.ru/ads an.yandex.ru adriver.ru adskeeper.com richpush.co push.house "
            + "onclickads.net onclkds.com tracking.onclickmax.com ad.doubleclick.net syndication.exdynsrv.com "
            + "a-ads.com coinzilla.com bidvertiser.com infolinks.com intellitxt.com").split(" ");
        for (String s : h) BUILTIN.add(s);
        HOSTS.addAll(BUILTIN);
    }
    static int size() { return HOSTS.size(); }
    static volatile boolean loadedHosts = false;
    static void load(final Context c) {
        if (loadedHosts) return; loadedHosts = true;
        new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(Lists.open(c, "hosts.txt")))) {
                String l; while ((l = r.readLine()) != null) { l = l.trim(); if (!l.isEmpty()) HOSTS.add(l); }
            } catch (Exception ignored) {}
        }).start();
    }
    /** Drops the loaded file list and reads it again, after a list pack update or a reset. */
    static void reload(final Context c) {
        HOSTS.clear(); HOSTS.addAll(BUILTIN); loadedHosts = false; load(c);
    }
    static volatile boolean hostsOn = true;
    static boolean blocked(String host) {
        if (host == null || !hostsOn) return false;
        while (true) {
            if (HOSTS.contains(host)) return true;
            int i = host.indexOf('.');
            if (i < 0 || host.indexOf('.', i + 1) < 0) return HOSTS.contains(host);
            host = host.substring(i + 1);
        }
    }
}
