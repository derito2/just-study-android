"""Phase 19A-5 (D19-17): the 13 launch scenes, redrawn from the owner's photos with their elements in place.

Every scene is vector only (no image, no pixel of a photo) and people are faceless silhouettes. Coordinates are in
percent of the scene (0-100 across, 0-100 down) on the 1080 x 2400 canvas, measured on the photo cropped to the
OPPO's portrait format; the photos and the comparisons stay out of git (design/rive/private/out/).

    python3 design/rive/splash/art/scenes.py [name ...]     # all 13 when no name is given

Writes art/<name>.svg and art/<name>.rml (the 1.5 s entrance and a quiet loop, as in 19A-2).
"""
import math
import random
import re
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parents[3] / "tools/design"))
import splash_vector as sv  # noqa: E402
from splash_vector import (W, H, NIGHT, DEEP, SHADE, ACTION, MID, LIGHT, WHITE, B1, B2, B3, B4, B5, B6,  # noqa: E402
                           RED, GOLD, PINK, LAV, PEACH, Scene, circle, ellipse, rect, poly, smooth, ridge, sample,
                           treeline, sparkle, cloud, mist, canopy, vignette, stars, facets, f,
                           blossom, bud, branch_path, loose_petal)

SCENES = {}


def scene(fn):
    SCENES[fn.__name__] = fn
    return fn


# ---- percent coordinates ----
def X(v):
    return v * W / 100


def Y(v):
    return v * H / 100


def P(*pts):
    return [(X(x), Y(y)) for x, y in pts]


def prect(x0, y0, x1, y1, r=0):
    return rect(X(x0), Y(y0), X(x1) - X(x0), Y(y1) - Y(y0), r)


def ppoly(*pts):
    return poly(P(*pts))


def pcircle(x, y, r):
    return circle(X(x), Y(y), X(r))


def pell(x, y, rx, ry):
    return ellipse(X(x), Y(y), X(rx), Y(ry))


def lerp(a, b, t):
    return a + (b - a) * t


# ---- shared pieces ----
def figure(layer, s, x, feet, h, body, lit=None, pose="stand", face=1, hat=None, robe=False, arm=None, shadow=0.0, lv=None, width=1.0):
    """A faceless silhouette, percent units: x = centre, feet = y of the soles, h = height. No face, no features.
    pose: stand | walk; face: 1 towards the right, -1 left; robe: a long coat down to [knee]; hat: 'gat' (wide brim)
    or 'cap' (mortarboard). lv overrides the levels measured on a photo: dict(head=(y, r), sh=y, hip=y, knee=y)."""
    u = h / 100  # 1 % of the figure, in % of the height
    k = H / W  # a % of height is k times a % of width
    lv = lv or {}
    hy, hr = lv.get("head", (feet - h + 6.5 * u, 6.0 * u))
    sh_y = lv.get("sh", feet - h + 16 * u)
    hip_y = lv.get("hip", feet - h + 52 * u)
    knee_y = lv.get("knee", feet - h + (80 if robe else 74) * u)
    sw, hw = 11.5 * u * k * width, 9.5 * u * k * width
    if shadow:
        layer.path(pell(x + 3 * u * face, feet, 12 * u * k, 1.2 * u * 2), DEEP, shadow)
    head = pell(x, hy, hr * 0.82 * k, hr)  # a plain oval, nothing on it
    neck = ppoly((x - hr * 0.35 * k, hy + hr * 0.7), (x + hr * 0.35 * k, hy + hr * 0.7), (x + hr * 0.42 * k, sh_y + 0.5), (x - hr * 0.42 * k, sh_y + 0.5))
    bottom = knee_y if robe else hip_y
    flare = 1.3 if robe else 1.0
    tor = (f"M{f(X(x - sw * 0.7))} {f(Y(sh_y))}Q{f(X(x))} {f(Y(sh_y - 1.5 * u))} {f(X(x + sw * 0.7))} {f(Y(sh_y))}"
           f"Q{f(X(x + sw))} {f(Y(sh_y + 1 * u))} {f(X(x + sw * 0.95))} {f(Y(sh_y + 8 * u))}L{f(X(x + hw * flare))} {f(Y(bottom))}"
           f"Q{f(X(x))} {f(Y(bottom + (2 * u if robe else 0)))} {f(X(x - hw * flare))} {f(Y(bottom))}L{f(X(x - sw * 0.95))} {f(Y(sh_y + 8 * u))}"
           f"Q{f(X(x - sw))} {f(Y(sh_y + 1 * u))} {f(X(x - sw * 0.7))} {f(Y(sh_y))}Z")
    lw = 3.4 * u * k * width
    top = hip_y - 2 * u
    if pose == "walk":
        legs = [((x + face * hw * 0.45, top), (x + face * (hw * 0.5 + 9 * u * k), feet - 0.6 * u)), ((x - face * hw * 0.45, top), (x - face * (hw * 0.4 + 7 * u * k), feet))]
    else:
        legs = [((x - hw * 0.45, top), (x - hw * 0.55, feet)), ((x + hw * 0.45, top), (x + hw * 0.55, feet))]
    dl = ""
    for (ax, ay), (bx, by) in legs:
        dl += ppoly((ax - lw, ay), (ax + lw, ay), (bx + lw * 0.8, by - 2.5 * u), (bx - lw * 0.8, by - 2.5 * u))
        dl += pell(bx + 1.6 * u * k * face, by - 1.3 * u, lw * 1.3, 1.4 * u)
    arms = ""
    for side in (-1, 1):
        ax, ay = x + side * sw * 0.92, sh_y + 2 * u
        bx, by = (arm or {}).get(side, (x + side * sw * 1.02, hip_y + 2 * u))
        aw = 2.6 * u * k * width
        arms += ppoly((ax - aw, ay), (ax + aw, ay), (bx + aw * 0.8, by), (bx - aw * 0.8, by)) + pell(bx, by + 0.6 * u, aw * 0.9, 1.6 * u)
    layer.path(dl + arms + tor + neck + head, body)
    if lit:  # a rim of light on one side
        sd = 1 if lit[1] > 0 else -1
        layer.path(f"M{f(X(x + sd * sw * 0.7))} {f(Y(sh_y))}Q{f(X(x + sd * sw))} {f(Y(sh_y + 1 * u))} {f(X(x + sd * sw * 0.95))} {f(Y(sh_y + 8 * u))}"
                   f"L{f(X(x + sd * hw * flare))} {f(Y(bottom))}", stroke=lit[0], sw=X(0.35), so=0.6, cap="round")
        layer.path(f"M{f(X(x + sd * hr * 0.2 * k))} {f(Y(hy - hr))}Q{f(X(x + sd * hr * 0.85 * k))} {f(Y(hy - hr * 0.6))} {f(X(x + sd * hr * 0.8 * k))} {f(Y(hy + hr * 0.2))}",
                   stroke=lit[0], sw=X(0.3), so=0.5, cap="round")
    if hat == "gat":  # crown above the head, brim at the brow
        layer.path(pell(x, hy - hr * 0.62, hr * 2.0 * k, hr * 0.22) + prect(x - hr * 0.62 * k, hy - hr * 1.85, x + hr * 0.62 * k, hy - hr * 0.6, X(0.3)), DEEP)
    elif hat == "cap":
        layer.path(ppoly((x - hr * 1.5 * k, hy - hr * 0.85), (x, hy - hr * 1.35), (x + hr * 1.5 * k, hy - hr * 0.85), (x, hy - hr * 0.45)), DEEP)
    return sh_y, hip_y, knee_y, sw, hw


def inside(pt, poly_):
    x, y = pt
    c = False
    for (x1, y1), (x2, y2) in zip(poly_, poly_[1:] + poly_[:1]):
        if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
            c = not c
    return c


def foliage(layer, s, rnd, pts, base, dark, lit, r=1.6, n=140, light=(-1, -1)):
    """A mass of leaves, percent units: the polygon filled, a scalloped edge of round clumps and, inside, clumps in a
    dark and a lit tone (the lit ones up and towards the light). One path per tone, so it stays cheap."""
    layer.path(ppoly(*pts), base)
    edge = sample(P(*(pts + pts[:1])), X(r) * 1.3, 0.0)
    layer.path("".join(circle(x, y, X(r) * rnd.uniform(0.7, 1.2)) for x, y in edge), base)
    xs, ys = [p[0] for p in pts], [p[1] for p in pts]
    d_dark, d_lit = [], []
    for _ in range(n * 4):
        if len(d_dark) + len(d_lit) >= n:
            break
        x, y = rnd.uniform(min(xs), max(xs)), rnd.uniform(min(ys), max(ys))
        if not inside((x, y), pts):
            continue
        rr = X(r) * rnd.uniform(0.5, 1.0)
        d_dark.append(circle(X(x) + rr * 0.3 * -light[0], Y(y) + rr * 0.4, rr))
        if rnd.random() < 0.55:
            d_lit.append(circle(X(x) + rr * 0.3 * light[0], Y(y) - rr * 0.35, rr * 0.6))
    layer.path("".join(d_dark), dark, 0.6)
    layer.path("".join(d_lit), lit, 0.55)


def cumulus(layer, rnd, cx, cy, w, h, body=WHITE, belly=B5, rim=None, op=0.8, light=1):
    """A puffy cloud, percent units: a dome of round puffs (lit), a flatter shaded belly and a rim of light on the
    side of the sun. One path per tone."""
    puffs = []
    for i in range(16):
        t = rnd.random()
        x = cx + (t - 0.5) * w
        top = h * (1 - (2 * t - 1) ** 2)  # tallest in the middle
        y = cy - rnd.uniform(0.2, 1.0) * top
        r = rnd.uniform(0.18, 0.32) * w * (0.6 + 0.4 * (1 - abs(2 * t - 1)))
        puffs.append((x, y, r))
    k = W / H
    layer.path("".join(ellipse(X(x), Y(y + r * 0.25 / k), X(r), X(r) * 0.85) for x, y, r in puffs), belly, op * 0.8)
    layer.path("".join(ellipse(X(x - r * 0.12 * light), Y(y - r * 0.1 / k), X(r * 0.88), X(r * 0.75)) for x, y, r in puffs), body, op)
    if rim:
        layer.path("".join(ellipse(X(x + r * 0.25 * light), Y(y - r * 0.3 / k), X(r * 0.5), X(r * 0.38)) for x, y, r in puffs[:8]), rim, op * 0.7)


def lit_brackets(layer, s, x0, x1, y0, y1, n, rnd):
    """The bracket sets under an eave, floodlit from below at night: a gold-green glow, dark gaps between the
    brackets, small lit blocks in rows."""
    layer.path(prect(x0, y0, x1, y1), s.vert(Y(y0), Y(y1), [(0, B1), (0.35, B4), (1, GOLD)]))
    w = (x1 - x0) / n
    gaps, blocks = "", ""
    for i in range(n):
        x = x0 + i * w
        gaps += prect(x + w * 0.78, y0 + (y1 - y0) * 0.15, x + w, y1)
        for r_ in range(3):
            yy = lerp(y0, y1, 0.22 + r_ * 0.26)
            blocks += prect(x + w * 0.1, yy, x + w * 0.65, yy + (y1 - y0) * 0.12)
    layer.path(gaps, DEEP, 0.7)
    layer.path(blocks, GOLD, 0.6)
    layer.path(prect(x0, y1 - (y1 - y0) * 0.12, x1, y1), B5, 0.6)


def kroof(layer, s, xl, xr, y_ridge, y_eave, tip_l, tip_r, ridge_in, fill, lit=None, tiles=0, tile_col=B1, sag=0.8, under=None):
    """A Korean roof seen from the front, percent units. ridge_in: how far the ridge ends sit inside the eave tips.
    tip_l / tip_r: (x, y) of the upturned eave tips. sag: how much the eave line dips in the middle (%)."""
    rl, rr = xl + ridge_in, xr - ridge_in
    mid = (xl + xr) / 2
    d = (f"M{f(X(rl))} {f(Y(y_ridge))}L{f(X(rr))} {f(Y(y_ridge))}"
         f"Q{f(X(rr + (tip_r[0] - rr) * 0.55))} {f(Y(y_eave - 0.4))} {f(X(tip_r[0]))} {f(Y(tip_r[1]))}"
         f"Q{f(X(lerp(tip_r[0], mid, 0.3)))} {f(Y(y_eave + sag))} {f(X(mid))} {f(Y(y_eave + sag))}"
         f"Q{f(X(lerp(tip_l[0], mid, 0.3)))} {f(Y(y_eave + sag))} {f(X(tip_l[0]))} {f(Y(tip_l[1]))}"
         f"Q{f(X(rl - (rl - tip_l[0]) * 0.55))} {f(Y(y_eave - 0.4))} {f(X(rl))} {f(Y(y_ridge))}Z")
    if under:
        ud = (f"M{f(X(tip_l[0]))} {f(Y(tip_l[1]))}Q{f(X(lerp(tip_l[0], mid, 0.3)))} {f(Y(y_eave + sag))} {f(X(mid))} {f(Y(y_eave + sag))}"
              f"Q{f(X(lerp(tip_r[0], mid, 0.3)))} {f(Y(y_eave + sag))} {f(X(tip_r[0]))} {f(Y(tip_r[1]))}"
              f"L{f(X(tip_r[0] - 1.5))} {f(Y(tip_r[1] + under))}Q{f(X(mid))} {f(Y(y_eave + sag + under))} {f(X(tip_l[0] + 1.5))} {f(Y(tip_l[1] + under))}Z")
        layer.path(ud, B1)
    layer.path(d, fill)
    if tiles:  # the rows of tiles: lines from the ridge down to the eave, fanning out at the hips
        for i in range(tiles + 1):
            t = i / tiles
            top = lerp(rl, rr, t)
            bx = lerp(tip_l[0] + 1.5, tip_r[0] - 1.5, t)
            yb = y_eave + sag * (1 - (2 * t - 1) ** 2) * 0.9 - 0.2
            layer.path(f"M{f(X(top))} {f(Y(y_ridge + 0.25))}Q{f(X(lerp(top, bx, 0.5)))} {f(Y(lerp(y_ridge, yb, 0.62)))} {f(X(bx))} {f(Y(yb))}",
                       stroke=tile_col, sw=2.2, so=0.45)
    layer.path(f"M{f(X(rl - 0.4))} {f(Y(y_ridge))}L{f(X(rr + 0.4))} {f(Y(y_ridge))}", stroke=B1, sw=Y(0.5), cap="round")
    if lit:  # light along the eave on the lit side
        layer.path(f"M{f(X(mid))} {f(Y(y_eave + sag))}Q{f(X(lerp(tip_r[0], mid, 0.3)))} {f(Y(y_eave + sag))} {f(X(tip_r[0]))} {f(Y(tip_r[1]))}",
                   stroke=lit, sw=3, so=0.7, cap="round")
    return d


def dancheong(layer, x0, x1, y0, y1, n, cols=(B4, B1), op=0.7):
    """The painted bracket band under the eaves: a dark band with repeated light motifs."""
    layer.path(prect(x0, y0, x1, y1), B1)
    w = (x1 - x0) / n
    for i in range(n):
        cx = x0 + (i + 0.5) * w
        layer.path(pell(cx, (y0 + y1) / 2, w * 0.28, (y1 - y0) * 0.32), cols[i % 2], op)
        layer.path(prect(cx - w * 0.06, y0, cx + w * 0.06, y1), cols[0], op * 0.6)


def grain(s, sky_bottom=55):
    """The vector grain of 19A-2 (no bitmap): fine dots in the sky and over the ground."""
    rnd = random.Random(7)
    sky = s.layers[0]
    sky.path(''.join(circle(rnd.uniform(0, W), rnd.uniform(0, Y(sky_bottom)), rnd.uniform(0.6, 1.4)) for _ in range(220)), WHITE, 0.10)
    sky.path(''.join(circle(rnd.uniform(0, W), rnd.uniform(0, Y(sky_bottom)), rnd.uniform(0.6, 1.4)) for _ in range(140)), B1, 0.12)
    s.layers[-1].path(''.join(circle(rnd.uniform(0, W), rnd.uniform(Y(sky_bottom), H), rnd.uniform(0.6, 1.4)) for _ in range(160)), WHITE, 0.05)


def title_band(layer, s, ty, strength=0.42):
    """A soft darker band behind the title (Compose draws the text centred on title-y)."""
    c = Y(ty * 100)
    layer.path(rect(0, c - 330, W, 660), s.vert(c - 330, c + 330, [(0, NIGHT, 0), (0.4, NIGHT, strength), (0.6, NIGHT, strength), (1, NIGHT, 0)]))


# =====================================================================================================
@scene
def photo_01():
    """Gyeongbokgung, Heungnyemun gate from the courtyard: two-tier roof, crowd under the gate, the stone rail with
    its carved posts and a lion, a figure in hanbok and gat in front (left). Day, sun from the upper right."""
    s = Scene("photo_01", 0.74, accents=(LAV,))
    rnd = random.Random(1)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, Y(58)), s.vert(0, Y(48), [(0, B3), (0.3, B4), (0.65, B5), (0.9, B6), (1, B6)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, Y(50)), s.rad(X(96), Y(4), X(95), [(0, B6, 0.55), (0.5, LIGHT, 0.18), (1, LIGHT, 0)]))
    cl = s.layer("clouds", 0.12, drift=(20, 0))
    for cx, cy, w, h, o in ((22, 9, 60, 1.0, 0.22), (70, 16, 70, 0.8, 0.18), (35, 22, 50, 0.6, 0.16)):
        cl.path(prect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, X(1)), s.lin(X(cx - w / 2), 0, X(cx + w / 2), 0, [(0, WHITE, 0), (0.3, WHITE, o), (0.7, WHITE, o), (1, WHITE, 0)]))
    far = s.layer("far", 0.20)  # the city behind the palace walls: one tower block at the left edge
    far.path(prect(-1, 40.6, 3.2, 47.5), s.vert(Y(40.6), Y(47.5), [(0, B4), (1, MID)]))
    for yy in range(12):
        far.path(prect(0, 41.2 + yy * 0.5, 2.8, 41.45 + yy * 0.5), B6, 0.45)
    far.path(prect(-1, 44.3, 8, 47.5), B4)
    m1 = s.layer("mist1", 0.25)
    mist(m1, s, Y(46), Y(5), WHITE, 0.25)

    # ---- the gate (subject); its roofs are pale tile under a dark painted underside ----
    sub = s.layer("subject", 0.55)
    roof_fill = lambda y0, y1: s.vert(Y(y0), Y(y1), [(0, B3), (0.5, MID), (1, B4)])
    sub.path(prect(-1, 49.8, 12, 56.8), s.vert(Y(49.8), Y(56.8), [(0, B1), (1, SHADE)]))  # side corridor, left
    kroof(sub, s, -6, 13, 46.4, 49.6, (-6, 49.4), (13, 49.8), 0, roof_fill(46.4, 49.8), tiles=10, sag=0.2)
    for xc in (2.5, 8.5):
        sub.path(prect(xc - 0.5, 50, xc + 0.5, 56.8), SHADE)
    sub.path(prect(9, 49.5, 100, 57.3), s.vert(Y(49.5), Y(57.3), [(0, B1), (1, SHADE)]))  # lower storey
    for x0, x1 in ((26, 37), (40.5, 55.5), (59, 70)):  # the open bays: the far courtyard and its trees
        sub.path(prect(x0, 51.2, x1, 57.3), s.vert(Y(51.2), Y(57.3), [(0, B4), (0.5, B5), (1, B6)]))
        sub.path(prect(x0, 53.8, x1, 57.3), B3, 0.45)
    for cx, cy, r in ((29.5, 54.6, 1.6), (33.5, 54.2, 1.9), (36, 55, 1.2), (61, 54.8, 1.4), (66, 54.4, 1.8)):  # trees beyond the gate
        canopy(sub, rnd, X(cx), Y(cy), X(r), B2, B4, 5)
    for xc in (11, 24.5, 38.8, 57, 71.5, 86, 99):
        sub.path(prect(xc - 0.7, 50, xc + 0.7, 57.3), s.vert(Y(50), Y(57.3), [(0, SHADE), (1, ACTION)]))
        sub.path(prect(xc + 0.25, 50.3, xc + 0.7, 57.3), B4, 0.45)  # sun on the right face
    dancheong(sub, 7, 100, 46.6, 49.8, 26)
    kroof(sub, s, 3, 105, 42.6, 45.8, (4.6, 44.3), (105, 44.0), 9, roof_fill(42.6, 46.4), lit=B6, tiles=46, sag=0.5, under=1.0)
    sub.path(prect(12, 39.4, 94, 42.9), s.vert(Y(39.4), Y(42.9), [(0, B1), (1, SHADE)]))  # upper storey
    for i in range(14):
        x0 = 14 + i * 5.7
        sub.path(prect(x0, 40.0, x0 + 4.4, 42.2), B3, 0.55)
        sub.path(prect(x0 + 2.1, 40.0, x0 + 2.3, 42.2), B1, 0.6)
    dancheong(sub, 10, 98, 35.6, 39.6, 22)
    kroof(sub, s, 7.6, 101, 29.0, 34.6, (7.6, 34.6), (101, 32.0), 4.5, roof_fill(29.0, 35.4), lit=B6, tiles=48, sag=0.7, under=1.0)
    for x0, y0 in ((12.2, 29.0), (86.7, 29.0)):  # the ridge-end ornaments
        sub.path(ppoly((x0 - 0.6, y0 + 0.2), (x0 - 0.3, y0 - 1.0), (x0 + 0.5, y0 - 1.3), (x0 + 0.7, y0 + 0.2)), B1)
    for i in range(5):  # japsang: the little figures along the hips
        for x0, y0, dx in ((14.5, 30.0, 1.2), (84.5, 29.9, -1.2)):
            sub.path(pell(x0 + i * dx, y0 + i * 0.35, 0.35, 0.33), B1)
    # ---- the courtyard ----
    gr = s.layer("ground", 0.6)
    gr.path(prect(0, 57.3, 100, 100), s.vert(Y(57.3), H, [(0, B6), (0.25, B5), (0.6, B4), (1, B3)]))
    for i in range(18):  # stone slabs: irregular joints, wider as they come closer
        y = 79 + (i / 18) ** 1.2 * 21
        x0 = rnd.uniform(-5, 80)
        gr.path(f"M{f(X(x0))} {f(Y(y))}L{f(X(x0 + rnd.uniform(12, 30)))} {f(Y(y + rnd.uniform(-0.6, 0.6)))}", stroke=B3, sw=2.5, so=0.55, cap="round")
    for x in (8, 22, 40, 58, 77, 93):
        gr.path(f"M{f(X(x))} {f(Y(80))}L{f(X(x + rnd.uniform(-6, 6)))} {f(Y(100))}", stroke=B3, sw=2.2, so=0.45)
    for x, ft, h, c in ((33, 64.8, 5.6, B2), (37.5, 65.3, 5.2, SHADE), (41, 64.5, 5.0, B1), (44.5, 63.0, 4.6, B2), (47.5, 64.2, 5.0, SHADE),
                        (50.5, 62.6, 4.4, B2), (53.5, 63.4, 4.4, B1), (57.5, 63.7, 4.8, SHADE), (61.5, 64.2, 4.8, B2), (66, 65.2, 5.2, LAV),
                        (69.5, 64.0, 5.0, B2), (73, 63.0, 4.4, SHADE), (78, 61.8, 4.0, B2), (31, 61.2, 3.6, B2), (45, 60.4, 3.4, B3),
                        (55, 60.4, 3.4, B3), (64, 61.0, 3.6, B3)):
        figure(gr, s, x, ft, h, c, pose=rnd.choice(("stand", "walk")), face=rnd.choice((-1, 1)), shadow=0.25)
    near = s.layer("near", 0.75)
    near.path(prect(30, 66.0, 100, 68.8, X(0.4)), s.vert(Y(66.0), Y(68.8), [(0, B6), (0.4, B5), (1, B3)]))  # the stone rail
    near.path(prect(30, 68.4, 100, 69.3), B2, 0.5)
    for x0, x1, y0, y1 in ((52.5, 79.5, 70.3, 80.2), (36, 42.5, 70.3, 78.5), (-1, 5, 72, 82)):  # carved drum posts
        cx, w = (x0 + x1) / 2, (x1 - x0) / 2
        d = (f"M{f(X(x0))} {f(Y(y0))}L{f(X(x1))} {f(Y(y0))}Q{f(X(cx + w * 0.55))} {f(Y((y0 + y1) / 2))} {f(X(x1))} {f(Y(y1))}"
             f"L{f(X(x0))} {f(Y(y1))}Q{f(X(cx - w * 0.55))} {f(Y((y0 + y1) / 2))} {f(X(x0))} {f(Y(y0))}Z")
        near.path(d, s.lin(X(x0), 0, X(x1), 0, [(0, B4), (0.6, B6), (1, B5)]))
        for kk in range(3):
            yy = lerp(y0, y1, 0.25 + 0.25 * kk)
            near.path(f"M{f(X(x0 + w * 0.35))} {f(Y(yy))}Q{f(X(cx))} {f(Y(yy + 0.7))} {f(X(x1 - w * 0.35))} {f(Y(yy))}", stroke=B3, sw=3, so=0.6)
        near.path(pell(cx - w * 0.4, y1 + 0.5, w * 1.1, 0.7), B2, 0.35)
    near.path(prect(42, 69.3, 52.5, 70.3), B4)
    near.path(ppoly((92.5, 80), (92.8, 66), (94.5, 60.5), (97, 57.5), (100.5, 57), (100.5, 80)), s.lin(X(92), 0, X(100), 0, [(0, B4), (0.5, B6), (1, B5)]))  # the stone lion
    near.path(pell(97.2, 58.8, 2.6, 1.9) + pell(96.2, 63.5, 2.6, 2.4) + pell(95.5, 69, 2.4, 3.0), B5, 0.7)  # head, mane, chest
    for yy in (58.2, 59.6, 62.5, 64.5):
        near.path(f"M{f(X(94.5))} {f(Y(yy))}Q{f(X(97))} {f(Y(yy + 0.6))} {f(X(100))} {f(Y(yy))}", stroke=B3, sw=3, so=0.55)  # carved curls
    near.path(prect(91.5, 75, 100.5, 81), B4)
    near.path(prect(89.2, 67.5, 90.2, 85.2), s.lin(X(89.2), 0, X(90.2), 0, [(0, B3), (0.5, B6), (1, B2)]))  # the stanchion
    near.path(pell(89.7, 85.4, 6.2, 0.75), B2)
    near.path(pell(89.7, 85.2, 6.0, 0.55), B4)
    # ---- the figure in hanbok and gat (a silhouette, levels measured on the photo) ----
    ppl = s.layer("people", 0.80)
    ppl.path(pell(19, 95.6, 18, 1.3), DEEP, 0.3)
    figure(ppl, s, 16.5, 95.5, 50, SHADE, pose="stand", hat="gat", robe=True, arm={1: (23, 63.5), -1: (2, 76)}, lit=(B6, 1),
           lv=dict(head=(53.6, 3.2), sh=57.6, hip=73, knee=84.5), width=1.3)
    robe = (f"M{f(X(5))} {f(Y(57.4))}Q{f(X(16.5))} {f(Y(56.4))} {f(X(28))} {f(Y(57.4))}L{f(X(33))} {f(Y(84.5))}"
            f"Q{f(X(16.5))} {f(Y(86))} {f(X(1))} {f(Y(84.5))}Z")
    ppl.path(robe, s.lin(X(1), 0, X(33), 0, [(0, B1), (0.45, LAV), (1, B2)]))
    for _ in range(14):
        ppl.path(pcircle(rnd.uniform(4, 31), rnd.uniform(60, 83), 1.0), B5, 0.5)
    ppl.path(f"M{f(X(13.5))} {f(Y(57.4))}L{f(X(16))} {f(Y(64))}L{f(X(19))} {f(Y(57.4))}", stroke=B6, sw=X(0.9), so=0.85)  # the white collar
    shade = s.layer("shade", 0.0)
    title_band(shade, s, 0.74, 0.30)
    shade.path(rect(0, Y(90), W, Y(10)), s.vert(Y(90), H, [(0, NIGHT, 0), (1, NIGHT, 0.5)]))
    vignette(shade, s, 0.30)
    grain(s, 57)
    return s


@scene
def photo_02():
    """Gyeongbokgung side court: the corner of a near eave overhead, the big painted eave and facade on the right,
    the back hall's tall gable, the front hall, the stairs and a figure in hanbok walking. Sun from the upper left."""
    s = Scene("photo_02", 0.74, accents=(LAV,))
    rnd = random.Random(2)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, Y(66)), s.vert(0, Y(56), [(0, B3), (0.35, B4), (0.7, B5), (1, B6)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, Y(60)), s.rad(X(10), Y(12), X(110), [(0, B6, 0.5), (0.6, LIGHT, 0.15), (1, LIGHT, 0)]))
    cl = s.layer("clouds", 0.12, drift=(18, 0))
    for _ in range(9):  # thin streaky clouds, like the photo
        cx, cy, w = rnd.uniform(5, 80), rnd.uniform(8, 38), rnd.uniform(25, 60)
        cl.path(prect(cx - w / 2, cy - 0.5, cx + w / 2, cy + 0.5, X(0.8)), s.lin(X(cx - w / 2), 0, X(cx + w / 2), 0, [(0, WHITE, 0), (0.4, WHITE, 0.28), (1, WHITE, 0)]))
    for cx, cy in ((22, 22), (38, 30)):
        cl.path(cloud(X(cx), Y(cy), X(22), Y(2.2), rnd, 5), WHITE, 0.16)
    # ---- the back hall: tall gable and its roof ----
    far = s.layer("far", 0.25)
    far.path(ppoly((60, 31), (72.5, 36.4), (72.5, 44), (30, 44), (33, 38.6)), s.vert(Y(31), Y(44), [(0, B1), (1, SHADE)]))  # the dark wooden gable
    for i in range(1, 15):
        x = 33 + i * 2.7
        top = 38.6 - (x - 33) / 27 * 7.6 if x < 60 else 31 + (x - 60) / 12.5 * 5.4
        far.path(f"M{f(X(x))} {f(Y(top + 0.6))}L{f(X(x))} {f(Y(42))}", stroke=B2, sw=2.5, so=0.7)
    far.path(ppoly((60.3, 30.4), (16.5, 40.6), (19, 41.4), (60.3, 32.0)), s.vert(Y(30.4), Y(41.4), [(0, B5), (1, B4)]))  # the left slope, edge-on
    far.path(f"M{f(X(60.3))} {f(Y(30.4))}L{f(X(16.5))} {f(Y(40.6))}", stroke=B6, sw=4, so=0.7)
    far.path(ppoly((-2, 40.6), (60, 40.2), (61, 45.6), (-2, 46.2)), s.vert(Y(40.2), Y(46.2), [(0, B4), (0.5, MID), (1, B3)]))  # the hip roof, front
    for i in range(36):
        x = -2 + i * 1.75
        far.path(f"M{f(X(x))} {f(Y(40.6))}L{f(X(x + 0.2))} {f(Y(45.8))}", stroke=B1, sw=2.2, so=0.45)
    far.path(f"M{f(X(-2))} {f(Y(46.2))}L{f(X(61))} {f(Y(45.6))}", stroke=B6, sw=3, so=0.6)
    far.path(ppoly((-2, 46.2), (61, 45.6), (61, 48.6), (-2, 48.6)), B1)
    m1 = s.layer("mist1", 0.3)
    mist(m1, s, Y(46.5), Y(3), WHITE, 0.18)
    # ---- the front hall ----
    sub = s.layer("subject", 0.5)
    sub.path(prect(-2, 56, 76, 64.3), s.vert(Y(56), Y(64.3), [(0, B1), (1, SHADE)]))
    for x0 in (3, 14, 25, 36, 47, 58, 67):  # latticed windows and red columns
        sub.path(prect(x0, 57.5, x0 + 7.5, 62.5), s.vert(Y(57.5), Y(62.5), [(0, B3), (1, B4)]))
        for kk in range(1, 4):
            sub.path(prect(x0 + kk * 1.9, 57.5, x0 + kk * 1.9 + 0.25, 62.5), B1, 0.6)
        sub.path(prect(x0 - 1.6, 56.4, x0 - 0.6, 64.3), ACTION)
    dancheong(sub, -2, 76, 54.6, 56.6, 22)
    sub.path(ppoly((-2, 48.4), (74, 48.6), (76.5, 54.9), (-2, 55.2)), s.vert(Y(48.4), Y(55.2), [(0, B4), (0.5, MID), (1, B3)]))
    for i in range(44):
        x = -2 + i * 1.8
        sub.path(f"M{f(X(x))} {f(Y(48.6))}L{f(X(x + 0.2))} {f(Y(55))}", stroke=B1, sw=2.4, so=0.45)
    sub.path(f"M{f(X(-2))} {f(Y(48.4))}L{f(X(74))} {f(Y(48.6))}", stroke=B1, sw=Y(0.45), cap="round")
    sub.path(f"M{f(X(-2))} {f(Y(55.2))}L{f(X(76.5))} {f(Y(54.9))}", stroke=B6, sw=3.5, so=0.7)
    # ---- the courtyard and the stairs ----
    gr = s.layer("ground", 0.6)
    gr.path(prect(-2, 64, 102, 100), s.vert(Y(64), H, [(0, B6), (0.35, B5), (0.75, B4), (1, B3)]))
    for _ in range(140):  # sand
        gr.path(pcircle(rnd.uniform(0, 100), rnd.uniform(66, 100), rnd.uniform(0.12, 0.3)), B3, 0.25)
    gr.path(ppoly((0, 86.2), (14.5, 85.6), (15.5, 89.4), (0, 90.4)), B3, 0.6)  # the grate
    gr.path(ppoly((0.8, 86.8), (13.8, 86.3), (14.6, 89.0), (0.8, 89.7)), B2, 0.45)
    gr.path(ppoly((63, 63.2), (100, 62.4), (100, 66), (80, 66.6)), B5)  # the platform
    gr.path(ppoly((80, 66.6), (100, 66), (100, 78.6), (80, 77.8)), s.lin(X(80), 0, X(100), 0, [(0, B5), (1, B4)]))  # its stone face
    for yy in (69.5, 72.5, 75.5):
        gr.path(f"M{f(X(80))} {f(Y(yy))}L{f(X(100))} {f(Y(yy - 0.3))}", stroke=B3, sw=2, so=0.5)
    for i, (x0, x1, y0) in enumerate(((60, 80, 66.3), (56.5, 80, 68.8), (53.5, 80, 71.4), (51, 80, 74.0))):  # the steps
        gr.path(ppoly((x0 + 2, y0), (x1, y0 - 0.3), (x1, y0 + 2.4), (x0, y0 + 2.8)), s.vert(Y(y0), Y(y0 + 2.8), [(0, B6), (0.45, B6), (0.5, B4), (1, B4)]))
        gr.path(f"M{f(X(x0 + 2))} {f(Y(y0))}L{f(X(x1))} {f(Y(y0 - 0.3))}", stroke=WHITE, sw=2.5, so=0.7)
    gr.path(ppoly((51, 76.8), (80, 76.6), (80, 78), (50, 78.4)), B3, 0.5)  # the stairs' shadow
    # ---- the near hall: its big eave and facade on the right, the corner of another eave overhead ----
    near = s.layer("near", 0.75)
    near.path(prect(76, 43, 102, 64.3), s.vert(Y(43), Y(64.3), [(0, B1), (1, SHADE)]))
    for x0 in (79, 86.5):
        near.path(prect(x0, 47, x0 + 5.5, 60.5), s.vert(Y(47), Y(60.5), [(0, B3), (1, B4)]))
        for kk in range(1, 6):
            near.path(prect(x0, 47 + kk * 2.2, x0 + 5.5, 47.25 + kk * 2.2), B1, 0.6)
    for xc in (77.5, 93.5):
        near.path(prect(xc - 1, 44, xc + 1, 64.3), s.lin(X(xc - 1), 0, X(xc + 1), 0, [(0, SHADE), (1, ACTION)]))
    near.path(prect(84.5, 39.8, 98.5, 44.8), B1)  # the signboard, no legible text
    near.path(prect(85.2, 40.4, 97.8, 44.2), B2)
    for i in range(3):
        near.path(prect(87.5 + i * 3.4, 41.3, 89.3 + i * 3.4, 43.3), B4, 0.5)
    near.path(ppoly((100.5, 17), (61.5, 44.6), (59.6, 46.6), (63, 46.6), (75.5, 44.6), (100.5, 33)), s.lin(X(100), Y(14), X(70), Y(46), [(0, SHADE), (0.6, B1), (1, B2)]))
    for i in range(18):  # the painted rafter ends under the eave
        t = i / 17
        x, y = lerp(99, 66, t), lerp(22, 45, t)
        near.path(pell(x, y + 1.3, 0.75, 0.42), B4, 0.75)
        near.path(f"M{f(X(x))} {f(Y(y + 1.6))}L{f(X(x + 5))} {f(Y(y + 1.6 + 3))}", stroke=B2, sw=3, so=0.8)
    near.path(f"M{f(X(100.5))} {f(Y(17))}L{f(X(61.5))} {f(Y(44.6))}L{f(X(59.6))} {f(Y(46.6))}", stroke=B5, sw=4, so=0.75)
    near.path(f"M{f(X(100.5))} {f(Y(27))}L{f(X(70))} {f(Y(44.6))}", stroke=B3, sw=3, so=0.6)
    near.path(ppoly((-2, -1), (34, -1), (39, 3.5), (43, 6.5), (42.5, 9.2), (38, 8.4), (33, 6.6), (24, 6.8), (12, 6.0), (-2, 5.2)),
              s.vert(0, Y(9), [(0, B1), (1, SHADE)]))  # the corner of the eave overhead
    for i in range(10):
        near.path(pell(4 + i * 3.6, 5.8 + i * 0.05, 0.9, 0.6), B4, 0.7)
    near.path(f"M{f(X(33))} {f(Y(6.6))}Q{f(X(40))} {f(Y(7.5))} {f(X(42.5))} {f(Y(9.2))}", stroke=B5, sw=3.5, so=0.7)
    # ---- the figure walking left (a silhouette) ----
    ppl = s.layer("people", 0.8)
    ppl.path(pell(47, 86.8, 12, 0.9), B3, 0.45)
    figure(ppl, s, 46, 86.5, 28, SHADE, pose="walk", face=-1, hat="gat", robe=True, arm={-1: (35.5, 67.5)}, lit=(B6, -1),
           lv=dict(head=(61.4, 1.9), sh=64.2, hip=73, knee=79.2), width=1.2)
    robe = (f"M{f(X(40))} {f(Y(64.2))}Q{f(X(46.5))} {f(Y(63.4))} {f(X(52))} {f(Y(64.2))}L{f(X(55))} {f(Y(79.2))}"
            f"Q{f(X(47))} {f(Y(80.3))} {f(X(39.5))} {f(Y(79.2))}Z")
    ppl.path(robe, s.lin(X(39), 0, X(55), 0, [(0, B6), (0.3, LAV), (1, B2)]))
    for _ in range(8):
        ppl.path(pcircle(rnd.uniform(43, 53), rnd.uniform(66, 78), 0.6), B5, 0.5)
    shade = s.layer("shade", 0.0)
    title_band(shade, s, 0.74, 0.30)
    shade.path(rect(0, Y(90), W, Y(10)), s.vert(Y(90), H, [(0, NIGHT, 0), (1, NIGHT, 0.5)]))
    vignette(shade, s, 0.30)
    grain(s, 64)
    return s


@scene
def photo_03():
    """A torii corridor: pillars and beams running to a vanishing point on the left, a striped rope with paper
    lanterns (the big one on the right), and a metal lantern hanging overhead. Warm light from the lanterns."""
    s = Scene("photo_03", 0.76, accents=(RED, GOLD))
    rnd = random.Random(3)
    vx, vy = 8, 42
    sky = s.layer("sky", 0.0)  # the far end of the corridor: a warm glow
    sky.path(rect(0, 0, W, H), s.vert(0, H, [(0, RED), (0.42, RED), (0.62, B1), (1, DEEP)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, H), s.rad(X(vx), Y(vy), X(70), [(0, GOLD, 0.75), (0.3, GOLD, 0.25), (1, GOLD, 0)]))
    # ---- far torii: beams and pillars shrinking to the vanishing point ----
    far = s.layer("far", 0.2)
    for k in range(14, 0, -1):
        t = 0.82 ** k  # perspective scale of the k-th gate
        top, bot = vy - 44 * t, vy + 58 * t
        left, right = vx - 10 * t, vx + 100 * t
        col = RED if k < 9 else GOLD
        far.path(prect(left - 6 * t, top - 2.5 * t, right + 3 * t, top + 1.2 * t), col, 0.55 + 0.4 * (1 - k / 14))  # kasagi
        far.path(prect(left - 6 * t, top + 3.5 * t, right, top + 5 * t), col, 0.5)  # nuki
        for x in (left, right - 9 * t):
            far.path(prect(x, top, x + 4.5 * t, bot), s.vert(Y(top), Y(bot), [(0, col), (0.75, RED), (0.76, DEEP), (1, DEEP)]), 0.4 + 0.5 * (1 - k / 14))
    m1 = s.layer("mist1", 0.25)
    m1.path(rect(0, 0, W, H), s.rad(X(vx), Y(vy), X(28), [(0, GOLD, 0.45), (1, GOLD, 0)]))
    # ---- near pillars on the right and the beams overhead ----
    sub = s.layer("subject", 0.5)
    for x0, x1, top in ((48, 53, 22), (55, 62, 18), (64, 70.5, 14), (73, 77.5, 10)):
        sub.path(prect(x0, top, x1, 101), RED)
        sub.path(prect(x0, top, x1, 101), s.lin(X(x0), 0, X(x1), 0, [(0, DEEP, 0), (0.5, DEEP, 0.05), (1, DEEP, 0.45)]))
        sub.path(prect(x0, top, x0 + (x1 - x0) * 0.3, 101), GOLD, 0.25)  # lantern light on the left faces
    for y0, y1 in ((0, 6), (10, 13), (17, 20), (24.6, 27), (29, 31), (33, 35)):
        bp = ppoly((-2, y1 + (vy - y1) * 0.22), (102, y0), (102, y1), (-2, y1 + (vy - y1) * 0.3))
        sub.path(bp, RED)
        sub.path(bp, s.vert(Y(y0), Y(y1 + 6), [(0, DEEP, 0), (1, DEEP, 0.4)]))
        sub.path(f"M{f(X(102))} {f(Y(y1))}L{f(X(-2))} {f(Y(y1 + (vy - y1) * 0.3))}", stroke=GOLD, sw=2.5, so=0.4)
    # the row of pillars along the right wall, receding to the vanishing point: almost a solid wall of vermilion,
    # with dark joints between the pillars and the black-painted feet on a diagonal
    base = lambda x: 60 + (x - 10) * 0.6  # where the black feet start
    sub.path(ppoly((9, 39), (49, 18), (49, 101), (40, 101), (9, 58.5)), RED)
    sub.path(ppoly((9, 39), (49, 18), (49, 101), (40, 101), (9, 58.5)), s.lin(X(9), 0, X(49), 0, [(0, GOLD, 0.35), (0.5, DEEP, 0.05), (1, DEEP, 0.15)]))
    x = 48
    while x > 10:
        w = 0.5 + (x - 8) * 0.13
        top = 39 - (x - 9) * 0.52
        sub.path(prect(x - w * 0.12, top, x, 101), DEEP, 0.55)
        sub.path(prect(x - w, top, x - w * 0.75, 101), GOLD, 0.18)
        x -= w
    sub.path(ppoly((9, 59.4), (49, 83.4), (49, 101), (33, 101)), DEEP, 0.9)
    for x0, x1 in ((48, 53), (55, 62), (64, 70.5), (73, 77.5)):
        sub.path(ppoly((x0, base(x0)), (x1, base(x1)), (x1, 101), (x0, 101)), DEEP, 0.9)
    # ---- the path ----
    gr = s.layer("ground", 0.6)
    gr.path(ppoly((vx, vy + 4), (16, 100), (-2, 100), (-2, 56)), s.vert(Y(vy), H, [(0, B3), (0.5, B2), (1, B1)]))
    for _ in range(160):  # gravel
        x0 = rnd.uniform(0, 15)
        y0 = rnd.uniform(60, 100)
        if x0 < (y0 - vy) / (100 - vy) * 16:
            gr.path(pcircle(x0, y0, rnd.uniform(0.15, 0.4)), B5, rnd.uniform(0.2, 0.5))
    gr.path(ppoly((15, 60), (17, 100), (25, 100), (20, 60)), DEEP, 0.7)  # the dark gutter
    # ---- the rope, the lanterns and their striped posts ----
    near = s.layer("near", 0.75)
    for x, y0, y1, w in ((29, 51, 96, 1.2), (9, 47.5, 72, 0.7), (3.5, 46.5, 62, 0.45)):
        near.path(prect(x - w, y0, x + w, y1), WHITE, 0.85)
        for yy in range(int(y0), int(y1), 3):
            near.path(ppoly((x - w, yy), (x + w, yy - 0.8), (x + w, yy + 0.7), (x - w, yy + 1.5)), RED)
    rope = [(102, 25.8), (80, 31.5), (60, 36.6), (40, 40.4), (20, 43.6), (-2, 46.4)]
    near.path(smooth(P(*rope)), stroke=WHITE, sw=X(1.5), cap="round")
    for t in range(0, 40):
        a, b = sample(P(*rope), 30)[min(t, len(sample(P(*rope), 30)) - 1)], None
        near.path(circle(a[0], a[1], X(0.7)), RED)
    for cx, cy, rx, ry in ((75.5, 47, 23, 13), (30, 45.6, 10, 5.6), (14.5, 46.2, 5.6, 3.2), (6, 46, 3.2, 2.0), (1.3, 46.4, 1.8, 1.4)):
        near.path(pell(cx, cy, rx * 1.15, ry * 1.25), GOLD, 0.15)  # halo
        near.path(pell(cx, cy, rx, ry), s.rad(X(cx - rx * 0.3), Y(cy - ry * 0.3), X(rx * 1.3), [(0, GOLD), (0.4, RED), (1, RED)]))
        near.path(pell(cx, cy, rx, ry), s.rad(X(cx - rx * 0.3), Y(cy - ry * 0.3), X(rx * 1.4), [(0, DEEP, 0), (0.6, DEEP, 0.05), (1, DEEP, 0.45)]))
        for kk in range(1, 9):  # ribs
            yy = cy - ry + 2 * ry * kk / 9
            hw = rx * math.sqrt(max(0.0, 1 - ((yy - cy) / ry) ** 2))
            near.path(f"M{f(X(cx - hw))} {f(Y(yy))}Q{f(X(cx))} {f(Y(yy + ry * 0.06))} {f(X(cx + hw))} {f(Y(yy))}", stroke=B1, sw=max(1.0, rx * 0.12), so=0.35)
        near.path(prect(cx - rx * 0.45, cy - ry - ry * 0.08, cx + rx * 0.45, cy - ry + ry * 0.1, X(0.3)), DEEP)  # cap
        near.path(prect(cx - rx * 0.4, cy + ry - ry * 0.08, cx + rx * 0.4, cy + ry + ry * 0.12, X(0.3)), DEEP)  # ring
    for x0, y0, x1, y1 in ((63, 38.5, 66, 44), (60.5, 44, 66.5, 46.5), (64, 47.5, 67, 53), (60.5, 51, 70, 54.5), (61, 55, 67.5, 57.5), (68.5, 40, 71, 47)):
        near.path(prect(x0, y0, x1, y1, X(0.6)), DEEP, 0.85)  # brush marks: shapes, not letters
    near.path(prect(32, 40.5, 34.2, 50.5, X(0.5)), DEEP, 0.75)
    near.path(prect(77, 59, 102, 101), RED)  # the near post, old dark-stained wood
    near.path(prect(77, 59, 102, 101), s.lin(X(77), 0, X(100), 0, [(0, DEEP, 0.35), (0.4, DEEP, 0.55), (1, DEEP, 0.75)]))
    for _ in range(14):
        x0 = rnd.uniform(78, 99)
        near.path(f"M{f(X(x0))} {f(Y(rnd.uniform(60, 70)))}L{f(X(x0 + rnd.uniform(-1, 1)))} {f(Y(rnd.uniform(85, 100)))}", stroke=DEEP, sw=2.5, so=0.5)
    for cx, cy, r in ((99, 34, 3), (98, 42, 3.5), (100, 52, 3)):
        canopy(near, rnd, X(cx), Y(cy), X(r), B1, B3, 4)
    # ---- the metal lantern overhead ----
    bl = s.layer("bloom", 1.0)
    bl.path(pell(62, 10, 34, 13), GOLD, 0.12)
    bl.path(ppoly((35, -1), (90, -1), (88, 12), (37, 12)), DEEP)  # the dark iron frame
    bl.path(ppoly((38, -1), (60.5, -1), (60.5, 11), (39.5, 11)), s.vert(0, Y(11), [(0, WHITE), (0.6, GOLD), (1, GOLD)]))  # two lit faces
    bl.path(ppoly((63.5, -1), (87, -1), (85.5, 11), (63.5, 11)), s.vert(0, Y(11), [(0, GOLD), (1, RED)]))
    for cx in (49, 75):
        bl.path(pcircle(cx, 5, 5.0), stroke=DEEP, sw=X(1.0), so=0.85)
        bl.path(pcircle(cx, 5, 2.4), stroke=DEEP, sw=X(0.6), so=0.85)
    for yy in (2, 8):
        bl.path(prect(38, yy, 87, yy + 0.4), DEEP, 0.7)
    for x in (34.5, 89):
        bl.path(prect(x - 1.2, -1, x + 1.2, 13), DEEP)
    bl.path(ppoly((33, 12), (92, 12), (85, 19), (40, 19)), s.vert(Y(12), Y(19), [(0, B1), (1, DEEP)]))
    bl.path(ppoly((44, 13), (81, 13), (76, 17.5), (49, 17.5)), GOLD, 0.55)  # the glowing floor of the lantern
    bl.path(prect(59, 19, 65, 22.5, X(0.6)) + pcircle(62, 24, 1.6), DEEP)
    for x in (34, 91):
        bl.path(pcircle(x, 20.5, 1.5), DEEP)
    shade = s.layer("shade", 0.0)
    title_band(shade, s, 0.76, 0.35)
    vignette(shade, s, 0.40)
    grain(s, 42)
    return s


@scene
def photo_04():
    """Kyoto Tower at night from below: the white shaft widening down to the blue-lit base, the red-ringed deck and
    the lit top with its mast and beacon. Floodlight from below and the left."""
    s = Scene("photo_04", 0.76, accents=(RED, PEACH))
    rnd = random.Random(4)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, H), s.vert(0, H, [(0, B1), (0.3, SHADE), (0.7, ACTION), (1, SHADE)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, H), s.rad(X(53), Y(30), X(80), [(0, B4, 0.4), (1, B4, 0)]))
    glow.path(rect(0, 0, W, H), s.rad(X(53), Y(98), X(90), [(0, MID, 0.5), (1, MID, 0)]))
    st = s.layer("stars", 0.05, twinkle=True)
    stars(st, rnd, 30, Y(40), big=2)
    cl = s.layer("clouds", 0.12, drift=(26, 0))
    for cx, cy, w, h, o in ((15, 20, 40, 3, 0.18), (85, 14, 36, 2.6, 0.16), (80, 55, 44, 3.2, 0.14), (18, 62, 40, 3, 0.15), (28, 84, 50, 3.4, 0.16)):
        cl.path(cloud(X(cx), Y(cy), X(w), Y(h), rnd, 6), B4, o)
        cl.path(cloud(X(cx - 2), Y(cy - 0.6), X(w * 0.8), Y(h * 0.6), rnd, 5), B5, o * 0.6)
    sub = s.layer("subject", 0.55)
    # the shaft: a long taper, lit from the left, with ring joints
    sub.path(ppoly((45.6, 36.5), (59.4, 36.5), (66, 89.5), (40, 89.5)), s.lin(X(40), 0, X(66), 0, [(0, B6), (0.35, WHITE), (0.7, PEACH), (1, B4)]))
    for i in range(11):
        y = 39 + i * 4.9
        t = (y - 36.5) / 53
        l, r = lerp(45.6, 40, t), lerp(59.4, 66, t)
        sub.path(f"M{f(X(l))} {f(Y(y))}Q{f(X((l + r) / 2))} {f(Y(y + 0.35))} {f(X(r))} {f(Y(y))}", stroke=B4, sw=2.2, so=0.5)
        for xx in (0.3, 0.55):
            sub.path(pell(lerp(l, r, xx), y - 2, 0.35, 0.25), B4, 0.5)
    sub.path(ppoly((57, 36.5), (59.4, 36.5), (66, 89.5), (62, 89.5)), B4, 0.35)  # the shaded right side
    # the observation deck: red bowl, white body, red ring frame
    sub.path(ppoly((36.5, 31), (70, 31), (62.5, 37.2), (45, 37.2)), s.vert(Y(31), Y(37.2), [(0, RED), (1, RED)]))
    sub.path(pell(53.5, 37.2, 8.6, 0.6), RED)
    sub.path(prect(35.5, 26.2, 72, 31.2, X(1.5)), s.lin(X(35), 0, X(72), 0, [(0, B6), (0.4, WHITE), (1, B5)]))
    for i in range(12):  # windows
        x = 37.5 + i * 2.9
        sub.path(prect(x, 27.3, x + 1.6, 29.4), B3, 0.6)
    sub.path(pell(53.2, 28.6, 23.5, 3.8), stroke=RED, sw=X(0.9))
    sub.path(pell(53.2, 32.6, 20.5, 4.4), stroke=RED, sw=X(0.6), so=0.8)
    for i in range(22):  # the cage of the ring, seen from below
        a = math.pi * 2 * (i / 22)
        sub.path(f"M{f(X(53.2 + 23.5 * math.cos(a)))} {f(Y(28.6 + 3.8 * math.sin(a)))}Q{f(X(53.2 + 24 * math.cos(a)))} {f(Y(33 + 3 * math.sin(a)))} {f(X(53.2 + 14 * math.cos(a)))} {f(Y(36.4 + 0.8 * math.sin(a)))}",
                 stroke=RED, sw=3, so=0.75)
    # the top: drum, cylinder, mast and beacon
    sub.path(prect(48.5, 18, 59, 24.4, X(1)), s.lin(X(48.5), 0, X(59), 0, [(0, PEACH), (0.5, PEACH), (1, B4)]))
    sub.path(pell(53.7, 24.6, 9, 1.4), B6)
    sub.path(prect(51, 8.8, 56, 18.2, X(0.6)), s.lin(X(51), 0, X(56), 0, [(0, WHITE), (0.5, PEACH), (1, B4)]))
    sub.path(prect(52.9, 1, 53.7, 9), B5)
    for yy in (2.5, 4.5, 6.5):
        sub.path(prect(52.2, yy, 54.4, yy + 0.25), B5)
    sub.path(pcircle(53.4, 8.3, 1.8), RED, 0.35)
    sub.path(pcircle(53.4, 8.3, 0.9), RED)
    # the blue-lit base
    gr = s.layer("near", 0.75)
    gr.path(ppoly((16.5, 92), (25, 89.2), (82, 89.2), (92, 92), (88, 101), (20, 101)), s.vert(Y(89), H, [(0, B3), (0.5, ACTION), (1, B1)]))
    for i in range(9):
        gr.path(prect(24 + i * 7, 95.6, 28.5 + i * 7, 98.8), B4, 0.45)  # lit windows of the drum
    for y, rx in ((90.6, 36), (94.6, 38.5)):
        gr.path(pell(54, y, rx, 1.9), stroke=MID, sw=X(0.7))
        gr.path(pell(54, y, rx, 1.9), stroke=B5, sw=X(0.25), so=0.8)
    for i in range(16):
        x = 22 + i * 4.3
        gr.path(f"M{f(X(x))} {f(Y(91.5))}L{f(X(x + (x - 54) * 0.06))} {f(Y(101))}", stroke=B3, sw=2.2, so=0.55)
    gr.path(ppoly((-2, 94), (8.5, 94), (8.5, 101), (-2, 101)), DEEP)  # the building and the lamp post bottom-left
    gr.path(prect(3.8, 84.5, 4.3, 94), DEEP)
    gr.path(prect(3.8, 84.5, 6.5, 85.1), DEEP)
    shade = s.layer("shade", 0.0)
    title_band(shade, s, 0.76, 0.30)
    vignette(shade, s, 0.35)
    grain(s, 88)
    return s


@scene
def photo_05():
    """Cheonggyecheon from a footbridge: the stream winding up to the city, stepping stones, a calm reach below,
    the walkway on the left with people, trees and a white footbridge canopy. Soft afternoon light."""
    s = Scene("photo_05", 0.80)
    rnd = random.Random(5)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, Y(16)), s.vert(0, Y(14), [(0, B5), (1, B6)]))
    far = s.layer("far", 0.2)  # the city at the top
    for x0, x1, y0, c in ((14, 28, -1, B4), (30, 50, 4, B5), (63, 80, 2, B4), (80, 100, 4.5, B5)):
        far.path(prect(x0, y0, x1, 12), s.vert(Y(y0), Y(12), [(0, c), (1, B5)]))
        for yy in range(int(y0) + 1, 11):
            far.path(prect(x0 + 0.6, yy, x1 - 0.6, yy + 0.25), B3, 0.4)
    far.path(prect(50, -1, 63, 12), s.lin(X(50), 0, X(63), 0, [(0, B6), (0.6, B5), (1, B4)]))  # the tower
    for yy in range(0, 11):
        far.path(prect(50.6, yy + 0.2, 62.4, yy + 0.65), B3, 0.55)
    far.path(prect(68, 8, 75, 9.1), MID)  # a blue sign, no text
    m1 = s.layer("mist1", 0.25)
    mist(m1, s, Y(11), Y(5), WHITE, 0.3)
    # ---- banks, walkway and stream ----
    gr = s.layer("ground", 0.5)
    gr.path(prect(-2, 10, 102, 101), s.vert(Y(10), H, [(0, B3), (0.5, ACTION), (1, SHADE)]))  # the green banks, in blue
    gr.path(ppoly((17, 14), (22.5, 14), (18, 22), (13, 30), (8.5, 40), (6, 48), (12, 54), (28, 60.5), (28, 64.5), (-2, 64.5), (-2, 44), (4, 32), (10, 22)),
            s.vert(Y(14), Y(64), [(0, B5), (1, B6)]))  # the walkway, from the bridge down to the platform by the stones
    foliage(gr, s, rnd, [(9, 40), (14, 29), (20, 21), (28, 22), (30, 30), (33, 40), (34, 50), (30, 58), (16, 54), (9, 48)], B3, SHADE, B5, 1.0, 120)  # left bank
    foliage(gr, s, rnd, [(48, 30), (60, 24), (100, 24), (100, 62), (66, 60.5), (58, 54), (52, 47), (47, 40)], B3, SHADE, B5, 1.1, 140)  # right bank
    foliage(gr, s, rnd, [(-2, 65), (28, 65), (30, 72), (28, 86), (30, 101), (-2, 101)], B3, SHADE, B5, 1.2, 120)  # reeds bottom-left
    gr.path(ppoly((-2, 18), (8, 20), (6, 36), (-2, 40)), B4)  # the low wall
    for yy in range(21, 37, 2):
        gr.path(f"M{f(X(-2))} {f(Y(yy + (yy - 20) * 0.2))}L{f(X(8 - (yy - 20) * 0.12))} {f(Y(yy))}", stroke=B3, sw=2, so=0.5)
    stream = [(34, 21), (35, 26), (38, 31), (40, 36), (44, 41), (46, 46), (45, 51), (45, 56), (60, 61)]
    lb = [(x - 1.2 - i * 0.6, y) for i, (x, y) in enumerate(stream)]
    rb = [(x + 1.2 + i * 1.1, y) for i, (x, y) in enumerate(stream)]
    lb[-1], rb[-1] = (29, 62), (98, 61)
    gr.path(smooth(P(*lb)) + "L" + smooth(P(*rb[::-1]))[1:] + "Z", s.vert(Y(21), Y(62), [(0, B6), (0.5, B4), (1, B3)]))
    for i in range(30):  # ripples
        t = rnd.random()
        k = min(int(t * (len(stream) - 1)), len(stream) - 2)
        x = lerp(lb[k][0], rb[k][0], rnd.uniform(0.2, 0.8))
        y = lerp(stream[k][1], stream[k + 1][1], rnd.random())
        gr.path(f"M{f(X(x - 1))} {f(Y(y))}Q{f(X(x))} {f(Y(y - 0.2))} {f(X(x + 1.4))} {f(Y(y))}", stroke=WHITE, sw=2.2, so=0.6)
    gr.path(ppoly((29, 62), (98, 61), (102, 63), (102, 101), (28, 101)), s.vert(Y(61), H, [(0, B5), (0.3, B6), (0.7, B5), (1, B4)]))  # the calm reach
    for _ in range(26):
        y = rnd.uniform(66, 99)
        x = rnd.uniform(30, 92)
        gr.path(prect(x, y, x + rnd.uniform(4, 14), y + 0.25, X(0.2)), WHITE, rnd.uniform(0.15, 0.4))
    for cx, cy, rr in ((35, 50, 1.6), (33, 72, 1.8), (40, 79, 1.3), (95, 70, 2.2), (30, 41, 1.0), (46, 55, 1.2)):
        gr.path(pell(cx, cy, rr, rr * 0.35), B3)
        gr.path(pell(cx - rr * 0.2, cy - rr * 0.12, rr * 0.6, rr * 0.18), B5, 0.6)
    for i, x in enumerate((29, 38, 49, 57, 67, 76, 83, 91)):  # stepping stones
        gr.path(prect(x - 2.6, 61.2 + i * 0.05, x + 2.6, 64.2, X(0.6)), s.vert(Y(61.2), Y(64.2), [(0, B5), (0.4, B4), (1, B2)]))
        gr.path(prect(x - 2.6, 64, x + 2.6, 64.8), B1, 0.5)
    blades = ""
    for _ in range(160):  # grass blades over the reeds
        x, y = rnd.uniform(-2, 29), rnd.uniform(66, 100)
        blades += f"M{f(X(x))} {f(Y(y))}q{f(X(rnd.uniform(-0.6, 0.6)))} {f(Y(-1.4))} {f(X(rnd.uniform(-1.5, 1.5)))} {f(Y(-3))}"
    gr.path(blades, stroke=B5, sw=2.4, so=0.5, cap="round")
    ppl = s.layer("people", 0.7)
    for x, ft, h, face in ((15, 23, 2.6, 1), (16.6, 24.6, 2.6, -1), (2, 40.6, 5.4, 1), (6.5, 39.2, 5.0, -1), (10.3, 39.6, 5.2, -1), (17.8, 63, 11, 1), (25.5, 63.4, 10.4, -1)):
        figure(ppl, s, x, ft, h, B1, pose="stand" if h > 8 else "walk", face=face, shadow=0.25)
    ppl.path(prect(16.2, 54.5, 19.6, 62.6, X(0.5)), B6, 0.8)  # the light clothes of one of the two
    # ---- trees, and the footbridge canopy ----
    near = s.layer("near", 0.75)
    near.path(f"M{f(X(18))} {f(Y(11.5))}Q{f(X(32))} {f(Y(7.6))} {f(X(56))} {f(Y(14.2))}L{f(X(55))} {f(Y(14.8))}Q{f(X(32))} {f(Y(8.6))} {f(X(18))} {f(Y(12.4))}Z", WHITE, 0.9)
    foliage(near, s, rnd, [(-2, -1), (14, -1), (17, 6), (24, 10), (22, 18), (14, 22), (10, 30), (4, 38), (-2, 42)], B2, SHADE, B4, 1.6, 120)
    foliage(near, s, rnd, [(66, 2), (80, 0), (102, -1), (102, 50), (94, 48), (88, 38), (78, 30), (70, 22), (64, 12)], B2, SHADE, B4, 1.8, 140)
    foliage(near, s, rnd, [(46, 16), (54, 11), (64, 14), (72, 22), (70, 32), (62, 38), (52, 34), (45, 26)], B3, B2, B5, 1.4, 100)
    near.path(f"M{f(X(62))} {f(Y(44))}Q{f(X(60))} {f(Y(34))} {f(X(63))} {f(Y(24))}", stroke=DEEP, sw=X(0.8), so=0.8)  # the middle tree's trunk
    shade = s.layer("shade", 0.0)
    title_band(shade, s, 0.80, 0.35)
    vignette(shade, s, 0.35)
    grain(s, 14)
    return s


def letter_paths(x0, y0, h, text):
    """Block capitals as strokes (only S, K and U are needed), percent units: cap height h, left at x0."""
    k = H / W
    wid = h * 0.78 * k
    out, x = [], x0
    for ch in text:
        if ch == "S":
            out.append(smooth(P((x + wid * 0.88, y0 + h * 0.14), (x + wid * 0.5, y0), (x + wid * 0.12, y0 + h * 0.2), (x + wid * 0.3, y0 + h * 0.45),
                                (x + wid * 0.72, y0 + h * 0.56), (x + wid * 0.88, y0 + h * 0.8), (x + wid * 0.5, y0 + h), (x + wid * 0.1, y0 + h * 0.86)), 0.6))
        elif ch == "K":
            out.append(poly(P((x + wid * 0.12, y0), (x + wid * 0.12, y0 + h)), False) + poly(P((x + wid * 0.9, y0), (x + wid * 0.14, y0 + h * 0.6)), False)
                       + poly(P((x + wid * 0.42, y0 + h * 0.38), (x + wid * 0.92, y0 + h)), False))
        elif ch == "U":
            out.append(f"M{f(X(x + wid * 0.12))} {f(Y(y0))}L{f(X(x + wid * 0.12))} {f(Y(y0 + h * 0.62))}"
                       f"Q{f(X(x + wid * 0.12))} {f(Y(y0 + h))} {f(X(x + wid * 0.5))} {f(Y(y0 + h))}Q{f(X(x + wid * 0.88))} {f(Y(y0 + h))} {f(X(x + wid * 0.88))} {f(Y(y0 + h * 0.62))}"
                       f"L{f(X(x + wid * 0.88))} {f(Y(y0))}")
        x += wid * 1.12
    return "".join(out)


@scene
def photo_06():
    """The SKKU stone with its big letters, a graduate in gown and cap holding a diploma, a low brick wall, trees
    around a gap of bright sky, paving with leafy shade. High sun from the upper left."""
    s = Scene("photo_06", 0.76)
    rnd = random.Random(6)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, Y(46)), s.vert(0, Y(40), [(0, B5), (0.5, B6), (1, B6)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, Y(46)), s.rad(X(50), Y(28), X(40), [(0, WHITE, 0.5), (1, WHITE, 0)]))
    far = s.layer("far", 0.2)
    far.path(prect(10, 36, 30, 45), s.vert(Y(36), Y(45), [(0, B6), (1, B5)]))  # the small white building
    far.path(prect(10, 35.4, 30, 36.4), B4)
    for x in (12, 16, 20, 24):
        far.path(prect(x, 38, x + 2.4, 40.5), B4, 0.6)
    far.path(ppoly((35, 38.5), (37.5, 35.4), (42, 35.4), (44, 38.5)), B4)
    sub = s.layer("mid", 0.4)  # the trees around a gap of sky
    foliage(sub, s, rnd, [(40, 36), (46, 22), (52, 14), (58, 18), (64, 24), (70, 30), (72, 38), (56, 40)], B1, DEEP, B3, 1.2, 120)  # the conifer
    foliage(sub, s, rnd, [(-2, -1), (34, -1), (36, 8), (30, 18), (32, 30), (38, 40), (34, 46), (20, 50), (-2, 52)], SHADE, B1, B4, 1.8, 170)
    foliage(sub, s, rnd, [(64, -1), (102, -1), (102, 48), (92, 44), (84, 40), (72, 36), (68, 24), (70, 12)], SHADE, B1, B4, 1.8, 160)
    # ---- the stone ----
    st = s.layer("subject", 0.55)
    bean = smooth(P((22, 45), (24, 39.6), (34, 37.6), (50, 38.4), (64, 38.0), (82, 38.2), (96, 39.6), (100, 46), (99, 53), (92, 58.4), (60, 58.8), (30, 58.6), (20, 55), (22, 45)), 0.5) + "Z"
    st.path(bean, s.lin(X(20), Y(38), X(90), Y(59), [(0, WHITE), (0.5, B6), (1, B5)]))
    st.path(bean, s.vert(Y(50), Y(59), [(0, B4, 0), (1, B4, 0.45)]))
    for _ in range(90):  # the granite speckle
        st.path(pcircle(rnd.uniform(23, 97), rnd.uniform(40, 57.5), rnd.uniform(0.12, 0.3)), B4, 0.45)
    st.path(letter_paths(29.3, 43.4, 6.6, "SKKU"), stroke=B3, sw=X(2.4), so=0.4, cap="round", join="round")  # carved shadow
    st.path(letter_paths(29, 43.0, 6.6, "SKKU"), stroke=DEEP, sw=X(2.2), cap="round", join="round")
    for x0, x1, y in ((30, 82.5, 51.7), (48, 60, 54)):  # the small lines below: unreadable strokes
        xx = x0
        while xx < x1:
            w = rnd.uniform(0.8, 2.0)
            st.path(prect(xx, y - 0.45, xx + w, y + 0.45, X(0.2)), B2, 0.65)
            xx += w + rnd.uniform(0.3, 0.9)
    st.path(prect(24, 58.2, 98, 59.6), B4)  # plinth
    # the low brick wall
    st.path(prect(-2, 59.4, 102, 66), s.vert(Y(59.4), Y(66), [(0, B3), (1, B2)]))
    st.path(prect(-2, 59.4, 102, 61), B5)
    for r_ in range(3):
        y = 61.6 + r_ * 1.5
        off = (r_ % 2) * 2
        for i in range(26):
            st.path(prect(-2 + off + i * 4.2, y, 1.6 + off + i * 4.2, y + 1.2), B4, 0.4)
    for cx, cy, r in ((3, 52, 5), (6, 56, 4), (94, 57, 4), (99, 55, 4)):
        canopy(st, rnd, X(cx), Y(cy), X(r), B2, B4, 6)
    # ---- the paving ----
    gr = s.layer("ground", 0.65)
    gr.path(prect(-2, 66, 102, 101), s.vert(Y(66), H, [(0, B5), (1, B4)]))
    gr.path(ppoly((-2, 73), (30, 66), (40, 66), (-2, 101)), B6, 0.35)  # the path on the left
    for _ in range(40):  # leafy shade
        x, y = rnd.uniform(40, 104), rnd.uniform(68, 101)
        gr.path(pell(x, y, rnd.uniform(2, 6), rnd.uniform(0.6, 1.6)), B3, 0.35)
    gr.path(pell(62, 72, 2.2, 0.6), B3)
    gr.path(pell(62, 71.9, 1.8, 0.45), B6, 0.7)
    # ---- the graduate (a silhouette) ----
    ppl = s.layer("people", 0.8)
    ppl.path(pell(13, 71.6, 13, 0.9), DEEP, 0.3)
    figure(ppl, s, 12.5, 71.6, 31, B1, pose="stand", hat="cap", robe=True, arm={-1: (10, 53), 1: (18, 53)}, lit=(B4, -1),
           lv=dict(head=(44.6, 2.4), sh=47.4, hip=59, knee=70), width=1.35)
    ppl.path(f"M{f(X(3.5))} {f(Y(70))}L{f(X(5.2))} {f(Y(49))}Q{f(X(6))} {f(Y(47.4))} {f(X(9))} {f(Y(47.2))}", stroke=B6, sw=X(0.5), so=0.7, cap="round")  # sun on the gown
    ppl.path(prect(9.8, 50, 18.2, 55.2, X(0.2)), WHITE, 0.95)  # the diploma
    ppl.path(prect(10.6, 50.8, 17.4, 54.4), B6)
    ppl.path(prect(15.5, 42.5, 15.9, 46), DEEP)  # the tassel
    shade = s.layer("shade", 0.0)
    title_band(shade, s, 0.76, 0.32)
    vignette(shade, s, 0.32)
    grain(s, 45)
    return s


def petal_roof(layer, s, x0, x1, y, h, curl, fill, lit=B6):
    """A curved roof shell seen from the front (the library's 'petals'), percent units: eave y, thickness h, the
    ends curling up by [curl]."""
    d = (f"M{f(X(x0))} {f(Y(y - curl))}Q{f(X(x0 + (x1 - x0) * 0.08))} {f(Y(y - h - 0.2))} {f(X(x0 + (x1 - x0) * 0.2))} {f(Y(y - h))}"
         f"L{f(X(x1 - (x1 - x0) * 0.2))} {f(Y(y - h))}Q{f(X(x1 - (x1 - x0) * 0.08))} {f(Y(y - h - 0.2))} {f(X(x1))} {f(Y(y - curl))}"
         f"Q{f(X(x1 - (x1 - x0) * 0.1))} {f(Y(y - h * 0.2))} {f(X(x1 - (x1 - x0) * 0.22))} {f(Y(y))}L{f(X(x0 + (x1 - x0) * 0.22))} {f(Y(y))}"
         f"Q{f(X(x0 + (x1 - x0) * 0.1))} {f(Y(y - h * 0.2))} {f(X(x0))} {f(Y(y - curl))}Z")
    layer.path(d, fill)
    layer.path(f"M{f(X(x0))} {f(Y(y - curl))}Q{f(X(x0 + (x1 - x0) * 0.08))} {f(Y(y - h - 0.2))} {f(X(x0 + (x1 - x0) * 0.2))} {f(Y(y - h))}"
               f"L{f(X(x1 - (x1 - x0) * 0.2))} {f(Y(y - h))}Q{f(X(x1 - (x1 - x0) * 0.08))} {f(Y(y - h - 0.2))} {f(X(x1))} {f(Y(y - curl))}", stroke=lit, sw=3.5, so=0.8)


def glazing(layer, x0, x1, y0, y1, cols, rows, frame=B1, glass=(B3, B4)):
    layer.path(prect(x0, y0, x1, y1), glass[0])
    for i in range(cols):
        if i % 3 == 1:
            layer.path(prect(lerp(x0, x1, i / cols), y0, lerp(x0, x1, (i + 1) / cols), y1), glass[1], 0.5)
    for i in range(1, cols):
        layer.path(prect(lerp(x0, x1, i / cols) - 0.12, y0, lerp(x0, x1, i / cols) + 0.12, y1), frame, 0.8)
    for i in range(1, rows):
        layer.path(prect(x0, lerp(y0, y1, i / rows) - 0.08, x1, lerp(y0, y1, i / rows) + 0.08), frame, 0.8)


@scene
def photo_07():
    """The Samsung Library behind a wide lawn: a symmetric glass building under curled petal roofs, a hedge, a
    mown lawn with stripes, and a sky full of cumulus. Midday sun from the right."""
    s = Scene("photo_07", 0.72)
    rnd = random.Random(7)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, Y(56)), s.vert(0, Y(55), [(0, ACTION), (0.4, B3), (0.8, B4), (1, B5)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, Y(56)), s.rad(X(90), Y(20), X(80), [(0, B6, 0.35), (1, B6, 0)]))
    cl = s.layer("clouds", 0.12, drift=(22, 0))
    for cx, cy, w, h in ((40, 6, 70, 5), (80, 12, 50, 4), (20, 21, 50, 5), (72, 22, 46, 5), (48, 29, 40, 3.5), (10, 35, 26, 2.4), (90, 33, 26, 2.4)):
        cumulus(cl, rnd, cx, cy, w, h, WHITE, B4, B6, 0.75)
    far = s.layer("far", 0.2)
    far.path(prect(-1, 42, 5, 55), s.vert(Y(42), Y(55), [(0, B5), (1, B4)]))
    for x, y, r in ((2, 49, 3), (98, 50, 3), (5, 52, 2.5)):
        canopy(far, rnd, X(x), Y(y), X(r), B2, B3, 5)
    sub = s.layer("subject", 0.5)
    for x0, x1, y0, y1 in ((-1, 18, 46.8, 54), (82, 101, 46.8, 54)):  # outer wings
        glazing(sub, x0, x1, y0, y1, 8, 3)
    petal_roof(sub, s, -1, 19, 47.4, 1.8, 0.8, B5)
    petal_roof(sub, s, 81, 101, 47.4, 1.8, 0.8, B5)
    for x0, x1 in ((11, 33), (67, 89)):  # wings
        glazing(sub, x0 + 2, x1 - 2, 44, 51, 9, 3)
    petal_roof(sub, s, 10, 34, 44.6, 2.6, 2.8, B6)
    petal_roof(sub, s, 66, 90, 44.6, 2.6, 2.8, B6)
    glazing(sub, 28, 72, 39.6, 51, 16, 5, glass=(B3, B5))  # the glazed core
    petal_roof(sub, s, 21.5, 78.5, 40.4, 2.2, 3.2, B6)
    sub.path(prect(48.5, 46.4, 51.5, 47.6), B6)  # the small sign, no text
    sub.path(f"M{f(X(14))} {f(Y(51.2))}Q{f(X(50))} {f(Y(48.6))} {f(X(86))} {f(Y(51.2))}L{f(X(86))} {f(Y(52))}Q{f(X(50))} {f(Y(49.4))} {f(X(14))} {f(Y(52))}Z", B6)  # canopy
    sub.path(prect(14, 51.8, 86, 55), s.vert(Y(51.8), Y(55), [(0, B2), (1, B1)]))
    for i in range(12):
        x = 16 + i * 6.2
        sub.path(prect(x, 51.8, x + 0.6, 55), B5)
    gr = s.layer("ground", 0.6)
    gr.path(prect(-1, 55, 101, 101), s.vert(Y(55), H, [(0, B3), (0.4, MID), (1, B3)]))
    for i in range(9):  # mowing stripes, fanning towards us
        a, b = -1 + i * 12.5, -1 + (i + 0.5) * 12.5
        gr.path(ppoly((lerp(50, a, 0.12), 55), (lerp(50, b, 0.12), 55), (50 + (b - 50) * 2.4, 101), (50 + (a - 50) * 2.4, 101)), B4, 0.22)
    for cx, cy, rx, ry in ((47, 74, 7, 1.6), (44, 78, 4, 0.9), (55, 72, 3, 0.7), (35, 88, 5, 1.0)):
        gr.path(pell(cx, cy, rx, ry), B5, 0.35)  # worn patches
    blades = "".join(f"M{f(X(x))} {f(Y(y))}l{f(X(rnd.uniform(-0.3, 0.3)))} {f(Y(-0.6 - (y - 55) * 0.02))}" for x, y in ((rnd.uniform(0, 100), rnd.uniform(60, 100)) for _ in range(260)))
    gr.path(blades, stroke=B5, sw=2, so=0.45, cap="round")
    gr.path(prect(-1, 54.2, 101, 55.6), B2)  # the hedge
    gr.path("".join(pcircle(x, 54.4, 0.7) for x in range(0, 101, 2)), B3)
    shade = s.layer("shade", 0.0)
    title_band(shade, s, 0.72, 0.30)
    vignette(shade, s, 0.32)
    grain(s, 55)
    return s


@scene
def photo_08():
    """The same library at sunset: curved stacked bands rising to the right, a warm glow low on the left with soft
    rays, a pine at the left edge, dark shrubs and a near-black foreground."""
    s = Scene("photo_08", 0.74, accents=(PEACH,))
    rnd = random.Random(8)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, Y(60)), s.vert(0, Y(56), [(0, B4), (0.35, B5), (0.6, B6), (0.85, PEACH), (1, PEACH)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, Y(60)), s.rad(X(18), Y(40), X(75), [(0, PEACH, 0.75), (0.5, PEACH, 0.25), (1, PEACH, 0)]))
    for a in (-0.5, -0.32, -0.15, 0.02):  # soft rays from the hidden sun, top left
        glow.path(ppoly((10, 0), (10 + 60 * math.cos(a + 1.1), 60 * math.sin(a + 1.1)), (10 + 60 * math.cos(a + 1.16), 60 * math.sin(a + 1.16))), WHITE, 0.08)
    cl = s.layer("clouds", 0.12, drift=(18, 0))
    for cx, cy, w, h in ((30, 8, 60, 3.5), (75, 6, 50, 3.5), (60, 18, 70, 3.5), (25, 23, 50, 2.6), (80, 29, 40, 2.6)):
        cumulus(cl, rnd, cx, cy, w, h, B4, PEACH, B5, 0.45, light=-1)  # grey, lit from below by the low sun
    sub = s.layer("subject", 0.5)
    sub.path(prect(88, 53, 101, 58.5), B3)  # far buildings at the right
    sub.path(ppoly((-1, 52.5), (15, 51.5), (15, 58), (-1, 58)), B3)  # the low left wing
    glazing(sub, 0, 14, 53, 57.5, 6, 2)
    bands = [((15, 47.6), (95, 42.6)), ((10, 51.5), (96, 46.8)), ((5, 54.2), (96, 50.6)), ((4, 57.5), (96, 55))]
    for k in range(3):  # glazing between the bands, each band a curved shell
        (ax, ay), (bx, by) = bands[k]
        (cx, cy), (dx, dy) = bands[k + 1]
        body = (f"M{f(X(ax))} {f(Y(ay))}Q{f(X(lerp(ax, bx, 0.55)))} {f(Y(by - 1.4))} {f(X(bx))} {f(Y(by))}L{f(X(dx))} {f(Y(dy))}"
                f"Q{f(X(lerp(cx, dx, 0.55)))} {f(Y(dy - 1.4))} {f(X(cx))} {f(Y(cy))}Z")
        sub.path(body, s.lin(X(ax), 0, X(bx), 0, [(0, B3), (0.6, B2), (1, B3)]))
        for i in range(1, 22):
            t = i / 22
            x1, y1 = lerp(ax, bx, t), lerp(ay, by, t) - 1.4 * 4 * t * (1 - t) * 0.6
            x2, y2 = lerp(cx, dx, t), lerp(cy, dy, t) - 1.4 * 4 * t * (1 - t) * 0.6
            sub.path(f"M{f(X(x1))} {f(Y(y1))}L{f(X(x2))} {f(Y(y2))}", stroke=B1, sw=2, so=0.6)
        sub.path(f"M{f(X(ax))} {f(Y(ay))}Q{f(X(lerp(ax, bx, 0.55)))} {f(Y(by - 1.4))} {f(X(bx))} {f(Y(by))}L{f(X(bx + 3))} {f(Y(by + 0.6))}",
                 stroke=B5, sw=Y(0.7), cap="round")
        sub.path(f"M{f(X(ax))} {f(Y(ay))}Q{f(X(lerp(ax, bx, 0.55)))} {f(Y(by - 1.4))} {f(X(bx))} {f(Y(by))}", stroke=PEACH, sw=3, so=0.6)
    near = s.layer("near", 0.75)
    foliage(near, s, rnd, [(-2, 58), (5, 54), (12, 52.5), (22, 55), (30, 53), (40, 55.5), (52, 53), (64, 56), (76, 54), (88, 56.5), (102, 55), (102, 101), (-2, 101)],
            B1, DEEP, B2, 1.2, 160)
    near.path(prect(-2, 64, 102, 101), s.vert(Y(64), H, [(0, DEEP, 0.6), (0.3, DEEP, 0.95), (1, DEEP)]))
    for x0, y0, w in ((-1, 31, 8), (-1, 43, 7), (-1, 37, 5)):  # the pine tiers at the left edge
        near.path(f"M{f(X(x0))} {f(Y(y0 - 1.5))}Q{f(X(x0 + w * 0.6))} {f(Y(y0 - 2.4))} {f(X(x0 + w))} {f(Y(y0 + 0.4))}Q{f(X(x0 + w * 0.5))} {f(Y(y0 + 1.4))} {f(X(x0))} {f(Y(y0 + 1.2))}Z", DEEP)
        near.path("".join(f"M{f(X(x0 + w * t))} {f(Y(y0 - 1.6 + t * 1.4))}l{f(X(0.6))} {f(Y(-0.8))}" for t in (0.2, 0.4, 0.6, 0.8)), stroke=DEEP, sw=2.5)
    near.path(f"M{f(X(-1))} {f(Y(28))}L{f(X(1.5))} {f(Y(50))}", stroke=DEEP, sw=X(0.8))
    shade = s.layer("shade", 0.0)
    title_band(shade, s, 0.74, 0.2)
    vignette(shade, s, 0.35)
    grain(s, 56)
    return s


@scene
def photo_09():
    """N Seoul Tower from below at blue hour: the lattice mast with red parts, the domed head with gold windows,
    the blue saucer, the glowing shaft and its collar, trees in silhouette on the right and below."""
    s = Scene("photo_09", 0.78, accents=(RED, GOLD))
    rnd = random.Random(9)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, H), s.vert(0, H, [(0, SHADE), (0.35, ACTION), (0.75, B3), (1, B4)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, H), s.rad(X(50), Y(60), X(70), [(0, B4, 0.45), (1, B4, 0)]))
    st = s.layer("stars", 0.05, twinkle=True)
    stars(st, rnd, 24, Y(30), big=2)
    sub = s.layer("subject", 0.55)
    ax = 50.5
    sub.path(ppoly((ax - 0.25, 11.5), (ax + 0.25, 11.5), (ax + 0.5, 23), (ax - 0.5, 23)), B5)
    sub.path(pell(ax, 20, 3.2, 0.9), B3)
    sub.path(pcircle(ax, 25, 4.4), B2)
    sub.path(pcircle(ax, 25, 4.4), stroke=B5, sw=2.5, so=0.7)
    for k in (-2.5, 0, 2.5):
        sub.path(f"M{f(X(ax + k))} {f(Y(23))}L{f(X(ax + k))} {f(Y(27))}", stroke=B5, sw=1.8, so=0.6)
    mast = ppoly((ax - 4, 27.5), (ax + 4, 27.5), (ax + 5, 39), (ax - 5, 39))
    sub.path(mast, B1)
    for i in range(8):  # the lattice
        y0, y1 = 27.5 + i * 1.45, 27.5 + (i + 1) * 1.45
        sub.path(f"M{f(X(ax - 4.2))} {f(Y(y0))}L{f(X(ax + 4.6))} {f(Y(y1))}M{f(X(ax + 4.2))} {f(Y(y0))}L{f(X(ax - 4.6))} {f(Y(y1))}", stroke=B4, sw=2, so=0.6)
    sub.path(prect(ax - 3.4, 35, ax + 3.4, 38.8), RED, 0.85)
    sub.path(pcircle(ax - 2, 34.4, 0.5) + pcircle(ax + 2, 34.4, 0.5), RED)
    sub.path(prect(ax - 10.5, 38.4, ax + 10.5, 40.6, X(0.6)), B2)
    for xx in (-9, -5, 5, 9):
        sub.path(f"M{f(X(ax + xx))} {f(Y(38.4))}L{f(X(ax + xx * 1.15))} {f(Y(36.8))}", stroke=B4, sw=2, so=0.6)
    head = (f"M{f(X(ax - 13))} {f(Y(40.4))}Q{f(X(ax))} {f(Y(39.2))} {f(X(ax + 13))} {f(Y(40.4))}Q{f(X(ax + 24))} {f(Y(43))} {f(X(ax + 26.5))} {f(Y(53))}"
            f"L{f(X(ax - 26.5))} {f(Y(53))}Q{f(X(ax - 24))} {f(Y(43))} {f(X(ax - 13))} {f(Y(40.4))}Z")
    sub.path(head, s.lin(X(ax - 26), 0, X(ax + 26), 0, [(0, B1), (0.4, SHADE), (0.8, B1), (1, DEEP)]))
    for y, x0, x1, n in ((45.6, -21, 21, 14), (50.4, -25, 25, 18)):  # the rows of gold windows
        for i in range(n):
            x = ax + lerp(x0, x1, (i + 0.5) / n)
            if rnd.random() < 0.85:
                sub.path(prect(x - 0.7, y - 0.6, x + 0.7, y + 0.6), GOLD, rnd.uniform(0.6, 1.0))
    for i in range(9):
        x = ax + lerp(-22, 22, i / 8)
        sub.path(f"M{f(X(x * 0.9 + ax * 0.1))} {f(Y(41))}L{f(X(x))} {f(Y(53))}", stroke=B3, sw=2, so=0.45)
    saucer = (f"M{f(X(ax - 26.5))} {f(Y(53))}L{f(X(ax + 26.5))} {f(Y(53))}Q{f(X(ax + 27))} {f(Y(58))} {f(X(ax + 25))} {f(Y(61))}"
              f"Q{f(X(ax + 12))} {f(Y(69.5))} {f(X(ax))} {f(Y(69.5))}Q{f(X(ax - 12))} {f(Y(69.5))} {f(X(ax - 25))} {f(Y(61))}Q{f(X(ax - 27))} {f(Y(58))} {f(X(ax - 26.5))} {f(Y(53))}Z")
    sub.path(saucer, s.rad(X(ax), Y(57), X(30), [(0, MID), (0.6, ACTION), (1, SHADE)]))
    for i in range(24):  # the ribs of the saucer, radiating from the shaft
        a = math.pi * (0.04 + 0.92 * i / 23)
        sub.path(f"M{f(X(ax + 6 * math.cos(a)))} {f(Y(62))}L{f(X(ax + 26 * math.cos(a)))} {f(Y(57 + 3.5 * math.sin(a)))}", stroke=B5, sw=2, so=0.55)
    sub.path(ppoly((ax - 8.5, 61.5), (ax + 8.5, 61.5), (ax + 9.5, 96), (ax - 8.5, 96)), s.lin(X(ax - 9), 0, X(ax + 9.5), 0, [(0, MID), (0.35, B5), (0.7, B4), (1, ACTION)]))
    for i in range(16):
        y = 64 + i * 2.1
        sub.path(f"M{f(X(ax - 8.6))} {f(Y(y))}Q{f(X(ax))} {f(Y(y + 0.4))} {f(X(ax + 9))} {f(Y(y))}", stroke=B4, sw=2, so=0.5)
    sub.path(pell(ax - 0.8, 61.6, 9.6, 1.7), stroke=WHITE, sw=X(0.9), so=0.9)  # the bright collar
    sub.path(pell(ax - 0.8, 61.6, 11, 2.3), B6, 0.25)
    near = s.layer("near", 0.75)
    foliage(near, s, rnd, [(102, 52), (94, 56), (88, 64), (84, 70), (74, 74), (66, 80), (58, 84), (52, 92), (44, 94), (32, 96), (30, 101), (102, 101)], DEEP, B1, SHADE, 1.3, 170)
    foliage(near, s, rnd, [(-2, -1), (30, -1), (26, 4), (16, 7), (8, 9), (-2, 10)], DEEP, B1, SHADE, 1.0, 50)
    foliage(near, s, rnd, [(-2, 60), (3, 61), (5, 68), (3, 76), (-2, 79)], DEEP, B1, SHADE, 0.8, 30)
    shade = s.layer("shade", 0.0)
    title_band(shade, s, 0.78, 0.25)
    vignette(shade, s, 0.35)
    grain(s, 60)
    return s


@scene
def photo_10():
    """Gwanghwamun at night: the two-tier gate lit from below (green-gold brackets, white stone wall with three
    arched doors), a silver taxi and a white van in front, the road with a red lane band and white lines."""
    s = Scene("photo_10", 0.76, accents=(GOLD, RED))  # red: the lane band and a tail light, as in the photo
    rnd = random.Random(10)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, Y(60)), s.vert(0, Y(50), [(0, DEEP), (0.6, NIGHT), (1, B1)]))
    st = s.layer("stars", 0.05, twinkle=True)
    stars(st, rnd, 22, Y(24), big=1)
    sub = s.layer("subject", 0.55)
    sub.path(prect(-2, 50, 102, 68.5), s.vert(Y(50), Y(68.5), [(0, B5), (0.3, B6), (1, B4)]))  # the stone wall
    for r_ in range(9):  # ashlar courses
        y = 53 + r_ * 1.7
        sub.path(prect(-2, y, 102, y + 0.12), B4, 0.6)
        for i in range(14):
            x = (i * 8 + (r_ % 2) * 4) - 2
            sub.path(prect(x, y, x + 0.15, y + 1.7), B4, 0.5)
    for x0, x1 in ((-2, 10), (18, 28), (38, 48)):  # the three arches with their lit wooden doors
        cx, w = (x0 + x1) / 2, (x1 - x0) / 2
        arch = f"M{f(X(x0))} {f(Y(68.5))}L{f(X(x0))} {f(Y(61))}Q{f(X(x0))} {f(Y(57.6))} {f(X(cx))} {f(Y(57.6))}Q{f(X(x1))} {f(Y(57.6))} {f(X(x1))} {f(Y(61))}L{f(X(x1))} {f(Y(68.5))}Z"
        sub.path(arch, WHITE, 0.9)
        inner = f"M{f(X(x0 + 1.2))} {f(Y(68.5))}L{f(X(x0 + 1.2))} {f(Y(61.4))}Q{f(X(x0 + 1.2))} {f(Y(58.8))} {f(X(cx))} {f(Y(58.8))}Q{f(X(x1 - 1.2))} {f(Y(58.8))} {f(X(x1 - 1.2))} {f(Y(61.4))}L{f(X(x1 - 1.2))} {f(Y(68.5))}Z"
        sub.path(inner, s.vert(Y(58.8), Y(68.5), [(0, GOLD), (0.5, PEACH if False else GOLD), (1, B1)]))
        sub.path(inner, s.lin(X(x0), 0, X(x1), 0, [(0, DEEP, 0.5), (0.5, DEEP, 0.1), (1, DEEP, 0.5)]))
        sub.path(prect(cx - 0.15, 59, cx + 0.15, 68.5), DEEP, 0.6)
    sub.path(prect(58, 52, 80, 68.5), s.lin(X(58), 0, X(80), 0, [(0, B6), (1, B5)]))  # the bastion
    sub.path(prect(58, 52, 59, 68.5), B4)
    sub.path(prect(-2, 49.8, 102, 53), DEEP)  # the dark band with lamps
    for i in range(13):
        x = 2 + i * 7.8
        sub.path(prect(x, 50.6, x + 2.6, 52.4), B4, 0.8)
        sub.path(pcircle(x + 1.3, 53.6, 0.5), GOLD)
    lit_brackets(sub, s, -2, 102, 46.4, 50.2, 30, rnd)
    kroof(sub, s, -8, 112, 43.4, 46.6, (-2, 44.0), (112, 44.4), 8, s.vert(Y(43.4), Y(47), [(0, B1), (1, SHADE)]), lit=GOLD, tiles=40, tile_col=B3, sag=0.3, under=0.8)
    sub.path(prect(10, 37, 102, 43.6), s.vert(Y(37), Y(43.6), [(0, B1), (1, SHADE)]))  # the upper storey
    for i in range(11):
        x = 12 + i * 8.2
        sub.path(prect(x, 40.2, x + 5.4, 43), s.vert(Y(40.2), Y(43), [(0, GOLD, 0.35), (1, GOLD, 0.8)]))
        sub.path(prect(x + 2.6, 40.2, x + 2.8, 43), DEEP, 0.6)
    sub.path(prect(24, 37.2, 36, 40.2), DEEP)  # the plaque, no readable text
    sub.path(prect(24.6, 37.7, 35.4, 39.7), B1)
    for i in range(3):
        sub.path(prect(26.3 + i * 3.2, 38.2, 28.1 + i * 3.2, 39.2), GOLD, 0.55)
    lit_brackets(sub, s, 2, 102, 33.4, 37.6, 28, rnd)
    # the upper roof: a short ridge on the right half, the long hip sweeping down to the left eave tip
    up = (f"M{f(X(54))} {f(Y(26.6))}L{f(X(102))} {f(Y(26.4))}L{f(X(102))} {f(Y(32.6))}Q{f(X(60))} {f(Y(34.3))} {f(X(20))} {f(Y(34.0))}"
          f"Q{f(X(6))} {f(Y(33.9))} {f(X(-2))} {f(Y(32.4))}Q{f(X(24))} {f(Y(31.0))} {f(X(54))} {f(Y(26.6))}Z")
    sub.path(up, s.vert(Y(26.4), Y(34.3), [(0, B1), (0.7, SHADE), (1, B2)]))
    rows = ""
    for i in range(46):
        t = i / 45
        top = (lerp(54, 102, t), 26.6) if t > 0.3 else (lerp(-2, 54, t / 0.3), lerp(32.4, 26.6, (t / 0.3) ** 0.7))
        bx = lerp(-2, 102, t)
        rows += f"M{f(X(top[0]))} {f(Y(top[1] + 0.2))}L{f(X(bx))} {f(Y(33.9 - 0.8 * t))}"
    sub.path(rows, stroke=B3, sw=2.2, so=0.45)
    sub.path(f"M{f(X(54))} {f(Y(26.6))}L{f(X(102))} {f(Y(26.4))}", stroke=B2, sw=Y(0.45), cap="round")
    sub.path(ppoly((53.2, 26.8), (53.6, 25.3), (54.8, 25.0), (55.2, 26.8)), B2)  # ridge-end ornament
    sub.path(f"M{f(X(-2))} {f(Y(32.4))}Q{f(X(24))} {f(Y(31.0))} {f(X(54))} {f(Y(26.6))}L{f(X(102))} {f(Y(26.4))}", stroke=B3, sw=3, so=0.7)  # spill light on the roof's edge
    sub.path(f"M{f(X(-2))} {f(Y(42.6))}L{f(X(102))} {f(Y(42.4))}", stroke=B3, sw=3, so=0.6)
    sub.path(f"M{f(X(-2))} {f(Y(33.4))}Q{f(X(30))} {f(Y(34.2))} {f(X(55))} {f(Y(34.0))}Q{f(X(85))} {f(Y(33.6))} {f(X(102))} {f(Y(32.4))}", stroke=GOLD, sw=Y(0.25), so=0.8)
    for i in range(5):
        sub.path(pell(30 + i * 1.6, 28.2 + i * 0.9, 0.4, 0.38), B2)
    gr = s.layer("ground", 0.65)
    gr.path(prect(-2, 68, 102, 101), s.vert(Y(68), H, [(0, B2), (0.4, B1), (1, NIGHT)]))
    gr.path(ppoly((-2, 90), (46, 84.6), (58, 84.6), (-2, 96)), RED, 0.55)  # the red lane band
    gr.path(ppoly((80, 101), (102, 96), (102, 101)), RED, 0.55)
    gr.path(prect(-2, 87.6, 65, 88.2), WHITE, 0.6)
    gr.path(prect(74, 92.6, 102, 93.2), WHITE, 0.6)
    for x in range(0, 100, 6):  # reflections of the lights on the asphalt
        gr.path(prect(x, 85, x + 0.8, 90 + rnd.uniform(0, 4)), GOLD, 0.12)
    cars = s.layer("people", 0.8)
    van = f"M{f(X(-2))} {f(Y(78))}L{f(X(-2))} {f(Y(70))}Q{f(X(2))} {f(Y(66.2))} {f(X(10))} {f(Y(66))}L{f(X(53))} {f(Y(65.8))}Q{f(X(56))} {f(Y(66.5))} {f(X(56))} {f(Y(70))}L{f(X(56))} {f(Y(78))}Z"
    cars.path(van, s.vert(Y(66), Y(78), [(0, WHITE), (1, B5)]))
    cars.path(prect(4, 67, 52, 70.6, X(0.5)), B1)
    for x in (16, 28, 40):
        cars.path(prect(x, 67, x + 0.5, 70.6), B5)
    taxi = (f"M{f(X(7))} {f(Y(80))}Q{f(X(6.5))} {f(Y(75))} {f(X(14))} {f(Y(74))}L{f(X(30))} {f(Y(73.4))}Q{f(X(38))} {f(Y(69.2))} {f(X(50))} {f(Y(69))}"
            f"L{f(X(70))} {f(Y(69))}Q{f(X(80))} {f(Y(69.4))} {f(X(88))} {f(Y(73))}L{f(X(95))} {f(Y(74.4))}Q{f(X(97))} {f(Y(77))} {f(X(96))} {f(Y(81))}L{f(X(8))} {f(Y(82))}Z")
    cars.path(taxi, s.vert(Y(69), Y(82), [(0, B6), (0.4, B5), (0.7, B6), (1, B4)]))
    cars.path(ppoly((33, 73.4), (40, 70.2), (50, 69.8), (50, 73.4)) + ppoly((52, 73.4), (52, 69.8), (70, 69.8), (82, 73.4)), B1)  # windows
    cars.path(f"M{f(X(8))} {f(Y(76.4))}L{f(X(95))} {f(Y(76))}", stroke=WHITE, sw=3, so=0.7)
    cars.path(prect(56, 77, 64, 78.2, X(0.3)), B2, 0.8)  # the door lettering, as a plain mark
    cars.path(prect(64, 67.8, 70, 69.2, X(0.3)), GOLD)  # the taxi sign on the roof
    cars.path(prect(7, 76.2, 10, 77.6, X(0.3)), WHITE)  # headlight
    cars.path(ppoly((10, 76.9), (-2, 75), (-2, 79)), WHITE, 0.15)
    cars.path(prect(93, 76.4, 96.5, 78, X(0.3)), RED)
    for x in (23, 83):
        cars.path(pcircle(x, 81.2, 3.8), DEEP)
        cars.path(pcircle(x, 81.2, 2.6), B4)
        cars.path(pcircle(x, 81.2, 1.0), B2)
    cars.path(pell(52, 83.4, 44, 0.8), DEEP, 0.6)
    shade = s.layer("shade", 0.0)
    title_band(shade, s, 0.76, 0.25)
    vignette(shade, s, 0.35)
    grain(s, 28)
    return s


def pagoda_tier(layer, s, cx, y_eave, hw, h, body_hw, body_h, cols, lit=B5):
    """One tier of a pagoda, percent units: the roof (upturned eaves) over a body of glowing panels."""
    layer.path(prect(cx - body_hw, y_eave, cx + body_hw, y_eave + body_h), B1)
    gap = body_hw * 2 / cols
    for c in range(cols):
        x = cx - body_hw + gap * c + gap * 0.18
        layer.path(prect(x, y_eave + body_h * 0.25, x + gap * 0.64, y_eave + body_h * 0.8), s.vert(Y(y_eave), Y(y_eave + body_h), [(0, B5), (1, B4)]), 0.9)
    d = (f"M{f(X(cx - hw * 0.45))} {f(Y(y_eave - h))}L{f(X(cx + hw * 0.45))} {f(Y(y_eave - h))}Q{f(X(cx + hw * 0.75))} {f(Y(y_eave - h * 0.2))} {f(X(cx + hw))} {f(Y(y_eave - h * 0.45))}"
         f"L{f(X(cx + hw * 0.92))} {f(Y(y_eave + h * 0.1))}Q{f(X(cx))} {f(Y(y_eave + h * 0.25))} {f(X(cx - hw * 0.92))} {f(Y(y_eave + h * 0.1))}"
         f"L{f(X(cx - hw))} {f(Y(y_eave - h * 0.45))}Q{f(X(cx - hw * 0.75))} {f(Y(y_eave - h * 0.2))} {f(X(cx - hw * 0.45))} {f(Y(y_eave - h))}Z")
    layer.path(d, s.vert(Y(y_eave - h), Y(y_eave), [(0, B2), (1, B1)]))
    layer.path(f"M{f(X(cx - hw * 0.45))} {f(Y(y_eave - h))}Q{f(X(cx - hw * 0.75))} {f(Y(y_eave - h * 0.2))} {f(X(cx - hw))} {f(Y(y_eave - h * 0.45))}", stroke=lit, sw=3, so=0.8, cap="round")


@scene
def flash1():
    """Moon, ranges in mist and a pagoda by the lake (picsIcons/flash1.png): the moon right of centre and half
    hidden by the ranges, three ranges, a two-roof pagoda cut by the right edge on a wooded islet, the moon's
    reflection on the lake."""
    s = Scene("flash1", 0.76)
    rnd = random.Random(11)
    moon = (65.5, 32.2, 26)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, Y(54)), s.vert(0, Y(52), [(0, ACTION), (0.35, B3), (0.6, MID), (1, B4)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, Y(54)), s.rad(X(moon[0]), Y(moon[1]), X(70), [(0, B6, 0.5), (0.5, LIGHT, 0.18), (1, LIGHT, 0)]))
    st = s.layer("stars", 0.05, twinkle=True)
    stars(st, rnd, 24, Y(18), big=2)
    orb = s.layer("orb", 0.08)
    for r, o in ((moon[2] * 1.25, 0.07), (moon[2] * 1.1, 0.10)):
        orb.path(pcircle(moon[0], moon[1], r), LIGHT, o)
    orb.path(pcircle(*moon), s.rad(X(moon[0] - 8), Y(moon[1] - 5), X(36), [(0, WHITE), (0.5, B6), (1, LIGHT)]))
    orb.path(pcircle(*moon), s.vert(Y(moon[1] - 4), Y(moon[1] + 4), [(0, B5, 0), (1, B5, 0.6)]))  # sinking into the haze
    far = s.layer("far", 0.2)
    r1 = P((-2, 34.5), (9, 31.2), (16, 31.8), (22, 31.2), (30, 34), (37, 36.6), (46, 35.2), (56, 37.4), (66, 36.4), (75, 33.6), (82, 31.4), (88, 32.6), (94, 31.8), (102, 33))
    far.path(ridge(r1, Y(54)), s.vert(Y(31), Y(46), [(0, B4), (1, MID)]))
    facets(far, s, r1, B6, 0.30)
    far.path(smooth(r1), stroke=B6, sw=2.5, so=0.5)
    m1 = s.layer("mist1", 0.25, drift=(-24, 0))
    mist(m1, s, Y(38), Y(5), B6, 0.30)
    mid = s.layer("mid", 0.4)
    r2 = P((-2, 40), (8, 38.4), (16, 38.2), (28, 41.6), (38, 40.2), (46, 38.6), (56, 40.4), (66, 42), (76, 42.8), (86, 43.4), (102, 43))
    mid.path(ridge(r2, Y(54)), s.vert(Y(38), Y(50), [(0, MID), (1, B3)]))
    facets(mid, s, r2, B5, 0.28)
    r3 = P((-2, 44), (10, 45.6), (22, 43.8), (34, 45), (44, 46.6), (54, 44.2), (64, 46.6), (78, 47.8), (102, 48))
    mid.path(treeline(r3, Y(54), rnd, 3, 8, 14), s.vert(Y(43.5), Y(52), [(0, B3), (1, ACTION)]))
    m2 = s.layer("mist2", 0.45, drift=(30, 0))
    mist(m2, s, Y(48), Y(4), B6, 0.32)
    r4 = P((-2, 48.4), (12, 49.4), (26, 50.2), (40, 51), (52, 51.2))
    m2.path(treeline(r4, Y(52), rnd, 3, 7, 12), s.vert(Y(48), Y(52), [(0, ACTION), (1, B2)]))
    water = s.layer("water", 0.75)
    water.path(prect(-2, 51, 102, 101), s.vert(Y(51), H, [(0, B4), (0.08, B3), (0.3, ACTION), (0.55, B1), (1, NIGHT)]))
    water.path(prect(-2, 50.6, 102, 51.8), s.vert(Y(50.6), Y(51.8), [(0, B6, 0), (0.5, B6, 0.5), (1, B6, 0)]))
    for i in range(30):  # the moon on the water: broken streaks
        t = i / 29
        y = 52.6 + t * 9.5
        w = (8 + 34 * t) * rnd.uniform(0.45, 1.0)
        x = 40 + rnd.uniform(-1, 1) * (4 + 12 * t)
        water.path(prect(x - w / 2, y, x + w / 2, y + 0.25 + 0.2 * t, X(0.3)), B6, 0.6 * (1 - t) ** 1.2 + 0.06)
    sub = s.layer("subject", 0.55)
    islet = P((54, 56), (58, 53.4), (64, 52.6), (72, 52.8), (80, 51.6), (102, 51.2))
    sub.path(treeline(islet, Y(57), rnd, 4, 10, 14), s.vert(Y(51), Y(57), [(0, B2), (1, B1)]))
    for x, y, r in ((59, 53.2, 2.6), (64, 52.4, 3.2), (70, 52.8, 2.8), (100, 50.6, 3.5)):
        canopy(sub, rnd, X(x), Y(y), X(r), B1, B3)
    sub.path(prect(76, 51.2, 102, 52.2), B1)  # the stone base
    pagoda_tier(sub, s, 87, 48.4, 20, 2.8, 11, 3.0, 5)
    pagoda_tier(sub, s, 88, 43.0, 12.8, 2.4, 8, 2.6, 4)
    sub.path(prect(87.7, 37.8, 88.3, 40.8), B1)  # spire
    for i, r in enumerate((1.4, 1.1, 0.8)):
        sub.path(pell(88, 40.4 - i * 0.8, r, 0.25), B1)
    refl = s.layer("reflection", 0.75, opacity=0.45)
    refl.path(prect(70, 52.4, 102, 57), B1)
    for i in range(12):
        y = 53 + i * 0.85
        refl.path(prect(rnd.uniform(68, 80), y, 102, y + 0.35), B3 if i < 6 else ACTION, 0.9)
    shade = s.layer("shade", 0.0)
    shade.path(rect(0, Y(60), W, Y(40)), s.vert(Y(60), Y(85), [(0, NIGHT, 0), (0.6, NIGHT, 0.7), (1, NIGHT, 0.9)]))
    vignette(shade, s, 0.30)
    grain(s, 50)
    return s


@scene
def flash2():
    """N Seoul Tower at night on its wooded hill, a cherry bough in the foreground and petals falling
    (picsIcons/flash2.png). 19A-5: axis, summit, the red mast and the hill's profile measured on the reference."""
    s, rnd = Scene("flash2", 0.56, accents=(RED, PINK)), random.Random(22)
    cx, summit = 589, 840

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
    mx, mtop = 718, 684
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
    hl = [(-40, 1110), (100, 1030), (216, 966), (330, 900), (440, 846), (cx, summit - 2), (734, 846), (864, 950), (980, 1010), (1120, 1060)]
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
    for x in (cx - 190, cx - 120, cx + 110, cx + 170):  # path lamps up the hill
        y = summit + 40 + abs(x - cx) * 0.55
        hill.path(circle(x, y, 2.6), B6, 0.9)
        hill.path(circle(x, y, 10), B6, 0.18)

    m2 = s.layer("mist2", 0.45, drift=(-34, 0))
    mist(m2, s, 1240, 160, B4, 0.18)
    low = [(-40, 1900), (120, 1870), (270, 1846), (420, 1880), (594, 1838), (760, 1880), (950, 1850), (1120, 1830)]  # peaks at y≈77–79
    m2.path(ridge(low, H), s.vert(1830, 2100, [(0, B3, 0.9), (1, B1, 0.9)]))
    m2.path(smooth(low), stroke=B3, sw=2, so=0.35)
    mist(m2, s, 1960, 140, B4, 0.16)

    # ---- low ranges at the bottom ----
    near = s.layer("near", 0.75)
    n1 = [(-40, 2010), (110, 1960), (260, 1930), (380, 1960), (480, 1990), (600, 1950), (720, 1920), (840, 1950), (960, 1990), (1120, 1960)]
    n2 = [(-40, 2140), (90, 2100), (210, 2070), (330, 2090), (460, 2130), (580, 2100), (700, 2070), (820, 2090), (950, 2120), (1120, 2090)]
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


@scene
def flash3():
    """The taegeuk over a palace hall (picsIcons/flash3.png): a big taegeuk high on the right with its S level, the
    red comma fading to violet and blue, inside a dark disc and a lighter halo; the hall small at the bottom, with
    two roofs and seven lit arches, ranges either side."""
    s, rnd = Scene("flash3", 0.56, accents=(RED, PINK, LAV)), random.Random(33)
    sky = s.layer("sky", 0.0)
    sky.path(rect(0, 0, W, H), s.vert(0, H, [(0, B1), (0.2, SHADE), (0.45, B2), (0.7, B1), (0.86, B2), (1, NIGHT)]))
    glow = s.layer("glow", 0.0)
    glow.path(rect(0, 0, W, H), s.rad(X(70), Y(10), X(60), [(0, LAV, 0.3), (1, LAV, 0)]))
    glow.path(rect(0, 0, W, H), s.rad(X(50), Y(86), X(65), [(0, B4, 0.35), (1, B4, 0)]))
    st = s.layer("stars", 0.05, twinkle=True)
    stars(st, rnd, 40, Y(60), big=3)
    orb = s.layer("orb", 0.08)
    # the halo and the dark disc around the taegeuk (measured: disc centre (51 %, 20.8 %), r 38 % of the width)
    orb.path(circle(X(53), Y(22.5), X(54)), s.rad(X(53), Y(22.5), X(54), [(0, ACTION, 0), (0.8, ACTION, 0.5), (1, ACTION, 0)]))
    orb.path(circle(X(54), Y(22), X(44)), s.rad(X(54), Y(22), X(44), [(0, SHADE), (0.85, B1), (1, B1)]))
    x0, y0, r = X(63), Y(22.5), X(37)  # the taegeuk itself
    h = r / 2
    d_red = (f"M{f(x0 - r)} {f(y0)}A{f(r)} {f(r)} 0 0 1 {f(x0 + r)} {f(y0)}"  # over the top
             f"A{f(h)} {f(h)} 0 0 0 {f(x0)} {f(y0)}"  # the right head bites up (dark)
             f"A{f(h)} {f(h)} 0 0 1 {f(x0 - r)} {f(y0)}Z")  # the left head hangs down (red)
    d_blue = (f"M{f(x0 - r)} {f(y0)}A{f(r)} {f(r)} 0 0 0 {f(x0 + r)} {f(y0)}"
              f"A{f(h)} {f(h)} 0 0 0 {f(x0)} {f(y0)}A{f(h)} {f(h)} 0 0 1 {f(x0 - r)} {f(y0)}Z")
    orb.path(d_blue, s.lin(x0 + r * 0.6, y0 - r * 0.3, x0 - r * 0.2, y0 + r, [(0, ACTION), (0.5, B2), (1, B1)]))
    orb.path(d_red, s.lin(x0 + r * 0.5, y0 - r, x0 - r * 0.5, y0 + r * 0.5, [(0, RED), (0.35, PINK), (0.6, LAV), (1, B3)]))
    orb.path(f"M{f(x0 - r)} {f(y0)}A{f(r)} {f(r)} 0 0 1 {f(x0 + r)} {f(y0)}", stroke=PINK, sw=5, so=0.45, cap="round")
    orb.path(circle(x0, y0, r), s.rad(x0 - r * 0.2, y0 - r * 0.5, r * 0.9, [(0, WHITE, 0.16), (1, WHITE, 0)]))
    m0 = s.layer("mist1", 0.25, drift=(-30, 0))
    mist(m0, s, Y(40), Y(8), B4, 0.16)
    far = s.layer("far", 0.20)
    l1 = P((-4, 83.4), (5, 81.8), (12, 80.6), (20, 82), (28, 84))
    l2 = P((72, 84), (80, 81.4), (88, 79.8), (96, 81), (104, 80.4))
    for rr in (l1, l2):
        far.path(ridge(rr, H), s.vert(Y(79), Y(92), [(0, B3), (1, B1)]))
        far.path(smooth(rr), stroke=B4, sw=2.5, so=0.4)
    far.path(treeline(P((-4, 86.4), (10, 85.8), (22, 86.2), (32, 87)), H, rnd, 4, 9, 12), B1)
    far.path(treeline(P((68, 87), (80, 86.2), (92, 85.8), (104, 86.4)), H, rnd, 4, 9, 12), B1)
    # ---- the hall: upper roof top y77.5 (x33-67), lower eave y81 (x25-75), seven lit arches y83.5-87 ----
    sub = s.layer("subject", 0.55)
    g = 87.2
    sub.path(prect(23, g - 0.6, 77, g + 0.4), s.vert(Y(g - 0.6), Y(g + 0.4), [(0, B3), (1, B1)]))
    sub.path(prect(27, 82.2, 73, g - 0.6), s.vert(Y(82.2), Y(g), [(0, B2), (1, B1)]))
    for k in range(7):
        x = 28.5 + k * 6.3
        top = 83.4
        dd = f"M{f(X(x))} {f(Y(g - 0.6))}L{f(X(x))} {f(Y(top + 1.1))}Q{f(X(x))} {f(Y(top))} {f(X(x + 2.1))} {f(Y(top))}Q{f(X(x + 4.2))} {f(Y(top))} {f(X(x + 4.2))} {f(Y(top + 1.1))}L{f(X(x + 4.2))} {f(Y(g - 0.6))}Z"
        sub.path(dd, s.vert(Y(top), Y(g), [(0, B6), (0.5, B5), (1, B4)]), 0.92)
    kroof(sub, s, 23.5, 76.5, 79.6, 81.6, (23.5, 81.0), (76.5, 81.0), 6, s.vert(Y(79.6), Y(82), [(0, B3), (0.6, B2), (1, B1)]), lit=B5, tiles=22, tile_col=B4, sag=0.3)
    sub.path(prect(36, 78.6, 64, 80), s.vert(Y(78.6), Y(80), [(0, B2), (1, B1)]))
    for k in range(7):
        sub.path(prect(37.2 + k * 3.9, 78.9, 39.4 + k * 3.9, 79.7), B5, 0.85)
    kroof(sub, s, 31.5, 68.5, 77.5, 78.8, (31.5, 78.4), (68.5, 78.4), 7, s.vert(Y(77.5), Y(79), [(0, B3), (0.6, B2), (1, B1)]), lit=B5, tiles=16, tile_col=B4, sag=0.2)
    gr = s.layer("ground", 0.75)
    gr.path(rect(0, Y(g + 0.3), W, H - Y(g + 0.3)), s.vert(Y(g), H, [(0, B2), (1, NIGHT)]))
    for k in range(6):
        gr.path(prect(0, g + 1 + k * k * 0.25, 100, g + 1.08 + k * k * 0.25), B3, 0.25 * (1 - k / 6))
    gr.path(prect(25, g + 0.4, 75, g + 5), s.vert(Y(g + 0.4), Y(g + 5), [(0, B5, 0.2), (1, B5, 0)]))
    motes = s.layer("motes", 0.9, drift=(12, -50), twinkle=True)
    for _ in range(18):
        motes.path(pcircle(rnd.uniform(5, 95), rnd.uniform(64, 86), rnd.uniform(0.15, 0.3)), B6, rnd.uniform(0.3, 0.7))
    shade = s.layer("shade", 0.0)
    shade.path(rect(0, Y(46), W, Y(22)), s.vert(Y(46), Y(68), [(0, NIGHT, 0), (0.5, NIGHT, 0.3), (1, NIGHT, 0)]))
    shade.path(rect(0, Y(94), W, Y(6)), s.vert(Y(94), H, [(0, NIGHT, 0), (1, NIGHT, 0.85)]))
    vignette(shade, s, 0.34)
    grain(s, 60)
    return s


# =====================================================================================================
def to_rml(s, P):
    """SVG -> Rive markup with the 19A-2 entrance (the cover lifts, the layers settle by depth) and a quiet loop."""
    svgp, rml = HERE / f"{s.name}.svg", HERE / f"{s.name}.rml"
    svgp.write_text(s.svg())
    subprocess.run(["rive", "svg", str(svgp), f"--out={rml}", f"--artboard={s.name}", f"--size={W}x{H}", "--no-fit", "--no-center", "--force", "--quiet"], check=True)
    t = rml.read_text()
    assert "<Image" not in t and "ImageAsset" not in t, f"{s.name}: an image slipped in"
    ids = {}
    for k, l in enumerate(s.layers):
        i = f"{P}:{10 + k}"
        t, c = re.subn(rf'(<Node[^>]*name="{l.name}")>', rf'\1 id="{i}">', t, count=1)
        if c:
            ids[l.name] = (i, l)
    t, c = re.subn(r"<Artboard [^>]*>", f'<Artboard defaultStateMachineId="{P}:80" styleId="{P}:91" x="{int(P) * 1200}" y="0" width="{W}" height="{H}" name="{s.name}" id="{P}:1">\n'
                   f'        <LayoutComponentStyle name="Artboard Style" id="{P}:91"/>\n'
                   f'        <Shape x="{W // 2}" y="{H // 2}" name="cover" id="{P}:90"><Rectangle originX="0.5" originY="0.5" width="{W}" height="{H}" name="Path"/>'
                   f'<Fill name="Fill"><SolidColor colorValue="FF{DEEP[1:].upper()}" name="Color"/></Fill></Shape>', t, count=1)
    assert c == 1
    t = re.sub(r'\s*<LayoutComponentStyle name="Artboard Style"/>', "", t)
    E = '<CubicEaseInterpolator x1="0.16" y1="1" x2="0.3" y2="1"/>'
    IO = '<CubicEaseInterpolator x1="0.42" y1="0" x2="0.58" y2="1"/>'

    def k2(oid, prop, a, b, f0=0, f1=90, ease=E, pre=None):
        pre_k = f'<KeyFrameDouble value="{a}" frame="0"/>' if pre else ""
        return (f'<KeyedObject objectId="{oid}"><KeyedProperty property="{prop}">{pre_k}'
                f'<KeyFrameDouble value="{a}" frame="{f0}" interpolationType="cubic">{ease}</KeyFrameDouble>'
                f'<KeyFrameDouble value="{b}" frame="{f1}"/></KeyedProperty></KeyedObject>')
    ent, amb = [k2(f"{P}:90", "opacity", 1, 0, 0, 30, IO)], []
    for n, (i, l) in ids.items():
        if n == "orb":
            ent.append(k2(i, "y", 170, 0))
        elif l.depth > 0.01 and not l.twinkle:
            ent.append(k2(i, "y", round(280 * l.depth ** 1.4), 0))
        if n == "glow":
            ent.append(k2(i, "opacity", 0.3, 1, 0, 80, IO))
        if l.twinkle:
            ent.append(k2(i, "opacity", 0, 1, 30, 80, IO, pre=True))
            amb.append(f'<KeyedObject objectId="{i}"><KeyedProperty property="opacity">'
                       f'<KeyFrameDouble value="1" frame="0" interpolationType="cubic">{IO}</KeyFrameDouble>'
                       f'<KeyFrameDouble value="0.6" frame="{120 + 7 * len(amb) % 40}" interpolationType="cubic">{IO}</KeyFrameDouble>'
                       f'<KeyFrameDouble value="1" frame="240"/></KeyedProperty></KeyedObject>')
        if l.drift and not l.twinkle:
            dx = l.drift[0] or 24
            amb.append(f'<KeyedObject objectId="{i}"><KeyedProperty property="x">'
                       f'<KeyFrameDouble value="0" frame="0" interpolationType="cubic">{IO}</KeyFrameDouble>'
                       f'<KeyFrameDouble value="{dx}" frame="120" interpolationType="cubic">{IO}</KeyFrameDouble>'
                       f'<KeyFrameDouble value="0" frame="240"/></KeyedProperty></KeyedObject>')
    sm = (f'<StateMachine name="Splash" id="{P}:80">'
          f'<StateMachineLayer name="Entrance" id="{P}:81"><AnyState x="200" y="-120"/><ExitState x="400" y="-120"/><EntryState><StateTransition stateToId="{P}:82"/></EntryState><AnimationState x="200" animationId="{P}:60" id="{P}:82"/></StateMachineLayer>'
          f'<StateMachineLayer name="Ambient" id="{P}:83"><AnyState x="200" y="-120"/><ExitState x="400" y="-120"/><EntryState><StateTransition stateToId="{P}:84"/></EntryState><AnimationState x="200" y="120" animationId="{P}:61" id="{P}:84"/></StateMachineLayer>'
          "</StateMachine>\n"
          "<!-- 1.5 s entrance: the cover lifts, the orb rises, the layers settle by depth (parallax). Ends at rest. -->\n"
          f'<LinearAnimation duration="90" name="Entrance" id="{P}:60">{"".join(ent)}</LinearAnimation>\n'
          f'<LinearAnimation loopValue="loop" duration="240" name="Ambient" id="{P}:61">{"".join(amb)}</LinearAnimation>\n')
    i = t.rindex("</Artboard>")
    rml.write_text(t[:i] + sm + t[i:])
    return svgp.stat().st_size, rml.stat().st_size


ORDER = ["flash1", "flash2", "flash3"] + [f"photo_{i:02d}" for i in range(1, 11)]


def build(names, rml=True):
    out = {}
    for n in names:
        s = SCENES[n]()
        s.check()
        out[n] = s
        if rml:
            print(n, *to_rml(s, str(ORDER.index(n) + 1)))
    return out


if __name__ == "__main__":
    build(sys.argv[1:] or [n for n in ORDER if n in SCENES])
