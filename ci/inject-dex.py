#!/usr/bin/env python3
"""Append a secondary dex to a built APK without disturbing existing entries.

System.IO.Compression's update mode rewrites entries in a way Android's strict
libziparchive (aapt2/apksigner) rejects (CRC/size mismatch), so the CI uses
Python's append mode instead. Fails closed if classes2.dex already exists.
"""
import sys
import zipfile

apk, dex = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk) as z:
    assert "classes2.dex" not in z.namelist(), "classes2.dex already present"
with zipfile.ZipFile(apk, "a", compression=zipfile.ZIP_DEFLATED) as z:
    z.write(dex, "classes2.dex")
print("injected classes2.dex")
