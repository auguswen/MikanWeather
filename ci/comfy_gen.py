#!/usr/bin/env python3
"""Batch text-to-image via the local ComfyUI HTTP API (Z-Image Turbo, Lumina2/16ch).

Submits every job up front (so the model loads once and stays hot), then polls
/history and writes each PNG. No paid services; uses the local GPU only.

Usage:
  python ci/comfy_gen.py --jobs ci/art-jobs.json --out upgrade/assets/ai
Env:
  COMFY_URL (default http://127.0.0.1:8188)
"""
import argparse, json, os, sys, time, urllib.parse, urllib.request

COMFY = os.environ.get("COMFY_URL", "http://127.0.0.1:8188")


def api(path, data=None):
    url = COMFY + path
    if data is None:
        req = urllib.request.Request(url, method="GET")
    else:
        req = urllib.request.Request(url, data=json.dumps(data).encode(),
                                     headers={"Content-Type": "application/json"}, method="POST")
    with urllib.request.urlopen(req, timeout=120) as r:
        return json.loads(r.read().decode())


def graph(job):
    w, h = int(job.get("width", 1280)), int(job.get("height", 640))
    # Z-Image latent must be multiples of 8; round to 64 for safety.
    w -= w % 64
    h -= h % 64
    return {
        "1": {"class_type": "UNETLoader",
              "inputs": {"unet_name": "z_image_turbo_bf16.safetensors", "weight_dtype": "default"}},
        "2": {"class_type": "CLIPLoader",
              "inputs": {"clip_name": "qwen_3_4b.safetensors", "type": "stable_diffusion"}},
        "3": {"class_type": "VAELoader", "inputs": {"vae_name": "ae.safetensors"}},
        "4": {"class_type": "TextEncodeZImageOmni",
              "inputs": {"clip": ["2", 0], "prompt": job["prompt"], "auto_resize_images": True}},
        "5": {"class_type": "EmptySD3LatentImage",
              "inputs": {"width": w, "height": h, "batch_size": 1}},
        "6": {"class_type": "KSampler",
              "inputs": {"model": ["1", 0], "seed": int(job.get("seed", 0)),
                         "steps": int(job.get("steps", 8)), "cfg": float(job.get("cfg", 1.0)),
                         "sampler_name": job.get("sampler", "euler"),
                         "scheduler": job.get("scheduler", "simple"),
                         "positive": ["4", 0], "negative": ["4", 0],
                         "latent_image": ["5", 0], "denoise": 1.0}},
        "7": {"class_type": "VAEDecode", "inputs": {"samples": ["6", 0], "vae": ["3", 0]}},
        "8": {"class_type": "SaveImage",
              "inputs": {"images": ["7", 0], "filename_prefix": "mikan_" + job["name"]}},
    }


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--jobs", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--timeout", type=int, default=1800)
    args = ap.parse_args()
    os.makedirs(args.out, exist_ok=True)
    jobs = json.load(open(args.jobs, encoding="utf-8"))

    try:
        api("/system_stats")
    except Exception as e:
        sys.exit("ComfyUI not reachable at %s: %s" % (COMFY, e))

    submitted = []
    for job in jobs:
        r = api("/prompt", {"prompt": graph(job), "client_id": "mikan-gen"})
        if r.get("node_errors"):
            sys.exit("node_errors for %s: %s" % (job["name"], json.dumps(r["node_errors"])))
        submitted.append((job, r["prompt_id"]))
        print("queued %-14s %s" % (job["name"], r["prompt_id"]), flush=True)

    t0 = time.time()
    for job, pid in submitted:
        while True:
            if time.time() - t0 > args.timeout:
                sys.exit("timeout waiting for %s" % job["name"])
            try:
                h = api("/history/" + pid)
            except Exception:
                time.sleep(4)
                continue
            if pid in h:
                st = h[pid].get("status", {})
                if st.get("status_str") == "error":
                    sys.exit("generation error %s: %s" % (job["name"], json.dumps(st)[:600]))
                if st.get("completed"):
                    imgs = h[pid]["outputs"]["8"]["images"]
                    im = imgs[0]
                    q = urllib.parse.urlencode({"filename": im["filename"],
                                                "subfolder": im.get("subfolder", ""),
                                                "type": im.get("type", "output")})
                    with urllib.request.urlopen(COMFY + "/view?" + q, timeout=180) as resp:
                        data = resp.read()
                    path = os.path.join(args.out, job["name"] + ".png")
                    open(path, "wb").write(data)
                    print("saved  %-14s %s (%d bytes)" % (job["name"], path, len(data)), flush=True)
                    break
            time.sleep(3)
    print("done in %.0fs" % (time.time() - t0), flush=True)


if __name__ == "__main__":
    main()
