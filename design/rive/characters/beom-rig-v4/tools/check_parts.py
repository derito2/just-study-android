# Rest check and stress test for the master parts.
#   rest: the parts stacked back must give the original back (difference inside the silhouette, per pixel)
#   stress: the same parts turned far from rest; nothing may open between them
# usage: check_parts.py <parts_dir> <original.png> <anatomy.json> <out_prefix> [pose.json]
import sys, ast, json, math
from PIL import Image, ImageChops, ImageStat
d, orig, anat, out = sys.argv[1:5]
A = json.load(open(anat)); W, H = Image.open(orig).size
bb = {l.split()[0]: ast.literal_eval(l.split(' ', 1)[1]) for l in open(f'{d}/_bb.txt')}
def part(n):
    p = Image.new('RGBA', (W, H)); p.alpha_composite(Image.open(f'{d}/{n}.png'), bb[n][:2]); return p
PARENT = {c: p for p, cs in A['children'].items() for c in cs}
def world(n, pose):   # rotation + translation of a part, its parents' turns included (2D affine as a function)
    chain = []
    while n: chain.append(n); n = PARENT.get(n)
    def f(x, y):
        for m in chain:                       # child first: turn about its own pivot, then about each parent's
            a = math.radians(pose.get(m, {}).get('rot', 0)); px, py = A['pivots'][m]
            dx, dy = pose.get(m, {}).get('move', (0, 0))
            x, y = px + (x - px) * math.cos(a) - (y - py) * math.sin(a) + dx, py + (x - px) * math.sin(a) + (y - py) * math.cos(a) + dy
        return x, y
    return f
def place(n, pose):
    f = world(n, pose)
    # inverse map for PIL: sample the part where the forward map lands; approximate the inverse with the 3-point affine
    (x0, y0), (x1, y1), (x2, y2) = f(0, 0), f(1, 0), f(0, 1)
    a, b, c, e = x1 - x0, x2 - x0, y1 - y0, y2 - y0; det = a * e - b * c
    ia, ib, ic, ie = e / det, -b / det, -c / det, a / det
    return part(n).transform((W, H), Image.AFFINE, (ia, ib, -(ia * x0 + ib * y0), ic, ie, -(ic * x0 + ie * y0)), resample=Image.BICUBIC)
def stack(pose, bg=(11, 26, 62)):
    s = Image.new('RGBA', (W, H), bg + (255,))
    front = pose.get('_front', [])   # parts a state draws over the head (Rive draw order rule)
    for n in [n for n in A['order'] if n not in front] + front: s.alpha_composite(place(n, pose))
    return s.convert('RGB')
rest = stack({}); o = Image.open(orig).convert('RGB')
diff = ImageChops.multiply(ImageChops.difference(rest, o).convert('L'), Image.open(f'{d}/_sil.png'))   # Beom only: not the floor shadow
mean = ImageStat.Stat(diff).mean[0]; big = sum(1 for v in diff.get_flattened_data() if v > 40)
print(f'rest vs original: mean diff {mean:.2f}, pixels off by >40: {big}')
rest.save(f'{out}_rest.png'); diff.point(lambda v: min(255, v * 4)).save(f'{out}_restdiff.png')
assert mean < 2 and big < 3000, 'the stacked parts do not give the original back'
if len(sys.argv) > 5:
    for name, pose in json.load(open(sys.argv[5])).items(): stack(pose, (60, 70, 110)).save(f'{out}_{name}.png')
