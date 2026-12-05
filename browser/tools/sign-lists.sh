#!/bin/sh
# Builds and signs the block-list pack the app downloads from /lists/ on the store host.
#
#   tools/sign-lists.sh <store_private.pem> <version> <YYYY-MM-DD> <outdir>
#       takes easylist.txt, easyprivacy.txt and hosts.txt from app/src/main/assets,
#       writes manifest.css, manifest-sig.css and the three .css files to <outdir>
#
#   tools/sign-lists.sh --sign-only <store_private.pem> <manifest.css> <outdir>
#       signs a manifest that was handed over as-is, without regenerating it
set -e
if [ "$1" = "--sign-only" ]; then
  key=${2:?store private key, EC P-256 pem}
  man=${3:?manifest.css}
  out=${4:-lists-out}
  mkdir -p "$out"
  cp "$man" "$out/manifest.css"
  openssl dgst -sha256 -sign "$key" -out "$out/manifest.der" "$out/manifest.css"
  base64 -w0 "$out/manifest.der" > "$out/manifest-sig.css"
  rm -f "$out/manifest.der"
  echo "signed $out/manifest.css -> $out/manifest-sig.css"
  exit 0
fi
key=${1:?store private key, EC P-256 pem}
ver=${2:?version integer}
date=${3:?updated date YYYY-MM-DD}
out=${4:-lists-out}
assets=$(dirname "$0")/../app/src/main/assets
mkdir -p "$out"
cp "$assets/easylist.txt" "$out/easylist.css"
cp "$assets/easyprivacy.txt" "$out/easyprivacy.css"
cp "$assets/hosts.txt" "$out/hosts.css"
sha() { sha256sum "$1" | cut -d' ' -f1; }
bytes() { wc -c < "$1" | tr -d ' '; }
printf '{"version":%s,"updated":"%s","files":{"easylist.css":{"sha256":"%s","bytes":%s},"easyprivacy.css":{"sha256":"%s","bytes":%s},"hosts.css":{"sha256":"%s","bytes":%s}}}\n' \
  "$ver" "$date" \
  "$(sha "$out/easylist.css")" "$(bytes "$out/easylist.css")" \
  "$(sha "$out/easyprivacy.css")" "$(bytes "$out/easyprivacy.css")" \
  "$(sha "$out/hosts.css")" "$(bytes "$out/hosts.css")" > "$out/manifest.css"
openssl dgst -sha256 -sign "$key" -out "$out/manifest.der" "$out/manifest.css"
base64 -w0 "$out/manifest.der" > "$out/manifest-sig.css"
rm -f "$out/manifest.der"
echo "wrote $out/manifest.css $out/manifest-sig.css and the three lists"
