# Pose 03 cut into complete, independent parts. Each part keeps its original pixels where it shows, and gets
# the hidden rest painted (in Beom's palette) only under the parts drawn above it, so the rest pose looks the same
# and nothing opens up when a part moves. Face features are cut out of the head and the head is filled under them.
import sys, math
from PIL import Image, ImageDraw, ImageChops, ImageFilter, ImageStat
src, out = sys.argv[1], sys.argv[2]
im = Image.open(src).convert('RGB'); W, H = im.size
FUR, CHEST, SHADE, LINE, STRIPE, RIM, PINK = (240,244,254), (245,247,255), (208,220,250), (20,38,95), (38,62,137), (44,72,158), (246,190,228)
# silhouette (background removed, dark outline ring kept)
bg = Image.new('RGB', im.size, (13, 25, 61)); d = ImageChops.difference(im, bg).split()
diff = ImageChops.lighter(ImageChops.lighter(d[0], d[1]), d[2])
fg = diff.point(lambda v: 255 if v > 38 else 0)
ImageDraw.Draw(fg).rectangle((0, 0, 70, H), fill=0); ImageDraw.Draw(fg).rectangle((0, 1790, W, H), fill=0)
ff = fg.copy(); ImageDraw.floodfill(ff, (2, 2), 128); sil = ff.point(lambda v: 0 if v == 128 else 255).filter(ImageFilter.MaxFilter(17))
ImageDraw.Draw(sil).rectangle((0, 0, 70, H), fill=0); ImageDraw.Draw(sil).rectangle((0, 1800, W, H), fill=0)
HEADC = [(286,439),(321,392),(386,339),(450,289),(514,247),(579,231),(650,214),(690,175),(720,130),(765,165),(800,210),(850,231),(905,222),(950,215),(975,250),(985,285),(1021,300),(1107,374),(1150,431),(1175,480)]
CLAIM = {  # visible region of each part, in claim priority (first wins)
 'head':  [(110,560),(160,520),(240,470)] + HEADC + [(1300,540),(1330,830),(1180,960),(1050,995),(940,1003),(830,1018),(735,1040),(640,1018),(530,1003),(420,995),(290,960),(110,850)],
 'earL':  [(150,60),(612,60),(612,222),(579,231),(514,247),(450,289),(386,339),(321,392),(286,439),(240,470),(150,520)],
 'earR':  [(858,60),(1350,60),(1350,520),(1175,480),(1150,431),(1107,374),(1021,300),(985,285),(975,250),(950,215),(905,222),(858,230)],
 'armL':  [(400,1040),(560,1060),(606,1150),(628,1267),(686,1460),(735,1640),(735,1775),(415,1775),(408,1600),(395,1420),(382,1260),(390,1120)],
 'armR':  [(1075,1040),(910,1060),(866,1150),(790,1267),(746,1460),(736,1640),(736,1775),(1025,1775),(1060,1600),(1080,1420),(1085,1260),(1080,1120)],
 'footL': [(230,1565),(415,1565),(422,1775),(225,1775)],
 'footR': [(1020,1565),(1200,1565),(1205,1775),(1020,1775)],
 'thighL':[(170,1300),(400,1250),(410,1600),(170,1600)],
 'thighR':[(1060,1250),(1210,1300),(1215,1600),(1060,1600)],
 'tail':  [(1180,1150),(1450,1150),(1450,1700),(1180,1700)],
 'torso': [(250,930),(1230,930),(1230,1780),(250,1780)],
}
ORDER = ['tail','torso','thighL','thighR','footL','footR','armL','armR','earL','earR','head']   # bottom -> top
vis, taken = {}, Image.new('L', im.size, 0)
for n, poly in CLAIM.items():
    m = Image.new('L', im.size, 0); ImageDraw.Draw(m).polygon(poly, fill=255)
    m = ImageChops.subtract(ImageChops.multiply(m, sil), taken); taken = ImageChops.lighter(taken, m); vis[n] = m
# ---- hidden parts, painted ----
def layer(): return Image.new('RGBA', im.size, (0,0,0,0))
def ell(dr, c, rx, ry, rot, fill, outline=None, w=0):
    pts = [(c[0] + rx*math.cos(t)*math.cos(math.radians(rot)) - ry*math.sin(t)*math.sin(math.radians(rot)),
            c[1] + rx*math.cos(t)*math.sin(math.radians(rot)) + ry*math.sin(t)*math.cos(math.radians(rot))) for t in [k*math.pi/60 for k in range(120)]]
    dr.polygon(pts, fill=fill)
    if outline: dr.line(pts + [pts[0]], fill=outline, width=w, joint='curve')
PAINT = {}
def ear(cx, rot, pink_c):
    L = layer(); dr = ImageDraw.Draw(L)
    ell(dr, (cx, 320), 165, 230, rot, RIM + (255,), LINE + (255,), 10)
    ell(dr, (cx + (12 if rot < 0 else -12), 345), 125, 190, rot, FUR + (255,))
    ell(dr, pink_c, 62, 120, rot, PINK + (255,)); return L
PAINT['earL'] = ear(320, -24, (322, 330)); PAINT['earR'] = ear(1150, 24, (1148, 330))
L = layer(); dr = ImageDraw.Draw(L)
body = [(470,860),(1000,860),(1065,1000),(1095,1150),(1100,1350),(1088,1600),(1040,1700),(900,1765),(735,1780),(570,1765),(430,1700),(382,1600),(370,1350),(375,1150),(405,1000)]
dr.polygon(body, fill=FUR + (255,)); ell(dr, (735,1330), 240, 380, 0, CHEST + (255,))
for side in (-1, 1):   # flank shading and stripes on the sides the front legs cover
    x0 = 735 + side*345
    for y in (1120, 1260, 1400, 1540):
        dr.polygon([(x0 + side*10, y - 34), (x0 - side*120, y + 6), (x0 + side*10, y + 34)], fill=STRIPE + (255,))
dr.line(body + [body[0]], fill=LINE + (255,), width=14, joint='curve'); PAINT['torso'] = L
for n, c in (('thighL', (300,1460)), ('thighR', (1170,1460))):
    L = layer(); dr = ImageDraw.Draw(L); ell(dr, c, 140, 185, 0, FUR + (255,), LINE + (255,), 14)
    sx = 1 if n == 'thighL' else -1
    for y in (1380, 1480): dr.polygon([(c[0] + sx*120, y - 26), (c[0] + sx*10, y + 4), (c[0] + sx*120, y + 26)], fill=STRIPE + (255,))
    PAINT[n] = L
L = layer(); dr = ImageDraw.Draw(L)
path = [(1040,1540),(1110,1600),(1190,1620),(1240,1600)]
dr.line(path, fill=LINE + (255,), width=128, joint='curve'); dr.line(path, fill=FUR + (255,), width=100, joint='curve')
for (x, y) in ((1090,1585),(1170,1615)): dr.polygon([(x-22,y-52),(x+22,y-52),(x+22,y+52),(x-22,y+52)], fill=STRIPE + (255,))
PAINT['tail'] = L
for n, c in (('armL', (500,1070)), ('armR', (970,1070))):
    L = layer(); dr = ImageDraw.Draw(L); ell(dr, c, 150, 100, 0, FUR + (255,)); PAINT[n] = L
# ---- face features out of the head, head filled under them ----
lum = im.convert('L')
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
FEAT = {'eyeL': feat((400,490,620,740), dark, 7), 'eyeR': feat((850,490,1070,740), dark, 7),
        'nose': feat((630,660,810,775), pinkish, 5), 'mouth': feat((570,775,880,880), dark, 7)}
headpx = im.copy(); hm = vis['head']
for n, m in FEAT.items():
    FEAT[n] = ImageChops.multiply(m, hm)
    ring = ImageChops.subtract(m.filter(ImageFilter.MaxFilter(25)), m)
    col = tuple(int(v) for v in ImageStat.Stat(im, ring).median)
    headpx.paste(col, (0, 0), m.filter(ImageFilter.MaxFilter(5)).filter(ImageFilter.GaussianBlur(3)))
# ---- write parts ----
def save(name, rgba):
    bb = rgba.getchannel('A').getbbox(); rgba.crop(bb).save(f'{out}/{name}.png'); print(name, bb)
for k, n in enumerate(ORDER):
    above = Image.new('L', im.size, 0)
    for n2 in ORDER[k+1:]: above = ImageChops.lighter(above, vis[n2])
    base = layer()
    if n in PAINT:
        m = ImageChops.lighter(above, vis[n])
        if n == 'torso':   # close the little gap between the front paws, so the belly is whole when they lift
            band = Image.new('L', im.size, 0); ImageDraw.Draw(band).rectangle((560, 1550, 910, H), fill=255)
            m = ImageChops.lighter(m, ImageChops.multiply(above.filter(ImageFilter.MaxFilter(41)), band))
        p = PAINT[n]; a = ImageChops.multiply(p.getchannel('A'), m)
        p = p.copy(); p.putalpha(a); base.alpha_composite(p)
    srcpx = headpx if n == 'head' else im
    top = srcpx.convert('RGBA'); top.putalpha(vis[n]); base.alpha_composite(top)
    save(n, base)
for n, m in FEAT.items():
    t = im.convert('RGBA'); t.putalpha(m); save(n, t)
over = Image.new('RGB', im.size); cols = [(255,80,80),(80,255,80),(80,80,255),(255,255,80),(255,80,255),(80,255,255),(255,160,60),(160,60,255),(60,160,120),(200,200,200),(120,120,40)]
for k, n in enumerate(CLAIM): over.paste(cols[k], (0, 0), vis[n])
Image.blend(im, over, 0.45).resize((W//2, H//2)).save(f'{out}/_labels.png')
