"""Gives the flat Beom art a soft 3D (plush/clay) look: a height field per part (rounded regions
between the navy outlines), lighting from top-left-front, a little specular and a warm rim light
from the burning tail. Used for the 3D-look running test."""
import numpy as np, cv2

NAVY = np.array([0x0F, 0x1E, 0x4E], np.float32)
L = np.array([-0.45, -0.65, 0.62]); L /= np.linalg.norm(L)

def inflate(mask, iters=120, scale=0.5):
    """smooth dome over a mask (Poisson-style inflation, no ridges)"""
    h, w = mask.shape
    sm = cv2.resize(mask.astype(np.float32), (int(w*scale), int(h*scale)), interpolation=cv2.INTER_AREA) > 0.5
    H = np.zeros(sm.shape, np.float32)
    for _ in range(iters):
        H = cv2.GaussianBlur(H, (5, 5), 0) + 1.0
        H[~sm] = 0
    H = cv2.resize(H, (w, h), interpolation=cv2.INTER_CUBIC)
    H[~mask] = 0
    return np.sqrt(np.maximum(H, 0))

def height(rgba, region_min=400, global_w=0.65, k=1.0):
    a = rgba[:, :, 3] > 40
    rgb = rgba[:, :, :3].astype(np.float32)
    outline = (np.linalg.norm(rgb - NAVY, axis=2) < 46) & a
    inner = a & ~cv2.dilate(outline.astype(np.uint8), np.ones((3, 3), np.uint8)).astype(bool)
    n, lab, stats, _ = cv2.connectedComponentsWithStats(inner.astype(np.uint8), 8)
    R = np.zeros(a.shape, np.float32)
    big = np.zeros(a.shape, bool)
    for i in range(1, n):
        if stats[i, cv2.CC_STAT_AREA] >= region_min: big |= (lab == i)
    if big.any():
        R = inflate(big, 80)
        fill = cv2.dilate(R, np.ones((9, 9), np.uint8))
        R = np.where(a & ~big, fill * 0.9, R)
    G = inflate(a, 160)
    G = G / max(G.max(), 1e-3) * 70
    R = R / max(R.max(), 1e-3) * 30
    Ht = (global_w * G + (1 - global_w) * R) * k
    Ht = cv2.GaussianBlur(Ht, (0, 0), 1.6)
    return Ht * a

def normals(H, strength=1.0):
    gx = cv2.Sobel(H, cv2.CV_32F, 1, 0, ksize=3) / 8.0 * strength
    gy = cv2.Sobel(H, cv2.CV_32F, 0, 1, ksize=3) / 8.0 * strength
    n = np.dstack([-gx, -gy, np.ones_like(H)])
    return n / np.linalg.norm(n, axis=2, keepdims=True)

def shade(rgba, H=None, fire=None, fire_amt=1.0, occl=None):
    """rgba uint8 (BGR order from cv2) -> shaded rgba. fire = (x, y) of the flame in this image."""
    if H is None: H = height(rgba)
    n = normals(H, 1.6)
    rgb = rgba[:, :, :3].astype(np.float32) / 255.0
    diff = np.clip(n @ L, 0, 1)
    amb = 0.70
    out = rgb * (amb + 0.45 * diff)[..., None]
    # cool shadow tint on the dark side (multiply-ish)
    shadow = (1 - diff)[..., None]
    out = out * (1 - 0.18 * shadow) + np.array([0.42, 0.20, 0.10]) * 0.18 * shadow * rgb   # BGR navy tint
    # specular
    R = 2 * (n @ L)[..., None] * n - L
    spec = np.clip(R[:, :, 2], 0, 1) ** 36 * 0.28
    out = out + spec[..., None]
    if fire is not None:
        h, w = H.shape; yy, xx = np.mgrid[:h, :w]
        dx = fire[0] - xx; dy = fire[1] - yy; dz = 30.0
        dist = np.sqrt(dx*dx + dy*dy + dz*dz)
        dirv = np.dstack([dx/dist, dy/dist, dz/dist])
        lam = np.clip((n * dirv).sum(2), 0, 1)
        fall = np.clip(1 - dist / 330.0, 0, 1) ** 1.6
        rim = lam * fall * fire_amt
        rim = np.clip(rim * 1.1, 0, 1)[..., None]
        out = out * (1 - 0.45 * rim) + rim * np.array([0.20, 0.52, 1.0]) * 0.95       # warm orange glow (BGR)
    if occl is not None:
        out = out * (1 - 0.35 * occl[..., None])
    res = rgba.copy(); res[:, :, :3] = np.clip(out * 255, 0, 255).astype(np.uint8)
    return res
