"""Deterministic gradient, wash and particle overlays for the MikanWeather widget."""
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage

W, H = 1024, 512
OUT = None


def save(arr, name):
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
    img.save(os.path.join(OUT, name + ".png"), optimize=True)
    return img


def empty():
    return np.zeros((H, W, 4), np.float32)


def vgrad(top, bottom, w=W, h=H):
    top = np.asarray(top, np.float32)
    bottom = np.asarray(bottom, np.float32)
    t = np.linspace(0, 1, h, dtype=np.float32)[:, None, None]
    return (top[None, None, :] * (1 - t) + bottom[None, None, :] * t
            + np.zeros((h, w, 4), np.float32))


def hgrad(left, right, w=W, h=H):
    left = np.asarray(left, np.float32)
    right = np.asarray(right, np.float32)
    t = np.linspace(0, 1, w, dtype=np.float32)[None, :, None]
    return (left[None, None, :] * (1 - t) + right[None, None, :] * t
            + np.zeros((h, w, 4), np.float32))


def radial_glow(cx, cy, r, color, w=W, h=H, power=2.0):
    color = np.asarray(color, np.float32)
    yy, xx = np.mgrid[0:h, 0:w]
    d = np.sqrt(((xx - cx) / r) ** 2 + ((yy - cy) / r) ** 2)
    a = np.clip(1 - d, 0, 1) ** power
    out = np.zeros((h, w, 4), np.float32)
    out[..., 0] = color[0]
    out[..., 1] = color[1]
    out[..., 2] = color[2]
    out[..., 3] = color[3] * a
    return out


def blend(*layers):
    out = np.zeros((H, W, 4), np.float32)
    for l in layers:
        la = l[..., 3:4] / 255.0
        out[..., :3] = l[..., :3] * la + out[..., :3] * (1 - la)
        out[..., 3:4] = l[..., 3:4] + out[..., 3:4] * (1 - la)
    return out


def lighting():
    # dawn: cool top, warm apricot near the horizon line
    save(blend(vgrad([255, 176, 152, 58], [255, 240, 218, 6]),
               radial_glow(W * 0.72, H * 0.92, W * 0.6, [255, 208, 158, 82])), "light_dawn")
    # day: faint sun bloom top-right only
    save(blend(radial_glow(W * 0.86, H * 0.04, W * 0.68, [255, 252, 244, 40], power=2.6),
               vgrad([255, 255, 255, 6], [26, 38, 56, 18])), "light_day")
    # dusk: amber from the right, plum shadows low left
    save(blend(hgrad([30, 24, 46, 34], [255, 168, 96, 96]),
               radial_glow(W * 0.95, H * 0.55, W * 0.75, [255, 190, 120, 88]),
               vgrad([0, 0, 0, 0], [46, 26, 40, 40])), "light_dusk")
    # night: deep blue, heavier at the bottom
    save(blend(vgrad([18, 30, 62, 74], [8, 14, 34, 122]),
               radial_glow(W * 0.78, H * 0.12, W * 0.45, [120, 150, 210, 46])), "light_night")
    # late night: near-monochrome indigo
    save(blend(vgrad([10, 12, 30, 120], [4, 6, 18, 168]),
               radial_glow(W * 0.8, H * 0.1, W * 0.5, [90, 110, 170, 40])), "light_deep")


def washes():
    save(empty(), "wash_clear")
    save(hgrad([150, 172, 196, 26], [150, 172, 196, 12]), "wash_thin")
    save(blend(vgrad([96, 106, 124, 62], [120, 130, 146, 40]),
               radial_glow(W * 0.5, H * 0.2, W * 0.9, [70, 78, 92, 40])), "wash_cloud")
    save(blend(vgrad([44, 58, 78, 92], [30, 42, 60, 66]),
               radial_glow(W * 0.5, H * 1.1, W * 0.8, [24, 34, 50, 44])), "wash_rain")
    save(blend(vgrad([18, 24, 40, 132], [12, 18, 30, 104])), "wash_storm")
    save(blend(vgrad([226, 238, 250, 54], [208, 224, 242, 30])), "wash_snow")
    save(blend(vgrad([246, 248, 250, 118], [232, 238, 244, 86])), "wash_fog")


def rain_frames(prefix, count=3, streak=210, alpha=(38, 118), length=(46, 150), width=1.5):
    rng = np.random.default_rng(7)
    for f in range(count):
        canvas = Image.new("RGBA", (W * 2, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(canvas)
        for _ in range(streak):
            x = rng.integers(0, W * 2)
            y = rng.integers(-H, H)
            ln = int(rng.integers(*length))
            a = int(rng.integers(*alpha))
            d.line([(x, y), (x - ln * 0.18, y + ln)],
                   fill=(212, 228, 244, a), width=int(max(1, rng.integers(1, 3))))
        canvas = canvas.filter(ImageFilter.GaussianBlur(0.6))
        off = (f * (W * 2 // count)) % W
        crop = canvas.crop((off, 0, off + W, H))
        crop.save(os.path.join(OUT, f"{prefix}_a{f}.png"), optimize=True)


def snow_frames(prefix, count=3, flakes=300):
    rng = np.random.default_rng(11)
    for f in range(count):
        canvas = Image.new("RGBA", (W * 2, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(canvas)
        for _ in range(flakes):
            x = int(rng.integers(0, W * 2))
            y = int(rng.integers(0, H))
            r = float(rng.choice([1.2, 1.8, 2.4, 3.2, 4.6], p=[0.34, 0.28, 0.2, 0.12, 0.06]))
            a = int(rng.integers(120, 225))
            d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 255, a))
        canvas = canvas.filter(ImageFilter.GaussianBlur(0.5))
        off = (f * (W * 2 // count)) % W
        canvas.crop((off, 0, off + W, H)).save(
            os.path.join(OUT, f"{prefix}_a{f}.png"), optimize=True)


def fog_frames():
    rng = np.random.default_rng(23)
    base = ndimage.gaussian_filter(rng.random((H // 8, W // 8)), sigma=2.0, mode="wrap")
    base = (base - base.min()) / (base.max() - base.min())
    big = np.asarray(Image.fromarray((base * 255).astype(np.uint8)).resize(
        (W * 2, H), Image.BICUBIC), np.float32) / 255.0
    for f in range(2):
        off = f * (W // 2)
        band = big[:, off:off + W]
        alpha = np.clip(((band - 0.44) * 150), 0, 66)
        arr = np.zeros((H, W, 4), np.float32)
        arr[..., :3] = [248, 250, 252]
        arr[..., 3] = alpha
        arr = ndimage.gaussian_filter(arr, sigma=(3, 3, 0))
        save(arr, f"fog_a{f}")


def main(out_dir):
    global OUT
    OUT = out_dir
    os.makedirs(OUT, exist_ok=True)
    lighting()
    washes()
    rain_frames("rain")
    rain_frames("storm", streak=420, alpha=(52, 150), length=(60, 190))
    snow_frames("snow")
    fog_frames()
    print("overlays written:", len(os.listdir(OUT)))


if __name__ == "__main__":
    import sys
    main(sys.argv[1])
