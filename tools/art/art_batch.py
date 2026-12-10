"""MikanWeather v2.3 art batch driver.

Generates the whole art set with a local ComfyUI server (Qwen-Image 2.1),
removes backgrounds with rembg/isnet-anime, and writes normalized sprites.

Modes: cats | scenes | solar | all
"""
import json
import os
import shutil
import sys
import time

import cw

COMFY_INPUT = r"D:\AI\ComfyUI\input"
ROOT = r"D:\AI\MikanWeather\art"
RAW = os.path.join(ROOT, "raw")

STYLE = (
    "high quality soft 3D chibi cartoon illustration, plush fluffy fur with visible fur "
    "strands, thick clean dark-brown ink outline, rich saturated colors, strong contrast, "
    "soft cel shading, gentle rim light, adorable mascot proportions with a big rounded head "
    "and a small compact body"
)
STAGE = (
    "centered on a flat solid uniform cool slate-grey studio background, no floor shadow, "
    "no props, no text, generous empty margin on all sides, the entire character inside the "
    "frame with empty space under the paws"
)

CHARS = [
    dict(
        id="mon_mikan", name="橘太郎",
        desc=(
            "an energetic young orange tabby male kitten, warm marigold-orange fur with darker "
            "ginger tabby stripes on the forehead and tail, cream-white chest and belly, huge "
            "round emerald-green eyes with bright highlights, small triangular ears with soft "
            "pink inner ear and fluffy tips, pink nose, tiny confident smile"
        ),
    ),
    dict(
        id="tue_yuki", name="雪莉",
        desc=(
            "a gentle fluffy white long-haired kitten, pure snow-white fur with faint cool grey "
            "shading, round sky-blue eyes with soft highlights, small rounded ears with pale pink "
            "inner ear, a tiny pink ribbon bow on one ear, pink nose, shy soft smile"
        ),
    ),
    dict(
        id="wed_silver", name="阿銀",
        desc=(
            "a calm chubby silver-grey British Shorthair kitten, dense silver-grey plush coat with "
            "pale cream muzzle and chest, round amber-yellow eyes, small neat ears, short thick "
            "tail, pink nose, sleepy composed expression"
        ),
    ),
    dict(
        id="thu_kuro", name="小黑",
        desc=(
            "a curious small black kitten, deep charcoal-black fur with soft blue sheen, bright "
            "mint-green eyes, thin leather collar with a small round golden bell, upright ears with "
            "dark pink inner ear, small white patch on the chest, mischievous smile"
        ),
    ),
    dict(
        id="fri_hana", name="花花",
        desc=(
            "a cheerful calico kitten, white base coat with soft orange patches on the head and back "
            "and a black patch over one ear, blue-grey eyes, a small white daisy flower tucked "
            "behind one ear, pink nose, wide happy smile"
        ),
    ),
    dict(
        id="sat_pudding", name="布丁",
        desc=(
            "a slender Siamese point kitten, pale cream body fur with darker chocolate-brown ears, "
            "face mask, paws and tail, vivid sky-blue eyes, sleek close-lying coat, pink nose, "
            "elegant aloof expression"
        ),
    ),
    dict(
        id="sun_chubby", name="胖胖",
        desc=(
            "a very round chubby brown-grey tabby kitten, warm cocoa-brown fur with darker mottled "
            "stripes, cream belly, tiny round amber eyes, small round ears, short stubby tail, wide "
            "pink nose, relaxed sleepy grin"
        ),
    ),
]

POSES = {
    "breathe": (
        "the chest is slightly lifted with the body a little taller, shoulders raised, the mouth "
        "slightly open taking a small breath, the tail tip flicked upward"
    ),
    "blink": (
        "the eyes are gently closed into two soft happy curved lines, everything else unchanged"
    ),
    "sleep": (
        "the head sinks down a little and tilts to one side, the eyes are closed, the ears droop "
        "relaxed, the body settles lower, a peaceful sleeping expression"
    ),
    "stretch": (
        "the cat stands up and stretches with the front paws pushed forward low, the back arched "
        "up, the hind legs straight, the tail lifted high, the eyes squeezed shut in a big yawn"
    ),
}

BASE_POSE = (
    "sitting upright in three-quarter front view with both front paws neatly together and a thick "
    "fluffy tail curling up beside the body, calm gentle open-eyed expression"
)

SCENES = [
    dict(
        id="spring",
        prompt=(
            "photorealistic landscape photograph, early spring hillside meadow of fresh emerald "
            "grass, pale pink cherry blossom branches entering from the right, soft hazy morning "
            "light, three layers of distant misty blue mountains, shallow depth of field with "
            "creamy bokeh in the lower foreground, natural exposure, correct white balance, 35mm "
            "lens, detailed foliage, the left third is calm open sky and soft haze, no people, "
            "no animals, no text, no watermark"
        ),
    ),
    dict(
        id="summer",
        anchor=0.52,
        prompt=(
            "photorealistic landscape photograph, lush summer meadow of tall green grass in the "
            "foreground, deep-green forest edge on the right, tall white cumulus clouds in a "
            "clear blue sky, warm bright midday light, natural exposure, correct white balance, "
            "detailed grass blades, the left third is calm open sky, no people, no animals, "
            "no text, no watermark"
        ),
    ),
    dict(
        id="autumn",
        prompt=(
            "photorealistic landscape photograph, golden autumn hillside with amber and russet "
            "maple trees on the right, dry grass meadow in the foreground, warm low afternoon "
            "backlight, soft fallen leaves, muted olive and gold palette, distant hazy ridge, "
            "natural exposure, correct white balance, 35mm lens, the left third is calm open sky, "
            "no people, no animals, no text, no watermark"
        ),
    ),
    dict(
        id="winter",
        anchor=0.44,
        prompt=(
            "photorealistic landscape photograph, quiet winter hillside covered with dry golden "
            "brown grass and a thin layer of white frost on every blade, bare leafless frosted "
            "branches on the right, cool desaturated blue-grey palette, soft overcast diffused "
            "light, gentle low mist between the hills, distant dark ridge, natural exposure, "
            "correct white balance, absolutely no snow cover, no snow drifts, no snowfall, "
            "no people, no animals, no text, no watermark"
        ),
    ),
]

SCENE_NEG = ("text, watermark, lettering, blurry, overexposed, blown out highlights, "
             "oversaturated, cartoon, illustration, painting, sketch, low contrast, "
             "washed out, distorted horizon, people, animals")

SOLAR = [
    ("lichun", "立春", "a tiny fresh willow branch with two pale green buds"),
    ("yushui", "雨水", "three clear rain drops hanging from a single bamboo leaf"),
    ("jingzhe", "驚蟄", "a small ladybug waking on a curled green leaf"),
    ("chunfen", "春分", "a swallow in flight beside one pink peach blossom"),
    ("qingming", "清明", "a slender green willow spray with soft drizzle"),
    ("guyu", "穀雨", "two young rice seedlings with fine rain lines"),
    ("lixia", "立夏", "a lotus bud with a dragonfly above the water"),
    ("xiaoman", "小滿", "two full golden wheat ears crossing"),
    ("mangzhong", "芒種", "a bundle of bright green rice shoots planted in a paddy"),
    ("xiazhi", "夏至", "a bright round sun with a single cicada silhouette"),
    ("xiaoshu", "小暑", "a single pink lotus flower with a wide green leaf"),
    ("dashu", "大暑", "a blazing white sun disc with heat ripple lines over water"),
    ("liqiu", "立秋", "one curling maple leaf turning orange"),
    ("chushu", "處暑", "golden evening clouds above a ripe rice field"),
    ("bailu", "白露", "three dew drops on a blade of grass"),
    ("qiufen", "秋分", "a round white moon above one falling leaf"),
    ("hanlu", "寒露", "a pale yellow chrysanthemum with frost crystals"),
    ("shuangjiang", "霜降", "a frosted red leaf with white frost edges"),
    ("lidong", "立冬", "a bare brown branch with a few red berries"),
    ("xiaoxue", "小雪", "a single delicate six-point snowflake"),
    ("daxue", "大雪", "three stacked delicate six-point snowflakes"),
    ("dongzhi", "冬至", "a small bowl of three round white sweet rice balls"),
    ("xiaohan", "小寒", "a plum branch with two white plum blossoms"),
    ("dahan", "大寒", "a clear ice crystal cluster"),
]


def ensure(*dirs):
    for d in dirs:
        os.makedirs(d, exist_ok=True)


def gen(prompt, prefix, seed, steps=6, resolution=1024):
    files = cw.run_one(prompt, RAW, prefix=prefix, steps=steps, seed=seed,
                       resolution=resolution)
    return files[0]


def gen_rect(prompt, prefix, seed, w, h, steps=6):
    g = cw.graph(prompt, filename_prefix="mikan/" + prefix, steps=steps, seed=seed,
                 resolution=1024)
    g["8"] = {"class_type": "EmptyLatentImage",
              "inputs": {"width": w, "height": h, "batch_size": 1}}
    g["5"]["inputs"]["latent_image"] = ["8", 0]
    pid = cw.submit(g)
    entry = cw.wait(pid)
    return cw.download(entry, RAW, prefix=prefix)[0]


def gen_ref(prompt, prefix, seed, ref_file, resolution=768, steps=6):
    name = os.path.basename(ref_file)
    dst = os.path.join(COMFY_INPUT, name)
    if os.path.abspath(dst) != os.path.abspath(ref_file):
        shutil.copyfile(ref_file, dst)
    g = cw.graph(prompt, filename_prefix="mikan/" + prefix, steps=steps, seed=seed,
                 resolution=resolution)
    g["9"] = {"class_type": "LoadImage", "inputs": {"image": name}}
    g["4"]["inputs"]["images.image_1"] = ["9", 0]
    pid = cw.submit(g)
    entry = cw.wait(pid)
    return cw.download(entry, RAW, prefix=prefix)[0]


# ---------------------------------------------------------------- post process
from PIL import Image, ImageDraw, ImageFilter
from rembg import new_session, remove

_SESS = {}


def session(model):
    if model not in _SESS:
        _SESS[model] = new_session(model)
    return _SESS[model]


def cutout(src, dst, model="isnet-anime"):
    img = Image.open(src).convert("RGB")
    out = remove(img, session=session(model), alpha_matting=False)
    out.save(dst)
    return out


def despill(rgba, bg=(142, 154, 171)):
    import numpy as np

    a = np.asarray(rgba).astype(np.float32) / 255.0
    rgb, alpha = a[..., :3], a[..., 3:4]
    bgc = np.array(bg, dtype=np.float32).reshape(1, 1, 3) / 255.0
    safe = np.maximum(alpha, 0.06)
    fixed = (rgb - (1.0 - alpha) * bgc) / safe
    fixed = np.clip(fixed, 0.0, 1.0)
    edge = (alpha > 0.0) & (alpha < 0.98)
    rgb = np.where(edge, fixed, rgb)
    out = np.concatenate([rgb, alpha], axis=-1)
    return Image.fromarray((np.clip(out, 0, 1) * 255).round().astype(np.uint8), "RGBA")


def normalize(rgba, size=512, box=440, baseline=None):
    """Fit the sprite by height so animation frames keep a stable scale."""
    import numpy as np

    a = np.asarray(rgba)[..., 3]
    ys, xs = np.where(a > 12)
    if len(xs) == 0:
        raise RuntimeError("empty alpha")
    x0, x1, y0, y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1
    sub = rgba.crop((int(x0), int(y0), int(x1), int(y1)))
    w, h = sub.size
    scale = box / h
    if w * scale > size - 8:
        scale = (size - 8) / w
    nw, nh = max(1, int(round(w * scale))), max(1, int(round(h * scale)))
    sub = sub.resize((nw, nh), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    base = baseline if baseline is not None else size - 6
    canvas.paste(sub, ((size - nw) // 2, base - nh), sub)
    return canvas


def touches_edge(raw_path, margin=3):
    import numpy as np

    img = Image.open(raw_path).convert("RGB")
    w, h = img.size
    a = np.asarray(img.convert("L")).astype(np.int16)
    bg = int(np.median(a[0:margin, 0:margin]))
    near = np.abs(a - bg) < 12
    outside = ~near
    return bool(outside[:margin, :].any() or outside[-margin:, :].any()
                or outside[:, :margin].any() or outside[:, -margin:].any())


def stage_colour(raw_path):
    """Median colour of the four corners, i.e. the render stage background."""
    import numpy as np

    img = Image.open(raw_path).convert("RGB")
    w, h = img.size
    k = 24
    patches = [img.crop((0, 0, k, k)), img.crop((w - k, 0, w, k)),
               img.crop((0, h - k, k, h)), img.crop((w - k, h - k, w, h))]
    px = np.concatenate([np.asarray(p, np.float32).reshape(-1, 3) for p in patches])
    return tuple(np.median(px, axis=0))


def sprite(raw_path, dst_path, model="isnet-anime", size=512, box=440, baseline=None):
    tmp = dst_path + ".cut.png"
    cutout(raw_path, tmp, model)
    img = Image.open(tmp).convert("RGBA")
    img = despill(img, stage_colour(raw_path))
    out = normalize(img, size=size, box=box, baseline=baseline)
    out.save(dst_path)
    os.remove(tmp)
    return out


def gen_safe(prompt, prefix, seed, **kw):
    """Generate and retry with another seed when the subject touches the frame."""
    for attempt in range(3):
        raw = gen(prompt, f"{prefix}_s{seed}", seed + attempt * 101, **kw)
        if not touches_edge(raw):
            return raw
        print(f"  retry {prefix}: subject touches frame (seed {seed + attempt * 101})",
              flush=True)
    return raw


# ---------------------------------------------------------------- modes
def do_cats(only=None):
    ensure(RAW, os.path.join(ROOT, "cats"))
    pool = [c for c in CHARS if only is None or c["id"] in only]
    total = len(pool) * (len(POSES) + 1)
    n = 0
    t0 = time.time()
    for ci, ch in enumerate(pool):
        base_prompt = f"{STYLE}. {ch['desc']}, {BASE_POSE}, {STAGE}"
        seed = 1000 + CHARS.index(ch) * 37
        raw = gen_safe(base_prompt, f"cat_{ch['id']}_idle", seed)
        sprite(raw, os.path.join(ROOT, "cats", f"{ch['id']}_idle.png"))
        n += 1
        print(f"[{n}/{total}] {ch['id']} idle  {time.time() - t0:.0f}s", flush=True)
        for pi, (pose, text) in enumerate(POSES.items()):
            prompt = (
                "Keep exactly the same character: identical face, identical fur colours and "
                "markings, identical body proportions, identical camera angle, identical "
                "background. Change only the pose and expression. Now " + text + "."
            )
            raw = gen_ref(prompt, f"cat_{ch['id']}_{pose}", seed + 7 + pi, raw)
            sprite(raw, os.path.join(ROOT, "cats", f"{ch['id']}_{pose}.png"))
            n += 1
            print(f"[{n}/{total}] {ch['id']} {pose}  {time.time() - t0:.0f}s", flush=True)


def do_scenes(only=None):
    ensure(RAW, os.path.join(ROOT, "scenes"))
    for i, sc in enumerate(SCENES):
        if only and sc["id"] not in only:
            continue
        raw = cw.run_one(sc["prompt"], RAW, prefix=f"scene_{sc['id']}",
                         negative=SCENE_NEG, resolution=1024,
                         seed=5000 + i * 31, steps=14, cfg=4.0)[0]
        img = Image.open(raw).convert("RGB")
        w, h = img.size
        band = min(h, int(round(w / 2)))
        top = int((h - band) * sc.get("anchor", 0.42))
        img.crop((0, top, w, top + band)).resize((1024, 512), Image.LANCZOS).save(
            os.path.join(ROOT, "scenes", f"scene_{sc['id']}.png"))
        print(f"scene {sc['id']} done", flush=True)


def do_solar():
    ensure(RAW, os.path.join(ROOT, "solar"))
    total = len(SOLAR)
    for i, (sid, zh, motif) in enumerate(SOLAR):
        prompt = (
            "a simple flat design icon: a round badge with a soft warm cream fill and a thin "
            "olive green ring around it, in the middle " + motif + ", flat vector style, bold "
            "clean simple shapes, traditional East Asian spring palette, strong contrast, "
            "centered, the badge fills the frame, plain white outside the badge, no text, "
            "no letters, no border decoration"
        )
        raw = cw.run_one(prompt, RAW, prefix=f"solar_{sid}", steps=10, cfg=3.0,
                         resolution=512, seed=9100 + i * 13,
                         negative="text, letters, numbers, photo, realistic, clutter, "
                                  "gradient mesh, noise")[0]
        src = Image.open(raw).convert("RGB")
        badge = src.resize((256, 256), Image.LANCZOS).convert("RGBA")
        mask = Image.new("L", (1024, 1024), 0)
        ImageDraw.Draw(mask).ellipse([26, 26, 998, 998], fill=255)
        mask = mask.resize((256, 256), Image.LANCZOS).filter(ImageFilter.GaussianBlur(1.0))
        badge.putalpha(mask)
        badge.save(os.path.join(ROOT, "solar", f"solar_{sid}.png"))
        print(f"[{i + 1}/{total}] solar {sid} {zh}", flush=True)


if __name__ == "__main__":
    mode = sys.argv[1] if len(sys.argv) > 1 else "all"
    only = sys.argv[2].split(",") if len(sys.argv) > 2 and sys.argv[2] != "all" else None
    if mode in ("cats", "all"):
        do_cats(only)
    if mode in ("scenes", "all"):
        do_scenes(only)
    if mode in ("solar", "all"):
        do_solar()
    print("DONE", mode)
