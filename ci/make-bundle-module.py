#!/usr/bin/env python3
"""Turn a proto-format APK (aapt2 convert output) into a bundletool module zip.

aapt2 --output-format proto yields AndroidManifest.xml, resources.pb, res/ and the
dex files at the APK root. bundletool wants a module layout, so remap:
  AndroidManifest.xml -> manifest/AndroidManifest.xml
  classes*.dex        -> dex/classes*.dex
  res/, resources.pb, assets/ kept
  lib/ -> native/
  other root files -> root/
META-INF/ (signatures) is dropped because the bundle is signed separately.
"""
import sys
import zipfile

src, out = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(src) as s, zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as o:
    for info in s.infolist():
        n = info.filename
        if n.endswith("/") or n.startswith("META-INF/"):
            continue
        if n == "AndroidManifest.xml":
            t = "manifest/AndroidManifest.xml"
        elif n in ("classes.dex", "classes2.dex"):
            t = "dex/" + n
        elif n.startswith("res/") or n == "resources.pb" or n.startswith("assets/"):
            t = n
        elif n.startswith("lib/"):
            t = "native/" + n[4:]
        else:
            t = "root/" + n
        o.writestr(t, s.read(n))
print("module zip written:", out)
