"""Build the launcher icon from the lead cat's portrait."""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter


def rounded_mask(size, radius):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size - 1, size - 1], radius=radius, fill=255)
    return m


def main(sprite_path, out_path, size=512):
    cat = Image.open(sprite_path).convert("RGBA")
    a = np.asarray(cat)[..., 3]
    ys, xs = np.where(a > 20)
    x0, y0, x1, y1 = xs.min(), ys.min(), xs.max(), ys.max()
    # head: top 58% of the character, centred on the horizontal mass
    head_h = int((y1 - y0) * 0.58)
    cx = (x0 + x1) // 2
    half = int(head_h * 0.62)
    head = cat.crop((cx - half, y0, cx + half, y0 + head_h))

    bg = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(bg)
    top, bottom = (255, 214, 150), (242, 146, 66)
    for y in range(size):
        t = y / (size - 1)
        d.line([(0, y), (size, y)],
               fill=tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)) + (255,))
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([size * 0.06, -size * 0.2, size * 0.94, size * 0.7], fill=(255, 255, 255, 70))
    bg = Image.alpha_composite(bg, glow.filter(ImageFilter.GaussianBlur(size * 0.08)))

    scale = (size * 0.86) / head.height
    head = head.resize((int(head.width * scale), int(head.height * scale)), Image.LANCZOS)
    bg.alpha_composite(head, ((size - head.width) // 2, int(size * 0.1)))

    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(bg, (0, 0), rounded_mask(size, int(size * 0.235)))
    out.save(out_path)
    print("icon", out_path, out.size)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
