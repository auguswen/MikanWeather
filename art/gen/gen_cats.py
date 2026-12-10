"""Parametric 2D cartoon cat renderer for MikanWeather (v2).

Chibi proportions: oversized head, compact body, thick ink outline, cel shading.
All seven characters share the rig but keep independent fur, face, tail,
accessory and body parameters. Animation poses never detach body parts.
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

SS = 4


def mix(c1, c2, t):
    return tuple(int(round(a + (b - a) * t)) for a, b in zip(c1, c2))


def shade(color, f):
    return tuple(min(255, int(c * f)) for c in color) if f < 1 else mix(color, (255, 255, 255), f - 1)


def ell(d, box, fill, outline=None, w=0):
    if outline is None:
        d.ellipse(box, fill=fill)
    else:
        d.ellipse(box, fill=fill, outline=outline, width=w)


def rrect(d, box, r, fill, outline=None, w=0):
    if outline is None:
        d.rounded_rectangle(box, radius=r, fill=fill)
    else:
        d.rounded_rectangle(box, radius=r, fill=fill, outline=outline, width=w)


def bezier(p0, p1, p2, p3, steps=48):
    pts = []
    for i in range(steps + 1):
        t = i / steps
        x = (1 - t) ** 3 * p0[0] + 3 * (1 - t) ** 2 * t * p1[0] + 3 * (1 - t) * t ** 2 * p2[0] + t ** 3 * p3[0]
        y = (1 - t) ** 3 * p0[1] + 3 * (1 - t) ** 2 * t * p1[1] + 3 * (1 - t) * t ** 2 * p2[1] + t ** 3 * p3[1]
        pts.append((x, y))
    return pts


CHARS = [
    dict(id="mon_mikan", name="橘太郎", fur=(243, 158, 78), patch=(206, 112, 44),
         belly=(255, 247, 238), inner=(247, 172, 164), eye=(104, 176, 96),
         body=(0.98, 1.00), head=1.04, ear="pointy", tail="up", accessory="none",
         stripes=True, muzzle=True, cheek=1.0, iris=1.0),
    dict(id="tue_yuki", name="雪莉", fur=(250, 250, 253), patch=(228, 234, 242),
         belly=(255, 255, 255), inner=(250, 188, 194), eye=(104, 148, 214),
         body=(0.92, 1.06), head=1.02, ear="tuft", tail="plume", accessory="bow",
         stripes=False, muzzle=True, cheek=0.8, iris=1.05),
    dict(id="wed_silver", name="阿銀", fur=(176, 182, 194), patch=(136, 144, 160),
         belly=(240, 242, 248), inner=(238, 166, 172), eye=(230, 188, 86),
         body=(0.95, 0.98), head=1.05, ear="pointy", tail="hook", accessory="none",
         stripes=True, muzzle=True, cheek=0.6, iris=0.95),
    dict(id="thu_kuro", name="小黑", fur=(56, 58, 68), patch=(38, 40, 48),
         belly=(246, 246, 250), inner=(232, 154, 164), eye=(122, 208, 168),
         body=(0.93, 1.02), head=1.03, ear="pointy", tail="up", accessory="collar",
         stripes=False, muzzle=True, cheek=0.4, iris=1.0),
    dict(id="fri_hana", name="花花", fur=(252, 249, 244), patch=(240, 156, 104),
         belly=(255, 253, 249), inner=(248, 174, 172), eye=(130, 166, 218),
         body=(0.97, 0.98), head=1.07, ear="pointy", tail="curl", accessory="flower",
         stripes=False, muzzle=True, cheek=1.1, iris=1.0, calico=True),
    dict(id="sat_pudding", name="布丁", fur=(247, 234, 212), patch=(120, 88, 70),
         belly=(252, 247, 238), inner=(238, 172, 174), eye=(106, 146, 210),
         body=(1.00, 1.00), head=1.03, ear="pointy", tail="hook", accessory="none",
         stripes=False, muzzle=False, cheek=0.5, iris=1.0, point=True),
    dict(id="sun_chubby", name="胖胖", fur=(188, 148, 102), patch=(150, 110, 72),
         belly=(250, 240, 228), inner=(236, 168, 170), eye=(158, 126, 76),
         body=(1.22, 1.02), head=1.09, ear="round", tail="thick", accessory="none",
         stripes=True, muzzle=True, cheek=1.0, iris=0.9),
]

POSES = {
    "idle":    dict(body_dy=0, body_s=1.00, head_dy=0, head_r=0.0, eye="open", lift=0.00, stretch=0),
    "breathe": dict(body_dy=2, body_s=1.03, head_dy=-3, head_r=0.0, eye="open", lift=0.06, stretch=0),
    "blink":   dict(body_dy=1, body_s=1.02, head_dy=-2, head_r=0.0, eye="closed", lift=0.04, stretch=0),
    "sleep":   dict(body_dy=14, body_s=1.05, head_dy=10, head_r=0.10, eye="sleep", lift=-0.14, stretch=0),
    "stretch": dict(body_dy=9, body_s=1.02, head_dy=-5, head_r=-0.06, eye="open", lift=0.16, stretch=1),
}


def draw_cat(ch, pose, size=512):
    P = POSES[pose]
    W = size * SS
    img = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    ink = (46, 42, 46, 255)
    lw = max(3, int(W * 0.0105))
    cx = W * 0.5
    bw_k, bh_k = ch["body"]

    body_w = W * 0.30 * bw_k
    body_h = W * 0.255 * bh_k * P["body_s"]
    base_y = W * 0.795 + P["body_dy"] * SS * 0.55
    body_top = base_y - body_h

    # contact shadow
    sh = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    ImageDraw.Draw(sh).ellipse((cx - body_w * 0.75, base_y - W * 0.018,
                                cx + body_w * 0.75, base_y + W * 0.032), fill=(58, 48, 44, 60))
    img.alpha_composite(sh.filter(ImageFilter.GaussianBlur(W * 0.013)))
    d = ImageDraw.Draw(img)

    # ---- tail (single continuous curve from the hip) ----
    lift = P["lift"]
    kind = ch["tail"]
    tw = int(W * (0.030 if kind == "thick" else 0.021))
    hip = (cx + body_w * 0.42, base_y - body_h * 0.42)
    if kind == "up":
        tip = (cx + body_w * (0.86 + 0.10 * lift), body_top - body_h * (0.62 + 1.5 * lift))
        pts = bezier(hip, (cx + body_w * 0.98, base_y - body_h * 0.92),
                     (tip[0] - body_w * 0.02, tip[1] + body_h * 0.42), tip)
    elif kind == "plume":
        tip = (cx + body_w * (0.80 - 0.20 * lift), base_y - body_h * (0.30 + lift))
        pts = bezier(hip, (cx + body_w * 1.05, base_y - body_h * 0.55),
                     (cx + body_w * 1.00, tip[1] - body_h * 0.45), tip)
    elif kind == "hook":
        tip = (cx + body_w * 0.66, body_top - body_h * (0.30 + 1.0 * lift))
        pts = bezier(hip, (cx + body_w * 1.02, base_y - body_h * 0.72),
                     (cx + body_w * 0.98, body_top - body_h * 0.10), tip)
    elif kind == "curl":
        tip = (cx + body_w * 0.18, body_top - body_h * (0.28 + 0.9 * lift))
        pts = bezier(hip, (cx + body_w * 1.00, base_y - body_h * 0.96),
                     (cx + body_w * 0.10, body_top - body_h * 0.10), tip)
    else:  # thick
        tip = (cx + body_w * 0.62, body_top - body_h * (0.22 + 0.9 * lift))
        pts = bezier(hip, (cx + body_w * 0.92, base_y - body_h * 0.42),
                     (cx + body_w * 0.92, body_top + body_h * 0.05), tip)
    d.line(pts, fill=ink, width=tw + lw * 2, joint="curve")
    d.line(pts, fill=ch["patch"], width=tw + lw, joint="curve")
    if kind in ("plume", "thick"):
        d.line(pts[int(len(pts) * 0.45):], fill=shade(ch["fur"], 1.06),
               width=max(2, tw - lw), joint="curve")
    else:
        tip_band = pts[int(len(pts) * 0.80):]
        d.line(tip_band, fill=shade(ch["patch"], 0.86), width=tw + lw, joint="curve")

    # ---- haunches ----
    rrect(d, (cx - body_w * 0.60, base_y - body_h * 0.55, cx - body_w * 0.10, base_y + W * 0.004),
          int(body_w * 0.20), shade(ch["fur"], 0.94), ink, lw)
    rrect(d, (cx + body_w * 0.10, base_y - body_h * 0.55, cx + body_w * 0.60, base_y + W * 0.004),
          int(body_w * 0.20), shade(ch["fur"], 0.94), ink, lw)

    # ---- torso ----
    rrect(d, (cx - body_w / 2, body_top, cx + body_w / 2, base_y), int(body_w * 0.42),
          ch["fur"], ink, lw)
    # chest fur
    ell(d, (cx - body_w * 0.28, body_top + body_h * 0.08, cx + body_w * 0.28, base_y - body_h * 0.04),
        ch["belly"])
    if ch.get("stripes"):
        for i in range(3):
            yy = body_top + body_h * (0.30 + i * 0.20)
            d.arc((cx - body_w * 0.50, yy - body_h * 0.10, cx + body_w * 0.50, yy + body_h * 0.10),
                  202, 338, fill=shade(ch["patch"], 0.88), width=max(2, int(lw * 0.9)))
    if ch.get("point"):
        rrect(d, (cx - body_w * 0.52, base_y - body_h * 0.26, cx + body_w * 0.52, base_y + W * 0.002),
              int(body_w * 0.18), shade(ch["patch"], 0.96))
        d.line([(cx - body_w * 0.52, base_y - body_h * 0.26), (cx + body_w * 0.52, base_y - body_h * 0.26)],
               fill=ink, width=max(2, lw // 2))

    # ---- front paws ----
    paw_w = body_w * 0.21
    paw_h = body_h * (0.34 if not P["stretch"] else 0.20)
    for sgn, off in ((-1, 0.30), (1, 0.30)):
        px = cx + sgn * body_w * off
        rrect(d, (px - paw_w / 2, base_y - paw_h, px + paw_w / 2, base_y + W * 0.004),
              int(paw_w * 0.48), ch["fur"], ink, lw)
        # toe lines
        for k in (-1, 1):
            d.line([(px + k * paw_w * 0.16, base_y - paw_h * 0.42),
                    (px + k * paw_w * 0.16, base_y - paw_h * 0.06)], fill=ink, width=max(1, lw // 2))

    # ---- head ----
    head_w = W * 0.395 * ch["head"]
    head_h = head_w * 0.86
    hcx = cx + W * 0.006
    hcy = body_top - head_h * 0.30 + P["head_dy"] * SS * 0.55
    # collapse head into the body for sleep/stretch so the silhouette stays joined
    hcy += head_h * P["head_r"]

    def rot(px, py):
        a = P["head_r"] * 1.6
        ca, sa = math.cos(a), math.sin(a)
        dx, dy = px - hcx, py - hcy
        return (hcx + dx * ca - dy * sa, hcy + dx * sa + dy * ca)

    ear_dx = head_w * 0.36
    ear_base_y = hcy - head_h * 0.20
    ear_top_y = hcy - head_h * (0.92 if ch["ear"] != "tuft" else 1.02)
    for sgn in (-1, 1):
        bx = hcx + sgn * ear_dx
        if ch["ear"] == "round":
            ell(d, (bx - head_w * 0.175, ear_top_y + head_h * 0.10, bx + head_w * 0.175, ear_top_y + head_h * 0.46),
                ch["fur"], ink, lw)
            ell(d, (bx - head_w * 0.095, ear_top_y + head_h * 0.18, bx + head_w * 0.095, ear_top_y + head_h * 0.40),
                ch["inner"])
        else:
            a = rot(bx - head_w * 0.20, ear_base_y)
            b = rot(bx + head_w * 0.20, ear_base_y)
            c = rot(bx + sgn * head_w * 0.015, ear_top_y)
            d.polygon([a, b, c], fill=ch["fur"], outline=ink, width=lw)
            a2 = rot(bx - head_w * 0.115, ear_base_y - head_h * 0.02)
            b2 = rot(bx + head_w * 0.115, ear_base_y - head_h * 0.02)
            c2 = rot(bx + sgn * head_w * 0.010, ear_top_y + head_h * 0.20)
            d.polygon([a2, b2, c2], fill=ch["inner"])

    ell(d, (hcx - head_w / 2, hcy - head_h / 2, hcx + head_w / 2, hcy + head_h / 2), ch["fur"], ink, lw)

    # fur patterns on the head
    if ch.get("calico"):
        d.chord((hcx - head_w / 2 + lw, hcy - head_h / 2 + lw, hcx + head_w / 2 - lw, hcy + head_h / 2 - lw),
                190, 335, fill=ch["patch"])
        d.chord((hcx - head_w / 2 + lw, hcy - head_h / 2 + lw, hcx + head_w / 2 - lw, hcy + head_h / 2 - lw),
                50, 86, fill=(104, 100, 108, 255))
        ell(d, (hcx - head_w / 2, hcy - head_h / 2, hcx + head_w / 2, hcy + head_h / 2), None, ink, lw)
    if ch.get("point"):
        ell(d, (hcx - head_w * 0.32, hcy - head_h * 0.16, hcx + head_w * 0.32, hcy + head_h * 0.52),
            shade(ch["patch"], 0.94))
        ell(d, (hcx - head_w / 2, hcy - head_h / 2, hcx + head_w / 2, hcy + head_h / 2), None, ink, lw)
    if ch.get("stripes"):
        for k in (-1, 0, 1):
            d.arc((hcx - head_w * 0.26 + k * head_w * 0.02, hcy - head_h * 0.66,
                   hcx + head_w * 0.26 + k * head_w * 0.02, hcy - head_h * 0.16),
                  -118, -62, fill=shade(ch["patch"], 0.90), width=max(2, int(lw * 1.05)))

    if ch.get("muzzle"):
        ell(d, (hcx - head_w * 0.215, hcy + head_h * 0.03, hcx + head_w * 0.215, hcy + head_h * 0.36),
            ch["belly"])

    # ---- eyes ----
    eye_y = hcy - head_h * 0.02
    eye_dx = head_w * 0.205
    ew = head_w * 0.128 * ch.get("iris", 1.0)
    eh = head_h * 0.150 * ch.get("iris", 1.0)
    for sgn in (-1, 1):
        ex = hcx + sgn * eye_dx
        if P["eye"] in ("closed", "sleep"):
            d.arc((ex - ew, eye_y - eh * 0.42, ex + ew, eye_y + eh * 0.70), 18, 162,
                  fill=ink, width=max(3, int(lw * 1.6)))
        else:
            ell(d, (ex - ew, eye_y - eh, ex + ew, eye_y + eh), (253, 253, 255, 255), ink, max(2, int(lw * 0.65)))
            r = ew * 0.88
            ell(d, (ex - r, eye_y - eh * 0.88, ex + r, eye_y + eh * 0.88), ch["eye"])
            ell(d, (ex - r * 0.98, eye_y - eh * 0.88, ex + r * 0.98, eye_y + eh * 0.10),
                shade(ch["eye"], 0.84))
            ell(d, (ex - r * 0.44, eye_y - eh * 0.40, ex + r * 0.44, eye_y + eh * 0.48), (32, 30, 36, 255))
            ell(d, (ex - r * 0.42, eye_y - eh * 0.72, ex + r * 0.04, eye_y - eh * 0.22), (255, 255, 255, 240))
            ell(d, (ex + r * 0.18, eye_y + eh * 0.24, ex + r * 0.44, eye_y + eh * 0.50), (255, 255, 255, 170))

    # ---- nose / mouth ----
    ny = hcy + head_h * 0.135
    d.polygon([(hcx - head_w * 0.048, ny), (hcx + head_w * 0.048, ny), (hcx, ny + head_h * 0.058)],
              fill=ch["inner"], outline=ink, width=max(2, lw // 2))
    d.line([(hcx, ny + head_h * 0.058), (hcx, ny + head_h * 0.095)], fill=ink, width=max(2, lw // 2))
    d.arc((hcx - head_w * 0.105, ny + head_h * 0.055, hcx - head_w * 0.005, ny + head_h * 0.175),
          340, 30, fill=ink, width=max(2, lw))
    d.arc((hcx + head_w * 0.005, ny + head_h * 0.055, hcx + head_w * 0.105, ny + head_h * 0.175),
          150, 200, fill=ink, width=max(2, lw))

    # ---- blush + whiskers ----
    for sgn in (-1, 1):
        cw = head_w * 0.105 * ch.get("cheek", 1.0)
        ch_blush = Image.new("RGBA", (W, W), (0, 0, 0, 0))
        ImageDraw.Draw(ch_blush).ellipse((hcx + sgn * head_w * 0.30 - cw, hcy + head_h * 0.115 - cw * 0.55,
                                          hcx + sgn * head_w * 0.30 + cw, hcy + head_h * 0.115 + cw * 0.55),
                                         fill=(246, 158, 158, 130))
        img.alpha_composite(ch_blush.filter(ImageFilter.GaussianBlur(W * 0.004)))
    d = ImageDraw.Draw(img)
    for sgn in (-1, 1):
        for k, dy in enumerate((-0.03, 0.02, 0.07)):
            d.line([(hcx + sgn * head_w * 0.18, ny + head_h * dy),
                    (hcx + sgn * head_w * 0.56, ny + head_h * (dy - 0.045 + k * 0.035))],
                   fill=(74, 70, 74, 200), width=max(2, int(lw * 0.55)))

    # ---- accessory ----
    acc = ch.get("accessory")
    if acc == "bow":
        bx, by = hcx + head_w * 0.28, hcy - head_h * 0.46
        for sgn in (-1, 1):
            ell(d, (bx + sgn * head_w * 0.085 - head_w * 0.075, by - head_h * 0.065,
                    bx + sgn * head_w * 0.085 + head_w * 0.075, by + head_h * 0.065),
                (240, 126, 150, 255), ink, max(2, int(lw * 0.8)))
        ell(d, (bx - head_w * 0.03, by - head_h * 0.03, bx + head_w * 0.03, by + head_h * 0.03),
            (252, 176, 190, 255), ink, max(2, int(lw * 0.6)))
    elif acc == "flower":
        bx, by = hcx + head_w * 0.34, hcy - head_h * 0.38
        for i in range(5):
            a = i * 2 * math.pi / 5 - math.pi / 2
            px, py = bx + math.cos(a) * head_w * 0.058, by + math.sin(a) * head_w * 0.058
            r = head_w * 0.050
            ell(d, (px - r, py - r, px + r, py + r), (252, 206, 226, 255), (236, 168, 196, 255), max(1, lw // 2))
        r = head_w * 0.026
        ell(d, (bx - r, by - r, bx + r, by + r), (250, 212, 118, 255), ink, max(1, lw // 2))
    elif acc == "collar":
        cy2 = body_top + body_h * 0.06
        rrect(d, (hcx - head_w * 0.30, cy2 - head_h * 0.045, hcx + head_w * 0.30, cy2 + head_h * 0.045),
              int(head_h * 0.05), (198, 86, 96, 255), ink, max(2, lw))
        r = head_h * 0.055
        ell(d, (hcx - r, cy2 + head_h * 0.02, hcx + r, cy2 + head_h * 0.02 + 2 * r), (246, 208, 110, 255), ink,
            max(2, int(lw * 0.8)))

    img = img.resize((size, size), Image.LANCZOS)
    return img


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else "art/cats"
    size = int(sys.argv[2]) if len(sys.argv) > 2 else 512
    os.makedirs(out, exist_ok=True)
    for ch in CHARS:
        for pose in POSES:
            draw_cat(ch, pose, size).save(os.path.join(out, "%s_%s.png" % (ch["id"], pose)))
    print("rendered %d characters x %d poses -> %s" % (len(CHARS), len(POSES), out))


if __name__ == "__main__":
    main()
