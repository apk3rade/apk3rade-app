"""Segment-copy APK patch generator (zip aware).

A patch is a recipe that reproduces the new file byte for byte from the base:
an ordered list of segments, each either "copy N bytes from offset O of the base"
or "write the next N bytes of the literal stream". Nothing is recompressed and no
zip structure is rebuilt, so a correct recipe cannot produce anything but the
exact new file.

Binary layout (little endian):
  'APKP'  u32 version
  from_sha256[32]  to_sha256[32]
  u64 to_size  u64 literal_size  u32 segment_count
  segment_count * { u8 kind; u64 a; u64 b }      kind 0 = copy (a = base offset), 1 = literal (a = literal offset)
  deflate(literal stream)

Manifest (--manifest OUT.json), the shape the API and the release workflow agree on:
  {
    "from_sha256": "<sha256 of the old APK>",     -> delta.from_sha256
    "to_sha256":   "<sha256 of the new APK>",     -> delta.to_sha256
    "full_size":   <bytes of the new APK>,        -> delta.full_size
    "patch_size":  <bytes of the patch>,          -> delta.patch_size
    "patch_sha256":"<sha256 of the patch file>",  -> delta.patch_sha256
    "ratio":       <patch_size / full_size>       (the app ignores anything above 0.35)
  }
  patch_url is not in the manifest: it is the https release asset URL the patch was uploaded to.

Usage: python3 genpatch.py OLD.apk NEW.apk OUT.patch [--manifest OUT.json]
"""
import sys, os, json, zlib, hashlib, struct, zipfile

MAGIC = b'APKP'
VERSION = 2


def sha256_bytes(b):
    return hashlib.sha256(b).digest()


def read_entries(path, data):
    out = []
    with zipfile.ZipFile(path) as zf:
        for zi in zf.infolist():
            hoff = zi.header_offset
            if data[hoff:hoff + 4] != b'PK\x03\x04':
                raise ValueError('bad local header at %d' % hoff)
            nlen, elen = struct.unpack('<HH', data[hoff + 26:hoff + 30])
            dstart = hoff + 30 + nlen + elen
            out.append(dict(name=zi.filename, hoff=hoff, dstart=dstart,
                            csize=zi.compress_size, end=dstart + zi.compress_size))
    out.sort(key=lambda e: e['hoff'])
    return out


def common_prefix(a, b):
    lo, hi = 0, min(len(a), len(b))
    step = 1 << 16
    while lo < hi:
        n = min(step, hi - lo)
        if a[lo:lo + n] == b[lo:lo + n]:
            lo += n
        else:
            j = 0
            while lo + j < n and a[lo + j] == b[lo + j]:
                j += 1
            return lo + j
    return lo


def common_suffix(a, b, limit):
    lo, hi = 0, min(len(a), len(b), limit)
    step = 1 << 16
    while lo < hi:
        n = min(step, hi - lo)
        if a[len(a) - lo - n:len(a) - lo] == b[len(b) - lo - n:len(b) - lo]:
            lo += n
        else:
            j = 0
            while lo + j < n and a[len(a) - lo - j - 1] == b[len(b) - lo - j - 1]:
                j += 1
            return lo + j
    return lo


def build(old_path, new_path, od, nd):
    by_name = {}
    for e in read_entries(old_path, od):
        by_name.setdefault(e['name'], e)
    segments = []
    literals = bytearray()

    def lit(a, b):
        if b > a:
            segments.append((1, len(literals), b - a))
            literals.extend(nd[a:b])

    def copy(o, ln):
        if ln > 0:
            segments.append((0, o, ln))

    pos = 0
    for e in read_entries(new_path, nd):
        if e['hoff'] > pos:
            lit(pos, e['hoff'])
        o = by_name.get(e['name'])
        if o is not None:
            a_old = od[o['hoff']:o['end']]
            a_new = nd[e['hoff']:e['end']]
            if a_old == a_new:
                copy(o['hoff'], e['end'] - e['hoff'])
            else:
                pre = common_prefix(a_old, a_new)
                suf = common_suffix(a_old, a_new, min(len(a_old), len(a_new)) - pre)
                copy(o['hoff'], pre)
                lit(e['hoff'] + pre, e['end'] - suf)
                if suf:
                    copy(o['end'] - suf, suf)
        else:
            lit(e['hoff'], e['end'])
        pos = e['end']
    if pos < len(nd):
        lit(pos, len(nd))
    return segments, bytes(literals)


def verify(segments, literals, od, nd):
    """Prove the recipe before anything is written: apply it here and compare to the new file."""
    out = bytearray()
    for kind, a, b in segments:
        if b <= 0:
            return False
        if kind == 0:
            if a + b > len(od):
                return False
            out += od[a:a + b]
        else:
            if a + b > len(literals):
                return False
            out += literals[a:a + b]
        if len(out) > len(nd):
            return False
    return bytes(out) == nd


def main():
    old_path, new_path, out_path = sys.argv[1], sys.argv[2], sys.argv[3]
    manifest_path = sys.argv[sys.argv.index('--manifest') + 1] if '--manifest' in sys.argv else None

    od = open(old_path, 'rb').read()
    nd = open(new_path, 'rb').read()
    try:
        segments, literals = build(old_path, new_path, od, nd)
    except Exception as e:
        pre = common_prefix(od, nd)
        suf = common_suffix(od, nd, min(len(od), len(nd)) - pre)
        segments = [(0, 0, pre), (1, 0, len(nd) - pre - suf)]
        literals = nd[pre:len(nd) - suf]
        sys.stderr.write('zip parse failed (%s), prefix/suffix only\n' % e)

    packed = zlib.compress(literals, 9)
    if not verify(segments, literals, od, nd):
        sys.stderr.write('recipe does not reproduce the new file byte for byte; refusing to write a patch\n')
        sys.exit(2)
    with open(out_path, 'wb') as f:
        f.write(MAGIC)
        f.write(struct.pack('<I', VERSION))
        f.write(sha256_bytes(od))
        f.write(sha256_bytes(nd))
        f.write(struct.pack('<QQI', len(nd), len(literals), len(segments)))
        for kind, a, b in segments:
            f.write(struct.pack('<BQQ', kind, a, b))
        f.write(packed)

    patch_size = os.path.getsize(out_path)
    full = len(nd)
    with open(out_path, 'rb') as f:
        ph = hashlib.sha256(f.read()).hexdigest()
    print(json.dumps({
        'old': os.path.basename(old_path), 'new': os.path.basename(new_path),
        'full_size': full, 'patch_size': patch_size,
        'percent': round(100.0 * patch_size / full, 2),
        'segments': len(segments),
        'copied_bytes': sum(b for k, a, b in segments if k == 0),
        'literal_bytes': len(literals),
        'patch_sha256': ph,
    }, indent=2))
    if manifest_path:
        json.dump({
            'from_sha256': sha256_bytes(od).hex(), 'to_sha256': sha256_bytes(nd).hex(),
            'full_size': full, 'patch_size': patch_size,
            'patch_sha256': ph, 'ratio': round(patch_size / full, 4),
        }, open(manifest_path, 'w'), indent=2)


if __name__ == '__main__':
    main()
