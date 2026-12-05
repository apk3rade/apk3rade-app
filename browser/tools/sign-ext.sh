#!/bin/sh
# Signs built .cgx extension packages for the store key.
# Usage: tools/sign-ext.sh <store_private.pem> [distdir]
# Produces <package>.cgx.sig: raw DER, ECDSA P-256 / SHA-256 over the exact bytes of the .cgx file.
# That is what Ext.verifyDetached() checks against app/src/main/assets/store_pub.der.
set -e
key=${1:?store private key, EC P-256 pem}
dist=${2:-extensions/dist}
[ -f "$key" ] || { echo "no such key: $key"; exit 1; }
ls "$dist"/*.cgx >/dev/null 2>&1 || { echo "no .cgx in $dist - run extensions/build.sh first"; exit 1; }
for f in "$dist"/*.cgx; do
  openssl dgst -sha256 -sign "$key" -out "$f.sig" "$f"
  echo "signed $f -> $f.sig ($(wc -c < "$f.sig") bytes)"
done
