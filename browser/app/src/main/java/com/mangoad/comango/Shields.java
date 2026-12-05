package com.mangoad.comango;

import java.util.Set;

/**
 * The blocking decision in one place, so the browser and the single-site window cannot drift apart.
 * Subresources only: the main frame is never touched, which is why our own native screens are safe.
 */
final class Shields {
    private Shields() {}

    static boolean blocks(String pageUrl, String requestUrl, String requestHost, boolean adblock, Set<String> shieldsOff) {
        if (!adblock || requestUrl == null) return false;
        String page = MainActivity.hostOf(pageUrl);
        if (!page.isEmpty() && shieldsOff != null && shieldsOff.contains(page)) return false;
        return ContentFilter.block(requestUrl, requestHost, page);
    }

    /** The lists the user has switched on, in the order the app loads them. */
    static String[] enabledLists(Store store) {
        java.util.List<String> f = new java.util.ArrayList<>();
        if (store.flag("l_easylist", true)) f.add("easylist.txt");
        if (store.flag("l_privacy", true)) f.add("easyprivacy.txt");
        return f.toArray(new String[0]);
    }
}
