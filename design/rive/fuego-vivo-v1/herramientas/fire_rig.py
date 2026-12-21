"""Living campfire for Rive: three colour layers built from round pieces on a bone tree
(trunk + branches). Same flat colours as today (palette fireOut / fireMid / fireCore), so
overlapping pieces of one colour merge into one silhouette that bends like a real flame.
This file is the single source: it writes the rig JSON, an SVG of the rest pose and an
animated preview computed with the same keys Rive must use."""
import json, math, os
import numpy as np

OUT = os.path.dirname(os.path.abspath(__file__))
COL_NIGHT = dict(fireOut='#E5484D', fireMid='#FFD27A', fireCore='#FFFFFF', halo='#FFD27A', bg='#111B3D')
COL_DUSK = dict(fireOut='#2F7CF6', fireMid='#5EC8FF', fireCore='#EAFBFF', halo='#5EC8FF', bg='#F1D3C6')

# ---------------------------------------------------------------- bones
# flame space = the existing `flame` node: base at (0,0), up is -y. Angles in degrees,
# relative to the parent bone (Rive bones: a child starts at the parent's tip).
BONES = [
    # name,     parent,    x,   y,   rot,  length   (x,y only for root bones, in flame space)
    ('fRoot',   None,      0,  -8,  -90,   80),
    ('fTrunk1', 'fRoot',   0,   0,    6,   62),
    ('fTrunk2', 'fTrunk1', 0,   0,    8,   54),
    ('fTrunk3', 'fTrunk2', 0,   0,  -14,   48),
    ('fTip',    'fTrunk3', 0,   0,  -26,   44),
    ('fL1',     'fRoot',   0,   0,  -34,   56),
    ('fL2',     'fL1',     0,   0,  -16,   50),
    ('fR1',     'fRoot',   0,   0,   36,   60),
    ('fR2',     'fR1',     0,   0,    6,   48),
    ('fR3',     'fR2',     0,   0,  -18,   42),
    ('fB1',     'fTrunk1', 0,   0,  -46,   40),
    ('fB2',     'fB1',     0,   0,  -10,   36),
]
BONE = {b[0]: b for b in BONES}

# pieces in bone-local space (x along the bone, y across). kind: ell (cx, rx_along, ry_across)
# or tear (x0 base, x1 tip, width): a teardrop pointing along the bone.
# pieces in bone-local space (x along the bone). kind 'cap': a tapered capsule from radius r0 at
# the bone start to r1 at its end (r1 = 0 -> pointed tip). Joint circles coincide, so a chain of
# capsules stays one smooth tongue at any angle. 'ell': ellipse (cx, rx along, ry across).
PIECES = [
    ('base',   'fRoot',   'ell', 76, 84, 96),
    ('trunk1', 'fTrunk1', 'cap', 76, 58),
    ('trunk2', 'fTrunk2', 'cap', 58, 40),
    ('trunk3', 'fTrunk3', 'cap', 40, 22),
    ('tip',    'fTip',    'cap', 22, 0, -0.45),
    ('l1',     'fL1',     'cap', 48, 30),
    ('l2',     'fL2',     'cap', 30, 0, -0.35),
    ('r1',     'fR1',     'cap', 50, 34),
    ('r2',     'fR2',     'cap', 34, 19),
    ('r3',     'fR3',     'cap', 19, 0, 0.45),
    ('b1',     'fB1',     'cap', 30, 17),
    ('b2',     'fB2',     'cap', 17, 0, -0.4),
]
# layers: the same tree, scaled about the base; inner layers follow the master bones
# with constraints of the given strength (they move a little less than the outside).
LAYERS = [
    dict(name='flameOut',  color='fireOut',  scale=1.00, dx=0, dy=0, strength=1.0,  skip=[]),
    dict(name='flameMid',  color='fireMid',  scale=0.68, dx=7, dy=-2, strength=0.85, skip=['b1', 'b2']),
    dict(name='flameCore', color='fireCore', scale=0.40, dx=5, dy=-4, strength=0.60, skip=['b1', 'b2', 'l1', 'l2', 'r1', 'r2', 'r3']),
]
FLAMELETS = [  # pinch-off flamelets (outside the bone tree, children of `flame`)
    dict(name='flamelet1', from_bone='fTip', size=(44, 72), layer_mid=True),
    dict(name='flamelet2', from_bone='fR3',  size=(30, 50), layer_mid=False),
    dict(name='flamelet3', from_bone='fL2',  size=(28, 46), layer_mid=False),
]

# ---------------------------------------------------------------- animation (ms, deg, scale)
EIO = (0.42, 0, 0.58, 1)       # ease in-out for sways
EOUT = (0.2, 0.7, 0.3, 1)      # ease out (snap back, rise)
EIN = (0.6, 0, 0.9, 0.4)       # ease in (fade, shrink)

def sway(amp, period, shift=0):
    """sine-like sway made of 4 keys (0, +amp, 0, -amp), shifted later by `shift` ms (wraps)."""
    q = period / 4
    pts = [(0, 0), (q, amp), (2*q, 0), (3*q, -amp), (period, 0)]
    if shift:
        # sample the shifted curve at the 4 quarter points + wrap keys
        def val(t):
            t = (t - shift) % period
            return amp * math.sin(2*math.pi*t/period)
        ts = sorted(set([0, period] + [(shift + k*q) % period for k in range(4)]))
        pts = [(t, round(val(t), 2)) for t in ts]
    return [(t, v, EIO) for t, v in pts]

def keys(*tv, ease=EIO):
    return [(t, v, ease) for t, v in tv]

ANIM = {
    'FlameTrunk': dict(period=2160, ch={
        'fRoot.rot': sway(2.5, 2160), 'fTrunk1.rot': sway(4, 2160, 70), 'fTrunk2.rot': sway(6, 2160, 140),
        'fTrunk3.rot': sway(9, 2160, 210), 'fTip.rot': sway(13, 2160, 280),
        'fTrunk3.sx': keys((0, 1), (400, 1.10), (800, 0.95), (1250, 1.08), (1620, 1.16), (1720, 0.94), (2160, 1)),
        'fTip.sx': keys((0, 1), (320, 1.22), (600, 0.92), (980, 1.12), (1300, 0.90), (1600, 1.40), (1690, 0.82), (1900, 1.05), (2160, 1)),
        'fTip.sy': keys((0, 1), (320, 0.90), (600, 1.04), (980, 0.94), (1300, 1.05), (1600, 0.80), (1690, 1.08), (1900, 0.97), (2160, 1)),
    }, pinch=dict(flamelet='flamelet1', t=1600)),
    'FlameLeft': dict(period=1380, ch={
        'fL1.rot': sway(7, 1380), 'fL2.rot': sway(12, 1380, 80),
        'fL2.sx': keys((0, 1), (260, 1.25), (520, 0.90), (800, 1.15), (1000, 1.34), (1080, 0.84), (1380, 1)),
        'fL2.sy': keys((0, 1), (260, 0.90), (520, 1.05), (800, 0.93), (1000, 0.82), (1080, 1.08), (1380, 1)),
    }, pinch=dict(flamelet='flamelet3', t=1000)),
    'FlameRight': dict(period=1740, ch={
        'fR1.rot': sway(6, 1740), 'fR2.rot': sway(10, 1740, 70), 'fR3.rot': sway(15, 1740, 140),
        'fR3.sx': keys((0, 1), (300, 1.20), (640, 0.90), (1000, 1.10), (1300, 1.38), (1390, 0.84), (1740, 1)),
        'fR3.sy': keys((0, 1), (300, 0.90), (640, 1.05), (1000, 0.95), (1300, 0.80), (1390, 1.08), (1740, 1)),
    }, pinch=dict(flamelet='flamelet2', t=1300)),
    'FlameBack': dict(period=2620, ch={
        'fB1.rot': sway(8, 2620), 'fB2.rot': sway(14, 2620, 90),
        'fB2.sx': keys((0, 1), (700, 1.25), (1300, 0.90), (2000, 1.20), (2620, 1)),
    }),
    'FlameBreath': dict(period=940, ch={
        'fRoot.sx': keys((0, 1), (230, 1.05), (470, 0.97), (700, 1.03), (940, 1)),
        'fRoot.sy': keys((0, 1), (230, 0.97), (470, 1.03), (700, 0.98), (940, 1)),
    }),
    'FlameCore': dict(period=620, ch={
        'flameCore.s': keys((0, 1), (150, 1.06), (310, 0.95), (470, 1.04), (620, 1)),
        'flameCore.y': keys((0, 0), (150, -3), (310, 2), (470, -2), (620, 0)),
    }),
    'Halo': dict(period=1300, ch={
        'haloPulse.s': keys((0, 1), (330, 1.04), (650, 0.97), (1000, 1.03), (1300, 1)),
        'haloPulse.op': keys((0, 0.9), (400, 1), (800, 0.85), (1300, 0.9)),
    }),
}
PINCH_RISE = dict(dur=450, fade=160, dy=-95, dx=(10, -12, 8), rot=(-20, 18, -14), s0=0.8, s1=0.25)

def bez(p, t):
    """cubic-bezier easing y(x=t) with control points p=(x1,y1,x2,y2)"""
    x1, y1, x2, y2 = p
    lo, hi = 0.0, 1.0
    for _ in range(30):
        m = (lo + hi) / 2
        x = 3*(1-m)**2*m*x1 + 3*(1-m)*m*m*x2 + m**3
        if x < t: lo = m
        else: hi = m
    m = (lo + hi) / 2
    return 3*(1-m)**2*m*y1 + 3*(1-m)*m*m*y2 + m**3

def eval_keys(ks, t):
    if t <= ks[0][0]: return ks[0][1]
    for (t0, v0, e), (t1, v1, _) in zip(ks, ks[1:]):
        if t0 <= t <= t1:
            u = (t - t0) / (t1 - t0) if t1 > t0 else 1
            return v0 + (v1 - v0) * bez(e, u)
    return ks[-1][1]

def channels_at(t, stage_tongues=('L', 'R', 'B')):
    """all channel values at time t (ms) with every layer looping on its own period"""
    v = {}
    for lname, L in ANIM.items():
        tt = t % L['period']
        for ch, ks in L['ch'].items(): v[ch] = eval_keys(ks, tt)
    return v

# ---------------------------------------------------------------- transforms
def mat(a, b, c, d, e, f): return np.array([[a, c, e], [b, d, f], [0, 0, 1]], float)
def T(x, y): return mat(1, 0, 0, 1, x, y)
def R(deg): r = math.radians(deg); return mat(math.cos(r), math.sin(r), -math.sin(r), math.cos(r), 0, 0)
def S(sx, sy): return mat(sx, 0, 0, sy, 0, 0)

def bone_worlds(v, strength=1.0):
    W = {}
    for name, parent, x, y, rot, ln in BONES:
        r = rot + strength * v.get(f'{name}.rot', 0)
        sx = 1 + strength * (v.get(f'{name}.sx', 1) - 1); sy = 1 + strength * (v.get(f'{name}.sy', 1) - 1)
        if parent is None: base = T(x, y)
        else:
            pw, pl = W[parent]
            base = pw @ T(pl, 0)
        W[name] = (base @ R(r) @ S(sx, sy), ln)
    return W

def piece_poly(kind, a, b=None, c=None, n=44, length=None):
    if kind == 'ell':
        cx, ra, rb = a, b, c
        return [(cx + ra*math.cos(t), rb*math.sin(t)) for t in np.linspace(0, 2*math.pi, n, endpoint=False)]
    if kind == 'cap':
        r0, r1, L = a, b, length
        curl = (c or 0) * r0          # sideways shift of a pointed tip (hooked flame lick)
        al = math.asin(max(-0.99, min(0.99, (r0 - r1) / L)))
        lo0 = (r0*math.sin(al), r0*math.cos(al)); up0 = (lo0[0], -lo0[1])
        pts = []
        if r1 > 0.5:
            for t in np.linspace(-(math.pi/2 - al), math.pi/2 - al, n//2):
                pts.append((L + r1*math.cos(t), r1*math.sin(t)))
            lo1 = (L + r1*math.sin(al), r1*math.cos(al)); up1 = (lo1[0], -lo1[1])
            bul = 0.12 * (r0 + r1) / 2
        else:
            lo1 = up1 = (L, curl); pts.append((L, curl))
            bul = 0.30 * r0           # ogive: convex sides meeting in a sharp point
        def side(p, q, sgn):
            out = []
            for k in range(1, 14):
                u = k / 14
                out.append((p[0] + (q[0]-p[0])*u, p[1] + (q[1]-p[1])*u + sgn*bul*math.sin(math.pi*u)))
            return out
        pts += side(lo1, lo0, +1)
        for t in np.linspace(math.pi/2 - al, 2*math.pi - (math.pi/2 - al), n):
            pts.append((r0*math.cos(t), r0*math.sin(t)))
        pts += side(up0, up1, -1)
        return pts
    x0, x1, w = a, b, c            # teardrop: round end at x0, point at x1 (along +x)
    r = w / 2; cx = x0 + r
    pts = [(cx + r*math.cos(t), r*math.sin(t)) for t in np.linspace(math.pi/2, 3*math.pi/2, n//2)]
    m = n // 2
    for k in range(1, m):
        u = k / m
        pts.append((cx + (x1 - cx)*u, -r*(1 - u**1.6)))
    pts.append((x1, 0))
    for k in range(m - 1, 0, -1):
        u = k / m
        pts.append((cx + (x1 - cx)*u, r*(1 - u**1.6)))
    return pts

def layer_polys(v, layer, flame_m):
    W = bone_worlds(v, layer['strength'])
    lm = flame_m @ T(layer['dx'], layer['dy']) @ S(layer['scale'], layer['scale'])
    if layer['name'] == 'flameCore':
        s = v.get('flameCore.s', 1); lm = lm @ T(0, v.get('flameCore.y', 0) / layer['scale']) @ S(s, s)
    out = []
    for pc in PIECES:
        pname, bone, kind = pc[:3]
        if pname in layer['skip']: continue
        bw, ln = W[bone]
        m = lm @ bw
        pts = [m @ np.array([px, py, 1]) for px, py in piece_poly(kind, *pc[3:], length=ln)]
        out.append([(p[0], p[1]) for p in pts])
    return out

def tip_world(v, bone, flame_m):
    W = bone_worlds(v); bw, ln = W[bone]
    p = flame_m @ bw @ np.array([ln + 6, 0, 1]); return p[0], p[1]

if __name__ == '__main__':
    print(len(BONES), 'bones', len(PIECES), 'pieces')
