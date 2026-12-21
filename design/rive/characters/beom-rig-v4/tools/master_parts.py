# Beom v4, phase 1: cut the master (pose 03, seated neutral) into complete anatomical parts for one unified rig.
# Each part keeps the original pixels where it shows. What its upper neighbours hide is painted in Beom's palette,
# so a moved part never opens a hole. Joints follow three rules:
#   1. overlap: every part runs on under its neighbour and ends round (a "cap"), never in a straight cut;
#   2. open contour: a hidden end has no dark outline, so no line shows through when the joint turns;
#   3. stripes stop under the overlap.
# usage: master_parts.py <p03_up.png> <out_dir>
import sys, math
from PIL import Image, ImageDraw, ImageChops, ImageFilter, ImageStat
src, out = sys.argv[1], sys.argv[2]
im = Image.open(src).convert('RGB'); W, H = im.size
BG = (11, 26, 62)
FUR, CHEST, SHADE, LINE, STRIPE, RIM, PINK = (240,244,254), (245,247,255), (214,222,248), (18,32,84), (38,58,135), (44,72,158), (244,184,226)

# --- silhouette: the dark outline is only ~10-30 levels from the background, so the threshold is low ---
d = ImageChops.difference(im, Image.new('RGB', im.size, BG)).split()
fg = ImageChops.lighter(ImageChops.lighter(d[0], d[1]), d[2]).point(lambda v: 255 if v > 9 else 0)
fg = fg.filter(ImageFilter.MinFilter(5)).filter(ImageFilter.MaxFilter(5))          # drop compression specks
ImageDraw.Draw(fg).rectangle((0, 0, 110, H), fill=0)                               # the next pose's paw at the left edge
ImageDraw.Draw(fg).rectangle((0, 1790, W, H), fill=0)                              # ground shadow
for box in ((0, 1650, 225, H), (1212, 1650, W, H)): ImageDraw.Draw(fg).rectangle(box, fill=0)
ff = fg.copy(); ImageDraw.floodfill(ff, (2, 2), 128)
sil = ff.point(lambda v: 0 if v == 128 else 255)
sil = sil.filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.MinFilter(3))

# --- visible region of each part, first claim wins ---
HEADC = [(286,439),(321,392),(386,339),(450,289),(514,247),(579,231),(612,175),(650,150),(690,130),(720,85),(765,120),(810,150),(858,175),(905,222),(950,215),(975,250),(985,285),(1021,300),(1107,374),(1150,431),(1175,480)]
CLAIM = {
 'head':  [(110,560),(160,520),(240,470)] + HEADC + [(1300,540),(1330,830),(1180,975),(1050,1015),(940,1025),(830,1040),(735,1062),(640,1040),(530,1025),(420,1015),(290,975),(110,850)],
 'earL':  [(150,60),(612,60),(612,222),(579,231),(514,247),(450,289),(386,339),(321,392),(286,439),(240,470),(150,520)],
 'earR':  [(858,60),(1350,60),(1350,520),(1175,480),(1150,431),(1107,374),(1021,300),(985,285),(975,250),(950,215),(905,222),(858,230)],
 'pawL':  ('own', [(575,1690),(660,1700)], (415,1540,736,1790)),
 'pawR':  ('own', [(880,1690),(800,1700),(960,1700)], (735,1540,1040,1790)),
 'footL': ('own', [(330,1680),(270,1700)], (200,1540,430,1790)),
 'footR': ('own', [(1110,1680),(1160,1700)], (1020,1540,1230,1790)),
 'armL':  [(380,1122),(470,1112),(560,1118),(606,1150),(628,1267),(686,1460),(735,1600),(735,1790),(400,1790),(395,1420),(382,1260),(390,1120)],
 'armR':  [(1090,1122),(1000,1112),(910,1118),(866,1150),(790,1267),(746,1460),(736,1600),(736,1790),(1070,1790),(1080,1420),(1085,1260),(1080,1120)],
 'thighL':('own', [(250,1450),(200,1520),(330,1380)], (120,1220,420,1700)),
 'thighR':('own', [(1180,1450)], (1040,1220,1240,1700)),
 'tail':  ('own', [(1400,1400),(1240,1500)], (1150,1100,1470,1720)),
 'torso': [(250,930),(1230,930),(1230,1790),(250,1790)],
}
ORDER = ['tail','capL','capR','torso','thighL','thighR','footL','footR','armL','armR','pawL','pawR','earL','earR','head']   # bottom -> top
r_, g_, b_ = (c.point(lambda v: v // 3) for c in im.split())
lum = ImageChops.add(ImageChops.add(r_, g_), b_)   # mean of the channels: > 57 (sum > 170) is fur, shading or stripe; below is outline
def own(seeds, box, close=25, grow=23):
    # a part cut along its own outline: the light area the seeds reach inside box, holes closed, then grown over the outline
    light = lum.point(lambda v: 255 if v > 57 else 0)
    clip = Image.new('L', im.size, 0); ImageDraw.Draw(clip).rectangle(box, fill=255); light = ImageChops.multiply(light, clip)
    for sd in seeds:
        assert light.getpixel(sd) in (255, 128), f'seed {sd} is on the outline'   # 128: an earlier seed already reached it
        ImageDraw.floodfill(light, sd, 128)
    m = light.point(lambda v: 255 if v == 128 else 0)
    m = m.filter(ImageFilter.MaxFilter(close)).filter(ImageFilter.MinFilter(close)).filter(ImageFilter.MaxFilter(grow))
    return ImageChops.multiply(m, clip)
OWN = {n: own(c[1], c[2]) for n, c in CLAIM.items() if c[0] == 'own'}
ownall = Image.new('L', im.size, 0)
for m in OWN.values(): ownall = ImageChops.lighter(ownall, m)
low = Image.new('L', im.size, 0); ImageDraw.Draw(low).rectangle((0, 1740, W, H), fill=255)
shadow = ImageChops.subtract(ImageChops.multiply(low, lum.point(lambda v: 255 if v <= 57 else 0)), ownall)
sil = ImageChops.subtract(sil, shadow)
vis, taken = {}, Image.new('L', im.size, 0)
for n, c in CLAIM.items():
    if c[0] == 'own': m = OWN[n]
    else: m = Image.new('L', im.size, 0); ImageDraw.Draw(m).polygon(c, fill=255)
    m = ImageChops.subtract(ImageChops.multiply(m, sil), taken); taken = ImageChops.lighter(taken, m); vis[n] = m
lost = sum(1 for v in ImageChops.subtract(sil, taken).get_flattened_data() if v)
if lost >= 2000: ImageChops.subtract(sil, taken).save(f'{out}/_lost.png')
assert lost < 2000, f'{lost} silhouette pixels belong to no part'   # a few specks on the outline are fine

# --- hidden parts, painted in the palette ---
def layer(): return Image.new('RGBA', im.size, (0, 0, 0, 0))
def ell_pts(c, rx, ry, rot, t0=0, t1=360, n=120):
    r = math.radians(rot)
    return [(c[0] + rx*math.cos(t)*math.cos(r) - ry*math.sin(t)*math.sin(r),
             c[1] + rx*math.cos(t)*math.sin(r) + ry*math.sin(t)*math.cos(r))
            for t in [math.radians(t0 + (t1 - t0) * k / n) for k in range(n + 1)]]
def ell(dr, c, rx, ry, rot, fill): dr.polygon(ell_pts(c, rx, ry, rot), fill=fill)
def arc(dr, c, rx, ry, rot, t0, t1, col, w): dr.line(ell_pts(c, rx, ry, rot, t0, t1), fill=col, width=w, joint='curve')
PAINT = {}
def ear(cx, rot, pink_c):          # open contour: the outline runs only over the top, the base under the head has none
    L = layer(); dr = ImageDraw.Draw(L)
    ell(dr, (cx, 330), 165, 245, rot, RIM + (255,)); ell(dr, (cx + (12 if rot < 0 else -12), 355), 125, 205, rot, FUR + (255,))
    ell(dr, pink_c, 62, 120, rot, PINK + (255,)); arc(dr, (cx, 330), 165, 245, rot, 180, 360, LINE + (255,), 10)
    return L
PAINT['earL'] = ear(320, -24, (322, 330)); PAINT['earR'] = ear(1150, 24, (1148, 330))
L = layer(); dr = ImageDraw.Draw(L)        # torso: neck runs ~180 px up under the chin, flanks and stripes under the arms
body = [(470,850),(1000,850),(1065,1000),(1095,1150),(1100,1350),(1088,1600),(1040,1700),(900,1765),(735,1780),(570,1765),(430,1700),(382,1600),(370,1350),(375,1150),(405,1000)]
dr.polygon(body, fill=FUR + (255,))
# the flank under each front leg is the leg's own fur and stripes as drawn (so a lifted leg uncovers a body that looks
# like Beom's), without the leg's inner contour lines, which are not the body's
flank = im.copy(); fp = flank.load()
for y in range(1040, 1780):
    for x in range(560, 911):
        p_ = fp[x, y]
        if p_[0] + p_[1] + p_[2] < 450: fp[x, y] = CHEST
flank = flank.filter(ImageFilter.MedianFilter(5))
fm = Image.new('L', im.size, 0); ImageDraw.Draw(fm).polygon(body, fill=255)
fm = ImageChops.multiply(fm, sil.filter(ImageFilter.MinFilter(9)))   # inside the outline: the outline itself is drawn below
fl = flank.convert('RGBA'); fl.putalpha(fm); L.alpha_composite(fl)
dr.line(body[2:], fill=LINE + (255,), width=14, joint='curve')   # open at the neck: no line across the top
PAINT['torso'] = L
for n, c in (('thighL', (300,1460)), ('thighR', (1170,1460))):
    L = layer(); dr = ImageDraw.Draw(L); ell(dr, c, 140, 185, 0, FUR + (255,))
    arc(dr, c, 140, 185, 0, 0, 360, LINE + (255,), 14)
    sx = 1 if n == 'thighL' else -1
    for y in (1380, 1480): dr.polygon([(c[0] + sx*120, y - 26), (c[0] + sx*10, y + 4), (c[0] + sx*120, y + 26)], fill=STRIPE + (255,))
    PAINT[n] = L
L = layer(); dr = ImageDraw.Draw(L)        # tail base runs on under the thigh and the torso
path = [(1000,1520),(1040,1540),(1110,1600),(1190,1620),(1240,1600)]
dr.line(path, fill=LINE + (255,), width=128, joint='curve'); dr.line(path, fill=FUR + (255,), width=100, joint='curve')
for (x, y) in ((1090,1585),(1170,1615)): dr.polygon([(x-22,y-52),(x+22,y-52),(x+22,y+52),(x-22,y+52)], fill=STRIPE + (255,))
PAINT['tail'] = L
for n, wr in (('armL', (575,1600)), ('armR', (895,1600))):
    L = layer(); ell(ImageDraw.Draw(L), wr, 150, 70, 0, FUR + (255,)); PAINT[n] = L   # wrist: the leg runs on under the paw
# shoulder caps: behind the torso, so at rest nothing of them shows; a lifted leg brings its round shoulder out past
# the body's outline, which is why their outer arc carries the outline
for n, c, t0, t1 in (('capL', (548,1118), 150, 300), ('capR', (922,1118), 240, 390)):
    L = layer(); dr = ImageDraw.Draw(L); ell(dr, c, 150, 118, 0, FUR + (255,)); arc(dr, c, 150, 118, 0, t0, t1, LINE + (255,), 14)
    PAINT[n] = L; vis[n] = Image.new('L', im.size, 0)
for n, c in (('pawL', (575,1640)), ('pawR', (895,1640))):
    L = layer(); dr = ImageDraw.Draw(L); ell(dr, c, 150, 60, 0, FUR + (255,)); PAINT[n] = L   # paw top, under the leg's edge

# --- face features out of the head; the head is filled under them ---
def feat(box, pred, grow):
    m = Image.new('L', im.size, 0); px = im.load(); mp = m.load()
    for y in range(box[1], box[3]):
        for x in range(box[0], box[2]):
            if pred(px[x, y]): mp[x, y] = 255
    f = m.copy(); ImageDraw.floodfill(f, (box[0], box[1]), 128)
    inner = Image.new('L', im.size, 0); ImageDraw.Draw(inner).rectangle(box, fill=255)
    holes = ImageChops.multiply(f.point(lambda v: 255 if v == 0 else 0), inner)
    return ImageChops.lighter(m, holes).filter(ImageFilter.MaxFilter(grow))
dark = lambda p: (p[0] + p[1] + p[2]) < 330
pinkish = lambda p: dark(p) or (p[0] > 200 and p[0] - p[1] > 30)
eyeish = lambda p: (p[0] + p[1] + p[2]) < 640   # the eye, its rim and the light-blue lash arc above it
FEAT = {'eyeL': feat((390,480,630,745), eyeish, 5), 'eyeR': feat((840,480,1095,745), eyeish, 5),
        'nose': feat((630,660,810,775), pinkish, 3), 'mouth': feat((570,775,880,880), dark, 3)}
headpx = im.copy(); hm = vis['head']
for n, m in FEAT.items():
    FEAT[n] = ImageChops.multiply(m, hm)
    ring = ImageChops.subtract(m.filter(ImageFilter.MaxFilter(25)), m)
    col = tuple(int(v) for v in ImageStat.Stat(im, ring).median)
    headpx.paste(col, (0, 0), m.filter(ImageFilter.MaxFilter(17)).filter(ImageFilter.GaussianBlur(4)))

# --- write: one RGBA per part at full-canvas coordinates, its bbox in _bb.txt ---
bbf = open(f'{out}/_bb.txt', 'w')
def save(name, rgba):
    bb = rgba.getchannel('A').getbbox(); rgba.crop(bb).save(f'{out}/{name}.png'); bbf.write(f'{name} {bb}\n')
for k, n in enumerate(ORDER):
    above = Image.new('L', im.size, 0)
    for n2 in ORDER[k+1:]: above = ImageChops.lighter(above, vis[n2])
    base = layer()
    if n in PAINT:
        m = ImageChops.lighter(above, vis[n])
        if n == 'torso':   # close the gap between the front paws, so the belly is whole when they lift
            band = Image.new('L', im.size, 0); ImageDraw.Draw(band).rectangle((560, 1550, 910, 1745), fill=255)
            m = ImageChops.lighter(m, ImageChops.multiply(above.filter(ImageFilter.MaxFilter(41)), band))
        if n.startswith("cap"): m = PAINT[n].getchannel('A')   # the whole cap: the torso above hides it
        p = PAINT[n]; a = ImageChops.multiply(p.getchannel('A'), m)
        p = p.copy(); p.putalpha(a); base.alpha_composite(p)
    top = (headpx if n == 'head' else im).convert('RGBA'); top.putalpha(vis[n]); base.alpha_composite(top)
    save(n, base)
for n, m in FEAT.items():
    t = im.convert('RGBA'); t.putalpha(m); save(n, t)
bbf.close(); sil.save(f'{out}/_sil.png')
over = Image.new('RGB', im.size)
cols = [(255,80,80),(80,255,80),(80,80,255),(255,255,80),(255,80,255),(80,255,255),(255,160,60),(160,60,255),(60,160,120),(200,200,200),(120,120,40),(250,120,170),(90,200,250)]
for k, n in enumerate(CLAIM): over.paste(cols[k % len(cols)], (0, 0), vis[n])
Image.blend(im, over, 0.45).resize((W//2, H//2)).save(f'{out}/_labels.png')
print('parts:', ORDER + list(FEAT))
