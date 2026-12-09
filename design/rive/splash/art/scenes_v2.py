"""Phase 19A: richer versions of the public launch scenes flash2 (N Seoul Tower) and flash1 (pagoda by the lake).

Reads, never changes, tools/design/splash_vector.py: each scene starts from the app's own drawing and adds the
detail of design/splash.md §4 that a flat SVG for Canvas had to leave out (grain, brush hatching, rim light,
small things to find). Writes art/flash2_v2.svg and art/flash1_v2.svg; `rive svg` turns each into markup once,
and the animation is written by hand in the .rml (no script writes markup).

    python3 design/rive/splash/art/scenes_v2.py
"""
import math
import random
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parents[3] / "tools/design"))
import splash_vector as sv  # noqa: E402
from splash_vector import (W, H, NIGHT, DEEP, ACTION, MID, WHITE, B1, B2, B3, B4, B5, B6, RED, PINK,  # noqa: E402
                           circle, ellipse, rect, poly, smooth, sparkle)


def layer(s, name):
    return next(l for l in s.layers if l.name == name)


def insert_layer(s, name, depth, after, **kw):
    """A new layer drawn right after (on top of) `after`."""
    l = sv.Layer(s, name, depth, kw.get("blur", 0), kw.get("twinkle", False), kw.get("drift"), kw.get("opacity", 1.0))
    s.layers.insert(s.layers.index(layer(s, after)) + 1, l)
    return l


def grain(l, rnd, y0, y1, n, color, op):
    """Vector grain: many sub-pixel specks in one path, so it costs one shape."""
    l.path("".join(circle(rnd.uniform(0, W), rnd.uniform(y0, y1), rnd.uniform(0.6, 1.4)) for _ in range(n)), color, op)


def hatch(l, rnd, ridge_pts, n, depth, color, op, length=(18, 42)):
    """Brush hatching under a ridge: short curved strokes that follow the slope, one path."""
    s = sv.sample(ridge_pts, 10)
    d = []
    for _ in range(n):
        i = rnd.randrange(1, len(s) - 1)
        (x0, y0), (x1, y1) = s[i - 1], s[i + 1]
        slope = (y1 - y0) / ((x1 - x0) or 1)
        x = s[i][0] + rnd.uniform(-8, 8)
        y = s[i][1] + rnd.uniform(14, depth)
        L = rnd.uniform(*length)
        dx = L / math.sqrt(1 + slope * slope)
        d.append(f"M{sv.f(x - dx / 2)} {sv.f(y - slope * dx / 2)}Q{sv.f(x)} {sv.f(y + 3)} {sv.f(x + dx / 2)} {sv.f(y + slope * dx / 2)}")
    l.path("".join(d), stroke=color, sw=1.6, so=op, cap="round")


def bird(x, y, k):
    return (f"M{sv.f(x - 16 * k)} {sv.f(y - 5 * k)}Q{sv.f(x - 6 * k)} {sv.f(y - 9 * k)} {sv.f(x)} {sv.f(y)}"
            f"Q{sv.f(x + 6 * k)} {sv.f(y - 9 * k)} {sv.f(x + 16 * k)} {sv.f(y - 5 * k)}")


# ---- flash2: N Seoul Tower ----

def flash2():
    s, rnd = sv.flash2(), random.Random(222)
    s.name = "flash2_v2"
    cx, summit = 548, 880

    grain(layer(s, "sky"), rnd, 0, 1300, 260, WHITE, 0.12)
    grain(layer(s, "sky"), rnd, 0, 1300, 160, DEEP, 0.2)

    # searchlight beams from the pod: soft wedges, swept by the animation
    rays = insert_layer(s, "rays", 0.10, "glow")
    for ang, length, op in ((-0.42, 900, 0.10), (0.30, 1000, 0.08), (-0.05, 760, 0.06)):
        tipx, tipy = cx + math.sin(ang) * length, 560 - math.cos(ang) * length
        spread = 90
        px, py = math.cos(ang) * spread, math.sin(ang) * spread
        rays.path(poly([(cx - 6, 556), (cx + 6, 556), (tipx + px, tipy + py), (tipx - px, tipy - py)]),
                  s.lin(cx, 556, tipx, tipy, [(0, WHITE, op * 2.2), (0.6, B6, op), (1, B6, 0)]))

    st = layer(s, "stars")
    st.path("M120 140L360 250", stroke=WHITE, sw=2.2, so=0.0)  # the shooting star's path: drawn by the animation
    shoot = insert_layer(s, "shootingstar", 0.05, "stars")
    shoot.path("M140 150L330 240", stroke=s.lin(140, 150, 330, 240, [(0, WHITE, 0), (1, WHITE, 0.95)]), sw=3, cap="round")
    shoot.path(circle(330, 240, 3.2), WHITE)
    shoot.path(circle(330, 240, 10), WHITE, 0.25)

    clouds = layer(s, "clouds")
    clouds.path(bird(330, 650, 0.9) + bird(368, 628, 0.7), stroke=B1, sw=2.6, so=0.65, cap="round", join="round")

    sub = layer(s, "subject")
    base = summit - 6
    shaft_top, shaft_bot = 600, base - 40
    # shadow side and a rim of light on the right edge of the shaft and pod
    sub.path(poly([(cx + 8, shaft_top), (cx + 22, shaft_top), (cx + 30, shaft_bot), (cx + 12, shaft_bot)]), B3, 0.35)
    sub.path(f"M{cx + 22} {shaft_top}L{cx + 30} {shaft_bot}", stroke=B6, sw=1.4, so=0.7)
    for y, hw in ((582, 58), (562, 64), (540, 60)):
        sub.path(f"M{cx + hw - 6} {y - 14}Q{cx + hw + 1} {y - 8} {cx + hw - 6} {y - 2}", stroke=WHITE, sw=1.6, so=0.6, cap="round")
    # railing round the observation deck
    sub.path("".join(rect(cx - 62 + k * 8, 512, 1.6, 10) for k in range(16)), B4, 0.7)
    sub.path(rect(cx - 64, 510, 128, 2.2), B6, 0.8)
    # love locks on the fence at the foot of the tower (a detail to find)
    fence_y = base - 2
    sub.path(rect(cx - 120, fence_y - 10, 240, 2.4), B5, 0.8)
    sub.path("".join(rect(cx - 120 + k * 12, fence_y - 10, 1.6, 14) for k in range(21)), B4, 0.8)
    for k in range(26):
        x = cx - 116 + rnd.uniform(0, 232)
        y = fence_y - 6 + rnd.uniform(-2, 5)
        col = (RED, PINK, B6, WHITE)[k % 4]
        sub.path(rect(x, y, 5, 6, 1.5), col, 0.95)
    # beacon halos (animated blink)
    beacon = insert_layer(s, "beacons", 0.55, "subject")
    beacon.path(circle(cx, 248, 30), RED, 0.35)
    beacon.path(circle(742, 674, 18), RED, 0.35)

    hill = layer(s, "mid")
    hl = [(-40, 1210), (90, 1150), (220, 1060), (340, 980), (440, 916), (548, summit), (660, 912), (780, 980), (900, 1060), (1010, 1130), (1120, 1180)]
    hatch(hill, rnd, hl, 260, 300, B3, 0.32)
    hatch(hill, rnd, hl, 160, 420, B1, 0.45)
    # the cable car climbing the left slope
    hill.path("M120 1250L420 940", stroke=B6, sw=1.6, so=0.55)
    for t, op in ((0.38, 1.0), (0.74, 0.9)):
        x, y = 120 + 300 * t, 1250 - 310 * t
        hill.path(f"M{sv.f(x)} {sv.f(y)}L{sv.f(x)} {sv.f(y + 14)}", stroke=B6, sw=1.6, so=0.8)
        hill.path(rect(x - 13, y + 14, 26, 18, 4), s.vert(y + 14, y + 32, [(0, B6), (1, B4)]), op)
        hill.path(rect(x - 9, y + 18, 18, 6, 1.5), B2, 0.8)
        hill.path(circle(x, y + 22, 26), B6, 0.10)

    # Seoul's lights in the low ranges, twinkling
    city = insert_layer(s, "city", 0.70, "near", twinkle=True)
    d_white, d_soft = [], []
    for _ in range(140):
        x = rnd.uniform(0, W)
        y = rnd.uniform(1960, 2200) + (60 if x < 300 else 0)
        r = rnd.uniform(1.0, 2.4)
        d_white.append(circle(x, y, r))
        if rnd.random() < 0.25:
            d_soft.append(circle(x, y, r * 4))
    city.path("".join(d_white), B6, 0.85)
    city.path("".join(d_soft), B6, 0.12)

    near = layer(s, "near")
    n1 = [(-40, 1990), (110, 1930), (260, 1880), (380, 1920), (480, 1960), (600, 1900), (720, 1860), (840, 1900), (960, 1950), (1120, 1910)]
    hatch(near, rnd, n1, 180, 160, B3, 0.30)
    grain(layer(s, "shade"), rnd, 1300, H, 160, WHITE, 0.07)
    return s


# ---- flash1: pagoda by the lake ----

def flash1():
    s, rnd = sv.flash1(), random.Random(111)
    s.name = "flash1_v2"
    horizon, moon = 1250, (690, 640, 285)

    grain(layer(s, "sky"), rnd, 0, horizon, 260, WHITE, 0.12)
    grain(layer(s, "sky"), rnd, 0, horizon, 160, B1, 0.16)

    clouds = layer(s, "clouds")
    clouds.path(bird(250, 820, 0.6) + bird(280, 806, 0.5) + bird(905, 470, 0.55), stroke=B2, sw=2.2, so=0.55, cap="round", join="round")

    far = layer(s, "far")
    r1 = [(-40, 900), (90, 840), (210, 770), (300, 800), (420, 868), (560, 900), (700, 842), (800, 792), (900, 838), (1010, 880), (1120, 850)]
    hatch(far, rnd, r1, 200, 220, B6, 0.22)
    mid = layer(s, "mid")
    r3 = [(-40, 1090), (80, 1040), (200, 985), (310, 1030), (430, 1090), (540, 1060), (650, 1000), (760, 1050), (880, 1110), (1000, 1070), (1120, 1020)]
    hatch(mid, rnd, r3, 220, 200, B3, 0.30)

    # glints on the moon's path on the water: four-point sparkles, twinkling
    glints = insert_layer(s, "glints", 0.75, "water", twinkle=True)
    glints.path("".join(sparkle(moon[0] - 20 + rnd.uniform(-1, 1) * (30 + 140 * t), horizon + 40 + t * 520, rnd.uniform(5, 11))
                        for t in (rnd.random() ** 1.3 for _ in range(16))), WHITE, 0.85)

    # a small boat with a lantern drifting on the left of the moon's path (animated)
    boat = insert_layer(s, "boat", 0.78, "glints")
    bx, by = 500, 1580
    boat.path(f"M{bx - 70} {by}Q{bx} {by + 26} {bx + 76} {by - 4}L{bx + 60} {by + 14}Q{bx} {by + 34} {bx - 58} {by + 14}Z", DEEP)
    boat.path(f"M{bx - 64} {by + 2}Q{bx} {by + 24} {bx + 70} {by - 2}", stroke=B3, sw=2, so=0.6, cap="round")
    boat.path(f"M{bx + 30} {by + 8}L{bx + 30} {by - 70}", stroke=DEEP, sw=3, cap="round")
    boat.path(f"M{bx + 30} {by - 70}Q{bx + 50} {by - 74} {bx + 58} {by - 60}", stroke=DEEP, sw=2.4, cap="round")
    boat.path(rect(bx + 51, by - 60, 14, 18, 4), B6)
    boat.path(circle(bx + 58, by - 51, 40), B6, 0.16)
    boat.path(circle(bx + 58, by - 51, 16), WHITE, 0.35)
    boat.path(ellipse(bx - 10, by - 14, 14, 18), DEEP)  # a figure, no face
    boat.path(ellipse(bx - 10, by - 38, 9, 9), DEEP)
    for i in range(5):  # the boat's reflection and its lantern on the water
        boat.path(rect(bx - 60 + i * 6, by + 36 + i * 14, 120 - i * 10, 3, 1.5), B1, 0.5 - i * 0.08)
        boat.path(rect(bx + 50 - i * 2, by + 40 + i * 16, 18 + i * 2, 3, 1.5), B6, 0.45 - i * 0.07)

    # lotus pads in the foreground water
    pads = insert_layer(s, "lotus", 0.85, "boat")
    for x, y, r in ((800, 1600, 46), (890, 1636, 34), (720, 1650, 28), (990, 1590, 30)):
        notch = f"M{sv.f(x)} {sv.f(y)}L{sv.f(x + r)} {sv.f(y - r * 0.12)}"
        pads.path(ellipse(x, y, r, r * 0.32), s.vert(y - r * 0.32, y + r * 0.32, [(0, B3), (1, B1)]))
        pads.path(notch, stroke=B1, sw=3, cap="round")
        pads.path(f"M{sv.f(x - r * 0.8)} {sv.f(y - r * 0.08)}Q{sv.f(x)} {sv.f(y - r * 0.34)} {sv.f(x + r * 0.7)} {sv.f(y - r * 0.12)}", stroke=B5, sw=1.6, so=0.55, cap="round")
    pads.path(ellipse(890, 1620, 9, 12), B6, 0.9)  # a closed lotus bud on the middle pad
    pads.path(ellipse(890, 1620, 22, 22), B6, 0.12)

    grain(layer(s, "shade"), rnd, horizon, H, 160, WHITE, 0.06)
    return s


SCENES = (flash2, flash1)

if __name__ == "__main__":
    for make in SCENES:
        s = make()
        text = s.svg()
        (HERE / f"{s.name}.svg").write_text(text)
        print(f"{s.name}: {len(s.layers)} layers, {text.count('<path ')} paths, {len(text.encode()) // 1024} KB")
