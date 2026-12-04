package com.mangoad.comango;

import java.net.URLEncoder;

final class UrlUtil {
    private UrlUtil() {}
    static final String HOME = "about:home";

    /** Turns address-bar input into a URL: about:home, http(s) as is, host-like text gets https, else a search. */
    static String normalize(String in, String searchBase, String param) {
        if (in == null) return HOME;
        in = in.trim();
        if (in.isEmpty() || in.equals(HOME)) return HOME;
        if (in.startsWith("http://") || in.startsWith("https://")) return in;
        if (!in.contains(" ") && (in.contains(".") || in.startsWith("localhost"))) return "https://" + in;
        try { return searchBase + "?" + param + "=" + URLEncoder.encode(in, "UTF-8"); } catch (Exception e) { return HOME; }
    }

    static String host(String url) {
        try { return java.net.URI.create(url).getHost(); } catch (Exception e) { return null; }
    }
}
