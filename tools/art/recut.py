"""Re-cut the raw 1024 renders into aligned 512 sprites without touching the GPU.

Fixes three things the first pass could not:
  * a fixed per-character scale so animation frames do not pop,
  * solid alpha for pale fur that the matte only half kept,
  * colour de-spill against the actual stage background.
"""
import glob
import os

import numpy as np
from PIL import Image, ImageFilter
from rembg import new_session, remove

ART = r"D:\AI\MikanWeather\art"
RAW = os.path.join(ART, "raw")
DST = os.path.join(ART, "cats")

CATS = ["mon_mikan", "tue_yuki", "wed_silver", "thu_kuro", "fri_hana", "sat_pudding", "sun_chubby"]
POSES = ["idle", "breathe", "blink", "sleep", "stretch"]

SIZE = 512
BOX_H = 430
BOTTOM = SIZE - 6

_SESSIONS = {}
MODELS = ("u2net", "isnet-anime")


def session(model):
    if model not in _SESSIONS:
        _SESSIONS[model] = new_session(model)
    return _SESSIONS[model]


def find_raw(cid, pose):
    hits = glob.glob(os.path.join(RAW, f"*cat_{cid}_{pose}*_.png"))
    if not hits:
        raise SystemExit(f"no raw for {cid} {pose}")
    return max(hits, key=os.path.getmtime)


def stage_colour(img):
    a = np.asarray(img, np.float32)
    k = 24
    patches = [a[:k, :k], a[:k, -k:], a[-k:, :k], a[-k:, -k:]]
    px = np.concatenate([p.reshape(-1, 3) for p in patches])
    return np.median(px, axis=0)


def mask_quality(a):
    """Lower is better: penalise mattes that leak into the frame border."""
    m = a > 0.5
    border = np.concatenate([m[:3, :].ravel(), m[-3:, :].ravel(),
                             m[:, :3].ravel(), m[:, -3:].ravel()])
    leak = float(border.mean())
    area = float(m.mean())
    penalty = 0.0 if 0.12 < area < 0.66 else 0.6
    return leak * 6.0 + penalty - min(area, 0.5) * 0.15


def cut(path):
    img = Image.open(path).convert("RGB")
    best, best_score = None, None
    for model in MODELS:
        cand = remove(img, session=session(model), alpha_matting=False)
        score = mask_quality(np.asarray(cand)[..., 3].astype(np.float32) / 255.0)
        if best_score is None or score < best_score - 0.02:
            best, best_score = cand, score
    rgba = best
    arr = np.asarray(rgba).astype(np.float32) / 255.0
    rgb, a = arr[..., :3], arr[..., 3]

    # solidify half-transparent fur, then soften the hard step back a little
    a = np.clip((a - 0.16) / 0.66, 0.0, 1.0)
    alpha_img = Image.fromarray((a * 255).astype(np.uint8), "L").filter(
        ImageFilter.GaussianBlur(0.7))
    a = np.asarray(alpha_img).astype(np.float32) / 255.0

    bg = stage_colour(img) / 255.0
    safe = np.maximum(a[..., None], 0.08)
    fixed = np.clip((rgb - (1.0 - a[..., None]) * bg.reshape(1, 1, 3)) / safe, 0.0, 1.0)
    edge = (a > 0.0) & (a < 0.985)
    rgb = np.where(edge[..., None], fixed, rgb)

    out = np.concatenate([rgb, a[..., None]], axis=-1)
    return Image.fromarray((np.clip(out, 0, 1) * 255).round().astype(np.uint8), "RGBA")


def bbox(img):
    a = np.asarray(img)[..., 3]
    ys, xs = np.where(a > 20)
    if len(xs) == 0:
        raise SystemExit("empty alpha")
    return int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1


def place(img, scale, cx, bottom):
    """Scale the whole render by a fixed factor, then re-anchor it."""
    x0, y0, x1, y1 = bbox(img)
    w = max(1, int(round(img.width * scale)))
    h = max(1, int(round(img.height * scale)))
    scaled = img.resize((w, h), Image.LANCZOS)
    ox = int(round(SIZE / 2 - cx * scale))
    oy = int(round(BOTTOM - bottom * scale))
    canvas = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    canvas.paste(scaled, (ox, oy), scaled)
    return canvas


def frame_scale(img):
    """Equal height across a character's frames, clamped by width."""
    x0, y0, x1, y1 = bbox(img)
    s = BOX_H / (y1 - y0)
    if (x1 - x0) * s > SIZE * 0.94:
        s = SIZE * 0.94 / (x1 - x0)
    return s


def main():
    os.makedirs(DST, exist_ok=True)
    for cid in CATS:
        base = cut(find_raw(cid, "idle"))
        x0, y0, x1, y1 = bbox(base)
        scale = frame_scale(base)
        place(base, scale, (x0 + x1) / 2, y1).save(os.path.join(DST, f"{cid}_idle.png"))
        for pose in POSES[1:]:
            img = cut(find_raw(cid, pose))
            px0, py0, px1, py1 = bbox(img)
            place(img, frame_scale(img), (px0 + px1) / 2, py1).save(
                os.path.join(DST, f"{cid}_{pose}.png"))
            print(f"{cid} {pose} ok", flush=True)
        print(f"== {cid} done (scale {scale:.3f})", flush=True)


if __name__ == "__main__":
    main()
