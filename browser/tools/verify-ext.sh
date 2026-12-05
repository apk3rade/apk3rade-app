#!/bin/sh
# Checks every .cgx in dist against its .cgx.sig using the key the app pins.
# Usage: tools/verify-ext.sh [distdir]
set -e
cd "$(dirname "$0")/.."
dist=${1:-extensions/dist}
pub=$(mktemp); trap 'rm -f "$pub"' EXIT
openssl pkey -pubin -inform DER -in app/src/main/assets/store_pub.der -out "$pub"
ls "$dist"/*.cgx >/dev/null 2>&1 || { echo "no .cgx in $dist"; exit 1; }
rc=0
for f in "$dist"/*.cgx; do
  if [ ! -f "$f.sig" ]; then echo "MISSING SIG  $f"; rc=1; continue; fi
  if openssl dgst -sha256 -verify "$pub" -signature "$f.sig" "$f" >/dev/null 2>&1; then
    echo "OK           $f"
  else
    echo "BAD SIGNATURE $f"; rc=1
  fi
done
exit $rc
