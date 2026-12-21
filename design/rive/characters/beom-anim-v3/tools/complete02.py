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
ImageDraw.Draw(fg).rectangle((1480, 0, W, H), fill=0)
ff = fg.copy(); ImageDraw.floodfill(ff, (2, 2), 128); sil = ff.point(lambda v: 0 if v == 128 else 255).filter(ImageFilter.MaxFilter(17))
ImageDraw.Draw(sil).rectangle((1480, 0, W, H), fill=0)
CLAIM = {
 'exclaim':[(1140,20),(1470,20),(1470,340),(1140,340)],
 'armR':  [(1060,540),(1200,515),(1340,525),(1455,640),(1455,895),(1300,935),(1160,945),(1080,1085),(960,1100),(880,1000),(900,950),(1060,750)],
 'armL':  [(50,1015),(292,1015),(302,1100),(302,1340),(262,1425),(160,1405),(50,1345)],
 'head':  [(95,845),(150,700),(200,600),(260,480),(300,390),(370,310),(450,240),(560,220),(700,300),(850,315),(1000,330),(1135,370),(1235,440),(1235,600),(1120,640),(1060,750),(900,950),(880,985),(700,1012),(500,1002),(320,1012),(180,962)],
 'earL':  [(20,300),(380,300),(370,310),(300,390),(260,480),(200,600),(150,700),(120,760),(20,760)],
 'earR':  [(640,40),(1130,40),(1130,385),(1000,330),(850,315),(700,300),(560,220),(640,150)],
 'footL': [(285,1378),(520,1378),(520,1545),(285,1545)],
 'legL':  [(292,1060),(560,1060),(640,1150),(680,1300),(620,1420),(500,1392),(292,1380)],
 'legR':  [(630,1545),(1020,1525),(1020,1800),(630,1800)],
 'torso': [(100,880),(1300,880),(1300,1800),(100,1800)],
}
ORDER = ['legR','torso','footL','legL','armL','armR','earL','earR','head','exclaim']
# the curled fist (in front of the knee) is cut along its own outline: light area flooded from inside, grown over its line
light = im.convert('L').point(lambda v: 255 if v > 150 else 0)
box = Image.new('L', im.size, 0); ImageDraw.Draw(box).rectangle((40, 990, 372, 1430), fill=255); light = ImageChops.multiply(light, box)
fist = Image.new('L', im.size, 0)
for seed in ((180, 1200), (300, 1140), (230, 1075), (150, 1300)):
    f = light.copy(); ImageDraw.floodfill(f, seed, 128); fist = ImageChops.lighter(fist, f.point(lambda v: 255 if v == 128 else 0))
fist = fist.filter(ImageFilter.MaxFilter(45)).filter(ImageFilter.MinFilter(45)).filter(ImageFilter.MaxFilter(19))
def flood(box, seeds):
    lt = im.convert('L').point(lambda v: 255 if v > 150 else 0)
    bx = Image.new('L', im.size, 0); ImageDraw.Draw(bx).rectangle(box, fill=255); lt = ImageChops.multiply(lt, bx)
    out = Image.new('L', im.size, 0)
    for s in seeds:
        assert lt.getpixel(s) == 255, s   # a seed on a dark pixel would flood the background
        f = lt.copy(); ImageDraw.floodfill(f, s, 128); out = ImageChops.lighter(out, f.point(lambda v: 255 if v == 128 else 0))
    return out.filter(ImageFilter.MaxFilter(45)).filter(ImageFilter.MinFilter(45)).filter(ImageFilter.MaxFilter(19))
paw = flood((1080, 520, 1465, 915), ((1250, 720), (1150, 650), (1350, 620), (1300, 800), (1200, 820), (1350, 700)))
fore = Image.new('L', im.size, 0); ImageDraw.Draw(fore).polygon([(1060,790),(1170,880),(1160,945),(1080,1085),(960,1100),(880,1000),(900,950)], fill=255)
OWN = {'armL': fist, 'armR': ImageChops.lighter(paw, fore)}
vis, taken = {}, Image.new('L', im.size, 0)
for n, poly in CLAIM.items():
    if n in OWN:
        m = ImageChops.subtract(ImageChops.multiply(OWN[n], sil), taken); taken = ImageChops.lighter(taken, m); vis[n] = m; continue
    m = Image.new('L', im.size, 0); ImageDraw.Draw(m).polygon(poly, fill=255)
    m = ImageChops.subtract(ImageChops.multiply(m, sil), taken); taken = ImageChops.lighter(taken, m); vis[n] = m
def layer(): return Image.new('RGBA', im.size, (0,0,0,0))
def ell(dr, c, rx, ry, rot, fill, outline=None, w=0):
    pts = [(c[0] + rx*math.cos(t)*math.cos(math.radians(rot)) - ry*math.sin(t)*math.sin(math.radians(rot)),
            c[1] + rx*math.cos(t)*math.sin(math.radians(rot)) + ry*math.sin(t)*math.cos(math.radians(rot))) for t in [k*math.pi/60 for k in range(120)]]
    dr.polygon(pts, fill=fill)
    if outline: dr.line(pts + [pts[0]], fill=outline, width=w, joint='curve')
PAINT = {}
def ear(c, rot, pc):
    L = layer(); dr = ImageDraw.Draw(L)
    ell(dr, c, 150, 205, rot, RIM + (255,), LINE + (255,), 10); ell(dr, c, 112, 168, rot, FUR + (255,)); ell(dr, pc, 58, 105, rot, PINK + (255,)); return L
PAINT['earL'] = ear((200,540), -55, (190,520)); PAINT['earR'] = ear((850,260), 10, (850,235))
L = layer(); dr = ImageDraw.Draw(L)
body = [(300,880),(950,880),(1100,1000),(1150,1200),(1110,1420),(1000,1560),(800,1600),(560,1560),(400,1450),(330,1250),(300,1050)]
dr.polygon(body, fill=FUR + (255,)); ell(dr, (640,930), 360, 140, -8, FUR + (255,)); ell(dr, (760,1250), 260, 300, 0, CHEST + (255,))
dr.line(body + [body[0]], fill=LINE + (255,), width=14, joint='curve'); PAINT['torso'] = L
L = layer(); dr = ImageDraw.Draw(L); ell(dr, (470,1230), 190, 175, 0, FUR + (255,), LINE + (255,), 14); PAINT['legL'] = L
L = layer(); dr = ImageDraw.Draw(L); ell(dr, (410,1440), 125, 95, 0, FUR + (255,), LINE + (255,), 12); PAINT['footL'] = L
L = layer(); dr = ImageDraw.Draw(L); dr.rounded_rectangle((680,1380,990,1640), 120, fill=FUR + (255,)); PAINT['legR'] = L
L = layer(); dr = ImageDraw.Draw(L); dr.polygon([(880,1000),(1060,760),(1150,900),(1060,1100),(950,1120)], fill=FUR + (255,)); PAINT['armR'] = L
L = layer(); dr = ImageDraw.Draw(L); ell(dr, (300,1080), 95, 70, 30, FUR + (255,)); PAINT['armL'] = L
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
FEAT = {'eyeL': feat((330,580,560,720), dark, 7), 'eyeR': feat((740,420,960,560), dark, 7),
        'nose': feat((595,555,730,655), pinkish, 5), 'mouth': feat((570,640,820,860), pinkish, 7)}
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
        p = PAINT[n]; a = ImageChops.multiply(p.getchannel('A'), ImageChops.lighter(above, vis[n]))
        p = p.copy(); p.putalpha(a); base.alpha_composite(p)
    srcpx = headpx if n == 'head' else im
    top = srcpx.convert('RGBA'); top.putalpha(vis[n]); base.alpha_composite(top)
    save(n, base)
for n, m in FEAT.items():
    t = im.convert('RGBA'); t.putalpha(m); save(n, t)
over = Image.new('RGB', im.size); cols = [(255,80,80),(80,255,80),(80,80,255),(255,255,80),(255,80,255),(80,255,255),(255,160,60),(160,60,255),(60,160,120),(200,200,200),(120,120,40)]
for k, n in enumerate(CLAIM): over.paste(cols[k], (0, 0), vis[n])
Image.blend(im, over, 0.45).resize((W//2, H//2)).save(f'{out}/_labels.png')
