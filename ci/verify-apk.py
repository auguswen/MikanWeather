#!/usr/bin/env python3
"""Fail-closed structural verification of the packaged release APK.

Checks the zip CRC stream, presence of both dex files, that the motion adapter
actually landed in classes2.dex, and that every generated frame family is
complete. Only verifies packaging; launcher playback still needs a device.
"""
import sys
import os
import zipfile

apk = sys.argv[1]
with zipfile.ZipFile(apk) as z:
    assert z.testzip() is None, "zip CRC error"
    names = z.namelist()
    for req in ("classes.dex", "classes2.dex"):
        assert req in names, "missing " + req
    assert b"WidgetMotion" in z.read("classes2.dex"), "motion classes missing from classes2.dex"
    for prefix, want in (("mc_", 7 * 19 * 16), ("mw_", 16 * 16), ("ms_", 24 * 16), ("pf_", 4 * 8), ("pm_", 4 * 8)):
        got = sum(1 for n in names if n.rsplit("/", 1)[-1].startswith(prefix))
        assert got == want, "%s frame count %d != %d" % (prefix, got, want)
    bg = [n.rsplit("/", 1)[-1] for n in names if n.rsplit("/", 1)[-1].startswith("bg_")]
    assert len(bg) in (0, 20), "unexpected bg_ count %d" % len(bg)
    for s in range(4):
        for m in range(5):
            if bg:
                assert ("bg_%d_%d.png" % (s, m)) in bg, "missing bg_%d_%d" % (s, m)
    # Strict art gate is separate from intermediate engineering builds.
    terms = {n.rsplit("/", 1)[-1] for n in names if n.rsplit("/", 1)[-1].startswith("bt_")}
    expected_terms = {"bt_%d_%d.png" % (t, l) for t in range(24) for l in range(5)}
    if terms:
        assert terms <= expected_terms, "unexpected solar-term art names"
    if os.environ.get("MIKAN_REQUIRE_FINAL_ART") == "1":
        assert len(bg) == 20, "final seasonal art incomplete"
        assert terms == expected_terms, "final solar-term art incomplete"
        cats = {n.rsplit("/", 1)[-1] for n in names if n.rsplit("/", 1)[-1].startswith("ac_")}
        required_cats = {"ac_%d_%d_%d.png" % (c, a, f) for c in range(7) for a in range(19) for f in range(16)}
        assert cats >= required_cats, "final replacement cat animation incomplete"
        print("Final art resource names verified; visual quality still requires human review")
    print("Solar-term art plates packaged: %d/120" % len(terms))
print("zip OK; classes.dex + classes2.dex(WidgetMotion); mc_/mw_/ms_/pf_/pm_ frame counts verified; bg_=%d" % len(bg))
