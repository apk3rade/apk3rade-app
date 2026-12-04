#!/bin/sh
# Builds and signs the YouTube rules pack.
# Usage: tools/sign-rules.sh <pack.json> <store_private.pem> <version> <YYYY-MM-DD> [outdir]
set -e
pack=${1:?pack json path}
key=${2:?store private key, EC P-256 pem}
ver=${3:?version integer}
date=${4:?updated date YYYY-MM-DD}
out=${5:-rules-out}
mkdir -p "$out"
name=yt.css   # the app expects this exact file name in the manifest
sha=$(sha256sum "$pack" | cut -d' ' -f1)
bytes=$(wc -c < "$pack")
printf '{"version":%s,"updated":"%s","files":{"%s":{"sha256":"%s","bytes":%s}}}\n' "$ver" "$date" "$name" "$sha" "$bytes" > "$out/manifest.css"
openssl dgst -sha256 -sign "$key" -out "$out/manifest.der" "$out/manifest.css"
base64 -w0 "$out/manifest.der" > "$out/manifest-sig.css"
cp "$pack" "$out/$name"
echo "wrote $out/manifest.css $out/manifest-sig.css $out/$name"
