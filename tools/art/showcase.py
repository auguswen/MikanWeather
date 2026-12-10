"""Render several widget states straight from the shipped res/ assets."""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

RES = r"D:\AI\MikanWeather\android\app\src\main\res\drawable-nodpi"
W = 720
K = W / 250.0
H = int(round(120 * K))
RADIUS = int(19 * K)
FB = r"C:\Windows\Fonts\msjhbd.ttc"
FR = r"C:\Windows\Fonts\msjh.ttc"


def f(path, dp):
    return ImageFont.truetype(path, int(round(dp * K)))


def load(name):
    return Image.open(os.path.join(RES, name)).convert("RGBA")


def cover(img, w, h):
    s = max(w / img.width, h / img.height)
    img = img.resize((max(1, int(img.width * s)), max(1, int(img.height * s))), Image.LANCZOS)
    return img.crop(((img.width - w) // 2, (img.height - h) // 2,
                     (img.width - w) // 2 + w, (img.height - h) // 2 + h))


def shade(w, h):
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    a = (173, 18, 47, 64)
    b = (81, 18, 46, 55)
    c = (9, 23, 39, 49)
    for x in range(w):
        t = x / max(1, w - 1)
        col = ([int(p + (q - p) * (t / 0.5)) for p, q in zip(a, b)] if t < 0.5
               else [int(p + (q - p) * ((t - 0.5) / 0.5)) for p, q in zip(b, c)])
        d.line([(x, 0), (x, h)], fill=tuple(col))
    return layer


def shadow_text(d, xy, s, fnt, fill=(255, 255, 255, 255)):
    d.text((xy[0], xy[1] + max(1, int(K * 0.7))), s, font=fnt, fill=(0, 0, 0, 110))
    d.text(xy, s, font=fnt, fill=fill)


def render(cfg):
    base = cover(load(f"scene_{cfg['season']}.webp"), W, H)
    base = Image.alpha_composite(base, load(f"wash_{cfg['wash']}.webp").resize((W, H), Image.LANCZOS))
    base = Image.alpha_composite(base, load(f"light_{cfg['light']}.webp").resize((W, H), Image.LANCZOS))
    if cfg.get("particle"):
        base = Image.alpha_composite(
            base, load(cfg["particle"] + ".webp").resize((W, H), Image.LANCZOS))
    base = Image.alpha_composite(base, shade(W, H))

    d = ImageDraw.Draw(base)
    left = int(13 * K)
    shadow_text(d, (left, int(3 * K)), cfg["city"], f(FB, 12))
    shadow_text(d, (left, int(15 * K)), cfg["temp"], f(FB, 31))
    shadow_text(d, (left, int(46 * K)), cfg["cond"], f(FR, 12))
    d.text((left, int(58 * K)), cfg["range"], font=f(FR, 10), fill=(243, 250, 255, 255))

    cat = load(f"cat_{cfg['cat']}_idle.webp")
    area_w, area_h = W // 2 - int(5 * K), H - int(24 * K) - int(1 * K)
    s = min(area_w / cat.width, area_h / cat.height)
    cat = cat.resize((int(cat.width * s), int(cat.height * s)), Image.LANCZOS)
    base.alpha_composite(cat, (W - cat.width - int(6 * K), H - int(20 * K) - cat.height))

    chip_font = f(FR, 9)
    label = cfg["term"]
    tw = int(d.textlength(label, font=chip_font))
    badge = int(16 * K)
    cw = int(4 * K) + badge + int(3 * K) + tw + int(7 * K)
    ch = int(19 * K)
    cx, cy = W - int(6 * K) - cw, int(6 * K)
    d.rounded_rectangle([cx, cy, cx + cw, cy + ch], radius=ch // 2, fill=(255, 249, 233, 232))
    emblem = load(f"solar_{cfg['solar']}.webp").resize((badge, badge), Image.LANCZOS)
    base.alpha_composite(emblem, (cx + int(4 * K), cy + (ch - badge) // 2))
    d.text((cx + int(4 * K) + badge + int(3 * K), cy + (ch - int(9 * K)) // 2 - int(1 * K)),
           label, font=chip_font, fill=(75, 90, 67, 255))

    bar_y = H - int(20 * K)
    base.alpha_composite(Image.new("RGBA", (W, H - bar_y), (255, 255, 255, 230)), (0, bar_y))
    d = ImageDraw.Draw(base)
    small = f(FR, 9)
    d.text((int(11 * K), bar_y + int(4 * K)), cfg["stamp"], font=small, fill=(91, 106, 92, 255))
    hint = cfg["hint"]
    d.text((W - int(9 * K) - d.textlength(hint, font=small), bar_y + int(4 * K)), hint,
           font=small, fill=(63, 102, 74, 255))

    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, W - 1, H - 1], radius=RADIUS, fill=255)
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    out.paste(base, (0, 0), mask)
    return out


STATES = [
    dict(season="spring", wash="clear", light="day", particle=None, cat="mon_mikan",
         solar="lichun", term="立春", city="台北市 ▼", temp="24°C", cond="晴時多雲",
         range="高 27°    低 19°", stamp="Open-Meteo · 14:20", hint="再 14 天 · 雨水"),
    dict(season="summer", wash="rain", light="night", particle="rain_a1", cat="sun_chubby",
         solar="xiazhi", term="夏至", city="台南市 ▼", temp="27°C", cond="小雨",
         range="高 31°    低 26°", stamp="快取 · MET Norway · 23:10", hint="再 5 天 · 小暑"),
    dict(season="autumn", wash="cloud", light="dusk", particle=None, cat="wed_silver",
         solar="qiufen", term="秋分", city="新竹市 ▼", temp="21°C", cond="多雲",
         range="高 24°    低 18°", stamp="Open-Meteo · 17:42", hint="再 8 天 · 寒露"),
    dict(season="winter", wash="fog", light="dawn", particle="fog_a0", cat="tue_yuki",
         solar="xiaohan", term="小寒", city="宜蘭市 ▼", temp="14°C", cond="有霧",
         range="高 17°    低 12°", stamp="Open-Meteo · 06:25", hint="再 6 天 · 大寒"),
    dict(season="spring", wash="storm", light="deep", particle="storm_a2", cat="thu_kuro",
         solar="yushui", term="雨水", city="高雄市 ▼", temp="23°C", cond="雷陣雨",
         range="高 26°    低 21°", stamp="Open-Meteo · 02:05", hint="今日 · 雨水"),
    dict(season="winter", wash="snow", light="day", particle="snow_a0", cat="fri_hana",
         solar="daxue", term="大雪", city="合歡山 ▼", temp="1°C", cond="降雪",
         range="高 3°    低 -2°", stamp="Open-Meteo · 11:08", hint="再 2 天 · 冬至"),
]


def main(out):
    cols = 2
    rows = (len(STATES) + cols - 1) // cols
    pad = 18
    sheet = Image.new("RGB", (cols * W + (cols + 1) * pad, rows * H + (rows + 1) * pad),
                      (22, 26, 32))
    for i, st in enumerate(STATES):
        img = render(st)
        x = pad + (i % cols) * (W + pad)
        y = pad + (i // cols) * (H + pad)
        sheet.paste(img, (x, y), img)
    sheet.save(out)
    print("showcase", sheet.size)


if __name__ == "__main__":
    main(sys.argv[1])
