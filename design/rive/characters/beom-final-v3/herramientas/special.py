"""v3 special-state art for the official Beom rig (rig frame, svg px; feet at (540,1368)).
Wet (Soaked), soot (Sooty/SootyRest/ShakeOff), bristle (Fire16In/Run16) and effects.
Only plain fills/strokes with opacity/fill-opacity: nothing Rive's SVG import drops."""
import json, re, subprocess, cv2, numpy as np
from layers import trace_mask, shift_d

FUR, SH1, SH2, SH3, RIM, NAVY = '#EDF1FD', '#DCE3F8', '#C3CEF0', '#A3B3DF', '#7E8FC2', '#0F1E4E'
W_DEEP, W_MID, W_LIGHT, W_SHEEN = '#3D74D6', '#6FA6F2', '#BFDCFF', '#E6F2FF'
S_DARK, S_MID = '#262A3D', '#3B4058'
STEAM, STEAM2 = '#F2F6FF', '#D3DDF4'
SMOKE, SMOKE_D = '#8E9BC4', '#5E6A92'
SPARK, SPARK2 = '#FFD27A', '#FF9F43'
OUT = 11   # outline width of drawn overlays (traced outline is ~12-16 px)

def f(v): return ('%.1f' % v).rstrip('0').rstrip('.')
def P(pts): return ' '.join(f'{f(x)},{f(y)}' for x, y in pts)

def smooth_closed(pts, t=0.5):
    pts = [np.array(p, float) for p in pts]; n = len(pts)
    d = f'M{f(pts[0][0])},{f(pts[0][1])}'
    for i in range(n):
        p0, p1, p2, p3 = pts[i-1], pts[i], pts[(i+1) % n], pts[(i+2) % n]
        c1 = p1 + (p2 - p0) * t / 3; c2 = p2 - (p3 - p1) * t / 3
        d += f'C{f(c1[0])},{f(c1[1])} {f(c2[0])},{f(c2[1])} {f(p2[0])},{f(p2[1])}'
    return d + 'Z'

def smooth_open(pts, t=0.5):
    pts = [np.array(p, float) for p in pts]; n = len(pts)
    d = f'M{f(pts[0][0])},{f(pts[0][1])}'
    for i in range(n - 1):
        p0 = pts[max(i-1, 0)]; p1 = pts[i]; p2 = pts[i+1]; p3 = pts[min(i+2, n-1)]
        c1 = p1 + (p2 - p0) * t / 3; c2 = p2 - (p3 - p1) * t / 3
        d += f'C{f(c1[0])},{f(c1[1])} {f(c2[0])},{f(c2[1])} {f(p2[0])},{f(p2[1])}'
    return d

def blob(cx, cy, rx, ry, seed, n=9, jit=0.22, rot=0):
    r = np.random.default_rng(seed); a0 = np.deg2rad(rot)
    pts = []
    for k in range(n):
        a = 2*np.pi*k/n + r.uniform(-0.15, 0.15); s = 1 + r.uniform(-jit, jit)
        x, y = np.cos(a)*rx*s, np.sin(a)*ry*s
        pts.append((cx + x*np.cos(a0) - y*np.sin(a0), cy + x*np.sin(a0) + y*np.cos(a0)))
    return smooth_closed(pts)

def path(d, fill, op=None, stroke=None, sw=None, extra=''):
    s = f'<path d="{d}" fill="{fill}"'
    if op is not None: s += f' fill-opacity="{op:g}"'
    if stroke: s += f' stroke="{stroke}" stroke-width="{sw or OUT}" stroke-linejoin="round" stroke-linecap="round"'
    m = re.search(r' stroke-opacity="([\d.]+)"', extra)
    if m:   # Rive: no stroke-opacity -> wrap in a group with opacity
        extra = extra.replace(m.group(0), '')
        return f'<g opacity="{m.group(1)}">' + s + extra + '/></g>'
    return s + extra + '/>'

def grp(gid, items, op=None, t=None):
    a = f' opacity="{op:g}"' if op is not None else ''
    tt = f' transform="{t}"' if t else ''
    return f'<g id="{gid}"{a}{tt}>\n' + '\n'.join(items) + '\n</g>'

# ---------- contours ----------
G = json.load(open('rig_groups.json')); TG = json.load(open('tail_groups.json'))
HDR = '<svg xmlns="http://www.w3.org/2000/svg" width="1140" height="1460" viewBox="0 0 1140 1460">'
def mask_of(svgbody):
    open('/tmp/_m.svg', 'w').write(HDR + svgbody + '</svg>'); subprocess.run(['rsvg-convert', '/tmp/_m.svg', '-o', '/tmp/_m.png'])
    return cv2.imread('/tmp/_m.png', cv2.IMREAD_UNCHANGED)[:, :, 3] > 0
def contour(m):
    cs, _ = cv2.findContours(m.astype(np.uint8), cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    c = max(cs, key=len)[:, 0, :].astype(float)
    L = np.cumsum(np.r_[0, np.hypot(*np.diff(c, axis=0).T)])
    return c, L
M_HEAD = mask_of(G['Head'])
C_HEAD, L_HEAD = contour(M_HEAD)
def at(c, L, s, m):
    """point and outward normal on contour at arclength s"""
    s = s % L[-1]; i = np.searchsorted(L, s); i = min(i, len(c)-1)
    a, b = c[max(i-12, 0)], c[min(i+12, len(c)-1)]
    t = (b - a) / (np.hypot(*(b - a)) + 1e-9); n = np.array([t[1], -t[0]])
    p = c[i]
    q = (p + n*6).astype(int)
    if 0 <= q[1] < m.shape[0] and 0 <= q[0] < m.shape[1] and m[q[1], q[0]]: n = -n
    return p, n

def tuft(c, L, s0, s1, m, length, nsp=3, inset=34, seed=0, fill=FUR, shade=SH2):
    """fur spikes standing out of the contour between arclengths s0..s1 (bases hidden inside)"""
    r = np.random.default_rng(seed)
    ss = np.linspace(s0, s1, 2*nsp + 1)
    pts = []
    for k, s in enumerate(ss):
        p, n = at(c, L, s, m)
        if k in (0, len(ss)-1): pts.append(p - n*inset)
        elif k % 2 == 1:
            mid = 1 - abs((k - nsp) / nsp) * 0.35
            tw = np.array([-n[1], n[0]]) * r.uniform(-0.25, 0.25) * length
            pts.append(p + n*length*mid*r.uniform(0.85, 1.1) + tw)
        else: pts.append(p + n*length*0.18)
    base_mid = sum(at(c, L, s, m)[0] for s in (s0, s1)) / 2 - at(c, L, (s0+s1)/2, m)[1]*inset*1.6
    poly = [pts[0]] + pts[1:-1] + [pts[-1], base_mid]
    d = 'M' + ' L'.join(f'{f(x)},{f(y)}' for x, y in poly) + 'Z'
    inner = [base_mid + (np.array(p) - base_mid)*0.62 for p in poly]
    di = 'M' + ' L'.join(f'{f(x)},{f(y)}' for x, y in inner) + 'Z'
    return [path(d, fill, stroke=NAVY, sw=OUT), path(di, shade, op=0.85)]

def drop(x, y, s=1.0, ang=0, fill=W_MID):
    """teardrop, round end down, point up (a falling drop)"""
    pts = [(0, -34), (13, -10), (18, 6), (12, 20), (0, 25), (-12, 20), (-18, 6), (-13, -10)]
    a = np.deg2rad(ang)
    q = [(x + (px*np.cos(a) - py*np.sin(a))*s, y + (px*np.sin(a) + py*np.cos(a))*s) for px, py in pts]
    hl = blob(x - 6*s, y + 4*s, 4.5*s, 7*s, 3, n=6, jit=0.05)
    return [path(smooth_closed(q, 0.6), fill, stroke=NAVY, sw=max(6*s, 4)), path(hl, '#FFFFFF', op=0.9)]

def clump(x, y, w, h, ang=0, seed=0):
    """wet fur clump hanging down (drawn behind the piece it hangs from)"""
    a = np.deg2rad(ang)
    pts = [(-w/2, -h*0.45), (-w*0.42, h*0.05), (-w*0.12, h*0.62), (0, h), (w*0.16, h*0.58), (w*0.44, h*0.02), (w/2, -h*0.45)]
    q = [(x + px*np.cos(a) - py*np.sin(a), y + px*np.sin(a) + py*np.cos(a)) for px, py in pts]
    qi = [(x + (px*0.55)*np.cos(a) - (py*0.8 + h*0.05)*np.sin(a), y + (px*0.55)*np.sin(a) + (py*0.8 + h*0.05)*np.cos(a)) for px, py in pts]
    return [path(smooth_closed(q, 0.45), FUR, stroke=NAVY, sw=OUT), path(smooth_closed(qi, 0.45), SH2, op=0.9)]

def cloud(cx, cy, r, seed, fill=STEAM, fill2=STEAM2, outline=None, n=5, sw=9, op=None):
    rr = np.random.default_rng(seed); circ = []
    for k in range(n):
        a = 2*np.pi*k/n + rr.uniform(-0.3, 0.3); d = r*rr.uniform(0.45, 0.7)
        circ.append((cx + np.cos(a)*d, cy + np.sin(a)*d*0.75, r*rr.uniform(0.5, 0.75)))
    circ.append((cx, cy, r*0.75))
    def cp(x, y, rad): return blob(x, y, rad, rad, int(x*7+y), n=8, jit=0.04)
    out = []
    if outline: out += [path(cp(x, y, rad + sw/2), outline, op=op) for x, y, rad in circ]
    out += [path(cp(x, y, rad), fill, op=op) for x, y, rad in circ]
    out += [path(cp(x - rad*0.18, y + rad*0.22, rad*0.55), fill2, op=op) for x, y, rad in circ[:3]]
    return out

def wisp(x, y, h, w, phase=0, fill=SMOKE, op=0.6):
    """tapered S-shaped smoke ribbon rising from (x, y)"""
    t = np.linspace(0, 1, 14)
    cx = x + np.sin(t*2*np.pi*1.1 + phase)*w*(0.4 + t)
    cy = y - t*h
    width = 16*(1 - t)**0.7 + 3
    nx = np.gradient(cy); ny = -np.gradient(cx); L = np.hypot(nx, ny); nx /= L; ny /= L
    left = list(zip(cx + nx*width, cy + ny*width)); right = list(zip(cx - nx*width, cy - ny*width))[::-1]
    return path(smooth_closed(left + right, 0.4), fill, op=op)

def spiral_curl(x, y, r, turns=1.6, sgn=1):
    th = np.linspace(0, turns*2*np.pi, 40); rr = r*(1 - th/th[-1]*0.85)
    pts = [(x + sgn*np.cos(t)*ri, y - np.sin(t)*ri) for t, ri in zip(th, rr)]
    return smooth_open(pts, 0.5)

def traced(mask, fill, op):
    ps = trace_mask(mask)
    if not ps: return []
    return [path(shift_d(d, tx, ty), fill, op=op) for d, tx, ty in ps]

def inside_region(piece_svg, cx, cy, r, erode=12):
    m = mask_of(piece_svg)
    yy, xx = np.mgrid[:m.shape[0], :m.shape[1]]
    reg = m & ((xx - cx)**2 + (yy - cy)**2 < r*r)
    return cv2.erode(reg.astype(np.uint8), np.ones((erode, erode), np.uint8)).astype(bool)

# =====================================================================
def bristle():
    m = M_HEAD; c, L = C_HEAD, L_HEAD
    s = lambda v: v   # arclengths from the contour dump (start top-centre, going left)
    head = []
    for k, (a, b, ln) in enumerate([(-50, 160, 92), (2590, 2800, 95), (630, 770, 82), (800, 940, 76), (1850, 1990, 76), (2005, 2150, 82)]):
        head += tuft(c, L, a, b, m, ln, nsp=3, seed=10 + k)
    # body: shoulders peeking from under the cheeks + haunches
    mfull = mask_of(''.join(G[k] for k in ('Leg_Back_R', 'Leg_Back_L', 'Body', 'Upper_L', 'Upper_R', 'Fore_L', 'Fore_R', 'Paw_L', 'Paw_R')) )
    cb, Lb = contour(mfull)
    def near(px, py):
        i = np.argmin((cb[:, 0]-px)**2 + (cb[:, 1]-py)**2); return Lb[i]
    body = []
    for k, (px, py, ln) in enumerate([(160, 1080, 78), (150, 1220, 70), (890, 1080, 78), (895, 1220, 70)]):
        s0 = near(px, py); body += tuft(cb, Lb, s0 - 60, s0 + 60, mfull, ln, nsp=2, seed=30 + k)
    return grp('Bristle_Head', head), grp('Bristle_Body', body)

def wet():
    # clumps hanging under the jaw and cheeks (behind the head)
    hang = []
    for k, (x, y, w, h, a) in enumerate([(150, 640, 58, 86, 28), (215, 735, 62, 92, 12), (330, 780, 56, 80, 4), (450, 800, 52, 74, 0),
                                         (630, 800, 52, 74, 0), (750, 780, 56, 80, -4), (865, 735, 62, 92, -12), (930, 640, 58, 86, -28)]):
        hang += clump(x, y, w, h, a, seed=k)
    sheen = [path(smooth_open([(330, 260), (410, 228), (500, 222)]), 'none', stroke=W_LIGHT, sw=18, extra=' stroke-opacity="0.85"'),
             path(smooth_open([(600, 222), (690, 230), (760, 262)]), 'none', stroke=W_LIGHT, sw=18, extra=' stroke-opacity="0.85"'),
             path(smooth_open([(175, 470), (172, 540), (190, 600)]), 'none', stroke=W_LIGHT, sw=15, extra=' stroke-opacity="0.8"'),
             path(smooth_open([(905, 470), (908, 540), (890, 600)]), 'none', stroke=W_LIGHT, sw=15, extra=' stroke-opacity="0.8"'),
             path(smooth_open([(470, 300), (462, 360), (470, 410)]), 'none', stroke=W_LIGHT, sw=9, extra=' stroke-opacity="0.65"'),
             path(smooth_open([(612, 300), (620, 360), (612, 410)]), 'none', stroke=W_LIGHT, sw=9, extra=' stroke-opacity="0.65"')]
    drops = []
    for k, (x, y, s) in enumerate([(140, 760, 1.0), (330, 892, 0.9), (540, 905, 1.05), (750, 892, 0.9), (940, 760, 1.0), (300, 125, 0.8), (785, 125, 0.8)]):
        drops.append(grp(f'Drop_{k+1}', drop(x, y, s)))
    # body
    bclump = []
    for k, (x, y, w, h) in enumerate([(300, 1235, 50, 70), (455, 1340, 46, 60), (625, 1340, 46, 60), (780, 1235, 50, 70)]):
        bclump += clump(x, y, w, h, 0, seed=40 + k)
    bsheen = [path(smooth_open([(500, 900), (540, 880), (585, 900)]), 'none', stroke=W_LIGHT, sw=15, extra=' stroke-opacity="0.8"'),
              path(smooth_open([(330, 1040), (325, 1110), (338, 1170)]), 'none', stroke=W_LIGHT, sw=13, extra=' stroke-opacity="0.75"'),
              path(smooth_open([(750, 1040), (755, 1110), (742, 1170)]), 'none', stroke=W_LIGHT, sw=13, extra=' stroke-opacity="0.75"')]
    bdrops = [grp(f'Drop_{k+8}', drop(x, y, 0.85)) for k, (x, y) in enumerate([(300, 1335), (455, 1425), (625, 1425), (780, 1335)])]
    puddle = [path(blob(546, 1376, 420, 42, 7, n=12, jit=0.06), W_MID, op=0.45),
              path(blob(546, 1376, 300, 26, 8, n=12, jit=0.06), 'none', stroke=W_LIGHT, sw=7, extra=' stroke-opacity="0.6"')]
    return (grp('Wet_Head_Hang', hang), grp('Wet_Head', sheen + drops), grp('Wet_Body_Hang', bclump),
            grp('Wet_Body', bsheen + bdrops), grp('Puddle', puddle))

def splash():
    """water hitting the head from above: a sheet over the crown with rounded spikes + flying drops"""
    sheet = [(250, 300), (215, 215), (262, 150), (300, 205), (330, 95), (385, 30), (420, 120), (470, 150), (505, 20), (560, -35), (600, 40),
             (625, 150), (680, 110), (720, 15), (775, 60), (770, 165), (825, 190), (865, 135), (905, 200), (870, 290), (790, 268), (700, 290),
             (610, 262), (540, 300), (460, 268), (380, 292), (310, 265)]
    inner = [(300, 262), (300, 215), (345, 180), (390, 120), (430, 185), (500, 100), (560, 50), (580, 140), (640, 180), (705, 120), (735, 180),
             (800, 215), (840, 230), (800, 250), (700, 262), (610, 240), (540, 270), (460, 245), (380, 262)]
    items = [path(smooth_closed(sheet, 0.45), W_MID, stroke=NAVY, sw=9), path(smooth_closed(inner, 0.45), W_LIGHT, op=0.85),
             path(blob(470, 205, 22, 14, 3, n=7, jit=0.1), '#FFFFFF', op=0.9), path(blob(655, 215, 16, 10, 4, n=7, jit=0.1), '#FFFFFF', op=0.9)]
    # runs of water down the cheeks
    for (x0, y0, x1, y1, w) in [(240, 290, 205, 470, 22), (850, 290, 885, 470, 22)]:
        items.append(path(f'M{x0-w/2},{y0} C{x0-w/2},{(y0+y1)/2} {x1-w/2},{y1-40} {x1},{y1} C{x1+w/2},{y1-40} {x0+w/2},{(y0+y1)/2} {x0+w/2},{y0}Z', W_MID, op=0.75))
    drops = []
    for k, (x, y, s, a) in enumerate([(170, 120, 1.1, -45), (285, -10, 1.0, -28), (420, -110, 1.1, -10), (600, -150, 1.2, 4), (760, -90, 1.1, 20),
                                      (890, 40, 1.0, 38), (950, 200, 0.9, 60), (120, 270, 0.9, -65)]):
        drops.append(grp(f'Splash_drop_{k+1}', drop(x, y, s, a + 180, W_MID)))
    return grp('Splash', [grp('Splash_sheet', items)] + drops)

def steam(cx=950, cy=975):
    return grp('Steam', [grp('Steam_1', cloud(cx, cy - 50, 84, 1)), grp('Steam_2', cloud(cx - 90, cy - 160, 66, 2)), grp('Steam_3', cloud(cx + 50, cy - 230, 54, 3))])

def smoke():
    return (grp('Smoke_Tail', [grp('Smoke_Tail_1', [wisp(950, 950, 190, 18, 0)]), grp('Smoke_Tail_2', [wisp(985, 930, 140, 14, 2.0, op=0.45)])]),
            grp('Smoke_Head', [grp('Smoke_Head_1', [wisp(560, 110, 150, 14, 1.0, SMOKE_D, 0.5)]), grp('Smoke_Head_2', [wisp(505, 100, 110, 11, 2.6, SMOKE_D, 0.4)])]))

def soot():
    head = [path(blob(205, 640, 70, 42, 1, rot=12), S_MID, op=0.45), path(blob(215, 650, 42, 24, 2, rot=12), S_DARK, op=0.55),
            path(blob(880, 610, 62, 38, 3, rot=-15), S_MID, op=0.45), path(blob(872, 618, 36, 22, 4, rot=-15), S_DARK, op=0.55),
            path(blob(705, 300, 58, 30, 5, rot=-20), S_MID, op=0.4), path(blob(712, 305, 30, 16, 6, rot=-20), S_DARK, op=0.5),
            path(blob(400, 345, 44, 24, 7, rot=18), S_MID, op=0.4),
            path(blob(610, 760, 54, 22, 8, rot=4), S_MID, op=0.42), path(blob(470, 770, 30, 14, 9), S_DARK, op=0.45)]
    singed = [path(spiral_curl(500, 150, 34, sgn=-1), 'none', stroke=S_DARK, sw=11), path(spiral_curl(560, 128, 40, sgn=1), 'none', stroke=S_DARK, sw=11),
              path(spiral_curl(618, 150, 30, sgn=1), 'none', stroke=S_DARK, sw=10)]
    ear_l = traced(inside_region(G['Ear_L'], 290, 110, 95, 14), S_DARK, 0.5)
    ear_r = traced(inside_region(G['Ear_R'], 790, 110, 95, 14), S_DARK, 0.5)
    body = [path(blob(520, 990, 64, 34, 11, rot=-8), S_MID, op=0.4), path(blob(530, 995, 34, 18, 12, rot=-8), S_DARK, op=0.5),
            path(blob(585, 1150, 46, 26, 13, rot=10), S_MID, op=0.4)]
    leg_l = traced(inside_region(G['Leg_Back_L'], 200, 1200, 80, 16), S_MID, 0.45)
    leg_r = traced(inside_region(G['Leg_Back_R'], 860, 1180, 70, 16), S_MID, 0.45)
    paw_l = traced(inside_region(G['Paw_L'], 420, 1345, 70, 12), S_DARK, 0.45)
    paw_r = traced(inside_region(G['Paw_R'], 660, 1345, 70, 12), S_DARK, 0.45)
    t5 = TG['groups']['Tail_5']
    tail = traced(inside_region(t5, 900, 960, 120, 10), S_DARK, 0.6) + traced(inside_region(TG['groups']['Tail_4'], 990, 1000, 70, 12), S_MID, 0.45)
    return dict(Soot_Head=grp('Soot_Head', head), Singed=grp('Singed', singed), Soot_Ear_L=grp('Soot_Ear_L', ear_l), Soot_Ear_R=grp('Soot_Ear_R', ear_r),
                Soot_Body=grp('Soot_Body', body), Soot_Leg_L=grp('Soot_Leg_L', leg_l), Soot_Leg_R=grp('Soot_Leg_R', leg_r),
                Soot_Paw_L=grp('Soot_Paw_L', paw_l), Soot_Paw_R=grp('Soot_Paw_R', paw_r), Soot_Tail=grp('Soot_Tail', tail))

def flecks():
    out = []
    r = np.random.default_rng(5)
    for k, a in enumerate(np.linspace(0, 2*np.pi, 10, endpoint=False)):
        rad = r.uniform(420, 560); x = 540 + np.cos(a)*rad; y = 760 + np.sin(a)*rad*0.8
        out.append(grp(f'Fleck_{k+1}', [path(blob(x, y, r.uniform(22, 34), r.uniform(16, 26), 50 + k, n=7, jit=0.3), S_DARK, op=0.8)]))
    return grp('Soot_Flecks', out)

def dust():
    out = []
    for k, (x, y, rr) in enumerate([(300, 1330, 58), (790, 1330, 58), (545, 1352, 44)]):
        out.append(grp(f'Dust_{k+1}', cloud(x, y, rr, 60 + k, fill='#B9C5EA', fill2='#9DACD9', outline='#5D6EA6', sw=8, op=0.85)))
    return grp('Dust', out)

def soot_puff():
    return grp('Soot_Puff', [grp(f'Soot_Puff_{k+1}', cloud(x, y, rr, 70 + k, fill='#5A607A', fill2='#41465E', op=0.7)) for k, (x, y, rr) in enumerate([(300, 1320, 56), (790, 1320, 56)])])

def spark(x=950, y=975):
    d = f'M{x},{y-46} L{x+12},{y-12} L{x+46},{y} L{x+12},{y+12} L{x},{y+46} L{x-12},{y+12} L{x-46},{y} L{x-12},{y-12}Z'
    d2 = f'M{x},{y-24} L{x+7},{y-7} L{x+24},{y} L{x+7},{y+7} L{x},{y+24} L{x-7},{y+7} L{x-24},{y} L{x-7},{y-7}Z'
    return grp('Spark', [path(d, SPARK2), path(d2, SPARK)])

def speed():
    out = []
    for k, (x, y, w) in enumerate([(-60, 820, 230), (-120, 1010, 280), (-40, 1180, 200)]):
        d = f'M{x},{y} C{x+w*0.3},{y-9} {x+w*0.7},{y-9} {x+w},{y} C{x+w*0.7},{y+9} {x+w*0.3},{y+9} {x},{y}Z'
        out.append(grp(f'Speed_{k+1}', [path(d, RIM, op=0.7)]))
    return grp('Speed_Lines', out)

def build_all():
    bh, bb = bristle()
    wh_hang, wh, wb_hang, wb, pud = wet()
    S = soot()
    return dict(Bristle_Head=bh, Bristle_Body=bb, Wet_Head_Hang=wh_hang, Wet_Head=wh, Wet_Body_Hang=wb_hang, Wet_Body=wb, Puddle=pud,
                Splash=splash(), Steam=steam(), Spark=spark(), Smoke_Tail=smoke()[0], Smoke_Head=smoke()[1], Soot_Flecks=flecks(), Dust=dust(),
                Soot_Puff=soot_puff(), Speed_Lines=speed(), **S)

if __name__ == '__main__':
    A = build_all()
    json.dump(A, open('special_groups.json', 'w'))
    for k, v in A.items(): print(k, v.count('<path'))
