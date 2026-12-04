# Signed YouTube rules pack

The browser can update its YouTube filter rules without a new build. Everything is plain JSON plus one
signature, served on `.css` paths because the host's JS challenge only lets `.css`, `.svg`, `.woff2`
and `robots` through. The content type does not matter, only the path.

## Endpoints

| path | body |
| --- | --- |
| `https://apk3rade.mangoad.online/rules/manifest.css` | the manifest, JSON |
| `https://apk3rade.mangoad.online/rules/manifest-sig.css` | base64 of the DER signature over the exact bytes of `manifest.css`, as text, no line breaks |
| `https://apk3rade.mangoad.online/rules/yt.css` | the rules pack, JSON |

## Manifest - exact shape

```json
{
  "version": 3,
  "updated": "2026-12-05",
  "files": {
    "yt.css": { "sha256": "<64 lowercase hex chars>", "bytes": 2410 }
  }
}
```

- `version`: integer. Must be greater than the version the app already has, or the update is skipped.
- `updated`: ISO date. Shown in settings as `4 ديسمبر 2026`.
- `files`: every file the app should fetch from `/rules/<name>`. `name` must match
  `^[a-z0-9_.-]{1,40}\.css$` and must include `yt.css`. Extra files are stored but not interpreted yet.
- `sha256`: SHA-256 of the exact bytes of the served file, lowercase hex.
- `bytes`: exact length of that file in bytes.

## Rules pack - exact shape (`yt.css`)

```json
{
  "version": 3,
  "updated": "2026-12-05",
  "ads":    ["#selector", ".selector"],
  "shorts": ["#selector"],
  "layout": ["#selector"],
  "css":    ["selector{declaration:value!important}"]
}
```

- `ads`: hidden on every YouTube page, always.
- `shorts`: hidden when the user's "إخفاء الريلز والشورتس" switch is on.
- `layout`: hidden as part of the mobile layout cleanup.
- `css`: complete CSS rules inserted as they are. Entries containing `@` are dropped, so no `@media`
  and no `@import`; write plain selector blocks.
- All four arrays are optional, but at least one must be non-empty or the pack is ignored.
- `version` here is what the settings row displays; the manifest `version` gates the update. Keep the
  two the same.

## Signing

Key: EC P-256 (`prime256v1`), the private half of `app/src/main/assets/store_pub.der`, the same key that
signs `.cgx` extension packages. Algorithm: ECDSA over SHA-256 (`SHA256withECDSA`), DER signature.

Sign the exact bytes of `manifest.css` as they will be served. Do not add or strip a trailing newline
after signing: the app verifies the bytes it downloaded.

```sh
sha=$(sha256sum yt.css | cut -d' ' -f1)
bytes=$(wc -c < yt.css)
printf '{"version":3,"updated":"2026-12-05","files":{"yt.css":{"sha256":"%s","bytes":%s}}}\n' "$sha" "$bytes" > manifest.css
openssl dgst -sha256 -sign store_private.pem -out manifest.der manifest.css
base64 -w0 manifest.der > manifest-sig.css
```

Check it before publishing:

```sh
openssl pkey -pubin -inform DER -in app/src/main/assets/store_pub.der -out store_pub.pem
openssl dgst -sha256 -verify store_pub.pem -signature manifest.der manifest.css   # must print Verified OK
```

`tools/sign-rules.sh <yt.css> <store_private.pem> <version> <YYYY-MM-DD>` does all of it in one step.

## What the app does with it

1. Fetches `manifest.css` and `manifest-sig.css`.
2. Verifies the signature against the store key. Missing or bad signature ends the update.
3. Compares `version` with the rules it already has. Equal or lower ends the update.
4. Fetches every file in `files`, checks `bytes` and `sha256`, and parses the pack before accepting it.
5. Writes to `rules.tmp`, swaps it into place with a `VERIFIED` marker, and reloads the open tabs.

Any failure at any step leaves the previous rules running untouched. Settings shows the active version,
its date, and whether it is the bundled copy or the downloaded one.

## Store extension index

Extensions come from `https://apk3rade.mangoad.online/ext-index.css`, same JSON-on-.css trick, same item
shape as `apps-index.css` plus a package URL:

```json
{ "slug": "ytplus", "name": "يوتيوب بلس", "type": "extension", "version": "1.2.0",
  "url": "https://apk3rade.mangoad.online/app.php?slug=ytplus",
  "cgx": "https://github.com/<owner>/<repo>/releases/download/<tag>/com.comango.ytplus.cgx" }
```

The `.cgx` and its detached `.sig` live on GitHub releases; the app fetches both, verifies the signature
against the same store key, and installs. Only `https` package URLs are accepted, and an item carrying a
`cgx` is treated as an extension whatever its `type` says.
