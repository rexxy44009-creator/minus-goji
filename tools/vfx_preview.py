#!/usr/bin/env python3
"""
Approximate preview of the plate-energy look (the Java renderer can't run outside the game). Parses mesh/godzilla.bin, shows the plates
pushed out and drawn with tinted-texture glow, an energy skin, and jagged flame sprites using the real fx textures.
Orthographic + additive only, so it is a layout/brightness guide, not a pixel-exact capture.     python3 tools/vfx_preview.py
"""
import math, os, struct, sys
import numpy as np
from PIL import Image, ImageFilter
import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.collections import PolyCollection

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = f"{ROOT}/src/main/resources/assets/godzilla_mod"
rng = np.random.default_rng(3)

d = open(f"{RES}/mesh/godzilla.bin", "rb").read(); o = 4
nv, ni, nb, npart, ncl = struct.unpack_from("<5i", d, o); o += 20
for _ in range(nb):
    ln = d[o]; o += 1 + ln + 16
cl = np.frombuffer(d, "<f4", ncl * 6, o).reshape(ncl, 6); o += ncl * 24
parts = np.frombuffer(d, "<i4", npart * 4, o).reshape(npart, 4); o += npart * 16
pos = np.frombuffer(d, "<f4", nv * 3, o).reshape(nv, 3).copy(); o += nv * 12
o += nv * 12
uv = np.frombuffer(d, "<f4", nv * 2, o).reshape(nv, 2); o += nv * 8
o += nv * 8
cluster = np.frombuffer(d, np.uint8, nv, o); o += nv
idx = np.frombuffer(d, "<u4", ni, o).astype(np.int64)
F = idx.reshape(-1, 3)
pivot, center = cl[:, :3], cl[:, 3:]

PUSH, SCALE = 0.9, 0.45
P = pos.copy()
for c in range(ncl):
    m = cluster == c
    P[m] = pivot[c] + (P[m] - pivot[c]) * (1 + SCALE); P[m, 1] += PUSH

def tex_rgb(p): return np.asarray(Image.open(p).convert("RGB"), dtype=np.float32) / 255.0
body_tex = tex_rgb(f"{RES}/textures/entity/godzilla_body.png"); plate_tex = tex_rgb(f"{RES}/textures/entity/godzilla_plates.png")
C = np.zeros((nv, 3), np.float32); vert_part = np.zeros(nv, int)
for p, (tid, start, ln, flags) in enumerate(parts):
    verts = np.unique(idx[start:start + ln]); vert_part[verts] = p
    tex = plate_tex if tid == 1 else body_tex; h, w, _ = tex.shape
    C[verts] = tex[(np.mod(uv[verts, 1], 1.0) * (h - 1)).astype(int), (np.mod(uv[verts, 0], 1.0) * (w - 1)).astype(int)]

W, H = 1500, 950
def project(Pw, azim, elev, scale, cx, cy):
    a, e = math.radians(azim), math.radians(elev)
    x1 = Pw[:, 0] * math.cos(a) + Pw[:, 2] * math.sin(a); z1 = -Pw[:, 0] * math.sin(a) + Pw[:, 2] * math.cos(a)
    return np.stack([W / 2 + (-x1 - cx) * scale, H / 2 - (Pw[:, 1] * math.cos(e) + z1 * math.sin(e) - cy) * scale, z1 * math.cos(e) - Pw[:, 1] * math.sin(e)], 1)

def base_image(S2, mode="all"):
    fig = plt.figure(figsize=(W / 100, H / 100), dpi=100); ax = fig.add_axes([0, 0, 1, 1]); ax.set_xlim(0, W); ax.set_ylim(H, 0); ax.axis("off")
    fig.patch.set_facecolor("#06080e" if mode == "all" else "black")
    tri = S2[F][:, :, :2]; depth = S2[F][:, :, 2].mean(1)
    n = np.cross(P[F[:, 1]] - P[F[:, 0]], P[F[:, 2]] - P[F[:, 0]]); n /= np.linalg.norm(n, axis=1, keepdims=True) + 1e-9
    shade = 0.35 + 0.65 * np.clip(np.abs(n[:, 1]) * 0.4 + np.abs(n[:, 0]) * 0.7, 0, 1)
    col = np.clip(C[F].mean(1) * shade[:, None] * 1.3, 0, 1)
    is_plate = vert_part[F[:, 0]] == 1
    sel = np.ones(len(F), bool) if mode == "all" else is_plate
    if mode == "mask": col = np.ones((len(F), 3))
    order = np.argsort(-depth[sel])
    ax.add_collection(PolyCollection(tri[sel][order], facecolors=col[sel][order], edgecolors="none"))
    fig.canvas.draw(); img = np.asarray(fig.canvas.buffer_rgba())[:, :, :3].astype(np.float32) / 255.0; plt.close(fig)
    return img

def tex_rgba(n): return np.asarray(Image.open(f"{RES}/textures/fx/{n}.png").convert("RGBA"), dtype=np.float32) / 255.0
FLAME, GLOW = tex_rgba("flame"), tex_rgba("glow")

def add_sprite(canvas, tex, cx, bottom_y, wpx, hpx, color, alpha, anchor="bottom"):
    w, h = max(2, int(wpx)), max(2, int(hpx))
    a = np.asarray(Image.fromarray((tex * 255).astype(np.uint8), "RGBA").resize((w, h), Image.BILINEAR), dtype=np.float32) / 255.0
    x0 = int(cx - w / 2); y0 = int(bottom_y - h) if anchor == "bottom" else int(bottom_y - h / 2)
    xs0, ys0, xs1, ys1 = max(0, x0), max(0, y0), min(W, x0 + w), min(H, y0 + h)
    if xs1 <= xs0 or ys1 <= ys0: return
    sub = a[ys0 - y0:ys1 - y0, xs0 - x0:xs1 - x0]
    canvas[ys0:ys1, xs0:xs1] += sub[:, :, :3] * np.array(color, np.float32) * (sub[:, :, 3:4] * alpha)

def pick_tips(c, n, min_d):
    vs = np.where(cluster == c)[0]; vs = vs[np.argsort(-P[vs, 1])]; picked = []
    for v in vs:
        if all(np.linalg.norm(P[v] - P[q]) >= min_d for q in picked): picked.append(v)
        if len(picked) >= n: break
    return picked

PARAMS = dict(tint=0.95, shell_a=(5, 0.22), shell_b=(16, 0.14), flame_alpha=0.55, core_alpha=0.5, flame_h=(2.4, 4.6), flame_w=(0.5, 0.9),
              glow_alpha=0.16, glow_size=4.0, n_tips=9, tip_dist=1.6)

def make(azim, elev, scale, cx, cy, out, pr=PARAMS):
    S2 = project(P, azim, elev, scale, cx, cy)
    canvas = base_image(S2) * 0.85 + base_image(S2, "plates") * np.array([0.1, 0.55, 1.0]) * pr["tint"]
    m_img = Image.fromarray((base_image(S2, "mask")[:, :, 0] * 255).astype(np.uint8))
    for rad, gain in (pr["shell_a"], pr["shell_b"]):
        canvas += (np.asarray(m_img.filter(ImageFilter.GaussianBlur(rad)), np.float32) / 255.0)[:, :, None] * np.array([0.12, 0.5, 1.0]) * gain
    for c in range(ncl):
        for v in pick_tips(c, pr["n_tips"], pr["tip_dist"]):
            x, y, _ = S2[v]; s = rng.random(2)
            h = (pr["flame_h"][0] + (pr["flame_h"][1] - pr["flame_h"][0]) * s[0]) * scale
            w = (pr["flame_w"][0] + (pr["flame_w"][1] - pr["flame_w"][0]) * s[1]) * scale
            add_sprite(canvas, FLAME, x, y + 0.2 * scale, w * 3.2, h, (0.28, 0.7, 1.0), pr["flame_alpha"])
            add_sprite(canvas, FLAME, x, y + 0.1 * scale, w * 1.6, h * 0.7, (0.8, 0.96, 1.0), pr["core_alpha"])
        gx, gy, _ = project(center[c:c + 1], azim, elev, scale, cx, cy)[0]
        add_sprite(canvas, GLOW, gx, gy, pr["glow_size"] * 2 * scale, pr["glow_size"] * 2 * scale, (0.25, 0.65, 1.0), pr["glow_alpha"], anchor="center")
    canvas = np.clip(canvas, 0, 1)
    bl = np.asarray(Image.fromarray((np.clip(canvas - 0.78, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(10)), np.float32) / 255.0
    Image.fromarray((np.clip(canvas + bl * 0.6, 0, 1) * 255).astype(np.uint8)).save(out)

def make_beam(out):
    """Side view of the ray leaving the mouth (plates resting but glowing), same widths/colours as BeamFx.beam()."""
    global P
    keep = P.copy(); P = pos.copy()
    azim, elev, scale, cx, cy = 90, 4, 9.0, -14.0, 13.0
    S2 = project(P, azim, elev, scale, cx, cy)
    canvas = base_image(S2) * 0.85 + base_image(S2, "plates") * np.array([0.1, 0.55, 1.0]) * 0.95
    mx, my, _ = project(np.array([[0.0, 26.3, -8.54]]), azim, elev, scale, cx, cy)[0]
    PLASMA, FLARE = tex_rgba("plasma"), tex_rgba("flare")
    def strip(tex, x0, yc, length_px, half_px, color, alpha):
        w, h = int(length_px), max(2, int(half_px * 2))
        a = np.asarray(Image.fromarray((tex * 255).astype(np.uint8), "RGBA").resize((w, h), Image.BILINEAR), dtype=np.float32) / 255.0
        y0 = int(yc - h / 2); xs1 = min(W, int(x0) + w); ys0, ys1 = max(0, y0), min(H, y0 + h)
        sub = a[ys0 - y0:ys1 - y0, :xs1 - int(x0)]
        canvas[ys0:ys1, int(x0):xs1] += sub[:, :, :3] * np.array(color, np.float32) * (sub[:, :, 3:4] * alpha)
    L = 75 * scale
    for half, col, al, tiles in ((9.5 * scale, (0.16, 0.56, 1.0), 0.45, 1), (5.2 * scale, (0.5, 0.88, 1.0), 0.85, 2), (2.2 * scale, (1.0, 1.0, 1.0), 1.0, 3)):
        strip(np.tile(PLASMA, (1, tiles * 3, 1)), mx, my, L, half, col, al)
    strip(GLOW, mx, my, L, 24 * scale, (0.12, 0.45, 1.0), 0.32)
    add_sprite(canvas, GLOW, mx, my, 30 * scale, 30 * scale, (0.7, 0.95, 1.0), 0.95, anchor="center")
    add_sprite(canvas, FLARE, mx, my, 46 * scale, 46 * scale, (0.6, 0.9, 1.0), 0.9, anchor="center")
    canvas = np.clip(canvas, 0, 1)
    bl = np.asarray(Image.fromarray((np.clip(canvas - 0.7, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(14)), np.float32) / 255.0
    Image.fromarray((np.clip(canvas + bl * 0.8, 0, 1) * 255).astype(np.uint8)).save(out)
    P = keep

if __name__ == "__main__":
    pr = dict(PARAMS); pr.update(flame_h=(3.0, 6.0), flame_w=(0.45, 0.8), flame_alpha=0.62, core_alpha=0.5)
    make(110, 10, 12.5, -10.0, 13.0, f"{ROOT}/tools/vfx_plates_side.png", pr)
    make_beam(f"{ROOT}/tools/vfx_beam_side.png")
    print("written")
