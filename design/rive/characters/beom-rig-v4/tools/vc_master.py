# Beom v4, phase 1: build the master in VectorCraft from the parts master_parts.py cut.
# In one VectorCraft session, for each part (bottom to top): a layer of its own, the part placed where it sits,
# Image Trace by colour, each colour's paths united into one shape snapped to Beom's palette, simplified,
# and the part's pivot stored as data-pivot. Saves the .vectorcraft and a layered SVG.
# usage: vc_master.py <parts_dir> <work_dir> <anatomy.json> <out.vectorcraft> <out.svg> [part ...]
import sys, json, ast, os, time
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from vc_session import VC
parts_dir, work, anat, out_vc, out_svg = sys.argv[1:6]
only = sys.argv[6:]
A = json.load(open(anat))
bb = {l.split()[0]: ast.literal_eval(l.split(' ', 1)[1]) for l in open(f'{parts_dir}/_bb.txt')}
# Beom's palette: every traced colour snaps to the nearest of these
PALETTE = {'fur': '#eff3fe', 'shade': '#c8d4f6', 'shade2': '#a7b8ec', 'mid': '#7a99df', 'blue': '#3e60b4',
           'stripe': '#253f88', 'line': '#1b3070', 'dark': '#0e1f52', 'pink': '#f4b8e2', 'pink2': '#e98fc6'}
def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))
def snap(h):
    c = rgb(h); return min(PALETTE.values(), key=lambda p: sum((a - b) ** 2 for a, b in zip(c, rgb(p))))
TRACE = {'mode': 'color', 'palette': 'limited', 'colors': 8, 'paths': 50, 'corners': 50, 'noise': 8,
         'method': 'overlapping', 'fills': True, 'strokes': False, 'ignoreWhite': True, 'ignoreColor': '#00ff00'}
SMALL = {'eyeL', 'eyeR', 'nose', 'mouth'} | {n for n in A['order'] if n.startswith(('eye', 'mouth', 'marks', 'zzz'))}   # small features keep more colours and detail
vc = VC([parts_dir, work], [work, os.path.dirname(os.path.abspath(out_vc)), os.path.dirname(os.path.abspath(out_svg))])
W, H = Image.open(f'{parts_dir}/_sil.png').size
vc.cmd('file.new', {'name': 'Beom master', 'width': W, 'height': H, 'units': 'Pixels'})
vc.cmd('artboard.setProps', {'index': 0, 'name': 'Beom · master idle (pose 03)'})
stats = {}
for n in A['order']:
    if only and n not in only: continue
    t0 = time.time()
    p = Image.open(f'{parts_dir}/{n}.png'); key = Image.new('RGBA', p.size, (0, 255, 0, 255)); key.alpha_composite(p)
    kp = f'{work}/key_{n}.png'; key.convert('RGB').save(kp)
    vc.cmd('layer.new', {'name': n, 'top': True})
    img = vc.cmd('file.place', {'path': kp, 'link': False})
    img_id = img['id'] if isinstance(img, dict) and 'id' in img else img['ids'][0]
    b = vc.cmd('document.node', {'id': img_id, 'summary': True, 'depth': 0})['bounds']
    vc.cmd('object.move', {'ids': [img_id], 'dx': bb[n][0] - b['x'], 'dy': bb[n][1] - b['y']})
    tr = dict(TRACE, **({'colors': 10, 'noise': 4} if n in SMALL else {}))
    g = vc.cmd('imageTrace.makeAndExpand', {'id': img_id, 'byColor': True, 'params': tr})['id']
    tree = vc.cmd('document.node', {'id': g, 'summary': True, 'depth': 2})
    shapes = []
    for grp in tree.get('children', []):
        kids = [c['id'] for c in grp.get('children', [])] if grp.get('kind') == 'Group' else [grp['id']]
        fill = (grp.get('children') or [grp])[0].get('fill')
        if not kids or not fill or not fill.startswith('#'): continue
        if n in ('nose', 'mouth') and snap(fill) in (PALETTE['fur'], PALETTE['shade'], PALETTE['shade2']):
            vc.cmd('select.set', {'ids': [grp['id']]}); vc.cmd('edit.clear', {}); continue   # the fur ring around a line: the head is under it
        ids = vc.tool('pathfinder', {'ids': kids, 'operation': 'unite'}).get('ids', kids) if len(kids) > 1 else kids
        vc.tool('set_paint', {'ids': ids, 'fill': snap(fill), 'stroke': 'none'})
        shapes += ids
    vc.cmd('select.set', {'ids': shapes})
    simp = vc.cmd('object.path.simplify', {'tolerance': 0.6 if n in SMALL else 1.8, 'cornerAngle': 40, 'wholePaths': True})
    vc.cmd('object.setProps', {'id': g, 'name': n, 'data': {'pivot': '%d,%d' % tuple(A['pivots'][n])}})
    vc.cmd('select.none', {})
    after = simp.get('after', 0) if isinstance(simp, dict) else 0
    stats[n] = {'shapes': len(shapes), 'anchors': after if isinstance(after, int) else sum(after)}
    print(n, stats[n], f'{time.time() - t0:.1f}s', flush=True)
vc.tool('save_file', {'path': os.path.abspath(out_vc)})
vc.tool('export', {'path': os.path.abspath(out_svg), 'format': 'svg'})
vc.close()
tot = {k: sum(s[k] for s in stats.values()) for k in ('shapes', 'anchors')}
print('total', tot)
json.dump({'parts': stats, 'total': tot}, open(os.path.splitext(out_svg)[0] + '_stats.json', 'w'), indent=1)
