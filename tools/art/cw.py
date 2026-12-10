"""Minimal ComfyUI HTTP worker for MikanWeather art generation.

Submits an API-format graph to a locally running ComfyUI server, waits for the
job to finish, then downloads every produced PNG into a target folder.
"""
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid

HOST = os.environ.get("COMFY_HOST", "127.0.0.1:8188")


def _post(path, payload):
    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        f"http://{HOST}{path}", data=data, headers={"Content-Type": "application/json"}
    )
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.loads(r.read().decode("utf-8"))


def _get(path):
    with urllib.request.urlopen(f"http://{HOST}{path}", timeout=60) as r:
        return json.loads(r.read().decode("utf-8"))


def submit(graph, client_id=None):
    cid = client_id or str(uuid.uuid4())
    res = _post("/prompt", {"prompt": graph, "client_id": cid})
    if "prompt_id" not in res:
        raise RuntimeError(f"submit rejected: {res}")
    return res["prompt_id"]


def wait(prompt_id, timeout=900, poll=3.0):
    start = time.time()
    while time.time() - start < timeout:
        try:
            hist = _get(f"/history/{prompt_id}")
        except urllib.error.HTTPError:
            hist = {}
        entry = hist.get(prompt_id)
        if entry:
            status = entry.get("status", {})
            if status.get("completed") or status.get("status_str") == "success":
                return entry
            if status.get("status_str") == "error":
                raise RuntimeError(json.dumps(status, ensure_ascii=False)[:1500])
        time.sleep(poll)
    raise TimeoutError(f"{prompt_id} not finished in {timeout}s")


def download(entry, out_dir, prefix=""):
    os.makedirs(out_dir, exist_ok=True)
    saved = []
    for node in entry.get("outputs", {}).values():
        for img in node.get("images", []):
            q = urllib.parse.urlencode(
                {
                    "filename": img["filename"],
                    "subfolder": img.get("subfolder", ""),
                    "type": img.get("type", "output"),
                }
            )
            with urllib.request.urlopen(f"http://{HOST}/view?{q}", timeout=180) as r:
                blob = r.read()
            name = prefix + img["filename"]
            dst = os.path.join(out_dir, name)
            with open(dst, "wb") as f:
                f.write(blob)
            saved.append(dst)
    return saved


def graph(prompt, negative="", resolution=1024, seed=0, steps=4, cfg=1.0,
          sampler="euler", scheduler="simple", filename_prefix="mikan/out",
          checkpoint="qwen_image_2.1_int8_convrot.safetensors",
          clip_name="qwen3vl_8b_int8_convrot.safetensors",
          vae_name="qwen_image_2.1_vae_bf16.safetensors"):
    return {
        "1": {"class_type": "UNETLoader",
              "inputs": {"unet_name": checkpoint, "weight_dtype": "default"}},
        "2": {"class_type": "CLIPLoader",
              "inputs": {"clip_name": clip_name, "type": "qwen_image", "device": "cpu"}},
        "3": {"class_type": "VAELoader", "inputs": {"vae_name": vae_name}},
        "4": {"class_type": "TextEncodeQwenImage21",
              "inputs": {"clip": ["2", 0], "vae": ["3", 0], "prompt": prompt,
                         "negative_prompt": negative, "resolution": resolution}},
        "5": {"class_type": "KSampler",
              "inputs": {"seed": seed, "steps": steps, "cfg": cfg,
                         "sampler_name": sampler, "scheduler": scheduler,
                         "denoise": 1.0, "model": ["1", 0],
                         "positive": ["4", 0], "negative": ["4", 1],
                         "latent_image": ["4", 2]}},
        "6": {"class_type": "VAEDecode",
              "inputs": {"samples": ["5", 0], "vae": ["3", 0]}},
        "7": {"class_type": "SaveImage",
              "inputs": {"images": ["6", 0], "filename_prefix": filename_prefix}},
    }


def run_one(prompt, out_dir, prefix="", **kw):
    g = graph(prompt, filename_prefix="mikan/" + (prefix or "out"), **kw)
    pid = submit(g)
    entry = wait(pid)
    return download(entry, out_dir)


if __name__ == "__main__":
    p = sys.argv[1]
    out = sys.argv[2]
    pre = sys.argv[3] if len(sys.argv) > 3 else ""
    t0 = time.time()
    files = run_one(p, out, prefix=pre)
    print(f"OK {len(files)} files in {time.time() - t0:.1f}s")
    for f in files:
        print(f)
