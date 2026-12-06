package com.mangoad.comango;

/**
 * YouTube's own look for the two bars that stand in for the app's chrome on YouTube pages.
 *
 * The colours are YouTube's: #0F0F0F surface in dark and #FFFFFF in light, #FFFFFF for the tab you
 * are on and #AAAAAA for the rest in dark, #0F0F0F and #606060 in light, and one hairline between a
 * bar and the page. Sizes are theirs too: a 48dp top bar, a 56dp bottom bar, 24dp glyphs, 10sp
 * labels. Their artwork is not copied: the icons stay ours, only the proportions, colours and
 * states follow.
 */
final class YtSkin {
    private YtSkin() {}

    /**
     * The theme the YouTube page itself is drawn in: 1 dark, 0 light, -1 not known yet. YouTube's
     * theme is an account setting, so it can differ from the phone's; when the page has told us, the
     * bars follow the page, and only fall back to the system while the answer is unknown.
     */
    static int pageDark = -1;

    static boolean dark() { return pageDark >= 0 ? pageDark == 1 : Ds.night(); }

    /** The bar's surface. It is the page's own background, so bar and page read as one sheet. */
    static int bg() { return dark() ? 0xFF0F0F0F : 0xFFFFFFFF; }

    /** The tab you are on. */
    static int fg() { return dark() ? 0xFFFFFFFF : 0xFF0F0F0F; }

    /** Every tab you are not on. */
    static int idle() { return dark() ? 0xFFAAAAAA : 0xFF606060; }

    /** The single hairline between a bar and the page. */
    static int line() { return dark() ? 0xFF272727 : 0xFFE5E5E5; }

    /** A field on that surface: the search box. */
    static int field() { return dark() ? 0xFF212121 : 0xFFF2F2F2; }

    static final int TOP_DP = 48;   // the top bar
    static final int BAR_DP = 56;   // the bottom bar
    static final int ICON_DP = 24;  // every glyph in both
}
