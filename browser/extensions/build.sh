#!/bin/sh
# Builds unsigned .cgx packages (zip of manifest.json, scripts/, styles/). Signing is done by the repo CI with the store key.
cd "$(dirname "$0")" && mkdir -p dist
# icon.png (512, flat wolf variant) is shipped inside the package: the app shows it in the extensions list.
for d in reader ytplus; do id=$(sed -n 's/.*"id": *"\([^"]*\)".*/\1/p' $d/manifest.json | head -1); rm -f dist/$id.cgx; (cd $d && zip -qrD ../dist/$id.cgx manifest.json scripts $( [ -d styles ] && echo styles ) $( [ -f icon.png ] && echo icon.png )); done
ls -la dist
