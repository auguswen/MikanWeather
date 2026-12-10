"""Render the launcher widget preview from the real art set."""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

W = 720
K = W / 250.0            # 250dp of widget width -> 720px
H = int(round(120 * K))  # 120dp tall
RADIUS = int(19 * K)

FONT_BOLD = r"C:\Windows\Fonts\msjhbd.ttc"
FONT_REG = r"C:\Windows\Fonts\msjh.ttc"


def font(path, dp):
    return ImageFont.truetype(path, int(round(dp * K)))


def cover(img, w, h):
    s = max(w / img.width, h / img.height)
    img = img.resize((max(1, int(img.width * s + 0.5)), max(1, int(img.height * s + 0.5))),
                     Image.LANCZOS)
    left = (img.width - w) // 2
    top = (img.height - h) // 2
    return img.crop((left, top, left + w, top + h))


def shade_layer(w, h):
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for x in range(w):
        t = x / max(1, w - 1)
        if t < 0.5:
            u = t / 0.5
            col = tuple(int(a + (b - a) * u) for a, b in zip((173, 18, 47, 64), (81, 18, 46, 55)))
        else:
            u = (t - 0.5) / 0.5
            col = tuple(int(a + (b - a) * u) for a, b in zip((81, 18, 46, 55), (9, 23, 39, 49)))
        d.line([(x, 0), (x, h)], fill=col)
    return layer


def text_with_shadow(draw, xy, text, fnt, fill=(255, 255, 255, 255), shadow=(0, 0, 0, 110)):
    x, y = xy
    draw.text((x, y + max(1, int(K * 0.7))), text, font=fnt, fill=shadow)
    draw.text((x, y), text, font=fnt, fill=fill)


def main(art_dir, out_path):
    scene = Image.open(os.path.join(art_dir, "scenes", "scene_spring.png")).convert("RGB")
    base = cover(scene, W, H).convert("RGBA")

    for name, mode in [("wash_clear", "RGBA"), ("light_day", "RGBA")]:
        layer = Image.open(os.path.join(art_dir, "overlays", name + ".png")).convert("RGBA")
        base = Image.alpha_composite(base, layer.resize((W, H), Image.LANCZOS))
    base = Image.alpha_composite(base, shade_layer(W, H))

    draw = ImageDraw.Draw(base)
    left = int(13 * K)
    text_with_shadow(draw, (left, int(3 * K)), "台北市 ▼", font(FONT_BOLD, 12))
    text_with_shadow(draw, (left, int(15 * K)), "24°C", font(FONT_BOLD, 31))
    text_with_shadow(draw, (left, int(46 * K)), "晴時多雲", font(FONT_REG, 12))
    draw.text((left, int(58 * K)), "高 27°    低 19°", font=font(FONT_REG, 10),
              fill=(243, 250, 255, 255))

    # cat on the right half
    cat = Image.open(os.path.join(art_dir, "cats", "mon_mikan_idle.png")).convert("RGBA")
    area_w = W // 2 - int(5 * K)
    area_h = H - int(24 * K) - int(1 * K)
    scale = min(area_w / cat.width, area_h / cat.height)
    cat = cat.resize((int(cat.width * scale), int(cat.height * scale)), Image.LANCZOS)
    base.alpha_composite(cat, (W - cat.width - int(6 * K), H - int(20 * K) - cat.height))

    # solar term chip
    chip_font = font(FONT_REG, 9)
    label = "立春"
    tw = draw.textlength(label, font=chip_font)
    badge = int(15 * K)
    cw = int(4 * K) + badge + int(3 * K) + int(tw) + int(7 * K)
    ch = int(19 * K)
    cx, cy = W - int(6 * K) - cw, int(6 * K)
    draw.rounded_rectangle([cx, cy, cx + cw, cy + ch], radius=ch // 2,
                           fill=(255, 249, 233, 232))
    emblem = Image.open(os.path.join(art_dir, "solar", "solar_lichun.png")).convert("RGBA")
    emblem = emblem.resize((badge, badge), Image.LANCZOS)
    base.alpha_composite(emblem, (cx + int(4 * K), cy + (ch - badge) // 2))
    draw.text((cx + int(4 * K) + badge + int(3 * K), cy + (ch - int(9 * K)) // 2 - int(1 * K)),
              label, font=chip_font, fill=(75, 90, 67, 255))

    # bottom strip
    bar_y = H - int(20 * K)
    strip = Image.new("RGBA", (W, H - bar_y), (255, 255, 255, 230))
    base.alpha_composite(strip, (0, bar_y))
    draw = ImageDraw.Draw(base)
    small = font(FONT_REG, 9)
    draw.text((int(11 * K), bar_y + int(4 * K)), "Open-Meteo · 14:20", font=small,
              fill=(91, 106, 92, 255))
    hint = "再 3 天 · 雨水"
    draw.text((W - int(9 * K) - draw.textlength(hint, font=small), bar_y + int(4 * K)),
              hint, font=small, fill=(63, 102, 74, 255))

    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, W - 1, H - 1], radius=RADIUS, fill=255)
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    out.paste(base, (0, 0), mask)
    out.convert("RGB").save(out_path, "WEBP", quality=92, method=6)
    print("preview", out.size, os.path.getsize(out_path) // 1024, "KB")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
