"""Convert generated art into Android resources and emit CatArt.java."""
import os
import sys

from PIL import Image

ART = r"D:\AI\MikanWeather\art"
RES = r"D:\AI\MikanWeather\android\app\src\main\res\drawable-nodpi"
JAVA = r"D:\AI\MikanWeather\android\app\src\main\java\tw\mikan\weather"

CATS = ["mon_mikan", "tue_yuki", "wed_silver", "thu_kuro", "fri_hana", "sat_pudding", "sun_chubby"]
POSES = ["idle", "breathe", "blink", "sleep", "stretch"]
SCENES = ["spring", "summer", "autumn", "winter"]

OBSOLETE = ["cat.webp", "cat_breathe.webp", "meadow.webp", "night.webp", "overcast.webp",
            "spring.webp", "summer.webp", "autumn.webp", "rain.webp", "snow.webp"]


def webp(src, dst, size=None, quality=90, lossless=False):
    img = Image.open(src)
    if size and img.size != size:
        img = img.resize(size, Image.LANCZOS)
    if img.mode not in ("RGB", "RGBA"):
        img = img.convert("RGBA" if "A" in img.getbands() else "RGB")
    img.save(dst, "WEBP", quality=quality, method=6, lossless=lossless)
    return os.path.getsize(dst)


def cats():
    made, total = [], 0
    for cid in CATS:
        for pose in POSES:
            src = os.path.join(ART, "cats", f"{cid}_{pose}.png")
            if not os.path.exists(src):
                raise SystemExit(f"missing sprite: {src}")
            dst = os.path.join(RES, f"cat_{cid}_{pose}.webp")
            total += webp(src, dst, (384, 384), 90)
            made.append(dst)
    return made, total


def scenes():
    made, total = [], 0
    for sid in SCENES:
        src = os.path.join(ART, "scenes", f"scene_{sid}.png")
        if not os.path.exists(src):
            raise SystemExit(f"missing scene: {src}")
        dst = os.path.join(RES, f"scene_{sid}.webp")
        total += webp(src, dst, (768, 384), 86)
        made.append(dst)
    return made, total


def overlays(src_dir):
    """Gradients are smooth, so they ship small; particle layers keep detail."""
    made, total = [], 0
    for name in sorted(os.listdir(src_dir)):
        if not name.endswith(".png"):
            continue
        dst = os.path.join(RES, name.replace(".png", ".webp"))
        if name.startswith("light_") or name.startswith("wash_"):
            total += webp(os.path.join(src_dir, name), dst, (256, 128), 92)
        else:
            total += webp(os.path.join(src_dir, name), dst, (512, 256), 92)
        made.append(dst)
    return made, total


def solar():
    made, total = [], 0
    src_dir = os.path.join(ART, "solar")
    for name in sorted(os.listdir(src_dir)):
        if not name.endswith(".png"):
            continue
        dst = os.path.join(RES, name.replace(".png", ".webp"))
        total += webp(os.path.join(src_dir, name), dst, (256, 256), 90)
        made.append(dst)
    return made, total


def cat_art_java():
    lines = [
        "package tw.mikan.weather;",
        "",
        "/**",
        " * Generated from art/cats by tools/prepare_assets.py. Do not edit by hand;",
        " * every row is one cat and every column is one pose.",
        " */",
        "final class CatArt {",
        "    static final int ROWS = %d;" % len(CATS),
        "",
        "    private static final int[][] POSE = {",
    ]
    for cid in CATS:
        row = ", ".join(f"R.drawable.cat_{cid}_{p}" for p in POSES)
        lines.append(f"            {{{row}}},")
    lines += [
        "    };",
        "",
        "    private CatArt() {",
        "    }",
        "",
        "    static int[] loop(int cat, boolean happy) {",
        "        int row = Math.floorMod(cat, ROWS);",
        "        int[] order = CatRoster.LOOP;",
        "        int[] out = new int[order.length];",
        "        for (int i = 0; i < order.length; i++) {",
        "            out[i] = POSE[row][happy ? CatRoster.BLINK : order[i]];",
        "        }",
        "        return out;",
        "    }",
        "",
        "    static int frame(int cat, int pose) {",
        "        return POSE[Math.floorMod(cat, ROWS)][Math.floorMod(pose, %d)];" % len(POSES),
        "    }",
        "}",
        "",
    ]
    dst = os.path.join(JAVA, "CatArt.java")
    with open(dst, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines))
    return dst


if __name__ == "__main__":
    overlays_dir = sys.argv[1]
    written = 0
    for label, fn in [("cats", cats), ("scenes", scenes),
                      ("overlays", lambda: overlays(overlays_dir)), ("solar", solar)]:
        made, total = fn()
        written += total
        print(f"{label}: {len(made)} files, {total / 1024:.0f} KB")
    for name in OBSOLETE:
        path = os.path.join(RES, name)
        if os.path.exists(path):
            os.remove(path)
            print("removed", name)
    print("CatArt.java ->", cat_art_java())
    print(f"total {written / 1024 / 1024:.2f} MB")
