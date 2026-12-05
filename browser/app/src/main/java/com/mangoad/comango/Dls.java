package com.mangoad.comango;

import android.app.DownloadManager;

import java.util.ArrayList;
import java.util.List;

/**
 * The browser's own download list. DownloadManager knows about every download on the phone, including
 * other apps' files, so the screen shows the records Comango wrote instead: what it started, newest first.
 */
final class Dls {
    private Dls() {}

    static final class Rec {
        final long id;
        final String name, url;
        Rec(long id, String name, String url) { this.id = id; this.name = name == null ? "" : name; this.url = url == null ? "" : url; }
    }

    /** Tabs and newlines are the record separators, so they cannot appear inside a field. */
    static String field(String s) {
        if (s == null) return "";
        return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim();
    }

    static String line(long id, String name, String url) {
        return id + "\t" + field(name) + "\t" + field(url);
    }

    /** Reads both shapes: "id\tname\turl" now, and the older "id name" without a URL. Junk lines are dropped. */
    static List<Rec> parse(String stored) {
        List<Rec> out = new ArrayList<>();
        if (stored == null) return out;
        for (String raw : stored.split("\n")) {
            if (raw.trim().isEmpty()) continue;
            int tab = raw.indexOf('\t');
            if (tab < 0) {
                int sp = raw.indexOf(' ');
                if (sp <= 0) continue;
                try { out.add(new Rec(Long.parseLong(raw.substring(0, sp).trim()), raw.substring(sp + 1), "")); } catch (Exception ignored) {}
                continue;
            }
            String[] p = raw.split("\t", 3);
            try {
                out.add(new Rec(Long.parseLong(p[0].trim()), p.length > 1 ? p[1] : "", p.length > 2 ? p[2] : ""));
            } catch (Exception ignored) {}
        }
        return out;
    }

    /** Stored text for a list, newest first, capped so the preference cannot grow without bound. */
    static String join(List<Rec> recs, int max) {
        StringBuilder b = new StringBuilder();
        int n = 0;
        for (Rec r : recs) {
            if (n++ >= max) break;
            if (b.length() > 0) b.append('\n');
            b.append(line(r.id, r.name, r.url));
        }
        return b.toString();
    }

    /** What the row says. A paused download is not a failure, and a failed one says why. */
    static String status(int st, long done, long total, int reason) {
        switch (st) {
            case DownloadManager.STATUS_SUCCESSFUL: return "تم التحميل";
            case DownloadManager.STATUS_FAILED: return "فشل: " + MainActivity.whyText(reason);
            case DownloadManager.STATUS_PAUSED:
                if (reason == DownloadManager.PAUSED_WAITING_FOR_NETWORK) return "مستني شبكة";
                if (reason == DownloadManager.PAUSED_WAITING_TO_RETRY) return "هيكمل تلقائي";
                if (reason == DownloadManager.PAUSED_QUEUED_FOR_WIFI) return "مستني واي فاي";
                return "متوقف مؤقتا";
            default:
                return total > 0 ? "بينزل " + (done * 100 / total) + "%" : "بينزل";
        }
    }
}
