# Beom v4, phase 1: the five review sheets, all drawn from the vector parts (vlayers.py renders of the SVGs).
# usage: laminas.py <vparts_dir> <valt_dir> <original_p03_up.png> <beom_10poses.webp> <tools_dir> <vectorcraft_dir> <out_dir>
import sys, ast, json, math
from PIL import Image, ImageDraw, ImageFont, ImageChops, ImageStat, ImageFilter
VP, VA, ORIG, SHEET, TOOLS, VCD, OUT = sys.argv[1:8]
A = json.load(open(f'{TOOLS}/anatomy.json')); W, H = 1500, 1825
BG, INK, MUTED, ACC = (11, 26, 62), (235, 240, 255), (150, 165, 205), (255, 196, 70)
F = lambda s, b=False: ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial%s.ttf' % (' Bold' if b else ''), s)
def bbs(d): return {l.split()[0]: ast.literal_eval(l.split(' ', 1)[1]) for l in open(f'{d}/_bb.txt')}
BP, BA = bbs(VP), bbs(VA)
IMG = {n: Image.open(f'{VP}/{n}.png') for n in BP} | {n: Image.open(f'{VA}/{n}.png') for n in BA}
PARENT = {c: p for p, cs in A['children'].items() for c in cs}
orig = Image.open(ORIG).convert('RGB')

# ---- posing: a part (or an alternative piece) turned/moved/scaled through its parent chain, like the bones will
def render(pose, bg=BG, m=(0, 0, 0)):   # m: margin left, top, right (a raised paw may leave the master canvas)
    CW = (W + m[0] + m[2], H + m[1]); piv = dict(A['pivots']); par = dict(PARENT); loc = {}   # loc: where each piece's crop sits at rest
    for n in BP: loc[n] = BP[n][:2]
    for n, a in pose.get('add', {}).items():               # alternative pieces: centred on 'at', hung on 'parent'
        w, h = IMG[n].size; s = a.get('scale', 1)
        loc[n] = (a['at'][0] - w / 2, a['at'][1] - h / 2); piv[n] = a['at']; par[n] = a.get('parent')
    def chain(n):
        c = []
        while n: c.append(n); n = par.get(n)
        return c
    def fwd(n):
        ch = chain(n)
        def f(x, y):
            for m in ch:
                p = pose.get(m, {}) | (pose.get('add', {}).get(m, {}) if m == n else {})
                a = math.radians(p.get('rot', 0)); s = p.get('scale', 1); px, py = piv[m]; dx, dy = p.get('move', (0, 0))
                x, y = (px + s * ((x - px) * math.cos(a) - (y - py) * math.sin(a)) + dx,
                        py + s * ((x - px) * math.sin(a) + (y - py) * math.cos(a)) + dy)
            return x, y
        return f
    def place(n):
        f = fwd(n); ox, oy = loc[n]
        (x0, y0), (x1, y1), (x2, y2) = [(u + m[0], v + m[1]) for u, v in (f(ox, oy), f(ox + 1, oy), f(ox, oy + 1))]
        a, b, c, e = x1 - x0, x2 - x0, y1 - y0, y2 - y0; det = a * e - b * c
        ia, ib, ic, ie = e / det, -b / det, -c / det, a / det
        return IMG[n].transform(CW, Image.AFFINE, (ia, ib, -(ia * x0 + ib * y0), ic, ie, -(ic * x0 + ie * y0)), resample=Image.BICUBIC)
    order = [n for n in A['order'] if n not in pose.get('hide', [])]
    for n, a in pose.get('add', {}).items():
        if a.get('after') == 'top': continue
        order.insert(order.index(a['after']) + 1 if a.get('after') else 0, n)
    front = pose.get('_front', []); order = [n for n in order if n not in front] + front
    order += [n for n, a in pose.get('add', {}).items() if a.get('after') == 'top']
    s = Image.new('RGBA', CW, bg + (255,))
    for n in order: s.alpha_composite(place(n))
    return s
def text(d, xy, s, size=26, fill=INK, bold=False, **k): d.text(xy, s, font=F(size, bold), fill=fill, **k)
def sheet(w, h, title, sub):
    im = Image.new('RGB', (w, h), BG); d = ImageDraw.Draw(im)
    text(d, (60, 40), title, 54, bold=True); text(d, (60, 108), sub, 26, MUTED); return im, d
def fit(im, w, h):
    s = min(w / im.size[0], h / im.size[1]); return im.resize((round(im.size[0] * s), round(im.size[1] * s)), Image.LANCZOS)
_l = lambda f: (lambda j: j['parts'] | {'total': j['total']})(json.load(open(f)))
st = _l(f'{VCD}/beom_master_stats.json'); sa = _l(f'{VCD}/beom_alternates_stats.json')
rest = render({}).convert('RGB')

# ---- 1. master idle
im, d = sheet(1700, 2250, 'Beom v4 · 1. Master Idle (pose 03)',
              f"Vector rebuilt in VectorCraft · {len(BP)} parts · {st['total']['shapes']} shapes · {st['total']['anchors']:,} anchors · editable SVG")
im.paste(rest, (100, 180)); im.save(f'{OUT}/1_master_idle.png')

# ---- 2. comparison
diff = ImageChops.difference(rest, orig).convert('L')
alpha = Image.new('L', (W, H), 0)
for n in BP: alpha.paste(IMG[n].getchannel('A'), BP[n][:2], IMG[n].getchannel('A'))
alpha = alpha.point(lambda v: 255 if v > 128 else 0)
mean = ImageStat.Stat(diff, alpha).mean[0]
heat = Image.merge('RGB', (diff.point(lambda v: min(255, v * 4)), diff.point(lambda v: min(255, v * 2)), Image.new('L', (W, H), 40)))
heat = Image.composite(heat, Image.new('RGB', (W, H), (0, 0, 0)), alpha)
im, d = sheet(3000, 1300, 'Beom v4 · 2. Original vs vector master',
              f'Same canvas, same scale (pose 03 of the 10-pose sheet, x5). Mean colour difference inside Beom: {mean:.1f}/255 '
              '(flat vector fills against the soft shading of the PNG; silhouette, stripes and face are in place).')
for i, (lab, x) in enumerate((('Original PNG', orig), ('Vector master (VectorCraft)', rest), ('Difference x4 (dark = same)', heat))):
    t = fit(x, 940, 1100); im.paste(t, (60 + i * 980, 180)); text(d, (60 + i * 980, 1250), lab, 30, ACC, True)
im.save(f'{OUT}/2_comparison.png')
fc = Image.new('RGB', (2100, 760), BG); dd = ImageDraw.Draw(fc)
for i, x in enumerate((orig, rest)): fc.paste(x.crop((350, 380, 1050, 1080)), (20 + i * 720, 40))
fc.paste(fit(heat.crop((350, 380, 1050, 1080)), 700, 700), (1460, 40))
text(dd, (20, 4), 'Face close-up: original · vector · difference', 28, ACC, True); fc.save(f'{OUT}/2b_comparison_face.png')

# ---- 3. separated parts (master + alternatives)
im, d = sheet(3000, 2420, 'Beom v4 · 3. Separated vector parts',
              'Every part is whole: the area hidden under its neighbour is drawn (numbers = shapes / anchors). '
              'Bottom: alternative pieces from the other poses.')
cell = (360, 330); x0, y0 = 60, 190
for i, n in enumerate(A['order']):
    x, y = x0 + (i % 8) * cell[0], y0 + (i // 8) * (cell[1] + 60)
    d.rectangle((x, y, x + cell[0] - 20, y + cell[1] - 20), fill=(58, 70, 112))
    t = fit(IMG[n], cell[0] - 50, cell[1] - 50); im.paste(t, (x + (cell[0] - 20 - t.size[0]) // 2, y + (cell[1] - 20 - t.size[1]) // 2), t)
    text(d, (x, y + cell[1] - 12), n, 26, INK, True); text(d, (x + 150, y + cell[1] - 10), f"{st[n]['shapes']} / {st[n]['anchors']}", 22, MUTED)
y1 = y0 + 3 * (cell[1] + 60) + 20; text(d, (60, y1), 'Alternative pieces (swapped in by the state machine)', 34, ACC, True)
for i, n in enumerate(sa_names := [n for n in sa if n != 'total']):
    x, y = x0 + (i % 10) * 290, y1 + 60 + (i // 10) * 330
    d.rectangle((x - 10, y - 10, x + 260, y + 250), fill=(58, 70, 112))
    t = fit(IMG[n], 250, 240); im.paste(t, (x + (250 - t.size[0]) // 2, y + (240 - t.size[1]) // 2), t)
    text(d, (x, y + 250), n, 22, INK, True); text(d, (x, y + 278), f"{sa[n]['shapes']} / {sa[n]['anchors']}", 20, MUTED)
text(d, (60, 2360), f"Master: {st['total']['shapes']} shapes / {st['total']['anchors']:,} anchors · alternatives: "
     f"{sa['total']['shapes']} / {sa['total']['anchors']:,} · v3 had ~1,206 shapes / ~65k vertices", 28, INK, True)
im.save(f'{OUT}/3_vector_parts.png')

# ---- 4. anatomy, overlap and pivots
COL = {'head': (255, 120, 120), 'torso': (120, 200, 255), 'tail': (180, 140, 255), 'cap': (255, 210, 90), 'arm': (120, 255, 160),
       'paw': (60, 220, 120), 'thigh': (255, 160, 60), 'foot': (230, 120, 40), 'ear': (255, 120, 220), 'eye': (255, 255, 255),
       'nose': (255, 255, 255), 'mouth': (255, 255, 255)}
col = lambda n: next(v for k, v in COL.items() if n.startswith(k))
im, d = sheet(3100, 2150, 'Beom v4 · 4. Anatomy, overlap and pivots',
              'Left: each part\'s full outline over the master (hatched = drawn but hidden under a neighbour: the overlap that keeps joints closed). '
              'Right: bones and pivots, parent → child.')
base = Image.blend(rest, Image.new('RGB', (W, H), BG), 0.55).convert('RGBA')
above = Image.new('L', (W, H), 0); hid = {}
for n in reversed(A['order']):
    a = Image.new('L', (W, H), 0); a.paste(IMG[n].getchannel('A').point(lambda v: 255 if v > 100 else 0), BP[n][:2])
    hid[n] = ImageChops.multiply(a, above); above = ImageChops.lighter(above, a)
    edge = ImageChops.subtract(a, a.filter(ImageFilter.MinFilter(7)))
    base.paste(col(n) + (255,), (0, 0), edge)
hatch = Image.new('L', (W, H), 0); hd = ImageDraw.Draw(hatch)
for k in range(-H, W, 22): hd.line([(k, 0), (k + H, H)], fill=255, width=6)
for n in A['order']:
    if n.startswith(('eye', 'nose', 'mouth')): continue
    base.paste(col(n) + (255,), (0, 0), ImageChops.multiply(hid[n], hatch).point(lambda v: v * 0.6))
im.paste(base.convert('RGB'), (60, 190))
sk = Image.blend(rest, Image.new('RGB', (W, H), BG), 0.7); sd = ImageDraw.Draw(sk)
for c, p in PARENT.items():
    if c.startswith(('eye', 'nose', 'mouth', 'cap')): continue
    sd.line([tuple(A['pivots'][p]), tuple(A['pivots'][c])], fill=col(c), width=12)
for n, (x, y) in A['pivots'].items():
    if n.startswith(('eye', 'nose', 'mouth', 'cap')): r = 9
    else: r = 22
    sd.ellipse((x - r, y - r, x + r, y + r), fill=col(n), outline=(0, 0, 0), width=3)
    if not n.startswith('cap'): sd.text((x + 26, y - 18), n, font=F(34, True), fill=INK)
im.paste(sk, (1600, 190))
leg = ['Draw order (bottom → top): ' + ' · '.join(A['order']),
       'Joints: round overlap caps (shoulders capL/capR under the torso, thigh tops, wrist ends, tail base under the thigh); outlines stay open where a part tucks under.',
       'State overrides: a raised arm/paw moves above the head (draw-order key); eyes, nose and mouth sit on the head bone and swap with the alternative pieces.']
for i, s in enumerate(leg): text(d, (60, 2030 + i * 38), s, 26, INK if i else ACC, i == 0)
im.save(f'{OUT}/4_anatomy_overlap.png')

# ---- 5. the nine other poses
S = Image.open(SHEET).convert('RGB')
BOX = {'01': (65, 72, 307, 449), '02': (307, 63, 614, 415), '04': (938, 191, 1228, 446), '05': (1228, 90, 1476, 446),
       '06': (41, 560, 307, 915), '07': (307, 569, 613, 915), '08': (664, 567, 921, 917), '09': (921, 571, 1228, 922), '10': (1228, 546, 1507, 918)}
EL, ER, MO = (511, 616), (957, 616), (724, 840)
P = json.load(open(f'{TOOLS}/poses_preview.json'))
im, d = sheet(3000, 3650, 'Beom v4 · 5. How the nine other poses are supported',
              'Each cell: the original pose (left) and a quick pose of the master vector parts with the alternative pieces (right). '
              'These are not the animations (phase 3): they prove the parts reach.')
for i, (k, p) in enumerate(P.items()):
    x, y = 40 + (i % 3) * 990, 180 + (i // 3) * 1150
    o = fit(S.crop(BOX[k]), 330, 420); im.paste(o, (x, y + 40))
    r = render(p['pose'], m=(150, 300, 250)).convert('RGB'); r = fit(r, 600, 730); im.paste(r, (x + 350, y))
    text(d, (x, y + 750), f"{k} · {p['state']}", 32, ACC, True)
    for j, line in enumerate(p['notes']): text(d, (x, y + 795 + j * 34), line, 24, INK if j < 3 else MUTED)
im.save(f'{OUT}/5_poses_support.png')
print('mean diff', round(mean, 2), 'sheets written')
