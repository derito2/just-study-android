"""Draws the launch scenes as layered SVG (design/splash.md): app/src/main/assets/splash/<name>.svg.

Run from the repo root:
    python3 tools/design/splash_vector.py              # the public scenes
    python3 tools/design/splash_vector.py --preview    # also build/splash-preview/<name>.svg with real blur, for a browser

Only the subset of SVG that the app reads is written: one level of <g> layers, <path>, user-space gradients.
The photo scenes are Rive files since phase 19B (design/rive/splash); this module only draws the flash1–3 fallback.
"""
import math
import random
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "app/src/main/assets/splash"
W, H = 1080, 2400

# design/splash-icon-context.txt, points 2 and 3. Nothing outside this list may appear in a scene.
NIGHT, DEEP, SHADE, ACTION, MID, LIGHT, WHITE = "#00143E", "#000E2C", "#002864", "#0047A0", "#468CE1", "#BFD9FF", "#FFFFFF"
B1, B2, B3, B4, B5, B6 = "#001F5C", "#002F75", "#2F6FC4", "#5C9BE6", "#8FC4F7", "#E6F1FF"
RED, GOLD, PINK, LAV, PEACH = "#E5484D", "#FFD27A", "#F58FB0", "#9C8FE0", "#FFC9A3"
BLUES = {NIGHT, DEEP, SHADE, ACTION, MID, LIGHT, WHITE, B1, B2, B3, B4, B5, B6}
MAX_PATHS, MAX_LAYERS, MAX_BYTES = 700, 16, 250_000


def f(v):
    s = f"{v:.1f}"
    return s[:-2] if s.endswith(".0") else s


# ---- path builders: every one returns the text of a "d" attribute ----

def circle(cx, cy, r):
    return f"M{f(cx - r)} {f(cy)}a{f(r)} {f(r)} 0 1 0 {f(2 * r)} 0a{f(r)} {f(r)} 0 1 0 {f(-2 * r)} 0Z"


def ellipse(cx, cy, rx, ry):
    return f"M{f(cx - rx)} {f(cy)}a{f(rx)} {f(ry)} 0 1 0 {f(2 * rx)} 0a{f(rx)} {f(ry)} 0 1 0 {f(-2 * rx)} 0Z"


def rect(x, y, w, h, r=0):
    if r <= 0:
        return f"M{f(x)} {f(y)}h{f(w)}v{f(h)}h{f(-w)}Z"
    r = min(r, w / 2, h / 2)
    return (f"M{f(x + r)} {f(y)}h{f(w - 2 * r)}a{f(r)} {f(r)} 0 0 1 {f(r)} {f(r)}v{f(h - 2 * r)}a{f(r)} {f(r)} 0 0 1 {f(-r)} {f(r)}"
            f"h{f(-(w - 2 * r))}a{f(r)} {f(r)} 0 0 1 {f(-r)} {f(-r)}v{f(-(h - 2 * r))}a{f(r)} {f(r)} 0 0 1 {f(r)} {f(-r)}Z")


def poly(pts, close=True):
    return "M" + "L".join(f"{f(x)} {f(y)}" for x, y in pts) + ("Z" if close else "")


def smooth(pts, tension=0.5, start=True):
    """A Catmull-Rom curve through pts as cubic Béziers (no closing)."""
    out = [f"M{f(pts[0][0])} {f(pts[0][1])}"] if start else []
    for i in range(len(pts) - 1):
        p0, p1, p2, p3 = pts[max(i - 1, 0)], pts[i], pts[i + 1], pts[min(i + 2, len(pts) - 1)]
        c1 = (p1[0] + (p2[0] - p0[0]) * tension / 3, p1[1] + (p2[1] - p0[1]) * tension / 3)
        c2 = (p2[0] - (p3[0] - p1[0]) * tension / 3, p2[1] - (p3[1] - p1[1]) * tension / 3)
        out.append(f"C{f(c1[0])} {f(c1[1])} {f(c2[0])} {f(c2[1])} {f(p2[0])} {f(p2[1])}")
    return "".join(out)


def ridge(pts, bottom, tension=0.5):
    """A mountain: the smooth line through pts, closed down to y = bottom."""
    return smooth(pts, tension) + f"L{f(pts[-1][0])} {f(bottom)}L{f(pts[0][0])} {f(bottom)}Z"


def sample(pts, step=18, tension=0.5):
    """Points every ~step px along the smooth line through pts (for tree lines and facets)."""
    out = []
    for i in range(len(pts) - 1):
        p0, p1, p2, p3 = pts[max(i - 1, 0)], pts[i], pts[i + 1], pts[min(i + 2, len(pts) - 1)]
        c1 = (p1[0] + (p2[0] - p0[0]) * tension / 3, p1[1] + (p2[1] - p0[1]) * tension / 3)
        c2 = (p2[0] - (p3[0] - p1[0]) * tension / 3, p2[1] - (p3[1] - p1[1]) * tension / 3)
        n = max(2, int(math.hypot(p2[0] - p1[0], p2[1] - p1[1]) / step))
        for k in range(n):
            t = k / n
            a, b, c, d = (1 - t) ** 3, 3 * (1 - t) ** 2 * t, 3 * (1 - t) * t * t, t ** 3
            out.append((a * p1[0] + b * c1[0] + c * c2[0] + d * p2[0], a * p1[1] + b * c1[1] + c * c2[1] + d * p2[1]))
    out.append(pts[-1])
    return out


def treeline(pts, bottom, rnd, lo=5, hi=13, step=20):
    """A ridge whose edge is scalloped like a forest seen from afar."""
    s = sample(pts, step)
    d = [f"M{f(s[0][0])} {f(s[0][1])}"]
    for a, b in zip(s, s[1:]):
        bump = rnd.uniform(lo, hi)
        d.append(f"Q{f((a[0] + b[0]) / 2)} {f((a[1] + b[1]) / 2 - bump)} {f(b[0])} {f(b[1])}")
    return "".join(d) + f"L{f(s[-1][0])} {f(bottom)}L{f(s[0][0])} {f(bottom)}Z"


def sparkle(cx, cy, r):
    k = r * 0.16
    return (f"M{f(cx)} {f(cy - r)}Q{f(cx + k)} {f(cy - k)} {f(cx + r)} {f(cy)}Q{f(cx + k)} {f(cy + k)} {f(cx)} {f(cy + r)}"
            f"Q{f(cx - k)} {f(cy + k)} {f(cx - r)} {f(cy)}Q{f(cx - k)} {f(cy - k)} {f(cx)} {f(cy - r)}Z")


def cloud(cx, cy, w, h, rnd, lobes=5):
    """A flat-bottomed cloud: a row of lobes over a rounded base."""
    d = [rect(cx - w / 2, cy - h * 0.28, w, h * 0.5, h * 0.25)]
    for i in range(lobes):
        t = (i + 0.5) / lobes
        r = h * (0.30 + 0.28 * math.sin(math.pi * t)) * rnd.uniform(0.85, 1.1)
        d.append(circle(cx - w / 2 + w * (0.12 + 0.76 * t), cy - h * 0.22 - r * 0.25, r))
    return "".join(d)


def roof(cx, y, hw, h, tw, up=16, sag=12):
    """A Korean roof seen from the front: narrow ridge, concave slopes, upturned eaves. y is the eave line."""
    return (f"M{f(cx - tw)} {f(y - h)}L{f(cx + tw)} {f(y - h)}"
            f"Q{f(cx + hw * 0.52)} {f(y - h * 0.12)} {f(cx + hw)} {f(y - up)}L{f(cx + hw - 10)} {f(y + 6)}"
            f"Q{f(cx)} {f(y + sag + 8)} {f(cx - hw + 10)} {f(y + 6)}L{f(cx - hw)} {f(y - up)}"
            f"Q{f(cx - hw * 0.52)} {f(y - h * 0.12)} {f(cx - tw)} {f(y - h)}Z")


def mirror_y(d, axis):
    """The same path reflected in the horizontal line y = axis (absolute M/L/Q/C/Z paths only)."""
    def flip(m):
        nums = [float(n) for n in re.findall(r"-?\d+\.?\d*", m.group(2))]
        return m.group(1) + " ".join(f(n) if i % 2 == 0 else f(2 * axis - n) for i, n in enumerate(nums))
    assert not re.search(r"[a-zHhVvAaSsTt]", d), "mirror_y needs absolute M/L/Q/C paths"
    return re.sub(r"([MLQC])([^MLQCZ]*)", flip, d)


# ---- scene ----

class Layer:
    def __init__(self, scene, name, depth, blur, twinkle, drift, opacity):
        self.scene, self.name, self.depth, self.blur, self.twinkle, self.drift, self.opacity = scene, name, depth, blur, twinkle, drift, opacity
        self.items = []

    def path(self, d, fill="none", fo=1.0, stroke=None, sw=0.0, so=1.0, cap=None, join=None, rule=None):
        a = [f'd="{d}"', f'fill="{fill}"']
        if fo < 1:
            a.append(f'fill-opacity="{fo:.2f}"')
        if rule:
            a.append(f'fill-rule="{rule}"')
        if stroke:
            a += [f'stroke="{stroke}"', f'stroke-width="{f(sw)}"']
            if so < 1:
                a.append(f'stroke-opacity="{so:.2f}"')
            if cap:
                a.append(f'stroke-linecap="{cap}"')
            if join:
                a.append(f'stroke-linejoin="{join}"')
        self.items.append("<path " + " ".join(a) + "/>")
        return self


class Scene:
    def __init__(self, name, title_y, grain=0.035, accents=()):
        self.name, self.title_y, self.grain = name, title_y, grain
        self.allowed = {c.upper() for c in BLUES | set(accents)}
        self.defs, self.layers = [], []

    def _stops(self, stops):
        out = []
        for s in stops:
            off, color, op = (s + (1.0,))[:3]
            out.append(f'<stop offset="{off:.3f}" stop-color="{color}"' + (f' stop-opacity="{op:.2f}"' if op < 1 else "") + "/>")
        return "".join(out)

    def lin(self, x1, y1, x2, y2, stops):
        i = f"g{len(self.defs)}"
        self.defs.append(f'<linearGradient id="{i}" gradientUnits="userSpaceOnUse" x1="{f(x1)}" y1="{f(y1)}" x2="{f(x2)}" y2="{f(y2)}">{self._stops(stops)}</linearGradient>')
        return f"url(#{i})"

    def vert(self, y1, y2, stops):
        return self.lin(0, y1, 0, y2, stops)

    def rad(self, cx, cy, r, stops):
        i = f"g{len(self.defs)}"
        self.defs.append(f'<radialGradient id="{i}" gradientUnits="userSpaceOnUse" cx="{f(cx)}" cy="{f(cy)}" r="{f(r)}">{self._stops(stops)}</radialGradient>')
        return f"url(#{i})"

    def layer(self, name, depth, blur=0, twinkle=False, drift=None, opacity=1.0):
        self.layers.append(Layer(self, name, depth, blur, twinkle, drift, opacity))
        return self.layers[-1]

    def svg(self, preview=False):
        head = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" data-title-y="{self.title_y:.2f}" data-grain="{self.grain:.3f}">')
        defs = "".join(self.defs)
        if preview:  # a browser needs a real filter to show data-blur; the app does it with a RenderEffect
            defs += "".join(f'<filter id="b{i}" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="{l.blur}"/></filter>' for i, l in enumerate(self.layers) if l.blur)
        body = []
        for i, l in enumerate(self.layers):
            a = [f'id="{l.name}"', f'data-depth="{l.depth:.2f}"']
            if l.blur:
                a.append(f'data-blur="{l.blur}"')
                if preview:
                    a.append(f'filter="url(#b{i})"')
            if l.twinkle:
                a.append('data-twinkle="1"')
            if l.drift:
                a.append(f'data-drift="{l.drift[0]},{l.drift[1]}"')
            if l.opacity < 1:
                a.append(f'opacity="{l.opacity:.2f}"')
            body.append("<g " + " ".join(a) + ">" + "".join(l.items) + "</g>")
        return head + "<defs>" + defs + "</defs>" + "".join(body) + "</svg>\n"

    def check(self):
        text = self.svg()
        colors = {c.upper() for c in re.findall(r"#[0-9A-Fa-f]{6}", text)}
        assert colors <= self.allowed, f"{self.name}: colors outside the palette: {sorted(colors - self.allowed)}"
        paths = text.count("<path ")
        assert paths <= MAX_PATHS, f"{self.name}: {paths} paths"
        assert len(self.layers) <= MAX_LAYERS, f"{self.name}: {len(self.layers)} layers"
        assert sum(1 for l in self.layers if l.blur) <= 2, f"{self.name}: more than 2 blurred layers"
        assert len(text.encode()) <= MAX_BYTES, f"{self.name}: {len(text.encode())} bytes"
        return paths, len(text.encode())


# ---- pieces shared by the scenes ----

def stars(layer, rnd, n, y_max, y_min=0, big=5):
    for _ in range(n):
        x, y = rnd.uniform(0, W), rnd.uniform(y_min, y_max)
        layer.path(circle(x, y, rnd.choice((1.4, 1.8, 2.4, 3.0))), WHITE, rnd.uniform(0.35, 0.9))
    for _ in range(big):
        layer.path(sparkle(rnd.uniform(60, W - 60), rnd.uniform(y_min + 40, y_max), rnd.uniform(9, 16)), WHITE, rnd.uniform(0.6, 0.95))


def facets(layer, scene, pts, color, strength=0.22, reach=260, step=18):
    """Moonlit side of each peak: a soft wedge falling to the left of every local summit."""
    s = sample(pts, step)
    for i in range(2, len(s) - 2):
        if s[i][1] < s[i - 1][1] and s[i][1] <= s[i + 1][1] and s[i][1] < s[i - 2][1] - 2:
            px, py = s[i]
            left = [p for p in s[:i + 1] if p[0] >= px - reach]
            if len(left) < 3:
                continue
            d = poly(left, close=False) + f"L{f(px + reach * 0.10)} {f(py + reach * 0.9)}L{f(left[0][0])} {f(left[0][1] + reach * 0.35)}Z"
            layer.path(d, scene.lin(px, py, px - reach * 0.5, py + reach * 0.8, [(0, color, strength), (1, color, 0)]))


def mist(layer, scene, y, h, color=WHITE, strength=0.12, x0=-60, x1=W + 60):
    layer.path(rect(x0, y - h / 2, x1 - x0, h), scene.vert(y - h / 2, y + h / 2, [(0, color, 0), (0.5, color, strength), (1, color, 0)]))


def canopy(layer, rnd, cx, cy, r, dark, lit, lobes=6):
    """A tree crown: a cluster of round lobes, with a few lit lobes up and to the left."""
    pts = [(cx + rnd.uniform(-r, r) * 0.8, cy + rnd.uniform(-r, r) * 0.55, r * rnd.uniform(0.45, 0.75)) for _ in range(lobes)]
    layer.path("".join(circle(*p) for p in pts) + circle(cx, cy, r * 0.7), dark)
    layer.path("".join(circle(x - rr * 0.22, y - rr * 0.25, rr * 0.55) for x, y, rr in pts[:lobes // 2]), lit, 0.55)


def vignette(layer, scene, strength=0.4):
    for cx, cy in ((0, 0), (W, 0), (0, H), (W, H)):
        layer.path(rect(0, 0, W, H), scene.rad(cx, cy, 900, [(0, DEEP, strength), (1, DEEP, 0)]))


# ---- public scenes ----

def flash1():
    """Moon, ranges in mist and a pagoda by the lake."""
    s, rnd = Scene("flash1", 0.76), random.Random(11)
    horizon, moon = 1250, (690, 640, 285)

    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, H), s.vert(0, horizon, [(0, ACTION), (0.16, B3), (0.36, MID), (0.56, B4), (0.80, B5), (1, B4)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, H), s.rad(moon[0], moon[1], 760, [(0, B6, 0.55), (0.45, LIGHT, 0.22), (1, LIGHT, 0)]))
    glow.path(rect(0, 0, W, 700), s.vert(0, 700, [(0, B1, 0.45), (1, B1, 0)]))

    st = s.layer("stars", 0.05, twinkle=True)
    stars(st, rnd, 46, 520, big=4)

    orb = s.layer("orb", 0.08)
    for r, o in ((430, 0.07), (360, 0.10), (318, 0.16)):
        orb.path(circle(moon[0], moon[1], r), LIGHT, o)
    orb.path(circle(*moon), s.rad(moon[0] - 90, moon[1] - 110, 420, [(0, WHITE), (0.45, B6), (1, LIGHT)]))
    for dx, dy, r in ((-120, -60, 46), (70, -130, 30), (110, 40, 58), (-40, 110, 34), (-170, 70, 20), (20, -10, 22)):
        orb.path(ellipse(moon[0] + dx, moon[1] + dy, r, r * 0.86), B5, 0.20)
        orb.path(ellipse(moon[0] + dx + r * 0.12, moon[1] + dy + r * 0.14, r * 0.8, r * 0.66), B6, 0.25)
    orb.path(circle(*moon), s.vert(moon[1] + 40, moon[1] + moon[2], [(0, B5, 0), (1, B5, 0.75)]))  # the moon sinks into the haze

    clouds = s.layer("clouds", 0.12, drift=(24, 0))
    for cx, cy, w, h, o in ((250, 420, 420, 46, 0.30), (820, 330, 300, 34, 0.24), (560, 560, 520, 30, 0.28), (930, 760, 380, 26, 0.34), (160, 700, 300, 24, 0.22)):
        clouds.path(rect(cx - w / 2, cy - h / 2, w, h, h / 2), s.lin(cx - w / 2, 0, cx + w / 2, 0, [(0, B6, 0), (0.3, B6, o), (0.7, B6, o), (1, B6, 0)]))
    for x, y, k in ((430, 500, 1.0), (470, 478, 0.8), (392, 470, 0.7), (520, 520, 0.6)):  # birds crossing the moon
        clouds.path(f"M{f(x - 16 * k)} {f(y - 5 * k)}Q{f(x - 6 * k)} {f(y - 9 * k)} {f(x)} {f(y)}Q{f(x + 6 * k)} {f(y - 9 * k)} {f(x + 16 * k)} {f(y - 5 * k)}",
                    stroke=B2, sw=3 * k, so=0.7, cap="round", join="round")

    r1 = [(-40, 900), (90, 840), (210, 770), (300, 800), (420, 868), (560, 900), (700, 842), (800, 792), (900, 838), (1010, 880), (1120, 850)]
    r2 = [(-40, 990), (60, 960), (170, 905), (290, 940), (380, 985), (500, 930), (590, 880), (700, 930), (820, 990), (960, 950), (1120, 905)]
    far = s.layer("far", 0.20)
    far.path(ridge(r1, horizon), s.vert(760, 1150, [(0, B5), (0.6, B4), (1, B5)]))
    facets(far, s, r1, B6, 0.30)
    far.path(smooth(r1), stroke=B6, sw=2.5, so=0.5)
    far.path(ridge(r2, horizon), s.vert(880, 1200, [(0, B4), (0.55, MID), (1, B4)]))
    facets(far, s, r2, B5, 0.28)
    far.path(smooth(r2), stroke=B5, sw=2.5, so=0.45)

    m1 = s.layer("mist1", 0.25, drift=(-30, 0))
    mist(m1, s, 1000, 150, B6, 0.30)
    mist(m1, s, 900, 90, WHITE, 0.14)

    r3 = [(-40, 1090), (80, 1040), (200, 985), (310, 1030), (430, 1090), (540, 1060), (650, 1000), (760, 1050), (880, 1110), (1000, 1070), (1120, 1020)]
    r4 = [(-40, 1180), (70, 1150), (190, 1090), (300, 1060), (400, 1110), (520, 1170), (640, 1150), (740, 1110), (840, 1150), (960, 1190), (1120, 1160)]
    mid = s.layer("mid", 0.40)
    mid.path(ridge(r3, horizon), s.vert(980, 1250, [(0, B3), (0.6, MID), (1, B4)]))
    facets(mid, s, r3, B4, 0.30)
    mid.path(smooth(r3), stroke=B5, sw=3, so=0.45)
    mid.path(treeline(r4, horizon + 10, rnd, 4, 10, 16), s.vert(1060, 1260, [(0, ACTION), (0.7, B3), (1, MID)]))
    facets(mid, s, r4, B3, 0.34, reach=220)

    m2 = s.layer("mist2", 0.45, drift=(36, 0))
    mist(m2, s, 1200, 130, B6, 0.34)
    mist(m2, s, 1105, 70, WHITE, 0.10)

    # ---- water ----
    water = s.layer("water", 0.75)
    water.path(rect(0, horizon, W, H - horizon), s.vert(horizon, 2100, [(0, B4), (0.07, B3), (0.30, ACTION), (0.62, B1), (1, NIGHT)]))
    water.path(rect(0, horizon - 6, W, 30), s.vert(horizon - 6, horizon + 24, [(0, B6, 0), (0.4, B6, 0.55), (1, B6, 0)]))  # bright line where water meets mist
    for i in range(46):  # the moon on the water: broken streaks that widen and fade towards us
        t = i / 45
        y = horizon + 26 + t ** 1.25 * 560
        w = (60 + 300 * t) * rnd.uniform(0.45, 1.0)
        x = moon[0] - 20 + rnd.uniform(-1, 1) * (20 + 90 * t)
        h = 5 + 7 * t
        water.path(rect(x - w / 2, y, w, h, h / 2), B6, 0.62 * (1 - t) ** 1.3 + 0.05)
    for i in range(34):  # long ripples
        y = horizon + 40 + rnd.random() ** 0.8 * 900
        w = rnd.uniform(120, 420)
        x = rnd.uniform(-60, W)
        water.path(rect(x, y, w, 3.5, 1.7), B5 if y < 1700 else B3, rnd.uniform(0.08, 0.2))
    far_shore = [(-40, 1262), (60, 1244), (150, 1236), (240, 1246), (330, 1232), (430, 1250), (520, 1262)]
    water.path(treeline(far_shore, horizon + 16, rnd, 5, 11, 15), s.vert(1225, 1270, [(0, B2), (1, ACTION)]))
    water.path(mirror_y(ridge(far_shore, horizon + 8), horizon + 8), B2, 0.28)

    # ---- the pagoda on its islet (light comes from the upper left) ----
    sub = s.layer("subject", 0.55)
    cx, ground = 870, 1296
    islet = [(560, ground + 14), (640, ground - 10), (720, ground - 26), (800, ground - 30), (960, ground - 30), (1040, ground - 18), (1120, ground - 4)]
    refl = s.layer("reflection", 0.75, opacity=0.5)

    def tier(y_eave, hw, h, tw, body_hw, body_h, cols):
        top = y_eave - h
        body_top = y_eave + 4
        d_body = rect(cx - body_hw, body_top, body_hw * 2, body_h)
        sub.path(d_body, B1)
        sub.path(rect(cx - body_hw, body_top, body_hw * 0.8, body_h), B2)  # lit half
        gap = body_hw * 2 / cols
        for c in range(cols):  # glowing paper panels between dark columns
            x = cx - body_hw + gap * c + gap * 0.16
            sub.path(rect(x, body_top + body_h * 0.22, gap * 0.68, body_h * 0.56, 3), s.vert(body_top, body_top + body_h, [(0, B5), (1, B4)]), 0.92)
            sub.path(rect(x + gap * 0.31, body_top + body_h * 0.22, gap * 0.06, body_h * 0.56), B1, 0.8)
            sub.path(rect(x, body_top + body_h * 0.47, gap * 0.68, body_h * 0.05), B1, 0.8)
        sub.path(rect(cx - body_hw - 14, body_top + body_h - 12, body_hw * 2 + 28, 5, 2), B1)  # balcony rail
        for c in range(cols * 2 + 1):
            sub.path(rect(cx - body_hw - 12 + (body_hw * 2 + 24) * c / (cols * 2) - 1.5, body_top + body_h - 12, 3, 14), B1)
        d_roof = roof(cx, y_eave, hw, h, tw)
        sub.path(d_roof, s.vert(top, y_eave + 20, [(0, B2), (0.7, B1), (1, NIGHT)]))
        for k in range(1, 12):  # tile lines fanning from the ridge to the eave
            t = k / 12
            x_top, x_bot = cx - tw + 2 * tw * t, cx - hw * 0.94 + 2 * hw * 0.94 * t
            y_bot = y_eave - 4 - 16 * abs(2 * t - 1) ** 2.2 + 2
            sub.path(f"M{f(x_top)} {f(top + 3)}Q{f((x_top + x_bot) / 2)} {f((top + y_bot) / 2 + 12)} {f(x_bot)} {f(y_bot)}", stroke=B3, sw=1.6, so=0.38)
        sub.path(f"M{f(cx - tw)} {f(top)}Q{f(cx - hw * 0.52)} {f(y_eave - h * 0.12)} {f(cx - hw)} {f(y_eave - 16)}", stroke=B5, sw=3.5, so=0.85, cap="round")  # rim light
        sub.path(f"M{f(cx - tw)} {f(top + 1.5)}L{f(cx + tw)} {f(top + 1.5)}", stroke=B4, sw=3, so=0.7, cap="round")
        sub.path(f"M{f(cx - hw + 12)} {f(y_eave + 7)}Q{f(cx)} {f(y_eave + 21)} {f(cx + hw - 12)} {f(y_eave + 7)}", stroke=NIGHT, sw=5, so=0.55)  # shadow under the eave
        for d in (poly([(cx - body_hw, body_top), (cx + body_hw, body_top), (cx + body_hw, body_top + body_h), (cx - body_hw, body_top + body_h)]), d_roof):
            refl.path(mirror_y(d, ground + 6), B1)

    sub.path(treeline(islet, ground + 30, rnd, 6, 14, 16), s.vert(ground - 40, ground + 20, [(0, B2), (1, B1)]))
    for x, y, r in ((640, ground - 40, 44), (700, ground - 62, 56), (1020, ground - 58, 62), (1075, ground - 34, 48), (590, ground - 16, 34)):
        canopy(sub, rnd, x, y, r, B1, B3)
    sub.path(rect(cx - 150, ground - 52, 300, 26, 4), B1)  # stone base
    sub.path(rect(cx - 150, ground - 52, 300, 5, 2), B3, 0.6)
    sub.path(rect(cx - 130, ground - 74, 260, 24, 3), B1)
    sub.path(rect(cx - 130, ground - 74, 260, 4, 2), B3, 0.5)
    tier(ground - 162, 196, 60, 130, 112, 84, 5)
    tier(ground - 306, 158, 54, 100, 88, 78, 4)
    tier(ground - 440, 124, 78, 8, 64, 74, 3)
    top = ground - 440 - 78
    sub.path(rect(cx - 4, top - 96, 8, 100, 4), B1)  # finial
    for i, r in enumerate((15, 12, 9, 6)):
        sub.path(ellipse(cx, top - 14 - i * 20, r, 6), B1)
        sub.path(ellipse(cx - r * 0.3, top - 16 - i * 20, r * 0.5, 2.5), B4, 0.7)
    sub.path(circle(cx, top - 100, 7), B2)
    refl.path(mirror_y(treeline(islet, ground + 6, rnd, 6, 14, 16), ground + 6), B1)
    for i in range(26):  # the water breaks the reflection into bands
        y = ground + 26 + i * 17 + rnd.uniform(-3, 3)
        water_gap = rnd.uniform(160, 520)
        refl.path(rect(rnd.uniform(560, 1080 - water_gap * 0.5), y, water_gap, rnd.uniform(3, 7), 3), B3 if i < 9 else ACTION, 0.9)

    # ---- foreground: reeds and a pine bough, out of focus ----
    near = s.layer("near", 0.90)
    shore = [(-40, 1560), (60, 1520), (170, 1500), (260, 1530), (330, 1580), (380, 1640)]
    near.path(treeline(shore, H, rnd, 6, 16, 18), s.vert(1490, 1760, [(0, B1), (1, NIGHT)]))
    for bx, by, hgt in ((70, 1520, 250), (150, 1500, 330), (235, 1516, 210)):  # three pines on the near shore
        near.path(rect(bx - 5, by - hgt, 10, hgt + 10, 4), DEEP)
        for k in range(5):
            y = by - hgt + 16 + k * hgt * 0.15
            w = 46 + k * 22
            near.path(f"M{f(bx - w)} {f(y + 20)}Q{f(bx - w * 0.5)} {f(y - 4)} {f(bx)} {f(y - 16)}Q{f(bx + w * 0.5)} {f(y - 4)} {f(bx + w)} {f(y + 20)}Q{f(bx)} {f(y + 4)} {f(bx - w)} {f(y + 20)}Z", DEEP if k % 2 else B1)
            near.path(f"M{f(bx - w * 0.9)} {f(y + 15)}Q{f(bx - w * 0.5)} {f(y - 3)} {f(bx - 4)} {f(y - 14)}", stroke=B3, sw=2.5, so=0.5, cap="round")

    bloom = s.layer("bloom", 1.0, blur=7, drift=(-14, 10))
    for i in range(22):  # reeds leaning in from the bottom corners
        left = i % 2 == 0
        x = rnd.uniform(-20, 260) if left else rnd.uniform(820, 1100)
        base, tip = rnd.uniform(1820, 2000), rnd.uniform(1420, 1640)
        lean = rnd.uniform(20, 130) * (1 if left else -1)
        bloom.path(f"M{f(x)} {f(base)}Q{f(x + lean * 0.2)} {f((base + tip) / 2)} {f(x + lean)} {f(tip)}", stroke=DEEP, sw=rnd.uniform(7, 13), so=0.9, cap="round")
        if i % 3 == 0:
            bloom.path(ellipse(x + lean, tip + 14, 9, 30), DEEP, 0.9)

    motes = s.layer("motes", 0.9, drift=(10, -40), twinkle=True)
    for _ in range(22):
        x, y = rnd.uniform(40, W - 40), rnd.uniform(1180, 1760)
        r = rnd.uniform(1.5, 3.5)
        motes.path(circle(x, y, r), B6, rnd.uniform(0.35, 0.75))

    shade = s.layer("shade", 0.0)
    shade.path(rect(0, 1480, W, H - 1480), s.vert(1480, 2060, [(0, NIGHT, 0), (0.55, NIGHT, 0.82), (1, NIGHT, 1)]))
    vignette(shade, s, 0.34)
    return s


def rot(cx, cy, a, x, y):
    c, s = math.cos(a), math.sin(a)
    return cx + x * c - y * s, cy + x * s + y * c


def petal(cx, cy, a, length, width):
    """A cherry petal: a teardrop from the flower centre with a small notch at its tip, pointing along angle a."""
    p = lambda x, y: rot(cx, cy, a, x, y)
    pts = [p(0, 0), p(length * 0.35, -width * 0.62), p(length * 0.92, -width * 0.5), p(length, -width * 0.12), p(length * 0.9, 0),
           p(length, width * 0.12), p(length * 0.92, width * 0.5), p(length * 0.35, width * 0.62)]
    d = f"M{f(pts[0][0])} {f(pts[0][1])}"
    d += f"Q{f(pts[1][0])} {f(pts[1][1])} {f((pts[1][0] + pts[2][0]) / 2)} {f((pts[1][1] + pts[2][1]) / 2)}"
    d += f"Q{f(pts[2][0])} {f(pts[2][1])} {f(pts[3][0])} {f(pts[3][1])}"
    d += f"L{f(pts[4][0])} {f(pts[4][1])}L{f(pts[5][0])} {f(pts[5][1])}"
    d += f"Q{f(pts[6][0])} {f(pts[6][1])} {f((pts[6][0] + pts[7][0]) / 2)} {f((pts[6][1] + pts[7][1]) / 2)}"
    d += f"Q{f(pts[7][0])} {f(pts[7][1])} {f(pts[0][0])} {f(pts[0][1])}Z"
    return d


def loose_petal(cx, cy, a, r):
    """A single falling petal: an asymmetric oval."""
    p = lambda x, y: rot(cx, cy, a, x, y)
    a0, a1, a2, a3 = p(-r, 0), p(0, -r * 0.55), p(r, 0), p(0, r * 0.4)
    return (f"M{f(a0[0])} {f(a0[1])}Q{f(p(-r, -r * 0.5)[0])} {f(p(-r, -r * 0.5)[1])} {f(a1[0])} {f(a1[1])}"
            f"Q{f(p(r, -r * 0.6)[0])} {f(p(r, -r * 0.6)[1])} {f(a2[0])} {f(a2[1])}"
            f"Q{f(p(r * 0.6, r * 0.5)[0])} {f(p(r * 0.6, r * 0.5)[1])} {f(a3[0])} {f(a3[1])}"
            f"Q{f(p(-r * 0.7, r * 0.45)[0])} {f(p(-r * 0.7, r * 0.45)[1])} {f(a0[0])} {f(a0[1])}Z")


def blossom(layer, scene, rnd, cx, cy, r, open_=1.0):
    """A five-petal cherry flower lit from the upper left: petals with a white heart, a darker rim, a few stamens."""
    a0 = rnd.uniform(0, math.tau)
    for k in range(5):
        a = a0 + k * math.tau / 5
        d = petal(cx, cy, a, r * open_, r * 0.62)
        tip = rot(cx, cy, a, r, 0)
        layer.path(d, scene.lin(cx, cy, tip[0], tip[1], [(0, WHITE), (0.35, B6), (0.7, PINK), (1, PINK)]))
    layer.path(circle(cx, cy, r * 0.2), PINK, 0.9)
    for k in range(7):
        a = a0 + k * math.tau / 7 + 0.2
        x, y = rot(cx, cy, a, r * 0.34, 0)
        layer.path(f"M{f(cx)} {f(cy)}L{f(x)} {f(y)}", stroke=PINK, sw=1.6, so=0.9, cap="round")
        layer.path(circle(x, y, 2.2), WHITE, 0.95)


def bud(layer, scene, cx, cy, a, r):
    d = petal(cx, cy, a, r, r * 0.7)
    tip = rot(cx, cy, a, r, 0)
    layer.path(d, scene.lin(cx, cy, tip[0], tip[1], [(0, PINK), (1, B6)]))


def branch_path(pts, w0, w1):
    """A tapering twig: a filled shape around the smooth line through pts, from width w0 to w1."""
    s = sample(pts, 14)
    left, right = [], []
    for i, (x, y) in enumerate(s):
        a = s[min(i + 1, len(s) - 1)]
        b = s[max(i - 1, 0)]
        dx, dy = a[0] - b[0], a[1] - b[1]
        n = math.hypot(dx, dy) or 1
        w = (w0 + (w1 - w0) * i / (len(s) - 1)) / 2
        left.append((x - dy / n * w, y + dx / n * w))
        right.append((x + dy / n * w, y - dx / n * w))
    return poly(left + list(reversed(right)))


def flash2():
    """N Seoul Tower at night on its wooded hill, a cherry bough in the foreground and petals falling."""
    s, rnd = Scene("flash2", 0.56, accents=(RED, PINK)), random.Random(22)
    cx, summit = 548, 880

    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, H), s.vert(0, 1500, [(0, NIGHT), (0.22, B1), (0.48, B2), (0.72, ACTION), (1, B3)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, H), s.rad(cx, summit + 40, 900, [(0, B5, 0.55), (0.35, B4, 0.28), (1, B3, 0)]))
    glow.path(rect(0, 0, W, H), s.rad(cx, 520, 420, [(0, B6, 0.22), (1, B6, 0)]))

    st = s.layer("stars", 0.05, twinkle=True)
    stars(st, rnd, 90, 820, big=7)

    clouds = s.layer("clouds", 0.12, drift=(-26, 0))
    for x, y, w, h, o in ((180, 560, 460, 36, 0.20), (890, 700, 420, 30, 0.18), (420, 760, 520, 24, 0.14), (980, 470, 300, 22, 0.14)):
        clouds.path(rect(x - w / 2, y - h / 2, w, h, h / 2), s.lin(x - w / 2, 0, x + w / 2, 0, [(0, B5, 0), (0.3, B5, o), (0.7, B5, o), (1, B5, 0)]))

    # distant ranges either side of the hill
    far = s.layer("far", 0.20)
    r1 = [(-40, 1110), (90, 1060), (200, 1020), (300, 1050), (380, 1090), (470, 1110)]
    r2 = [(640, 1110), (740, 1070), (840, 1030), (950, 1050), (1040, 1010), (1120, 1040)]
    for r in (r1, r2):
        far.path(treeline(r, 1400, rnd, 3, 8, 14), s.vert(1000, 1300, [(0, B3), (0.6, ACTION), (1, B2)]))
        far.path(smooth(r), stroke=B4, sw=2, so=0.35)
    m1 = s.layer("mist1", 0.25, drift=(30, 0))
    mist(m1, s, 1120, 120, B5, 0.30)

    # ---- the tower (light from the upper left) ----
    sub = s.layer("subject", 0.55)
    base = summit - 6
    # base building
    sub.path(rect(cx - 62, base - 34, 124, 40, 6), s.vert(base - 34, base + 6, [(0, B6), (1, B4)]))
    sub.path(rect(cx + 8, base - 34, 54, 40, 6), B4, 0.55)
    for k in range(6):
        sub.path(rect(cx - 52 + k * 18, base - 24, 9, 12, 2), B6, 0.9)
    sub.path(rect(cx - 70, base - 40, 140, 8, 4), WHITE, 0.9)
    # shaft: slightly tapering, lit on the left
    shaft_top, shaft_bot = 600, base - 40
    sub.path(poly([(cx - 22, shaft_top), (cx + 22, shaft_top), (cx + 30, shaft_bot), (cx - 30, shaft_bot)]), s.lin(cx - 30, 0, cx + 30, 0, [(0, WHITE), (0.45, B6), (0.7, B5), (1, B4)]))
    for k in range(1, 9):
        y = shaft_top + (shaft_bot - shaft_top) * k / 9
        sub.path(rect(cx - 26, y, 52, 2.5), B4, 0.35)
    sub.path(poly([(cx - 22, shaft_top), (cx - 14, shaft_top), (cx - 20, shaft_bot), (cx - 30, shaft_bot)]), WHITE, 0.55)
    # observation pod: stacked rings
    for y, hw, h, col in ((598, 46, 14, B5), (582, 58, 18, B6), (562, 64, 22, WHITE), (540, 60, 22, B6), (522, 50, 18, B5), (508, 38, 14, B6)):
        sub.path(rect(cx - hw, y - h, hw * 2, h, h / 2), s.lin(cx - hw, 0, cx + hw, 0, [(0, WHITE), (0.5, col), (1, B4)]))
    for k in range(9):  # lit windows round the restaurant ring
        x = cx - 56 + k * 14
        sub.path(rect(x, 546, 8, 9, 2), B6, 0.95)
        sub.path(rect(x, 546, 8, 9, 2), WHITE, 0.6)
    sub.path(rect(cx - 64, 562, 128, 3), B4, 0.6)
    # antenna mast
    sub.path(rect(cx - 10, 420, 20, 90, 4), s.lin(cx - 10, 0, cx + 10, 0, [(0, WHITE), (1, B4)]))
    sub.path(rect(cx - 6, 330, 12, 96, 3), s.lin(cx - 6, 0, cx + 6, 0, [(0, WHITE), (1, B4)]))
    sub.path(rect(cx - 3, 250, 6, 84, 3), B6)
    for y in (440, 470, 360, 390):
        sub.path(rect(cx - 12, y, 24, 4, 2), B5)
    sub.path(circle(cx, 248, 4), RED)
    sub.path(circle(cx, 248, 12), RED, 0.25)
    sub.path(circle(cx, 248, 26), RED, 0.10)
    # halo of the floodlights around the pod
    sub.path(circle(cx, 560, 120), s.rad(cx, 560, 140, [(0, WHITE, 0.25), (1, WHITE, 0)]))
    # the red-and-white lattice mast to the right
    mx, mtop = 742, 680
    mbot = summit + 66
    sub.path(poly([(mx - 4, mtop), (mx + 4, mtop), (mx + 14, mbot), (mx - 14, mbot)]), B1)
    for k in range(9):
        y0 = mtop + (mbot - mtop) * k / 9
        y1 = mtop + (mbot - mtop) * (k + 1) / 9
        w0 = 4 + 10 * k / 9
        w1 = 4 + 10 * (k + 1) / 9
        sub.path(poly([(mx - w0, y0), (mx + w0, y0), (mx + w1, y1), (mx - w1, y1)]), RED if k % 2 == 0 else B6, 0.9)
        sub.path(f"M{f(mx - w0)} {f(y0)}L{f(mx + w1)} {f(y1)}M{f(mx + w0)} {f(y0)}L{f(mx - w1)} {f(y1)}", stroke=B1, sw=1.6, so=0.7)
    sub.path(circle(mx, mtop - 6, 3.5), RED)
    sub.path(circle(mx, mtop - 6, 14), RED, 0.2)

    # ---- the wooded hill (Namsan) ----
    hill = s.layer("mid", 0.40)
    hl = [(-40, 1210), (90, 1150), (220, 1060), (340, 980), (440, 916), (548, summit), (660, 912), (780, 980), (900, 1060), (1010, 1130), (1120, 1180)]
    hill.path(treeline(hl, H, rnd, 5, 13, 16), s.vert(summit, 1500, [(0, B2), (0.4, B1), (1, NIGHT)]))
    hill.path(treeline(hl, H, rnd, 5, 13, 16), s.rad(380, 960, 520, [(0, B3, 0.55), (1, B3, 0)]))  # glow on the side facing the light
    hill.path(smooth(hl), stroke=B4, sw=3, so=0.5)
    for row in range(7):  # forest texture: rows of small crowns following the slope, fading downhill (one path per row)
        dark, lit = [], []
        for _ in range(26):
            x = rnd.uniform(-20, W + 20)
            k = min(range(len(hl) - 1), key=lambda j: abs((hl[j][0] + hl[j + 1][0]) / 2 - x))
            (x0, y0), (x1, y1) = hl[k], hl[k + 1]
            u = (x - x0) / ((x1 - x0) or 1)
            y = y0 + (y1 - y0) * max(0, min(1, u)) + 30 + row * 48 + rnd.uniform(-10, 10)
            rr = rnd.uniform(7, 14)
            dark.append(circle(x, y, rr))
            lit.append(circle(x - rr * 0.3, y - rr * 0.35, rr * 0.45))
        hill.path("".join(dark), B2, 0.22 * (1 - row / 7))
        hill.path("".join(lit), B3, 0.18 * (1 - row / 7))
    for x in (cx - 170, cx - 110, cx + 120, cx + 190):  # path lamps up the hill
        y = summit + 40 + abs(x - cx) * 0.55
        hill.path(circle(x, y, 2.6), B6, 0.9)
        hill.path(circle(x, y, 10), B6, 0.18)

    m2 = s.layer("mist2", 0.45, drift=(-34, 0))
    mist(m2, s, 1240, 160, B4, 0.18)
    low = [(-40, 1720), (120, 1690), (260, 1660), (400, 1690), (540, 1730), (690, 1700), (830, 1660), (980, 1690), (1120, 1720)]
    m2.path(treeline(low, H, rnd, 4, 10, 15), s.vert(1650, 1900, [(0, B1, 0.9), (1, NIGHT, 0.9)]))
    m2.path(smooth(low), stroke=B3, sw=2, so=0.35)
    mist(m2, s, 1790, 140, B4, 0.16)

    # ---- low ranges at the bottom ----
    near = s.layer("near", 0.75)
    n1 = [(-40, 1990), (110, 1930), (260, 1880), (380, 1920), (480, 1960), (600, 1900), (720, 1860), (840, 1900), (960, 1950), (1120, 1910)]
    n2 = [(-40, 2120), (90, 2080), (210, 2040), (330, 2070), (460, 2110), (580, 2080), (700, 2040), (820, 2060), (950, 2100), (1120, 2070)]
    near.path(ridge(n1, H), s.vert(1860, 2200, [(0, ACTION), (0.5, B2), (1, B1)]))
    near.path(ridge(n1, H), s.rad(300, 1900, 420, [(0, B3, 0.45), (1, B3, 0)]))
    near.path(smooth(n1), stroke=B4, sw=2.5, so=0.45)
    mist(near, s, 2000, 120, B5, 0.20)
    near.path(treeline(n2, H, rnd, 5, 12, 15), s.vert(2040, 2400, [(0, B1), (1, NIGHT)]))

    # ---- cherry bough, top right ----
    bough = s.layer("bough", 0.9, drift=(-6, 6))
    main = [(1150, 20), (1060, 70), (960, 130), (880, 205), (800, 290), (740, 340)]
    bough.path(branch_path(main, 46, 10), s.lin(1150, 20, 740, 340, [(0, DEEP), (1, NIGHT)]))
    twigs = (([(1000, 100), (940, 60), (870, 30)], 16, 4), ([(910, 175), (870, 240), (850, 330)], 14, 4),
             ([(1070, 66), (1090, 160), (1060, 250)], 16, 4), ([(830, 250), (765, 240), (700, 210)], 12, 3),
             ([(780, 310), (760, 360), (730, 400)], 9, 3))
    for pts, w0, w1 in twigs:
        bough.path(branch_path(pts, w0, w1), DEEP)
    for pts, w in [(main, 3)] + [(t[0], 1.6) for t in twigs]:  # moonlit upper edge only
        lit = [(x - 2, y - 4) for x, y in sample(pts, 14)]
        bough.path(smooth(lit[::3] + [lit[-1]]), stroke=B3, sw=w, so=0.55, cap="round")
    for x, y in ((1000, 100), (910, 175), (830, 250), (1070, 66)):  # knots where twigs leave the bough
        bough.path(circle(x, y, 9), DEEP)
    for x, y, r in ((1020, 70, 46), (930, 120, 40), (870, 200, 44), (1080, 200, 40), (800, 280, 34), (960, 40, 30),
                    (850, 330, 30), (730, 230, 28), (1040, 270, 32), (880, 60, 24)):
        blossom(bough, s, rnd, x, y, r)
    for x, y, a, r in ((760, 300, 2.6, 18), (990, 230, 1.9, 16), (840, 30, 3.6, 14), (690, 210, 3.0, 14), (1100, 120, 0.4, 16)):
        bud(bough, s, x, y, a, r)

    bloom = s.layer("bloom", 1.0, blur=9, drift=(-20, 30))
    for x, y, r in ((1050, 380, 70), (960, 0, 64), (1100, 300, 58)):
        blossom(bloom, s, rnd, x, y, r)

    motes = s.layer("motes", 0.9, drift=(-60, 170), twinkle=True)
    for _ in range(26):
        x, y = rnd.uniform(80, W - 40), rnd.uniform(320, 1900)
        motes.path(loose_petal(x, y, rnd.uniform(0, math.tau), rnd.uniform(7, 13)), PINK, rnd.uniform(0.55, 0.9))

    shade = s.layer("shade", 0.0)
    shade.path(rect(0, 1120, W, 520), s.vert(1120, 1640, [(0, NIGHT, 0), (0.5, NIGHT, 0.22), (1, NIGHT, 0)]))  # calm band behind the title
    shade.path(rect(0, 2160, W, 240), s.vert(2160, H, [(0, NIGHT, 0), (1, NIGHT, 0.9)]))
    vignette(shade, s, 0.34)
    return s


def flash3():
    """The taegeuk rising over a palace hall at dusk, with ranges either side."""
    s, rnd = Scene("flash3", 0.56, accents=(RED, PINK, LAV)), random.Random(33)
    tc, tr = (540, 640), 470

    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, H), s.vert(0, H, [(0, NIGHT), (0.2, B1), (0.45, B2), (0.7, ACTION), (0.86, B2), (1, NIGHT)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, H), s.rad(tc[0], tc[1], 900, [(0, LAV, 0.22), (0.4, B3, 0.18), (1, B3, 0)]))
    glow.path(rect(0, 0, W, H), s.rad(540, 2050, 700, [(0, B4, 0.4), (1, B4, 0)]))

    st = s.layer("stars", 0.05, twinkle=True)
    stars(st, rnd, 70, 1400, big=5)

    # ---- the taegeuk (a wide halo, then the two commas) ----
    orb = s.layer("orb", 0.08)
    for r, o in ((tr + 150, 0.06), (tr + 90, 0.09), (tr + 40, 0.14)):
        orb.path(circle(tc[0], tc[1], r), B4, o)
    x0, y0 = tc
    r, h = tr, tr / 2
    a = math.radians(-28)  # the dividing S tilted like the flag
    p = lambda x, y: rot(x0, y0, a, x, y)
    top_l, top_r = p(-r, 0), p(r, 0)
    mid_l, mid_r = p(-h, 0), p(h, 0)
    # upper comma (red): big half-circle on top, then the S through the centre
    d_red = (f"M{f(top_l[0])} {f(top_l[1])}A{f(r)} {f(r)} 0 0 1 {f(top_r[0])} {f(top_r[1])}"
             f"A{f(h)} {f(h)} 0 0 1 {f(x0)} {f(y0)}A{f(h)} {f(h)} 0 0 0 {f(top_l[0])} {f(top_l[1])}Z")
    d_blue = (f"M{f(top_l[0])} {f(top_l[1])}A{f(r)} {f(r)} 0 0 0 {f(top_r[0])} {f(top_r[1])}"
              f"A{f(h)} {f(h)} 0 0 1 {f(x0)} {f(y0)}A{f(h)} {f(h)} 0 0 0 {f(top_l[0])} {f(top_l[1])}Z")
    up = p(0, -r)
    dn = p(0, r)
    ul, lr = p(-r, -r), p(r, r * 0.4)
    orb.path(d_red, s.lin(ul[0], ul[1], lr[0], lr[1], [(0, RED), (0.35, RED), (0.65, PINK), (1, LAV)]))
    orb.path(d_blue, s.lin(ul[0], ul[1], dn[0], dn[1], [(0, B3), (0.45, ACTION), (1, SHADE)]))
    orb.path(circle(x0, y0, r), stroke=B6, sw=4, so=0.45)
    orb.path(f"M{f(top_l[0])} {f(top_l[1])}A{f(r)} {f(r)} 0 0 1 {f(top_r[0])} {f(top_r[1])}", stroke=PINK, sw=6, so=0.5, cap="round")
    # inner light on the red comma, a soft sheen
    hl = p(-r * 0.35, -r * 0.55)
    orb.path(circle(x0, y0, r), s.rad(hl[0], hl[1], r * 0.8, [(0, WHITE, 0.22), (1, WHITE, 0)]))
    # the lower half sinks into the dusk
    orb.path(circle(x0, y0, r), s.vert(y0 + r * 0.2, y0 + r, [(0, NIGHT, 0), (1, NIGHT, 0.5)]))

    clouds = s.layer("clouds", 0.12, drift=(28, 0))
    for x, y, w, hh, o in ((200, 1060, 560, 40, 0.20), (850, 1000, 520, 34, 0.18), (520, 1160, 700, 30, 0.16), (930, 380, 300, 26, 0.14)):
        clouds.path(rect(x - w / 2, y - hh / 2, w, hh, hh / 2), s.lin(x - w / 2, 0, x + w / 2, 0, [(0, B5, 0), (0.3, B5, o), (0.7, B5, o), (1, B5, 0)]))

    m0 = s.layer("mist1", 0.25, drift=(-30, 0))
    mist(m0, s, tc[1] + tr * 0.75, 240, B5, 0.22)
    mist(m0, s, 1250, 200, B4, 0.20)

    far = s.layer("far", 0.20)
    l1 = [(-40, 2020), (60, 1960), (160, 1920), (260, 1960), (340, 2010)]
    l2 = [(740, 2010), (830, 1950), (930, 1910), (1030, 1950), (1120, 1930)]
    for rr in (l1, l2):
        far.path(ridge(rr, H), s.vert(1900, 2200, [(0, B3), (1, B1)]))
        facets(far, s, rr, B4, 0.3, reach=160)
        far.path(smooth(rr), stroke=B4, sw=2.5, so=0.4)
    far.path(treeline([(-40, 2090), (100, 2070), (240, 2084), (360, 2100)], H, rnd, 5, 11, 14), B1)
    far.path(treeline([(720, 2100), (850, 2080), (980, 2072), (1120, 2086)], H, rnd, 5, 11, 14), B1)

    # ---- the palace hall (two roofs, lit arches) ----
    sub = s.layer("subject", 0.55)
    cx, ground = 540, 2120
    sub.path(rect(cx - 330, ground - 20, 660, 26, 4), s.vert(ground - 20, ground + 6, [(0, B3), (1, B1)]))  # stone terrace
    sub.path(rect(cx - 330, ground - 20, 660, 4, 2), B5, 0.6)
    for k in range(9):  # steps
        sub.path(rect(cx - 60 + k * 2, ground + 6 + k * 6, 120 - k * 4, 4), B2, 0.8)
    body_top, body_h = ground - 150, 130
    sub.path(rect(cx - 270, body_top, 540, body_h), s.vert(body_top, ground, [(0, B2), (1, B1)]))
    arches = 7
    gap = 540 / arches
    for k in range(arches):  # lit arched doorways with a warm-cool glow
        x = cx - 270 + gap * k + gap * 0.18
        w = gap * 0.64
        top = body_top + 34
        dd = f"M{f(x)} {f(ground - 20)}L{f(x)} {f(top + w / 2)}A{f(w / 2)} {f(w / 2)} 0 0 1 {f(x + w)} {f(top + w / 2)}L{f(x + w)} {f(ground - 20)}Z"
        sub.path(dd, s.vert(top, ground - 20, [(0, B6), (0.5, B5), (1, B4)]), 0.92)
        sub.path(circle(x + w / 2, top + 40, w), s.rad(x + w / 2, top + 40, w * 1.2, [(0, B6, 0.35), (1, B6, 0)]))
    for k in range(arches + 1):  # columns
        sub.path(rect(cx - 270 + gap * k - 5, body_top, 10, body_h - 20), B1)
    # lower roof
    y1 = body_top - 6
    d1 = roof(cx, y1, 360, 70, 300, up=22, sag=12)
    sub.path(d1, s.vert(y1 - 70, y1 + 16, [(0, B3), (0.6, B2), (1, B1)]))
    for k in range(1, 20):
        t = k / 20
        xt, xb = cx - 300 + 600 * t, cx - 340 + 680 * t
        sub.path(f"M{f(xt)} {f(y1 - 66)}L{f(xb)} {f(y1 - 2 - 14 * abs(2 * t - 1) ** 2.2)}", stroke=B4, sw=1.6, so=0.30)
    sub.path(f"M{f(cx - 250)} {f(y1 - 36)}Q{f(cx - 330)} {f(y1 - 14)} {f(cx - 360)} {f(y1 - 22)}", stroke=B5, sw=3.5, so=0.8, cap="round")
    # upper hall and roof
    ub_top = y1 - 140
    sub.path(rect(cx - 190, ub_top, 380, 76), s.vert(ub_top, y1 - 60, [(0, B2), (1, B1)]))
    for k in range(9):
        x = cx - 180 + k * 42
        sub.path(rect(x + 6, ub_top + 18, 28, 36, 3), B5, 0.85)
        sub.path(rect(x + 19, ub_top + 18, 2.5, 36), B1, 0.8)
    y2 = ub_top - 4
    d2 = roof(cx, y2, 270, 84, 150, up=24, sag=10)
    sub.path(d2, s.vert(y2 - 84, y2 + 14, [(0, B3), (0.6, B2), (1, B1)]))
    for k in range(1, 16):
        t = k / 16
        xt, xb = cx - 150 + 300 * t, cx - 254 + 508 * t
        sub.path(f"M{f(xt)} {f(y2 - 80)}L{f(xb)} {f(y2 - 2 - 16 * abs(2 * t - 1) ** 2.2)}", stroke=B4, sw=1.6, so=0.30)
    sub.path(f"M{f(cx - 150)} {f(y2 - 84)}L{f(cx + 150)} {f(y2 - 84)}", stroke=B5, sw=4, so=0.8, cap="round")
    sub.path(f"M{f(cx - 150)} {f(y2 - 84)}Q{f(cx - 270 * 0.52)} {f(y2 - 10)} {f(cx - 270)} {f(y2 - 24)}", stroke=B5, sw=3.5, so=0.8, cap="round")
    for xx in (cx - 150, cx + 150):  # ridge ornaments
        sub.path(ellipse(xx, y2 - 92, 10, 14), B2)
    sub.path(rect(cx - 330, ground - 22, 660, 3), B5, 0.5)
    # a lone figure in the courtyard, faceless
    fx = cx - 190
    sub.path(circle(fx, ground + 40, 7), B1)
    sub.path(f"M{f(fx - 9)} {f(ground + 48)}Q{f(fx)} {f(ground + 44)} {f(fx + 9)} {f(ground + 48)}L{f(fx + 13)} {f(ground + 86)}L{f(fx - 13)} {f(ground + 86)}Z", B1)

    ground_l = s.layer("ground", 0.75)
    ground_l.path(rect(0, ground + 6, W, H - ground), s.vert(ground, H, [(0, B2), (1, NIGHT)]))
    for k in range(10):  # paving lines in perspective
        y = ground + 30 + k * k * 3.2
        ground_l.path(rect(0, y, W, 2), B3, 0.25 * (1 - k / 10))
    for k in range(-6, 7):
        ground_l.path(f"M{f(cx + k * 30)} {f(ground + 8)}L{f(cx + k * 170)} {f(H)}", stroke=B3, sw=1.5, so=0.18)
    ground_l.path(rect(cx - 330, ground + 8, 660, 140), s.vert(ground + 8, ground + 148, [(0, B5, 0.18), (1, B5, 0)]))  # glow of the arches on the paving

    motes = s.layer("motes", 0.9, drift=(12, -50), twinkle=True)
    for _ in range(22):
        x, y = rnd.uniform(60, W - 60), rnd.uniform(1500, 2100)
        motes.path(circle(x, y, rnd.uniform(1.5, 3.2)), B6, rnd.uniform(0.3, 0.7))

    shade = s.layer("shade", 0.0)
    shade.path(rect(0, 1150, W, 560), s.vert(1150, 1710, [(0, NIGHT, 0), (0.5, NIGHT, 0.34), (1, NIGHT, 0)]))
    shade.path(rect(0, 2260, W, 140), s.vert(2260, H, [(0, NIGHT, 0), (1, NIGHT, 0.85)]))
    vignette(shade, s, 0.34)
    return s


PUBLIC = [flash1, flash2, flash3]


def write(scenes, preview):
    OUT.mkdir(parents=True, exist_ok=True)
    for make in scenes:
        s = make()
        paths, size = s.check()
        (OUT / f"{s.name}.svg").write_text(s.svg())
        if preview:
            p = ROOT / "build/splash-preview"
            p.mkdir(parents=True, exist_ok=True)
            (p / f"{s.name}.svg").write_text(s.svg(preview=True))
        print(f"{s.name}: {len(s.layers)} layers, {paths} paths, {size // 1024} KB")


if __name__ == "__main__":
    write(PUBLIC, "--preview" in sys.argv)
