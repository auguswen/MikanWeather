#!/usr/bin/env python3
"""Install complete scene plates only after checking all source files."""
import sys, hashlib, shutil, struct
from pathlib import Path
src, dst = map(Path, sys.argv[1:3])
names = [f"bg_{s}_{l}.png" for s in range(4) for l in range(5)]
names += [f"bt_{t}_{l}.png" for t in range(24) for l in range(5)]
seen = {}
for name in names:
    p = src / name
    if not p.is_file():
        raise SystemExit(f"Missing final scene: {name}")
    data = p.read_bytes()
    if len(data) < 33 or data[:8] != b"\x89PNG\r\n\x1a\n" or data[12:16] != b"IHDR":
        raise SystemExit(f"Invalid PNG: {name}")
    if struct.unpack(">II", data[16:24]) != (1280, 640):
        raise SystemExit(f"Wrong scene size: {name}")
    digest = hashlib.sha256(data).hexdigest()
    if digest in seen:
        raise SystemExit(f"Duplicate scene: {name} and {seen[digest]}")
    seen[digest] = name
dst.mkdir(parents=True, exist_ok=True)
for name in names:
    shutil.copyfile(src / name, dst / name)
print(f"Installed {len(names)} distinct scene plates; visual review still required")
