# 48-frame sprite: rig frames with the hand-drawn face in-betweens, plus dust puffs drawn frame by frame.
import sys
from PIL import Image, ImageDraw
SQ, D = sys.argv[1], sys.argv[2]
GROUND, CX = 2128, 735
PUFF, RIM = (232, 238, 253, 255), (120, 136, 185, 255)   # Beom's fur white and ear-rim blue
def dust(im, f, start, length, spread, size):
    p = (f - start) / length
    if not 0 <= p <= 1: return im
    L = Image.new('RGBA', (im.width * 2, im.height * 2), (0, 0, 0, 0)); d = ImageDraw.Draw(L)
    r0 = size * (0.6 + 0.7 * p) * (1 - 0.55 * p * p)
    for side in (-1, 1):
        for k, (dx, dy, sc) in enumerate(((0, 0, 1), (-55, 18, 0.7), (60, 14, 0.75))):
            x = CX + side * (spread + 170 * p + dx * side); y = GROUND - 40 * p + dy - r0 * 0.3
            r = r0 * sc
            d.ellipse([2*(x-r), 2*(y-r), 2*(x+r), 2*(y+r)], fill=PUFF, outline=RIM, width=12)
    L = L.resize(im.size, Image.LANCZOS)
    L.putalpha(L.getchannel('A').point(lambda a: int(a * (1 - p ** 2))))
    out = im.copy(); out.alpha_composite(L); return out
src = [Image.open(f'{SQ}/i.png').convert('RGBA')]
idx = [round(k * 100 / 46) for k in range(47)]
for f in idx:
    im = Image.open(f'{SQ}/h{f:03d}.png').convert('RGBA')
    im = dust(im, f, 12, 14, 300, 95)      # take-off
    im = dust(im, f, 69, 18, 340, 115)      # landing
    src.append(im)
W, H = 360, 522
sheet = Image.new('RGBA', (W * 8, H * 6), (0, 0, 0, 0)); review = Image.new('RGB', (W * 8, H * 6), (16, 26, 56))
for k, im in enumerate(src):
    c = im.resize((W, H), Image.LANCZOS); x, y = (k % 8) * W, (k // 8) * H
    sheet.paste(c, (x, y)); review.paste(c, (x, y), c)
    bg = Image.new('RGBA', (720, 1044), (16, 26, 56, 255)); bg.alpha_composite(im.resize((720, 1044), Image.LANCZOS)); bg.convert('RGB').save(f'{SQ}/mp/c{k:04d}.png')
sheet.save(f'{D}/beom_idle_a_feliz_dibujado_8x6.png'); review.save(f'{SQ}/review.png')
open(f'{D}/sprite.json', 'w').write('{"frames":48,"columns":8,"rows":6,"frameWidth":360,"frameHeight":522,"fps":24,"order":"left to right, top to bottom"}\n')
print(len(src))
