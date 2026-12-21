# Beom v4, phase 1: the alternative pieces the nine other states need, taken from the original 10-pose sheet.
# Faces, paws, soles and marks are cut from the pose that draws them, scaled to the master's head size, and laid
# out on one sheet canvas for vc_master.py to trace. The heart is drawn here in Beom's palette (pose 07 hides most
# of it behind the paws). Body variants (lying, pounce, crossed arms) are not cut here: see the README.
# usage: alt_parts.py <beom_10poses.webp> <out_dir> <alt.json>
import sys, json, math
from PIL import Image, ImageDraw, ImageChops, ImageFilter
src, out, js = sys.argv[1:4]
S = Image.open(src).convert('RGB')
# head width on the sheet, in sheet pixels, measured cheek to cheek; the master (pose 03) is 244 at x5
HEADW = {'03': 244, '04': 222, '06': 217, '07': 225, '09': 220, '10': 210}
def k(pose): return 5 * HEADW['03'] / HEADW[pose]
dark = lambda p: p[0] + p[1] + p[2] < 330
eyeish = lambda p: p[0] + p[1] + p[2] < 640
mouthish = lambda p: p[0] + p[1] + p[2] < 600 or (p[0] > 180 and p[0] - p[1] > 35)
mark = lambda p: p[2] > 170 and p[0] < 170 and p[2] - p[0] > 60          # the light-blue "!", anger and Z marks
ITEMS = {   # name: (pose, sheet box, kind, predicate or seeds)
 'eyeHappyL':  ('07', (435, 653, 490, 686), 'feat', dark),
 'eyeHappyR':  ('07', (525, 678, 577, 705), 'feat', dark),
 'eyeSleepL':  ('09', (1018, 702, 1072, 730), 'feat', dark),
 'eyeSleepR':  ('09', (1102, 702, 1156, 730), 'feat', dark),
 'eyeAngryL':  ('06', (79, 696, 128, 737), 'feat', eyeish),
 'eyeAngryR':  ('06', (150, 656, 210, 714), 'feat', eyeish),
 'eyeWink':    ('04', (1048, 323, 1102, 364), 'feat', dark),
 'eyeWideL':   ('10', (1323, 606, 1374, 662), 'feat', eyeish),
 'eyeWideR':   ('10', (1413, 628, 1446, 675), 'feat', eyeish),
 'mouthOpen':  ('10', (1368, 662, 1420, 706), 'feat', mouthish),
 'mouthPout':  ('06', (122, 731, 176, 754), 'feat', dark),
 'mouthCat':   ('07', (478, 701, 530, 723), 'feat', dark),
 'pawRaised':  ('10', (1433, 690, 1507, 790), 'own', [(1478, 732), (1455, 715)]),
 'soleL':      ('07', (412, 832, 486, 910), 'own', [(445, 860), (430, 890)]),
 'soleR':      ('07', (520, 832, 600, 910), 'own', [(560, 860), (575, 890)]),
 'marksExclaim': ('10', (1452, 546, 1507, 596), 'feat', mark),
 'marksAnger': ('06', (46, 556, 104, 608), 'feat', mark),
 'zzz':        ('09', (1183, 576, 1234, 668), 'feat', mark),
}
def cut(pose, box, kind, how):
    c = S.crop(box); s = k(pose); c = c.resize((round(c.size[0] * s), round(c.size[1] * s)), Image.LANCZOS)
    px = c.load(); m = Image.new('L', c.size, 0); mp = m.load()
    if kind == 'feat':
        for y in range(c.size[1]):
            for x in range(c.size[0]):
                if how(px[x, y]): mp[x, y] = 255
        m = m.filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.MinFilter(3))
        f = Image.new('L', (m.size[0] + 2, m.size[1] + 2), 0); f.paste(m, (1, 1))   # a free border, so the flood starts outside
        ImageDraw.floodfill(f, (0, 0), 128); f = f.crop((1, 1, m.size[0] + 1, m.size[1] + 1))   # fill the holes: highlights, tongue
        m = ImageChops.lighter(m, f.point(lambda v: 255 if v == 0 else 0)).filter(ImageFilter.MaxFilter(3))
    else:   # cut along its own outline: the light area the seeds reach, closed, grown over the outline
        lum = c.convert('L').point(lambda v: 255 if v > 70 else 0)
        for sd in how:
            p = (round((sd[0] - box[0]) * s), round((sd[1] - box[1]) * s))
            assert lum.getpixel(p) in (255, 128), f'seed {sd} is on the outline'
            ImageDraw.floodfill(lum, p, 128)
        m = lum.point(lambda v: 255 if v == 128 else 0)
        m = m.filter(ImageFilter.MaxFilter(15)).filter(ImageFilter.MinFilter(15)).filter(ImageFilter.MaxFilter(17))
    o = c.convert('RGBA'); o.putalpha(m); bb = m.getbbox(); assert bb, 'empty cut'
    return o.crop(bb)
def heart(w=520):
    # the heart pose 07 hugs: Beom's stripe navy with a lighter lobe highlight and the dark outline
    h = Image.new('RGBA', (w + 40, w + 40), (0, 0, 0, 0)); d = ImageDraw.Draw(h)
    def pts(scale, dx=0, dy=0):
        return [(20 + w / 2 + dx + scale * w / 2 * 16 * math.sin(t) ** 3 / 17,
                 20 + w * 0.47 + dy - scale * w / 2 * (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)) / 17)
                for t in [i * math.pi / 90 for i in range(180)]]
    d.polygon(pts(1.0), fill=(27, 48, 112, 255)); d.polygon(pts(0.93), fill=(37, 63, 136, 255))
    d.ellipse((20 + w * 0.2, 20 + w * 0.16, 20 + w * 0.36, 20 + w * 0.34), fill=(62, 96, 180, 255))
    return h.crop(h.getchannel('A').getbbox())
pieces = {n: cut(*v) for n, v in ITEMS.items()}
pieces['heart'] = heart()
# lay them out on one canvas, rows of fixed height, with room between
W, pad, x, y, rowh, bbs = 1500, 60, 60, 60, 0, {}
for n, p in pieces.items():
    if x + p.size[0] + pad > W: x, y, rowh = 60, y + rowh + pad, 0
    bbs[n] = (x, y, x + p.size[0], y + p.size[1]); p.save(f'{out}/{n}.png'); x += p.size[0] + pad; rowh = max(rowh, p.size[1])
H = y + rowh + pad
with open(f'{out}/_bb.txt', 'w') as f:
    for n, b in bbs.items(): f.write(f'{n} {b}\n')
Image.new('L', (W, H), 255).save(f'{out}/_sil.png')
json.dump({'_doc': 'alternative pieces, laid out on one sheet; pivot = centre', 'order': list(pieces),
           'pivots': {n: [(b[0] + b[2]) // 2, (b[1] + b[3]) // 2] for n, b in bbs.items()},
           'scale_from_sheet': {n: round(k(ITEMS[n][0]), 3) for n in ITEMS}}, open(js, 'w'), indent=1)
print({n: p.size for n, p in pieces.items()}, 'canvas', (W, H))
