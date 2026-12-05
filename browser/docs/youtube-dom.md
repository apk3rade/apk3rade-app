# What YouTube's mobile web actually gives us

Recorded from a phone-width session of m.youtube.com/watch on 2026-12-05, so the next person does
not have to rediscover it. Selectors are Google's and will drift; the label lists in the rules pack
are the part that survives.

## Watch page, the action row

- Container: `ytm-slim-video-metadata-section-renderer`
- Buttons are plain `<button>` elements. The class on them is a generated hash
  (`ytSpecButtonShapeNextHost ...`), so never key off it.
- Their aria-labels, in English, were:
  - `like this video along with <count> other people`
  - `Dislike this video`
  - `Share`
  - `More actions`
- The channel row's button reads `Subscribe to <channel>.`
- There is **no** download button and **no** save button in that row on the web. Download is the
  Premium-gated one; save lives inside More actions. Any labelled pill row we build can honestly
  carry four: like, dislike, share, more.

## The rest of the page

- `ytm-header` and `ytm-mobile-topbar-renderer` are the page's own top bar. Hidden by the app,
  because we draw our own.
- `ytm-pivot-bar-renderer` is the page's own bottom bar. Hidden for the same reason.
- The "Open App" pill on the watch page is one of the surfaces the injected filter hides.

## Notes for the pill restyle

Injecting the CSS and the label spans from a browser automation session returned nothing twice,
so the restyle has never been seen rendered. Verify it in a live page first, then bake the same
CSS and JS into the rules pack and the app.
