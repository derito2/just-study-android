# rest stack | parts moved | each part alone, for a pose cut by completeXX.py
import sys, ast
from PIL import Image
d, W, H, moves = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), ast.literal_eval(sys.argv[4])
order = ast.literal_eval(sys.argv[5])
bb = {l.split()[0]: ast.literal_eval(l.split(' ', 1)[1]) for l in open(d + '/_bb.txt')}
def part(n):
    p = Image.new('RGBA', (W, H)); p.alpha_composite(Image.open(f'{d}/{n}.png'), (bb[n][0], bb[n][1])); return p
st = Image.new('RGBA', (W, H), (13, 25, 61, 255)); mv = st.copy()
for n in order:
    st.alpha_composite(part(n))
    mv.alpha_composite(part(n).rotate(moves[n][0], center=moves[n][1], resample=Image.BICUBIC) if n in moves else part(n))
w = 500; h = int(H * w / W); c = Image.new('RGB', (w * 2, h)); c.paste(st.resize((w, h)).convert('RGB'), (0, 0)); c.paste(mv.resize((w, h)).convert('RGB'), (w, 0)); c.save(d + '/_test.png')
tiles = Image.new('RGB', (200 * 8, int(H * 200 / W) * 2), (0, 0, 0))
for k, n in enumerate(order):
    t = Image.new('RGBA', (W, H), (13, 25, 61, 255)); t.alpha_composite(part(n)); tiles.paste(t.resize((200, int(H * 200 / W))).convert('RGB'), ((k % 8) * 200, (k // 8) * int(H * 200 / W)))
tiles.save(d + '/_parts.png')
