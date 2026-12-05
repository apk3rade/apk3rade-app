#!/bin/sh
# Builds unsigned .cgx packages (zip of manifest.json, scripts/, styles/). Signing is done by the repo CI with the store key.
cd "$(dirname "$0")" && mkdir -p dist
# icon.png (512, flat wolf variant) is shipped inside the package: the app shows it in the extensions list.
for d in reader ytplus; do id=$(sed -n 's/.*"id": *"\([^"]*\)".*/\1/p' $d/manifest.json | head -1); rm -f dist/$id.cgx; (cd $d && zip -qrD ../dist/$id.cgx manifest.json scripts $( [ -d styles ] && echo styles ) $( [ -f icon.png ] && echo icon.png )); done
# every package must carry the manifest and its icon; fail loudly if one is missing
for f in dist/*.cgx; do
  unzip -l "$f" | grep -q " manifest.json" || { echo "missing manifest.json in $f"; exit 1; }
  unzip -l "$f" | grep -q " icon.png" || { echo "missing icon.png in $f"; exit 1; }
  unzip -p "$f" icon.png | head -c 8 | od -An -tx1 | grep -q "89 50 4e 47" || { echo "icon.png in $f is not a PNG"; exit 1; }
  echo "ok $f $(wc -c < "$f") bytes"
done
ls -la dist
