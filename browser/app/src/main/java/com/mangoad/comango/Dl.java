package com.mangoad.comango;

import java.io.File;
import java.util.Locale;
import java.util.Set;

/**
 * Download naming and pre-flight rules, kept out of MainActivity so they can be tested on their own.
 * DownloadManager writes the name it is given, so the name has to be safe before it is handed over.
 */
final class Dl {
    private Dl() {}

    /** Long enough for any real title, short enough for the filesystem and the notification shade. */
    static final int MAX_NAME = 120;

    /** One safe file name: no path, no separators a filesystem rejects, no leading dot, bounded length. */
    static String clean(String name) {
        if (name == null) return "";
        String n = name.replace('\\', '/');
        int sl = n.lastIndexOf('/');
        if (sl >= 0) n = n.substring(sl + 1);
        StringBuilder b = new StringBuilder(n.length());
        for (int i = 0; i < n.length(); i++) {
            char c = n.charAt(i);
            if (c < 0x20 || c == 0x7f) continue;
            if (c == ':' || c == '*' || c == '?' || c == '"' || c == '<' || c == '>' || c == '|') continue;
            b.append(c);
        }
        n = b.toString().trim();
        while (n.startsWith(".")) n = n.substring(1);
        if (n.length() > MAX_NAME) {
            int dot = n.lastIndexOf('.');
            String ext = dot > 0 && n.length() - dot <= 10 ? n.substring(dot) : "";
            n = n.substring(0, MAX_NAME - ext.length()) + ext;
        }
        return n;
    }

    /** A name with no extension leaves a file the phone cannot open, so the MIME type fills it in. */
    static String withExtension(String name, String mime) {
        String n = name == null || name.isEmpty() ? "download" : name;
        int dot = n.lastIndexOf('.');
        if (dot > 0 && dot < n.length() - 1) return n;
        return n + extFor(mime);
    }

    static String extFor(String mime) {
        if (mime == null) return "";
        String m = mime.toLowerCase(Locale.ROOT);
        int semi = m.indexOf(';');
        if (semi > 0) m = m.substring(0, semi).trim();
        switch (m) {
            case "application/pdf": return ".pdf";
            case "application/zip": return ".zip";
            case "application/vnd.android.package-archive": return ".apk";
            case "application/epub+zip": return ".epub";
            case "application/msword": return ".doc";
            case "application/vnd.openxmlformats-officedocument.wordprocessingml.document": return ".docx";
            case "application/vnd.ms-excel": return ".xls";
            case "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet": return ".xlsx";
            case "application/vnd.ms-powerpoint": return ".ppt";
            case "application/vnd.openxmlformats-officedocument.presentationml.presentation": return ".pptx";
            case "text/plain": return ".txt";
            case "text/html": return ".html";
            case "application/json": return ".json";
            case "image/jpeg": return ".jpg";
            case "image/png": return ".png";
            case "image/gif": return ".gif";
            case "image/webp": return ".webp";
            case "audio/mpeg": return ".mp3";
            case "audio/mp4": return ".m4a";
            case "video/mp4": return ".mp4";
            case "video/webm": return ".webm";
            default: return "";
        }
    }

    /**
     * Downloads/<folder>/<name>, with -1, -2 … added so a repeat download cannot collide.
     * Both the names we already handed out and the files on disk count: on Android 11+ another app's
     * file in Downloads is invisible to File.exists(), so the remembered names are the part that works.
     */
    static String unique(String folder, String name, Set<String> taken, File pub) {
        String fd = folder == null ? "" : folder.replaceAll("^/+|/+$", "").replace("..", "");
        String base = name, ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0 && dot < name.length() - 1) { base = name.substring(0, dot); ext = name.substring(dot); }
        String rel = fd.isEmpty() ? name : fd + "/" + name;
        for (int i = 1; i < 200; i++) {
            boolean used = (taken != null && taken.contains(rel)) || (pub != null && new File(pub, rel).exists());
            if (!used) return rel;
            rel = (fd.isEmpty() ? "" : fd + "/") + base + "-" + i + ext;
        }
        return rel;
    }

    /** Android 9 and older write public Downloads only with the storage permission; 10+ never needs it. */
    static boolean needsStoragePermission(int sdk, boolean granted) { return sdk < 29 && !granted; }

    /** A Wi-Fi-only download on mobile data sits queued, so the user is told instead of left guessing. */
    static boolean waitsForWifi(boolean wifiOnly, boolean onWifi) { return wifiOnly && !onWifi; }
}
