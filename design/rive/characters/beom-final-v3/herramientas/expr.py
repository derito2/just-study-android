import numpy as np, re
from face import EYES, xf, catmull, arc_pts, path_from, ellipse_path, crescent_path, flick_path, highlight_path, f, COL, MOUTH_W
NAVY = '#111E48'; NAVY2 = '#1B2F6A'; FUR = '#EDF1FD'; MARK = '#A3B3DF'; PINK = '#E79AC0'; PINK_HL = '#F4BCD6'; BLUSH = '#F2A2C6'; SPARK = '#FFD27A'; LINE = '#0F1E4E'
def pts_path(e, pts, close=True):
    """smooth closed path through normalized eye points"""
    pts = list(pts)
    if close: pts = pts + [pts[0]]
    segs = catmull(pts)
    return path_from(e, pts[0], segs, close)
def eye_scaled(e, s=1.0, du=0.0, dv=0.0):
    e2 = dict(e); cx, cy = xf(e, du, dv); e2['c'] = (cx, cy); e2['r'] = (e['r'][0]*s, e['r'][1]*s); return e2
def tapered_arc(e, cu, cv, ru, rv, t0, t1, wmax, wend, n=15):
    th = np.deg2rad(np.linspace(t0, t1, n)); w = wend + (wmax - wend)*np.sin(np.linspace(0, np.pi, n))
    outer = [(cu + np.cos(t)*(ru + wi/2), cv + np.sin(t)*(rv + wi/2)) for t, wi in zip(th, w)]
    inner = [(cu + np.cos(t)*(ru - wi/2), cv + np.sin(t)*(rv - wi/2)) for t, wi in zip(th[::-1], w[::-1])]
    # round caps: one extra point beyond each end
    def cap(t, wi, sgn):
        cx, cy = cu + np.cos(t)*ru, cv + np.sin(t)*rv; tx, ty = -np.sin(t)*ru, np.cos(t)*rv; L = np.hypot(tx, ty)
        return (cx + sgn*tx/L*wi*0.5, cy + sgn*ty/L*wi*0.5)
    pts = outer + [cap(th[-1], w[-1], 1)] + inner + [cap(th[0], w[0], -1)]
    return pts_path(e, pts)
def cut_ball(e, p0, p1, n=72):
    """ellipse part below the line p0->p1 (normalized), as smooth path"""
    (u0, v0), (u1, v1) = p0, p1
    def side(u, v): return (u1-u0)*(v-v0) - (v1-v0)*(u-u0)   # >0 = below (y down) when p0 is left of p1
    ts = np.linspace(0, 2*np.pi, n, endpoint=False)
    P = [(np.cos(t), np.sin(t)) for t in ts]
    s = [side(*p) for p in P]
    keep = []
    for i in range(n):
        a, b = P[i], P[(i+1) % n]; sa, sb = s[i], s[(i+1) % n]
        if sa > 0: keep.append(a)
        if (sa > 0) != (sb > 0):
            k = sa/(sa - sb); keep.append((a[0] + k*(b[0]-a[0]), a[1] + k*(b[1]-a[1])))
    # rotate list so it starts right after the cut
    return polyline_path(e, keep)
def polyline_path(e, pts):
    s = 'M' + 'L'.join('%s,%s' % tuple(map(f, xf(e, *p))) for p in pts) + 'Z'
    return s
def stroke_path(e, pts, smooth=True):
    if smooth and len(pts) > 2:
        segs = catmull(pts); return path_from(e, pts[0], segs, close=False)
    return 'M' + 'L'.join('%s,%s' % tuple(map(f, xf(e, *p))) for p in pts)
def lid_line(e, p0, p1, w, ext=0.15):
    (u0, v0), (u1, v1) = p0, p1
    du, dv = u1-u0, v1-v0
    a = (u0 - du*ext, v0 - dv*ext); b = (u1 + du*ext*0.3, v1 + dv*ext*0.3)
    return f'<path d="{stroke_path(e, [a, b], smooth=False)}" fill="none" stroke="{NAVY}" stroke-width="{w}" stroke-linecap="round"/>'
def brow(e, pts, w):
    return f'<path d="{stroke_path(e, pts)}" fill="none" stroke="{NAVY}" stroke-width="{w}" stroke-linecap="round"/>'

# ---------- eye variants (return svg for one eye) ----------
def eye_open(name, s=1.0, du=0.0, dv=0.0, ring=True):
    e = eye_scaled(EYES[name], s, du, dv)
    out = []
    if ring: out.append(f'<path d="{ellipse_path(e, 1.075)}" fill="{COL["ring"]}"/>')
    out += [f'<path d="{ellipse_path(e)}" fill="{COL["base"]}"/>', f'<path d="{crescent_path(e)}" fill="{COL["cres"]}"/>']
    (hx, hy), (hrx, hry), ang = EYES[name]['hl']
    hx2, hy2 = hx + (e['c'][0]-EYES[name]['c'][0]), hy + (e['c'][1]-EYES[name]['c'][1])
    h = dict(c=(hx2, hy2), r=(hrx*s, hry*s), rot=ang, mirror=False)
    out.append(f'<path d="{ellipse_path(h)}" fill="#FFFFFF"/>')
    return out
def eye_wide(name):
    out = eye_open(name, s=1.12)
    e = eye_scaled(EYES[name], 1.12)
    h2 = dict(c=xf(e, -0.35, 0.35), r=(8, 8), rot=0, mirror=False)
    out.append(f'<path d="{ellipse_path(h2)}" fill="#FFFFFF"/>')
    return out
def eye_happy(name):   # ∩, poses 2 and 7
    e = EYES[name]
    return [f'<path d="{tapered_arc(e, 0, 0.30, 1.0, 0.64, 190, 350, 0.44, 0.30)}" fill="{NAVY}"/>']
def eye_shut(name):    # ∪, pose 9 (thick crescent)
    e = EYES[name]
    top = [(-1.05, 0.02), (-0.5, 0.18), (0.0, 0.22), (0.5, 0.18), (1.05, 0.02)]
    bot = [(1.05, 0.02), (0.75, 0.40), (0.0, 0.58), (-0.75, 0.40), (-1.05, 0.02)]
    pts = top + [(1.12, -0.03)] + bot[1:-1] + [(-1.12, -0.03)]
    return [f'<path d="{pts_path(e, pts)}" fill="{NAVY}"/>']
def eye_angry(name, hl=True):   # poses 1, 6, 8: lid cut slanting down to the nose + thick brow on it
    e = EYES[name]
    p0, p1 = (-1.2, -0.80), (1.2, -0.12)        # outer high -> inner low
    out = [f'<path d="{cut_ball(e, p0, p1)}" fill="{COL["base"]}"/>', f'<path d="{crescent_path(e)}" fill="{COL["cres"]}"/>']
    if hl:
        h = dict(c=xf(e, 0.12, -0.05), r=(14, 16), rot=0, mirror=False); out.append(f'<path d="{ellipse_path(h)}" fill="#FFFFFF"/>')
    out.append(lid_line(e, (-1.25, -0.84), (1.0, -0.21), 24, ext=0.12))
    return out
def eye_lid(name, p0, p1, w=14, hl_v=None, brow_pts=None):   # generic half-closed eye
    e = EYES[name]
    out = [f'<path d="{cut_ball(e, p0, p1)}" fill="{COL["base"]}"/>', f'<path d="{crescent_path(e)}" fill="{COL["cres"]}"/>']
    if hl_v is not None:
        h = dict(c=xf(e, 0.15, hl_v), r=(12, 12), rot=0, mirror=False); out.append(f'<path d="{ellipse_path(h)}" fill="#FFFFFF"/>')
    out.append(lid_line(e, (p0[0]*0.98, p0[1]), (p1[0]*0.98, p1[1]), w, ext=0.05))
    if brow_pts: out.append(brow(e, brow_pts, 14))
    return out
def eye_sleepy(name): return eye_lid(name, (-1.1, 0.10), (1.1, -0.06), 14, hl_v=0.22)
def eye_smug(name): return eye_lid(name, (-1.1, -0.32), (1.1, -0.26), 16, hl_v=-0.05)
def eye_focus(name): return eye_lid(name, (-1.2, -0.72), (1.2, -0.12), 12, hl_v=0.18, brow_pts=[(-0.9, -1.30), (0.1, -1.16), (0.95, -0.90)])
def eye_squeeze(name):  # > <
    e = EYES[name]
    pts = [(-0.75, -0.55), (0.55, 0.0), (-0.75, 0.55)]
    return [f'<path d="{stroke_path(e, pts, smooth=False)}" fill="none" stroke="{NAVY}" stroke-width="22" stroke-linecap="round" stroke-linejoin="round"/>']
def eye_look(name, du, dv):
    return eye_open(name, 1.0, du, dv)
def brows_worried(name):
    e = EYES[name]; return [brow(e, [(-1.0, -1.15), (-0.1, -1.32), (0.8, -1.55)], 14)]
def brow_raised(name):
    e = EYES[name]; return [brow(e, [(-0.95, -1.30), (0.0, -1.58), (0.85, -1.40)], 14)]
def brow_low(name):
    e = EYES[name]; return [brow(e, [(-0.95, -1.30), (0.1, -1.22), (0.9, -1.05)], 14)]
EYE_SETS = {
 'Open': (eye_open, eye_open), 'Happy': (eye_happy, eye_happy), 'Shut': (eye_shut, eye_shut), 'Wide': (eye_wide, eye_wide),
 'Squeeze': (eye_squeeze, eye_squeeze), 'Sleepy': (eye_sleepy, eye_sleepy), 'Angry': (eye_angry, eye_angry), 'Smug': (eye_smug, eye_smug),
 'Focus': (eye_focus, eye_focus), 'Wink': (eye_open, eye_happy),
 'LookUp': (lambda n: eye_look(n, 0.26, -0.20) + brow_raised(n), lambda n: eye_look(n, -0.16, -0.20)),
 'Confused': (lambda n: eye_open(n, 0.92) + brow_raised(n), lambda n: eye_lid(n, (-1.1, -0.12), (1.1, -0.02), 14, hl_v=0.15) + brow_low(n)),
 'Worried': (lambda n: eye_lid(n, (-1.1, -0.35), (1.1, -0.55), 14, hl_v=-0.1) + brows_worried(n), lambda n: eye_lid(n, (-1.1, -0.35), (1.1, -0.55), 14, hl_v=-0.1) + brows_worried(n)),
}

# ---------- v3: eyes the special states need (Fire16In / Run16 / Soaked) ----------
def eye_scared(name):
    """panic: white eye a bit bigger than Open, navy outline, small pupil that can tremble"""
    e = EYES[name]; big = eye_scaled(e, 1.10)
    out = [f'<path d="{ellipse_path(big)}" fill="#F9FAFE" stroke="{LINE}" stroke-width="13"/>']
    p = eye_scaled(e, 0.40, 0.04, 0.10)
    pup = [f'<path d="{ellipse_path(p)}" fill="{COL["base"]}"/>']
    h = dict(c=xf(p, -0.30, -0.38), r=(7.5, 8.5), rot=0, mirror=False)
    pup.append(f'<path d="{ellipse_path(h)}" fill="#FFFFFF"/>')
    out.append(f'<g id="{name}_Scared_pupil">\n' + '\n'.join(pup) + '\n</g>')
    out.append(brow(e, [(-1.0, -1.42), (-0.1, -1.62), (0.85, -1.80)], 13))   # inner end up = fear
    return out
def eye_dazed(name):
    """mareado: spiral; its group turns around the eye centre"""
    e = EYES[name]
    sgn = 1 if name == 'Eye_L' else -1
    th = np.linspace(0, 2.6*2*np.pi, 140)
    r = 0.10 + 0.86*th/th[-1]
    pts = [(sgn*np.cos(t)*ri*0.95, np.sin(t)*ri) for t, ri in zip(th, r)]
    d = 'M' + 'L'.join('%s,%s' % tuple(map(f, xf(e, *p))) for p in pts)
    return [f'<g id="{name}_Dazed_spin">\n<path d="{d}" fill="none" stroke="{NAVY}" stroke-width="13" stroke-linecap="round" stroke-linejoin="round"/>\n</g>']
EYE_SETS['Scared'] = (eye_scared, eye_scared)
EYE_SETS['Dazed'] = (eye_dazed, eye_dazed)
# ---------- mouths (base coords) ----------
def st(d, w=MOUTH_W, c=LINE): return f'<path d="{d}" fill="none" stroke="{c}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"/>'
PHIL = 'M540,603L540,645'
MOUTHS = {
 'Smile': [st(PHIL), st('M540,645C534,659 517,667 497,666C482,665 470,661 462,655'), st('M540,645C546,659 563,667 583,666C599,665 613,660 623,651')],
 'Open': [f'<path d="M464,650C472,662 486,666 501,664C518,662 532,655 540,646C548,655 562,662 579,664C594,666 608,662 616,650C622,694 598,748 540,750C482,748 458,694 464,650Z" fill="{NAVY}" stroke="{LINE}" stroke-width="8" stroke-linejoin="round"/>',
          f'<path d="M482,668C500,676 524,672 540,664C556,672 580,676 598,668C596,700 578,722 540,724C502,722 484,700 482,668Z" fill="{NAVY2}"/>',
          f'<path d="M494,718C510,694 570,694 586,718C578,740 562,746 540,746C518,746 502,740 494,718Z" fill="{PINK}"/>',
          f'<path d="M515,708C528,700 552,700 565,708C556,714 524,714 515,708Z" fill="{PINK_HL}"/>', st(PHIL)],
 'O': [st('M540,603L540,640'), f'<path d="{ellipse_path(dict(c=(540,676), r=(27,31), rot=0, mirror=False))}" fill="{NAVY}" stroke="{LINE}" stroke-width="8"/>',
       f'<path d="{ellipse_path(dict(c=(540,684), r=(15,16), rot=0, mirror=False))}" fill="{NAVY2}"/>'],
 'Wobble': [st(PHIL), st('M468,668C482,652 498,652 512,664C526,676 554,676 568,664C582,652 598,652 612,668', 12)],
 'Flat': [st(PHIL), st('M496,660L584,660', 12)],
 'Small': [st('M540,603L540,642'), st('M512,660C524,654 556,654 568,660', 12)],
 'Pout': [st('M540,603L540,648'), st('M540,648L514,672', 12), st('M540,648L586,652', 12)],
 'Smirk': [st(PHIL), st('M540,645C534,658 518,664 503,662C491,660 483,655 478,649'), st('M540,645C547,661 567,668 589,662C606,657 617,645 623,630')],
}
# ---------- extras ----------
def blush():
    return [f'<path d="{ellipse_path(dict(c=(c,612), r=(42,19), rot=0, mirror=False))}" fill="{BLUSH}" fill-opacity="0.5"/>' for c in (318, 760)]
def sweat():
    d = 'M872,330C890,360 904,378 904,398C904,418 890,430 872,430C854,430 840,418 840,398C840,378 854,360 872,330Z'
    return [f'<path d="{d}" fill="#9DB3EC" stroke="{LINE}" stroke-width="7"/>', f'<path d="M858,392C858,380 864,372 868,368C866,380 866,390 862,400Z" fill="#FFFFFF"/>']
def question(x=930, y=150, s=1.0):
    d = f'M{x-40*s},{y+10*s}C{x-40*s},{y-40*s} {x+40*s},{y-40*s} {x+40*s},{y+5*s}C{x+40*s},{y+35*s} {x},{y+40*s} {x},{y+75*s}'
    dot = ellipse_path(dict(c=(x, y+118*s), r=(14*s, 14*s), rot=0, mirror=False))
    return [f'<path d="{d}" fill="none" stroke="{MARK}" stroke-width="{24*s}" stroke-linecap="round"/>', f'<path d="{dot}" fill="{MARK}"/>']
def exclaim(x=930, y=110):
    return [f'<path d="M{x},{y}L{x+40},{y-10}L{x+18},{y+110}L{x+4},{y+112}Z" fill="{MARK}" stroke="{MARK}" stroke-width="10" stroke-linejoin="round"/>',
            f'<path d="M{x+70},{y+95}L{x+110},{y+70}L{x+124},{y+92}L{x+78},{y+122}Z" fill="{MARK}" stroke="{MARK}" stroke-width="10" stroke-linejoin="round"/>']
def zzz(x=860, y=260):
    out = []
    for i, s in enumerate((1.0, 0.75, 0.55)):
        X, Y = x + i*70, y - i*80
        w = 60*s
        out.append(f'<path d="M{X},{Y}L{X+w},{Y}L{X},{Y+w}L{X+w},{Y+w}" fill="none" stroke="{MARK}" stroke-width="{16*s:.1f}" stroke-linecap="round" stroke-linejoin="round"/>')
    return out
def spark(cx, cy, r):
    k = r*0.28
    d = f'M{cx},{cy-r}C{cx+k*0.4},{cy-k} {cx+k},{cy-k*0.4} {cx+r},{cy}C{cx+k},{cy+k*0.4} {cx+k*0.4},{cy+k} {cx},{cy+r}C{cx-k*0.4},{cy+k} {cx-k},{cy+k*0.4} {cx-r},{cy}C{cx-k},{cy-k*0.4} {cx-k*0.4},{cy-k} {cx},{cy-r}Z'
    return f'<path d="{d}" fill="{SPARK}"/>'
def sparkles(): return [spark(150, 230, 44), spark(960, 190, 36), spark(1010, 330, 22)]
def thought(): return [f'<path d="{ellipse_path(dict(c=(c[0],c[1]), r=(c[2],c[2]), rot=0, mirror=False))}" fill="{MARK}"/>' for c in ((880,300,14),(935,235,20),(1005,160,28))]
